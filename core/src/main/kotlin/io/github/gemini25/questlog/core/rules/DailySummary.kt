package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.GameData
import io.github.gemini25.questlog.core.model.QuestType
import java.time.LocalDate
import java.util.Locale

/** R16. 하루 요약 알림의 종류(위에서부터 처음 맞는 것). */
enum class SummaryKind {
    SILENT,
    PAUSING,
    EMPTY_BOARD,
    ALL_DONE,
    DUE_TODAY,
    GENTLE_RETURN,
    KEEP_FIRE,
    GOAL_AHEAD,
    GOAL_DONE,
    FRESH_START,
}

/** 알림 종류 선택과 문구 치환에 쓰는 값. */
data class SummaryFacts(
    /** D = C(today). */
    val doneToday: Int,
    /** R = TodayBoard.remaining(오늘 차례 카드 수). */
    val remaining: Int,
    /** A = TodayBoard.todoTotal(묵은 묶음을 뺀 네 구역의 TODO 카드 수). */
    val allTodo: Int,
    /** S = 현재 스트릭. */
    val streak: Int,
    val best: Int,
    /** K = dueDate == today 이고 보관되지 않고 끝나지 않은 ONCE·MAIN 퀘스트 수. */
    val dueToday: Int,
    /** today − (today 이하의 마지막 활동일). 활동일이 없으면 today − onboardedOn. 음수·null이면 0. */
    val idle: Int,
    val todayXp: Int,
    /** 위 K개 중 게시판 순서(ONCE 구역 → MAIN 구역, 구역 안 순서)로 첫 번째의 제목. */
    val dueTitle: String?,
    /** TodayBoard.easiestTodoQuestId의 제목. */
    val easyTitle: String?,
)

/** 알림 한 통. SILENT이면 title·body는 빈 문자열. */
data class DailySummaryMessage(val kind: SummaryKind, val title: String, val body: String)

/** R16. 하루 요약 알림의 내용 선택(문구는 20-content 5절). */
object DailySummary {
    /** 원장·게시판에서 알림 판단에 쓰는 값을 모은다. */
    fun facts(data: GameData, today: LocalDate, onboardedOn: LocalDate?): SummaryFacts {
        val board = Board.build(data, today)
        val streak = Streaks.compute(data.ledger, today)
        val dueQuests = data.quests
            .filter {
                !it.archived &&
                    (it.type == QuestType.ONCE || it.type == QuestType.MAIN) &&
                    it.dueDate == today &&
                    !QuestRules.isFinished(it, data.ledger)
            }
            .sortedWith(compareBy({ it.type.ordinal }, { it.sortOrder }, { it.id }))
        val since = streak.lastActiveDate ?: onboardedOn
        val idle = if (since == null) 0 else maxOf(0L, today.toEpochDay() - since.toEpochDay()).toInt()
        return SummaryFacts(
            doneToday = board.completionsToday,
            remaining = board.remaining,
            allTodo = board.todoTotal,
            streak = streak.current,
            best = streak.best,
            dueToday = dueQuests.size,
            idle = idle,
            todayXp = board.todayXp,
            dueTitle = dueQuests.firstOrNull()?.title,
            easyTitle = board.easiestTodoQuestId?.let { id -> data.quests.firstOrNull { it.id == id }?.title },
        )
    }

    /**
     * 위에서부터 처음 맞는 것:
     *  idle ≥ 8 → SILENT / idle == 7 → PAUSING / D == 0 && A == 0 → EMPTY_BOARD / D ≥ 1 && R == 0 → ALL_DONE /
     *  K ≥ 1 → DUE_TODAY / 3 ≤ idle ≤ 6 → GENTLE_RETURN / D == 0 && S ≥ 1 → KEEP_FIRE /
     *  1 ≤ D ≤ 2 → GOAL_AHEAD / D ≥ 3 → GOAL_DONE / 그 밖 → FRESH_START.
     * 예: D=0, R=4, A=5, S=5, K=0, idle=1 → KEEP_FIRE. D=2, R=3, K=1 → DUE_TODAY. D=4, R=0 → ALL_DONE.
     *     D=0, R=0, A=2, S=0, K=0, idle=0 → FRESH_START. D=0, A=0, idle=1 → EMPTY_BOARD.
     */
    fun kind(facts: SummaryFacts): SummaryKind = with(facts) {
        when {
            idle > GameRules.NOTIFY_PAUSE_IDLE -> SummaryKind.SILENT
            idle == GameRules.NOTIFY_PAUSE_IDLE -> SummaryKind.PAUSING
            doneToday == 0 && allTodo == 0 -> SummaryKind.EMPTY_BOARD
            doneToday >= 1 && remaining == 0 -> SummaryKind.ALL_DONE
            dueToday >= 1 -> SummaryKind.DUE_TODAY
            idle >= GameRules.NOTIFY_GENTLE_IDLE_MIN -> SummaryKind.GENTLE_RETURN
            doneToday == 0 && streak >= 1 -> SummaryKind.KEEP_FIRE
            doneToday in 1 until GameRules.DAY_GOAL_COUNT -> SummaryKind.GOAL_AHEAD
            doneToday >= GameRules.DAY_GOAL_COUNT -> SummaryKind.GOAL_DONE
            else -> SummaryKind.FRESH_START
        }
    }

    /**
     * 종류를 고르고 20-content 5절의 문구에 값을 채운다.
     * 치환: {D} doneToday · {R} remaining · {A} allTodo · {S} streak · {S1} streak + 1 · {K} dueToday ·
     *       {G} 3 − doneToday · {XP} todayXp · {best} best · {dueTitle} · {easyTitle}.
     *       GENTLE_RETURN은 best ≥ 1과 best == 0의 본문이 다르다.
     *       DUE_TODAY·KEEP_FIRE 본문의 {R} 문장은 R == 0이면 뺀다(20-content 5절).
     */
    fun build(data: GameData, today: LocalDate, onboardedOn: LocalDate?): DailySummaryMessage =
        message(facts(data, today, onboardedOn))

    /** facts에서 종류를 고르고 문구를 채운다. */
    internal fun message(facts: SummaryFacts): DailySummaryMessage {
        val kind = kind(facts)
        val d = number(facts.doneToday)
        val r = number(facts.remaining)
        val s = number(facts.streak)
        val xp = number(facts.todayXp)
        val g = number(GameRules.DAY_GOAL_COUNT - facts.doneToday)
        val withR = facts.remaining >= 1
        val (title, body) = when (kind) {
            SummaryKind.SILENT -> "" to ""
            SummaryKind.PAUSING -> "게시판은 언제든 열려 있어요" to "당분간 알림을 쉴게요. 돌아오면 다시 알려 드릴게요."
            SummaryKind.EMPTY_BOARD -> "오늘은 한가한 날" to "게시판에 남은 퀘스트가 없어요. 작은 것 하나 붙여 볼까요?"
            SummaryKind.ALL_DONE -> "오늘 차례 완료!" to "오늘 ${d}개 완료, +$xp XP. 모닥불은 ${s}일째 타고 있어요."
            SummaryKind.DUE_TODAY ->
                "오늘까지인 퀘스트 ${number(facts.dueToday)}개" to
                    "「${facts.dueTitle.orEmpty()}」의 기한이 오늘이에요." +
                    (if (withR) " 오늘 차례인 퀘스트는 모두 ${r}개예요." else "")
            SummaryKind.GENTLE_RETURN ->
                "모닥불 자리는 그대로예요" to
                    if (facts.best >= 1) {
                        "쉬어 가도 괜찮아요. 최고 기록 ${number(facts.best)}일과 레벨은 그대로예요. 오늘 하나로 다시 시작해 볼까요?"
                    } else {
                        "쉬어 가도 괜찮아요. 오늘 퀘스트 하나로 첫 불을 피워 볼까요?"
                    }
            SummaryKind.KEEP_FIRE ->
                "모닥불이 장작을 기다려요" to
                    "${s}일째 이어 온 불, 오늘 퀘스트 하나면 ${number(facts.streak + 1)}일째예요." +
                    (if (withR) " 오늘 차례 ${r}개." else "")
            SummaryKind.GOAL_AHEAD -> "오늘의 목표까지 ${g}개" to "벌써 ${d}개 완료했어요. ${g}개만 더 하면 보너스 +15 XP."
            SummaryKind.GOAL_DONE -> "오늘의 목표 달성!" to "${d}개 완료, +$xp XP. 남은 ${r}개는 여유가 될 때만 하세요."
            SummaryKind.FRESH_START ->
                "오늘의 퀘스트 ${number(facts.allTodo)}개" to
                    "하나만 해도 모닥불이 붙어요. 「${facts.easyTitle.orEmpty()}」부터 어때요?"
        }
        return DailySummaryMessage(kind, title, body)
    }

    /** 20-content 1절 6번: 1,000 이상에 천 단위 쉼표. */
    private fun number(value: Int): String = String.format(Locale.ROOT, "%,d", value)
}
