package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.Difficulty.EASY
import io.github.gemini25.questlog.core.model.GameData
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.activeDaysLedger
import io.github.gemini25.questlog.core.testing.daysBetween
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.nov
import kotlin.test.Test
import kotlin.test.assertEquals

class DailySummaryTest {
    private fun facts(
        d: Int = 0,
        r: Int = 0,
        a: Int = 0,
        s: Int = 0,
        best: Int = s,
        k: Int = 0,
        idle: Int = 0,
        xp: Int = 0,
        dueTitle: String? = null,
        easyTitle: String? = null,
    ) = SummaryFacts(d, r, a, s, best, k, idle, xp, dueTitle, easyTitle)

    private fun message(facts: SummaryFacts): Pair<String, String> =
        DailySummary.message(facts).let { it.title to it.body }

    // ---- R16 예시 ----

    @Test
    fun R16_example_D0_R4_A5_S5_K0_idle1_isKeepFire() {
        assertEquals(SummaryKind.KEEP_FIRE, DailySummary.kind(facts(d = 0, r = 4, a = 5, s = 5, k = 0, idle = 1)))
        val world = World()
        val dailies = (1..4).map { world.daily("일일$it") }
        world.main("이사 준비")
        for (date in daysBetween(nov(30), dec(4))) world.completeOk(dailies[0].id, date)
        val facts = DailySummary.facts(world.data, dec(5), onboardedOn = nov(23))
        assertEquals(
            SummaryFacts(
                doneToday = 0, remaining = 4, allTodo = 5, streak = 5, best = 5, dueToday = 0, idle = 1,
                todayXp = 0, dueTitle = null, easyTitle = "일일1",
            ),
            facts,
        )
        assertEquals(
            DailySummaryMessage(
                SummaryKind.KEEP_FIRE,
                "모닥불이 장작을 기다려요",
                "5일째 이어 온 불, 오늘 퀘스트 하나면 6일째예요. 오늘 차례 4개.",
            ),
            DailySummary.build(world.data, dec(5), nov(23)),
        )
    }

    @Test
    fun R16_example_D2_R3_K1_isDueToday() {
        assertEquals(SummaryKind.DUE_TODAY, DailySummary.kind(facts(d = 2, r = 3, a = 3, s = 1, k = 1)))
        val world = World()
        val dailies = (1..4).map { world.daily("일일$it") }
        world.once("택배 보내기", due = dec(5))
        world.completeOk(dailies[0].id, dec(5))
        world.completeOk(dailies[1].id, dec(5))
        val facts = DailySummary.facts(world.data, dec(5), nov(23))
        assertEquals(2, facts.doneToday)
        assertEquals(3, facts.remaining)
        assertEquals(1, facts.dueToday)
        assertEquals("택배 보내기", facts.dueTitle)
        assertEquals(
            DailySummaryMessage(
                SummaryKind.DUE_TODAY,
                "오늘까지인 퀘스트 1개",
                "「택배 보내기」의 기한이 오늘이에요. 오늘 차례인 퀘스트는 모두 3개예요.",
            ),
            DailySummary.build(world.data, dec(5), nov(23)),
        )
    }

    @Test
    fun R16_example_D4_R0_isAllDone_evenWithMainTodoLeft() {
        assertEquals(SummaryKind.ALL_DONE, DailySummary.kind(facts(d = 4, r = 0, a = 1, s = 2)))
        val world = World()
        val dailies = (1..4).map { world.daily("일일$it") }
        world.main("이사 준비")
        for (date in listOf(dec(4), dec(5))) dailies.forEach { world.completeOk(it.id, date) }
        val facts = DailySummary.facts(world.data, dec(5), nov(23))
        assertEquals(4, facts.doneToday)
        assertEquals(0, facts.remaining)
        assertEquals(1, facts.allTodo)
        assertEquals(
            DailySummaryMessage(SummaryKind.ALL_DONE, "오늘 차례 완료!", "오늘 4개 완료, +105 XP. 모닥불은 2일째 타고 있어요."),
            DailySummary.build(world.data, dec(5), nov(23)),
        )
    }

    @Test
    fun R16_example_mainAndUndatedOnce_isFreshStart_twoQuests() {
        assertEquals(SummaryKind.FRESH_START, DailySummary.kind(facts(d = 0, r = 0, a = 2, s = 0, k = 0, idle = 0)))
        val world = World()
        world.main("이사 준비")
        world.once("책상 정리", difficulty = EASY)
        val facts = DailySummary.facts(world.data, dec(5), onboardedOn = dec(5))
        assertEquals(
            SummaryFacts(
                doneToday = 0, remaining = 0, allTodo = 2, streak = 0, best = 0, dueToday = 0, idle = 0,
                todayXp = 0, dueTitle = null, easyTitle = "책상 정리",
            ),
            facts,
        )
        assertEquals(
            DailySummaryMessage(SummaryKind.FRESH_START, "오늘의 퀘스트 2개", "하나만 해도 모닥불이 붙어요. 「책상 정리」부터 어때요?"),
            DailySummary.build(world.data, dec(5), dec(5)),
        )
    }

    @Test
    fun R16_example_onlyGoalReachedWeekly_isEmptyBoard() {
        assertEquals(SummaryKind.EMPTY_BOARD, DailySummary.kind(facts(d = 0, a = 0, idle = 1)))
        val world = World()
        val walk = world.weekly("산책", target = 1)
        world.completeOk(walk.id, dec(4))
        val facts = DailySummary.facts(world.data, dec(5), nov(23))
        assertEquals(0, facts.doneToday)
        assertEquals(0, facts.allTodo)
        assertEquals(1, facts.idle)
        assertEquals(SummaryKind.EMPTY_BOARD, DailySummary.build(world.data, dec(5), nov(23)).kind)
    }

    @Test
    fun R16_example_lastActive1128_dec5IsPausing_dec6IsSilent() {
        val world = World()
        val q = world.daily()
        world.completeOk(q.id, nov(28))
        assertEquals(7, DailySummary.facts(world.data, dec(5), nov(23)).idle)
        assertEquals(
            DailySummaryMessage(
                SummaryKind.PAUSING,
                "게시판은 언제든 열려 있어요",
                "당분간 알림을 쉴게요. 돌아오면 다시 알려 드릴게요.",
            ),
            DailySummary.build(world.data, dec(5), nov(23)),
        )
        assertEquals(8, DailySummary.facts(world.data, dec(6), nov(23)).idle)
        assertEquals(DailySummaryMessage(SummaryKind.SILENT, "", ""), DailySummary.build(world.data, dec(6), nov(23)))
    }

    // ---- R18-12: 10개 분기 각각(문구 포함) ----

    @Test
    fun R18_12_silent_idle8OrMore_beatsEverything() {
        assertEquals("" to "", message(facts(d = 0, r = 3, a = 3, k = 2, idle = 8)))
        assertEquals(SummaryKind.SILENT, DailySummary.kind(facts(idle = 40)))
    }

    @Test
    fun R18_12_pausing_idleExactly7() {
        assertEquals(SummaryKind.PAUSING, DailySummary.kind(facts(r = 3, a = 3, k = 1, idle = 7)))
        assertEquals(
            "게시판은 언제든 열려 있어요" to "당분간 알림을 쉴게요. 돌아오면 다시 알려 드릴게요.",
            message(facts(idle = 7)),
        )
    }

    @Test
    fun R18_12_emptyBoard_noDoneAndNoTodo() {
        assertEquals(
            "오늘은 한가한 날" to "게시판에 남은 퀘스트가 없어요. 작은 것 하나 붙여 볼까요?",
            message(facts(d = 0, a = 0, s = 4, idle = 1)),
        )
        assertEquals(SummaryKind.EMPTY_BOARD, DailySummary.kind(facts(d = 0, a = 0, idle = 5)))
    }

    @Test
    fun R18_12_allDone_withThousandsSeparators() {
        assertEquals(SummaryKind.ALL_DONE, DailySummary.kind(facts(d = 1, r = 0, a = 2, k = 1)))
        assertEquals(
            "오늘 차례 완료!" to "오늘 12개 완료, +1,234 XP. 모닥불은 1,000일째 타고 있어요.",
            message(facts(d = 12, r = 0, s = 1000, xp = 1234)),
        )
    }

    @Test
    fun R18_12_dueToday_secondSentenceOnlyWhenRemainingAtLeastOne() {
        assertEquals(
            "오늘까지인 퀘스트 2개" to "「보고서 제출」의 기한이 오늘이에요. 오늘 차례인 퀘스트는 모두 5개예요.",
            message(facts(r = 5, a = 6, s = 1, k = 2, dueTitle = "보고서 제출")),
        )
        assertEquals(
            "오늘까지인 퀘스트 1개" to "「보고서 제출」의 기한이 오늘이에요.",
            message(facts(r = 0, a = 1, k = 1, dueTitle = "보고서 제출")),
        )
        assertEquals(SummaryKind.DUE_TODAY, DailySummary.kind(facts(r = 1, a = 1, k = 1, idle = 5)))
    }

    @Test
    fun R18_12_gentleReturn_idle3to6_bodyDependsOnBest() {
        for (idle in 3..6) assertEquals(SummaryKind.GENTLE_RETURN, DailySummary.kind(facts(r = 2, a = 2, idle = idle)))
        assertEquals(
            "모닥불 자리는 그대로예요" to "쉬어 가도 괜찮아요. 최고 기록 1,200일과 레벨은 그대로예요. 오늘 하나로 다시 시작해 볼까요?",
            message(facts(r = 2, a = 2, best = 1200, idle = 3)),
        )
        assertEquals(
            "모닥불 자리는 그대로예요" to "쉬어 가도 괜찮아요. 오늘 퀘스트 하나로 첫 불을 피워 볼까요?",
            message(facts(r = 2, a = 2, best = 0, idle = 6)),
        )
    }

    @Test
    fun R18_12_keepFire_streakPlusOne_andRemainingSentenceOnlyWhenAtLeastOne() {
        assertEquals(
            "모닥불이 장작을 기다려요" to "999일째 이어 온 불, 오늘 퀘스트 하나면 1,000일째예요. 오늘 차례 2개.",
            message(facts(r = 2, a = 3, s = 999, idle = 1)),
        )
        assertEquals(
            "모닥불이 장작을 기다려요" to "3일째 이어 온 불, 오늘 퀘스트 하나면 4일째예요.",
            message(facts(r = 0, a = 1, s = 3, idle = 1)),
        )
    }

    @Test
    fun R18_12_goalAhead_oneOrTwoDone() {
        assertEquals(
            "오늘의 목표까지 2개" to "벌써 1개 완료했어요. 2개만 더 하면 보너스 +15 XP.",
            message(facts(d = 1, r = 2, a = 2, s = 1)),
        )
        assertEquals(
            "오늘의 목표까지 1개" to "벌써 2개 완료했어요. 1개만 더 하면 보너스 +15 XP.",
            message(facts(d = 2, r = 1, a = 1, s = 1)),
        )
    }

    @Test
    fun R18_12_goalDone_threeOrMoreWithRemaining() {
        assertEquals(
            "오늘의 목표 달성!" to "3개 완료, +75 XP. 남은 2개는 여유가 될 때만 하세요.",
            message(facts(d = 3, r = 2, a = 2, s = 1, xp = 75)),
        )
        assertEquals(SummaryKind.GOAL_DONE, DailySummary.kind(facts(d = 9, r = 1, a = 1)))
    }

    @Test
    fun R18_12_freshStart_nothingDoneNoStreak() {
        assertEquals(
            "오늘의 퀘스트 1,005개" to "하나만 해도 모닥불이 붙어요. 「물 한 잔 마시기」부터 어때요?",
            message(facts(r = 3, a = 1005, easyTitle = "물 한 잔 마시기")),
        )
        assertEquals(SummaryKind.FRESH_START, DailySummary.kind(facts(r = 0, a = 1, idle = 2)))
    }

    // ---- facts 세부 ----

    @Test
    fun R16_idleWithoutAnyActivity_countsFromOnboarding_neverNegative() {
        val world = World()
        world.daily("물 마시기")
        assertEquals(4, DailySummary.facts(world.data, dec(5), onboardedOn = dec(1)).idle)
        assertEquals(
            DailySummaryMessage(
                SummaryKind.GENTLE_RETURN,
                "모닥불 자리는 그대로예요",
                "쉬어 가도 괜찮아요. 오늘 퀘스트 하나로 첫 불을 피워 볼까요?",
            ),
            DailySummary.build(world.data, dec(5), dec(1)),
        )
        assertEquals(0, DailySummary.facts(world.data, dec(5), onboardedOn = dec(9)).idle)
        assertEquals(0, DailySummary.facts(world.data, dec(5), onboardedOn = null).idle)
        assertEquals(
            DailySummaryMessage(SummaryKind.FRESH_START, "오늘의 퀘스트 1개", "하나만 해도 모닥불이 붙어요. 「물 마시기」부터 어때요?"),
            DailySummary.build(world.data, dec(5), dec(5)),
        )
    }

    @Test
    fun R16_idleUsesLastActiveDayUpToToday_futureRowsIgnored() {
        val data = GameData(emptyList(), emptyList(), emptyList(), activeDaysLedger(dec(1), dec(10)))
        assertEquals(4, DailySummary.facts(data, dec(5), onboardedOn = nov(1)).idle)
    }

    @Test
    fun R16_gentleReturn_afterBreak_mentionsBest() {
        val world = World()
        val q = world.daily("물 마시기")
        for (date in daysBetween(nov(23), nov(25))) world.completeOk(q.id, date)
        assertEquals(
            DailySummaryMessage(
                SummaryKind.GENTLE_RETURN,
                "모닥불 자리는 그대로예요",
                "쉬어 가도 괜찮아요. 최고 기록 3일과 레벨은 그대로예요. 오늘 하나로 다시 시작해 볼까요?",
            ),
            DailySummary.build(world.data, nov(29), nov(23)),
        )
    }

    @Test
    fun R16_dueCount_onlyUnfinishedUnarchivedOnceAndMain_titleInBoardOrder() {
        val world = World()
        world.main("발표 준비", due = dec(5))
        world.once("택배 보내기", due = dec(5))
        val archived = world.once("보관한 일", due = dec(5))
        world.archive(archived.id)
        val finished = world.once("끝낸 일", due = dec(5))
        world.completeOk(finished.id, dec(5))
        world.once("어제 마감", due = dec(4))
        world.once("내일 마감", due = dec(6))
        val facts = DailySummary.facts(world.data, dec(5), nov(23))
        assertEquals(2, facts.dueToday)
        assertEquals("택배 보내기", facts.dueTitle)
        val msg = DailySummary.build(world.data, dec(5), nov(23))
        assertEquals(SummaryKind.DUE_TODAY, msg.kind)
        assertEquals("오늘까지인 퀘스트 2개", msg.title)
    }

    @Test
    fun R16_dueTitle_tiesWithinOnceSectionFollowSortOrder() {
        val world = World()
        val first = world.once("가 먼저", due = dec(5))
        val second = world.once("나 나중", due = dec(5))
        world.update(first.id) { it.copy(sortOrder = 5) }
        world.update(second.id) { it.copy(sortOrder = 2) }
        assertEquals("나 나중", DailySummary.facts(world.data, dec(5), nov(23)).dueTitle)
    }

    // ---- R17 ----

    @Test
    fun R17_noActiveQuests_isEmptyBoard() {
        val world = World()
        assertEquals(SummaryKind.EMPTY_BOARD, DailySummary.build(world.data, dec(5), dec(5)).kind)
        val q = world.daily()
        world.completeOk(q.id, dec(3))
        world.archive(q.id)
        val facts = DailySummary.facts(world.data, dec(5), nov(23))
        assertEquals(0, facts.allTodo)
        assertEquals(SummaryKind.EMPTY_BOARD, DailySummary.kind(facts))
    }

    @Test
    fun R17_onlyLockedWeekly_isEmptyBoard() {
        val world = World()
        val walk = world.weekly("산책", target = 2)
        world.completeOk(walk.id, dec(1))
        world.completeOk(walk.id, dec(2))
        assertEquals(SummaryKind.EMPTY_BOARD, DailySummary.build(world.data, dec(5), nov(23)).kind)
        // 다음 주가 되면 다시 할 일이 된다.
        assertEquals(SummaryKind.GENTLE_RETURN, DailySummary.build(world.data, dec(7), nov(23)).kind)
    }

    @Test
    fun R17_restingOverSevenDays_stopsAfterPausing_andResumesOnActivity() {
        val world = World()
        val q = world.daily("물 마시기")
        world.completeOk(q.id, nov(23))
        val kinds = daysBetween(nov(26), dec(5)).map { DailySummary.build(world.data, it, nov(23)).kind }
        // idle 3~6 → GENTLE_RETURN, 7 → PAUSING(마지막 알림), 8~12 → SILENT.
        val expected = List(4) { SummaryKind.GENTLE_RETURN } + SummaryKind.PAUSING + List(5) { SummaryKind.SILENT }
        assertEquals(expected, kinds)
        world.completeOk(q.id, dec(5))
        val resumed = DailySummary.facts(world.data, dec(5), nov(23))
        assertEquals(0, resumed.idle)
        assertEquals(SummaryKind.ALL_DONE, DailySummary.kind(resumed))
        assertEquals(SummaryKind.KEEP_FIRE, DailySummary.build(world.data, dec(6), nov(23)).kind)
    }

    @Test
    fun R17_onlyMainLeft_afterFinishingTodaysTurn_isAllDone() {
        val world = World()
        val q = world.daily("물 마시기")
        world.main("이사 준비")
        world.completeOk(q.id, dec(5))
        val facts = DailySummary.facts(world.data, dec(5), nov(23))
        assertEquals(1, facts.doneToday)
        assertEquals(0, facts.remaining)
        assertEquals(1, facts.allTodo)
        assertEquals(
            DailySummaryMessage(SummaryKind.ALL_DONE, "오늘 차례 완료!", "오늘 1개 완료, +30 XP. 모닥불은 1일째 타고 있어요."),
            DailySummary.build(world.data, dec(5), nov(23)),
        )
    }

    @Test
    fun R17_archivedQuests_excludedFromRemainingTodoAndDue() {
        val world = World()
        val kept = world.daily("물 마시기")
        val archivedDaily = world.daily("보관한 일일")
        val archivedOnce = world.once("보관한 마감", due = dec(5))
        world.archive(archivedDaily.id)
        world.archive(archivedOnce.id)
        val facts = DailySummary.facts(world.data, dec(5), dec(5))
        assertEquals(1, facts.remaining)
        assertEquals(1, facts.allTodo)
        assertEquals(0, facts.dueToday)
        assertEquals(kept.title, facts.easyTitle)
    }
}
