package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.Difficulty
import io.github.gemini25.questlog.core.model.GameData
import io.github.gemini25.questlog.core.model.QuestType
import io.github.gemini25.questlog.core.model.XpEvent
import io.github.gemini25.questlog.core.model.XpEventDraft
import io.github.gemini25.questlog.core.model.XpEventKind
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/** R8. 보너스 금액. */
object Bonuses {
    /** 주간 목표 보너스 = 5 × T. 예: T=3 → 15, T=6 → 30, T=1 → 5. */
    fun weeklyGoalXp(target: Int): Int {
        require(target >= 1) { "target must be >= 1: $target" }
        return GameRules.WEEKLY_BONUS_PER_TARGET * target
    }

    /** 메인 완수 보너스 = 난이도 기본 XP × 단계 수. 예: HARD·6 → 180, EASY·2 → 20, HARD·10 → 300. */
    fun mainClearXp(difficulty: Difficulty, stepCount: Int): Int {
        require(stepCount >= 1) { "stepCount must be >= 1: $stepCount" }
        return difficulty.baseXp * stepCount
    }
}

/** 원장에 적용할 변경. :app이 한 트랜잭션에서 deleteIds를 지우고 inserts를 순서대로 넣는다. */
data class LedgerChanges(val inserts: List<XpEventDraft>, val deleteIds: List<Long>)

/** R9.1 완료 거부 사유. */
enum class CompleteRejection {
    QUEST_NOT_FOUND,
    QUEST_ARCHIVED,
    ALREADY_DONE_TODAY,
    WEEKLY_GOAL_REACHED,
    ALREADY_FINISHED,
    STEP_NOT_FOUND,
    STEP_ALREADY_DONE,
}

/** R9.2 취소 거부 사유. */
enum class UndoRejection { QUEST_NOT_FOUND, QUEST_ARCHIVED, NOT_DONE_TODAY }

/** planComplete의 결과. */
sealed interface CompletePlan {
    /** changes.deleteIds는 항상 비어 있다. completedStepId는 MAIN일 때 완료한 단계. */
    data class Accepted(val changes: LedgerChanges, val completedStepId: Long?) : CompletePlan

    data class Rejected(val reason: CompleteRejection) : CompletePlan
}

/** planUndo의 결과. */
sealed interface UndoPlan {
    /** changes.inserts는 항상 비어 있다. undone은 지우는 완료 행. */
    data class Accepted(val changes: LedgerChanges, val undone: XpEvent) : UndoPlan

    data class Rejected(val reason: UndoRejection) : UndoPlan
}

/** R9. 완료·취소 계획. 원장을 바꾸지 않고 넣을 행 / 지울 행만 만든다. */
object Planner {
    /**
     * R9.1. 완료 계획. 원장을 바꾸지 않고 "넣을 행"만 돌려준다.
     *
     * 거부(위에서부터 검사): QUEST_NOT_FOUND → QUEST_ARCHIVED → (DAILY·WEEKLY) ALREADY_DONE_TODAY →
     * (WEEKLY) WEEKLY_GOAL_REACHED → (ONCE) ALREADY_FINISHED → (MAIN, stepId 지정) STEP_NOT_FOUND / STEP_ALREADY_DONE →
     * (MAIN, stepId 생략) nextStep이 없으면 ALREADY_FINISHED. MAIN이 아니면 stepId를 무시한다.
     *
     * 삽입 행(모두 date = today, occurredAt = now, localTime = localTime, 이 순서):
     * 완료 행 → 퀘스트 귀속 보너스(주간 목표·메인 완수) → BONUS_DAY_FIRST → BONUS_DAY_GOAL.
     * 예: 빈 원장에서 쉬움 일일 완료 → [DAILY_DONE 10, BONUS_DAY_FIRST 10].
     */
    fun planComplete(
        data: GameData,
        questId: Long,
        stepId: Long? = null,
        today: LocalDate,
        now: Instant,
        localTime: LocalTime,
    ): CompletePlan {
        val quest = data.quests.firstOrNull { it.id == questId } ?: return rejected(CompleteRejection.QUEST_NOT_FOUND)
        if (quest.archived) return rejected(CompleteRejection.QUEST_ARCHIVED)
        val ledger = data.ledger

        val completionKind: XpEventKind
        var completedStepId: Long? = null
        when (quest.type) {
            QuestType.DAILY -> {
                completionKind = XpEventKind.DAILY_DONE
                if (QuestRules.hasCompletionOn(questId, completionKind, ledger, today)) {
                    return rejected(CompleteRejection.ALREADY_DONE_TODAY)
                }
            }
            QuestType.WEEKLY -> {
                completionKind = XpEventKind.WEEKLY_DONE
                if (QuestRules.hasCompletionOn(questId, completionKind, ledger, today)) {
                    return rejected(CompleteRejection.ALREADY_DONE_TODAY)
                }
                if (QuestRules.weeklyProgress(quest, ledger, today).goalReached) {
                    return rejected(CompleteRejection.WEEKLY_GOAL_REACHED)
                }
            }
            QuestType.ONCE -> {
                completionKind = XpEventKind.ONCE_DONE
                if (QuestRules.isFinished(quest, ledger)) return rejected(CompleteRejection.ALREADY_FINISHED)
            }
            QuestType.MAIN -> {
                completionKind = XpEventKind.STEP_DONE
                val done = QuestRules.doneStepIds(questId, ledger)
                if (stepId != null) {
                    if (QuestRules.stepsOf(questId, data.steps).none { it.id == stepId }) {
                        return rejected(CompleteRejection.STEP_NOT_FOUND)
                    }
                    if (stepId in done) return rejected(CompleteRejection.STEP_ALREADY_DONE)
                    completedStepId = stepId
                } else {
                    val next = QuestRules.nextStep(questId, data.steps, ledger)
                        ?: return rejected(CompleteRejection.ALREADY_FINISHED)
                    completedStepId = next.id
                }
            }
        }

        val statId = EditRules.effectiveStatId(quest, data.stats)
        fun draft(kind: XpEventKind, xp: Int, questRef: Long?, stepRef: Long?, statRef: Long?) = XpEventDraft(
            date = today,
            occurredAt = now,
            localTime = localTime,
            kind = kind,
            questId = questRef,
            stepId = stepRef,
            xp = xp,
            statId = statRef,
        )

        val inserts = mutableListOf(draft(completionKind, quest.difficulty.baseXp, questId, completedStepId, statId))

        when (quest.type) {
            QuestType.WEEKLY -> {
                val target = QuestRules.weeklyTarget(quest, today)
                val countAfter = QuestRules.weeklyCount(quest, ledger, today) + 1
                val weekStart = Weeks.weekStart(today)
                val weekEnd = Weeks.weekEnd(today)
                val alreadyRewarded = ledger.any {
                    it.kind == XpEventKind.BONUS_WEEKLY_GOAL && it.questId == questId &&
                        it.date >= weekStart && it.date <= weekEnd
                }
                if (countAfter >= target && !alreadyRewarded) {
                    inserts += draft(XpEventKind.BONUS_WEEKLY_GOAL, Bonuses.weeklyGoalXp(target), questId, null, statId)
                }
            }
            QuestType.MAIN -> {
                val steps = QuestRules.stepsOf(questId, data.steps)
                val doneAfter = QuestRules.doneStepIds(questId, ledger) + listOfNotNull(completedStepId)
                if (steps.all { it.id in doneAfter } && !QuestRules.hasMainClear(questId, ledger)) {
                    val xp = Bonuses.mainClearXp(quest.difficulty, steps.size)
                    inserts += draft(XpEventKind.BONUS_MAIN_CLEAR, xp, questId, null, statId)
                }
            }
            QuestType.DAILY, QuestType.ONCE -> Unit
        }

        val countAfter = LedgerQueries.completionCount(ledger, today) + 1
        if (countAfter >= 1 && !hasDayBonus(ledger, XpEventKind.BONUS_DAY_FIRST, today)) {
            inserts += draft(XpEventKind.BONUS_DAY_FIRST, GameRules.BONUS_DAY_FIRST_XP, null, null, null)
        }
        if (countAfter >= GameRules.DAY_GOAL_COUNT && !hasDayBonus(ledger, XpEventKind.BONUS_DAY_GOAL, today)) {
            inserts += draft(XpEventKind.BONUS_DAY_GOAL, GameRules.BONUS_DAY_GOAL_XP, null, null, null)
        }

        return CompletePlan.Accepted(LedgerChanges(inserts, emptyList()), completedStepId)
    }

    /**
     * R9.2. 취소 계획. "지울 행의 id"만 돌려준다.
     *
     * 거부: 퀘스트 없음 → QUEST_NOT_FOUND / 보관됨 → QUEST_ARCHIVED / 대상 행 없음 → NOT_DONE_TODAY.
     * 대상 행(반드시 date == today): DAILY·WEEKLY = (Q, today) 완료 행 / ONCE = date == today 인 ONCE_DONE(Q) /
     * MAIN = stepId가 같은 today STEP_DONE, 생략하면 Q의 today STEP_DONE 중 id가 가장 큰 것.
     *
     * deleteIds(이 순서): 대상 완료 행 → Q의 BONUS_WEEKLY_GOAL(date == today)·BONUS_MAIN_CLEAR(date ≥ today) →
     * 남은 C(today) < 3 이면 today의 BONUS_DAY_GOAL → 남은 C(today) == 0 이면 today의 BONUS_DAY_FIRST.
     * 성질(I5): planComplete가 Accepted인 직후 같은 대상의 planUndo는 방금 넣은 행들만 지운다.
     */
    fun planUndo(data: GameData, questId: Long, stepId: Long? = null, today: LocalDate): UndoPlan {
        val quest = data.quests.firstOrNull { it.id == questId }
            ?: return UndoPlan.Rejected(UndoRejection.QUEST_NOT_FOUND)
        if (quest.archived) return UndoPlan.Rejected(UndoRejection.QUEST_ARCHIVED)
        val ledger = data.ledger

        val candidates = when (quest.type) {
            QuestType.DAILY -> ledger.filter { it.kind == XpEventKind.DAILY_DONE }
            QuestType.WEEKLY -> ledger.filter { it.kind == XpEventKind.WEEKLY_DONE }
            QuestType.ONCE -> ledger.filter { it.kind == XpEventKind.ONCE_DONE }
            QuestType.MAIN -> ledger.filter {
                it.kind == XpEventKind.STEP_DONE && (stepId == null || it.stepId == stepId)
            }
        }
        val target = candidates.filter { it.questId == questId && it.date == today }.maxByOrNull { it.id }
            ?: return UndoPlan.Rejected(UndoRejection.NOT_DONE_TODAY)

        val deleteIds = mutableListOf(target.id)
        deleteIds += ledger
            .filter { it.kind == XpEventKind.BONUS_WEEKLY_GOAL && it.questId == questId && it.date == today }
            .map { it.id }.sorted()
        deleteIds += ledger
            .filter { it.kind == XpEventKind.BONUS_MAIN_CLEAR && it.questId == questId && it.date >= today }
            .map { it.id }.sorted()

        val countAfter = LedgerQueries.completionCount(ledger, today) - 1
        if (countAfter < GameRules.DAY_GOAL_COUNT) {
            deleteIds += dayBonusIds(ledger, XpEventKind.BONUS_DAY_GOAL, today)
        }
        if (countAfter == 0) {
            deleteIds += dayBonusIds(ledger, XpEventKind.BONUS_DAY_FIRST, today)
        }
        return UndoPlan.Accepted(LedgerChanges(emptyList(), deleteIds), target)
    }

    private fun rejected(reason: CompleteRejection) = CompletePlan.Rejected(reason)

    private fun hasDayBonus(ledger: List<XpEvent>, kind: XpEventKind, date: LocalDate): Boolean =
        ledger.any { it.kind == kind && it.date == date }

    private fun dayBonusIds(ledger: List<XpEvent>, kind: XpEventKind, date: LocalDate): List<Long> =
        ledger.filter { it.kind == kind && it.date == date }.map { it.id }.sorted()
}
