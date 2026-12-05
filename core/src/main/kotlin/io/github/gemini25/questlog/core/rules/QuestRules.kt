package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.GameData
import io.github.gemini25.questlog.core.model.MainQuestStep
import io.github.gemini25.questlog.core.model.Quest
import io.github.gemini25.questlog.core.model.QuestType
import io.github.gemini25.questlog.core.model.XpEvent
import io.github.gemini25.questlog.core.model.XpEventKind
import java.time.LocalDate

/** R6.3. 마감 표시. days는 항상 1 이상. */
sealed interface DueStatus {
    data object None : DueStatus

    /** 1 → "내일까지", 2 이상 → "D-n". */
    data class DueIn(val days: Int) : DueStatus

    /** "오늘까지". */
    data object DueToday : DueStatus

    /** "기한 지남"(숫자는 표시하지 않는다. days는 정렬·isStale용). */
    data class Overdue(val days: Int) : DueStatus
}

/** 할 일 / 오늘 완료 / 잠김 완료. */
enum class CardState { TODO, DONE_TODAY, LOCKED_DONE }

/** 주간 퀘스트의 이번 주 진행. */
data class WeeklyProgress(
    /** 이번 주 완료 횟수(보너스를 받은 뒤 N을 낮추면 target보다 클 수 있다). */
    val count: Int,
    /** 이번 주 목표 T. */
    val target: Int,
    /** count ≥ target. */
    val goalReached: Boolean,
) {
    /** 진행 표시용 = min(count, target). 실제 횟수는 상세의 "총 {n}회 완료"로만 보여 준다. */
    val shown: Int get() = minOf(count, target)
}

/** 메인 퀘스트의 단계 진행. */
data class MainProgress(
    /** STEP_DONE이 있는 단계 수. */
    val doneSteps: Int,
    val totalSteps: Int,
    /** 순서상 첫 미완료 단계(없으면 null). */
    val nextStep: MainQuestStep?,
    /** 오늘 완료한 단계 중 가장 나중에 기록된 것(카드를 다시 누르면 취소되는 단계). */
    val todayStep: MainQuestStep?,
    /** BONUS_MAIN_CLEAR가 있다. */
    val cleared: Boolean,
)

/** R6. 퀘스트 한 개에 대한 파생 규칙. */
object QuestRules {
    /**
     * R6.2. 이번 주 목표 T. N = quest.weeklyTarget(null이거나 범위 밖이면 1..6으로 자르고 null은 3).
     * weekStart(quest.createdDate) == weekStart(today) 이면 min(N, daysLeftInWeek(createdDate)), 아니면 N.
     * 예: 12/4(금)에 만든 N=5 → 12/4~12/6에는 3, 12/7부터 5. 12/6(일)에 만든 N=3 → 그 주 1.
     */
    fun weeklyTarget(quest: Quest, today: LocalDate): Int {
        val n = (quest.weeklyTarget ?: GameRules.WEEKLY_TARGET_DEFAULT)
            .coerceIn(GameRules.WEEKLY_TARGET_MIN, GameRules.WEEKLY_TARGET_MAX)
        return if (Weeks.isSameWeek(quest.createdDate, today)) {
            minOf(n, Weeks.daysLeftInWeek(quest.createdDate))
        } else {
            n
        }
    }

    /** R6.2. weekStart(today) ≤ date ≤ weekEnd(today) 인 이 퀘스트의 WEEKLY_DONE 행 수(같은 주의 미래 행 포함). */
    fun weeklyCount(quest: Quest, ledger: List<XpEvent>, today: LocalDate): Int {
        val start = Weeks.weekStart(today)
        val end = Weeks.weekEnd(today)
        return ledger.count {
            it.kind == XpEventKind.WEEKLY_DONE && it.questId == quest.id && it.date >= start && it.date <= end
        }
    }

    /** R6.2. 이번 주 횟수·목표·달성 여부를 한 번에. */
    fun weeklyProgress(quest: Quest, ledger: List<XpEvent>, today: LocalDate): WeeklyProgress {
        val count = weeklyCount(quest, ledger, today)
        val target = weeklyTarget(quest, today)
        return WeeklyProgress(count = count, target = target, goalReached = count >= target)
    }

    /** R6.3. dueDate − today: null → None / ≥ 1 → DueIn(n) / 0 → DueToday / < 0 → Overdue(−n). */
    fun dueStatus(dueDate: LocalDate?, today: LocalDate): DueStatus {
        if (dueDate == null) return DueStatus.None
        val diff = (dueDate.toEpochDay() - today.toEpochDay()).toInt()
        return when {
            diff >= 1 -> DueStatus.DueIn(diff)
            diff == 0 -> DueStatus.DueToday
            else -> DueStatus.Overdue(-diff)
        }
    }

    /** R11. 끝난 퀘스트인가: ONCE는 ONCE_DONE 행이 있음, MAIN은 BONUS_MAIN_CLEAR 행이 있음. DAILY·WEEKLY는 항상 false. */
    fun isFinished(quest: Quest, ledger: List<XpEvent>): Boolean = finishRow(quest, ledger) != null

    /** 끝난 날짜(위 행의 date). 끝나지 않았으면 null. */
    fun finishedDate(quest: Quest, ledger: List<XpEvent>): LocalDate? = finishRow(quest, ledger)?.date

    /** R6.3·R6.4·R10. 읽기 전용인가: 끝났고 끝난 날짜가 today가 아니다(오늘 끝낸 것은 읽기 전용이 아니다). */
    fun isReadOnly(quest: Quest, ledger: List<XpEvent>, today: LocalDate): Boolean {
        val finished = finishedDate(quest, ledger) ?: return false
        return finished != today
    }

    /**
     * R6.3. 묵은 퀘스트인가: type == ONCE 이고, dueStatus(dueDate, today)가 Overdue(n), n ≥ 8 이고,
     * (ONCE_DONE(Q)가 없거나 그 행의 date == today). 묵은 묶음에서 완료한 카드가 그날 묵은 묶음에 남게 하기 위해 오늘 완료도 포함한다.
     */
    fun isStale(quest: Quest, ledger: List<XpEvent>, today: LocalDate): Boolean {
        if (quest.type != QuestType.ONCE) return false
        val due = dueStatus(quest.dueDate, today)
        if (due !is DueStatus.Overdue || due.days < GameRules.STALE_OVERDUE_DAYS) return false
        val finished = finishedDate(quest, ledger)
        return finished == null || finished == today
    }

    /**
     * R6.5. 오늘 차례 카드인가(cardState == TODO 이고 묵은 퀘스트가 아닌 것 중):
     * DAILY → true / WEEKLY → T − count ≥ daysLeftInWeek(today) / ONCE → dueDate != null && dueDate ≤ today /
     * MAIN → false.
     * TODO가 아니거나 묵은 퀘스트면 false.
     */
    fun isDueToday(quest: Quest, data: GameData, today: LocalDate): Boolean {
        if (cardState(quest, data, today) != CardState.TODO) return false
        if (isStale(quest, data.ledger, today)) return false
        return when (quest.type) {
            QuestType.DAILY -> true
            QuestType.WEEKLY -> {
                val progress = weeklyProgress(quest, data.ledger, today)
                progress.target - progress.count >= Weeks.daysLeftInWeek(today)
            }
            QuestType.ONCE -> quest.dueDate != null && quest.dueDate <= today
            QuestType.MAIN -> false
        }
    }

    /** 이 퀘스트의 단계를 position 오름차순(같으면 id)으로. */
    fun stepsOf(questId: Long, steps: List<MainQuestStep>): List<MainQuestStep> =
        steps.filter { it.questId == questId }.sortedWith(compareBy({ it.position }, { it.id }))

    /** STEP_DONE 행이 있는 stepId 집합(날짜 무관). */
    fun doneStepIds(questId: Long, ledger: List<XpEvent>): Set<Long> =
        ledger.filter { it.kind == XpEventKind.STEP_DONE && it.questId == questId }.mapNotNull { it.stepId }.toSet()

    /** R6.4. 순서상 첫 미완료 단계. 모두 완료했거나 단계가 없으면 null. */
    fun nextStep(questId: Long, steps: List<MainQuestStep>, ledger: List<XpEvent>): MainQuestStep? {
        val done = doneStepIds(questId, ledger)
        return stepsOf(questId, steps).firstOrNull { it.id !in done }
    }

    /** R6.4. 완료 단계 수·전체 단계 수·nextStep·오늘 마지막으로 완료한 단계·완수 여부. */
    fun mainProgress(questId: Long, steps: List<MainQuestStep>, ledger: List<XpEvent>, today: LocalDate): MainProgress {
        val ordered = stepsOf(questId, steps)
        val done = doneStepIds(questId, ledger)
        val todayStepId = latestStepDoneOn(questId, ledger, today)?.stepId
        return MainProgress(
            doneSteps = ordered.count { it.id in done },
            totalSteps = ordered.size,
            nextStep = ordered.firstOrNull { it.id !in done },
            todayStep = ordered.firstOrNull { it.id == todayStepId },
            cleared = hasMainClear(questId, ledger),
        )
    }

    /**
     * R6.5. 오늘 게시판에서의 상태. 게시판에 나오지 않는 퀘스트면 null.
     * - 보관됨 → null
     * - DAILY: (Q, today) 행 있음 → DONE_TODAY, 없음 → TODO
     * - WEEKLY: (Q, today) 행 있음 → DONE_TODAY / 없고 count ≥ T → LOCKED_DONE / 없고 count < T → TODO
     * - ONCE: 행 없음 → TODO / date == today 인 행 → DONE_TODAY / 다른 날짜의 행 → null
     * - MAIN: today 날짜의 STEP_DONE 있음 → DONE_TODAY / 없고 BONUS_MAIN_CLEAR 없음 → TODO / 없고 BONUS_MAIN_CLEAR 있음 → null
     */
    fun cardState(quest: Quest, data: GameData, today: LocalDate): CardState? {
        if (quest.archived) return null
        val ledger = data.ledger
        return when (quest.type) {
            QuestType.DAILY -> when {
                hasCompletionOn(quest.id, XpEventKind.DAILY_DONE, ledger, today) -> CardState.DONE_TODAY
                else -> CardState.TODO
            }
            QuestType.WEEKLY -> when {
                hasCompletionOn(quest.id, XpEventKind.WEEKLY_DONE, ledger, today) -> CardState.DONE_TODAY
                weeklyProgress(quest, ledger, today).goalReached -> CardState.LOCKED_DONE
                else -> CardState.TODO
            }
            QuestType.ONCE -> {
                val rows = ledger.filter { it.kind == XpEventKind.ONCE_DONE && it.questId == quest.id }
                when {
                    rows.isEmpty() -> CardState.TODO
                    rows.any { it.date == today } -> CardState.DONE_TODAY
                    else -> null
                }
            }
            QuestType.MAIN -> when {
                hasCompletionOn(quest.id, XpEventKind.STEP_DONE, ledger, today) -> CardState.DONE_TODAY
                !hasMainClear(quest.id, ledger) -> CardState.TODO
                else -> null
            }
        }
    }

    internal fun hasCompletionOn(questId: Long, kind: XpEventKind, ledger: List<XpEvent>, date: LocalDate): Boolean =
        ledger.any { it.kind == kind && it.questId == questId && it.date == date }

    internal fun hasMainClear(questId: Long, ledger: List<XpEvent>): Boolean =
        ledger.any { it.kind == XpEventKind.BONUS_MAIN_CLEAR && it.questId == questId }

    /** 그날 이 퀘스트의 STEP_DONE 중 id가 가장 큰 행. */
    internal fun latestStepDoneOn(questId: Long, ledger: List<XpEvent>, date: LocalDate): XpEvent? =
        ledger.filter { it.kind == XpEventKind.STEP_DONE && it.questId == questId && it.date == date }
            .maxByOrNull { it.id }

    /** isFinished·finishedDate의 근거 행. 여러 개면(데이터 불일치) 가장 먼저 기록된 것. */
    private fun finishRow(quest: Quest, ledger: List<XpEvent>): XpEvent? {
        val kind = when (quest.type) {
            QuestType.ONCE -> XpEventKind.ONCE_DONE
            QuestType.MAIN -> XpEventKind.BONUS_MAIN_CLEAR
            QuestType.DAILY, QuestType.WEEKLY -> return null
        }
        return ledger.filter { it.kind == kind && it.questId == quest.id }.minByOrNull { it.id }
    }
}
