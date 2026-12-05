package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.Difficulty.EASY
import io.github.gemini25.questlog.core.model.Difficulty.HARD
import io.github.gemini25.questlog.core.model.Difficulty.NORMAL
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.nov
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardTest {
    private fun TodayBoard.layout(): List<Pair<BoardSectionKind, List<Pair<String, CardState>>>> =
        sections.map { section -> section.kind to section.cards.map { it.quest.title to it.state } }

    @Test
    fun R6_5_boardExample_sectionsAndSummary() {
        val world = World()
        val a = world.daily("A", NORMAL)
        world.daily("B", EASY)
        val w = world.weekly("W", target = 2)
        val o = world.once("O")
        world.completeOk(w.id, nov(30))
        world.completeOk(w.id, dec(2))
        world.completeOk(o.id, dec(4))
        world.completeOk(a.id, dec(5))

        val board = world.board(dec(5))
        assertEquals(
            listOf(
                BoardSectionKind.DAILY to listOf("A" to CardState.DONE_TODAY, "B" to CardState.TODO),
                BoardSectionKind.WEEKLY to listOf("W" to CardState.LOCKED_DONE),
            ),
            board.layout(),
        )
        assertEquals(CardTag.WeeklyReached, board.sections[1].cards.single().tag)
        assertEquals(1, board.dailyDone)
        assertEquals(2, board.dailyTotal)
        assertEquals(1, board.remaining)
        assertEquals(1, board.todoTotal)
        assertFalse(board.allDone)
    }

    @Test
    fun R6_5_startHere_easiestTodoInSectionOrder() {
        val world = World()
        world.daily("A", NORMAL)
        val b = world.daily("B", EASY)
        val o = world.once("O", difficulty = EASY)
        val board = world.board(dec(5))
        assertEquals(b.id, board.startHereQuestId)
        assertEquals(b.id, board.easiestTodoQuestId)
        assertEquals(CardTag.StartHere, world.card(dec(5), b.id)?.tag)
        assertNull(world.card(dec(5), o.id)?.tag)
    }

    @Test
    fun R6_5_startHere_needsTwoTodoCardsAndNoCompletionToday() {
        val world = World()
        val a = world.daily("A", EASY)
        val single = world.board(dec(5))
        assertNull(single.startHereQuestId)
        assertEquals(a.id, single.easiestTodoQuestId)

        val b = world.daily("B", HARD)
        assertEquals(a.id, world.board(dec(5)).startHereQuestId)

        world.completeOk(b.id, dec(5))
        val afterFirst = world.board(dec(5))
        assertNull(afterFirst.startHereQuestId)
        assertEquals(a.id, afterFirst.easiestTodoQuestId)
    }

    @Test
    fun R6_5_startHere_ignoresDueTodayAndPrefersEasiestAcrossSections() {
        val world = World()
        world.daily("D", HARD)
        world.weekly("W", difficulty = NORMAL)
        val main = world.main("M", difficulty = EASY)
        assertEquals(main.id, world.board(dec(2)).startHereQuestId)
    }

    @Test
    fun R6_5_dueToday_saturdayExample() {
        val world = World()
        val w1 = world.weekly("W1", target = 3, created = nov(23))
        val w2 = world.weekly("W2", target = 2, created = nov(23))
        val o1 = world.once("O1", due = dec(5))
        val o2 = world.once("O2", due = dec(6))
        val o3 = world.once("O3", due = null)
        val m = world.main("M")
        world.completeOk(w1.id, dec(1))
        world.completeOk(w2.id, dec(2))

        val board = world.board(dec(5))
        assertEquals(2, board.weekDaysLeft)
        fun due(id: Long) = world.card(dec(5), id)!!.isDueToday
        assertTrue(due(w1.id))
        assertFalse(due(w2.id))
        assertTrue(due(o1.id))
        assertFalse(due(o2.id))
        assertFalse(due(o3.id))
        assertFalse(due(m.id))
        assertEquals(2, board.remaining)
        assertEquals(6, board.todoTotal)
    }

    @Test
    fun R6_5_dueToday_wednesdayWithZeroCount_isNotDue() {
        val world = World()
        val w1 = world.weekly("W1", target = 3, created = nov(23))
        assertEquals(5, world.board(dec(2)).weekDaysLeft)
        assertFalse(world.card(dec(2), w1.id)!!.isDueToday)
    }

    @Test
    fun R6_5_allDone_evenWithMainQuestLeft() {
        val world = World()
        val a = world.daily("A")
        world.main("M")
        world.completeOk(a.id, dec(5))
        val board = world.board(dec(5))
        assertEquals(0, board.remaining)
        assertEquals(1, board.todoTotal)
        assertTrue(board.allDone)
        assertFalse(board.nothingDueNoneDone)
    }

    @Test
    fun R6_5_nothingDueNoneDone_whenOnlyLockedWeekly() {
        val world = World()
        val w = world.weekly("W", target = 2)
        world.completeOk(w.id, nov(30))
        world.completeOk(w.id, dec(1))
        val board = world.board(dec(5))
        assertEquals(0, board.remaining)
        assertEquals(0, board.completionsToday)
        assertFalse(board.allDone)
        assertTrue(board.nothingDueNoneDone)
        assertEquals(0, board.todoTotal)
    }

    @Test
    fun R18_4_nothingDueNoneDone_withTodoCardsThatAreNotDue() {
        val world = World()
        world.once("O", due = null)
        world.main("M")
        val board = world.board(dec(5))
        assertTrue(board.nothingDueNoneDone)
        assertEquals(2, board.todoTotal)
        assertEquals(0, board.remaining)
    }

    @Test
    fun R6_5_onlyStale_whenEveryActiveQuestIsStale() {
        val world = World()
        world.once("S1", due = nov(20))
        world.once("S2", due = nov(25))
        val board = world.board(dec(5))
        assertTrue(board.onlyStale)
        assertFalse(board.isEmpty)
        assertEquals(0, board.remaining)
        assertFalse(board.allDone)
        assertFalse(board.nothingDueNoneDone)
        assertEquals(listOf("S1", "S2"), board.staleCards.map { it.quest.title })
        assertTrue(board.staleCards.all { !it.isDueToday })
    }

    @Test
    fun R17_noActiveQuests_boardIsEmpty() {
        val world = World()
        val empty = world.board(dec(5))
        assertTrue(empty.isEmpty)
        assertTrue(empty.neverPlayed)
        assertTrue(empty.ledgerIsEmpty)
        assertFalse(empty.onlyStale)
        assertFalse(empty.allDone)
        assertFalse(empty.nothingDueNoneDone)
        assertNull(empty.easiestTodoQuestId)

        val q = world.daily()
        world.completeOk(q.id, dec(4))
        world.archive(q.id)
        val archived = world.board(dec(5))
        assertTrue(archived.isEmpty)
        assertFalse(archived.neverPlayed)
        assertFalse(archived.ledgerIsEmpty)
    }

    @Test
    fun R18_4_sorting_bySortOrderThenId_andOnceByDueDate() {
        val world = World()
        val d1 = world.daily("D1")
        val d2 = world.daily("D2")
        val d3 = world.daily("D3")
        world.update(d1.id) { it.copy(sortOrder = 5) }
        world.update(d3.id) { it.copy(sortOrder = 1) }
        world.update(d2.id) { it.copy(sortOrder = 1) }
        world.once("noDue", due = null)
        world.once("late", due = dec(20))
        world.once("early", due = dec(6))
        val sameDayB = world.once("sameDayB", due = dec(10))
        val sameDayA = world.once("sameDayA", due = dec(10))
        world.update(sameDayB.id) { it.copy(sortOrder = 9) }
        world.update(sameDayA.id) { it.copy(sortOrder = 2) }
        world.once("staleLater", due = nov(25))
        world.once("staleEarlier", due = nov(20))

        val board = world.board(dec(5))
        assertEquals(listOf("D2", "D3", "D1"), board.sections[0].cards.map { it.quest.title })
        assertEquals(
            listOf("early", "sameDayA", "sameDayB", "late", "noDue"),
            board.sections[1].cards.map { it.quest.title },
        )
        assertEquals(listOf("staleEarlier", "staleLater"), board.staleCards.map { it.quest.title })
    }

    @Test
    fun R6_5_completingCard_keepsItsPosition() {
        val world = World()
        world.daily("A")
        val b = world.daily("B")
        world.daily("C")
        val before = world.board(dec(5)).sections.single().cards.map { it.quest.id }
        world.completeOk(b.id, dec(5))
        val after = world.board(dec(5)).sections.single().cards
        assertEquals(before, after.map { it.quest.id })
        assertEquals(CardState.DONE_TODAY, after[1].state)
    }

    @Test
    fun R6_5_tags_onePerCardInPriorityOrder() {
        val world = World()
        val cleared = world.main("cleared", stepTitles = listOf("A", "B"), due = dec(1))
        val weeklyDone = world.weekly("weekly", target = 1)
        val dueOnce = world.once("dueOnce", due = dec(7), difficulty = HARD)
        val overdueMain = world.main("overdueMain", due = dec(3), difficulty = HARD)
        val finishedOnce = world.once("finishedOnce", due = dec(7))
        world.completeOk(cleared.id, dec(5))
        world.completeOk(cleared.id, dec(5))
        world.completeOk(weeklyDone.id, dec(5))
        world.completeOk(finishedOnce.id, dec(5))

        fun tag(id: Long) = world.card(dec(5), id)?.tag
        assertEquals(CardTag.Cleared, tag(cleared.id))
        assertEquals(CardTag.WeeklyReached, tag(weeklyDone.id))
        assertEquals(CardTag.Due(DueStatus.DueIn(2)), tag(dueOnce.id))
        assertEquals(CardTag.Due(DueStatus.Overdue(2)), tag(overdueMain.id))
        assertNull(tag(finishedOnce.id))
    }

    @Test
    fun R6_5_startHereTag_winsOverDueTag() {
        val world = World()
        val easyDue = world.once("easyDue", due = dec(5), difficulty = EASY)
        world.daily("hard", HARD)
        assertEquals(CardTag.StartHere, world.card(dec(5), easyDue.id)?.tag)
    }

    @Test
    fun R6_5_summaryValues() {
        val world = World()
        val quests = (1..4).map { world.daily("D$it", EASY) }
        world.completeOk(quests[0].id, dec(4))
        quests.forEach { world.completeOk(it.id, dec(5)) }
        val board = world.board(dec(5))
        assertEquals(4, board.completionsToday)
        assertEquals(3, board.dayGoalCount)
        assertEquals(4 * 10 + 10 + 15, board.todayXp)
        assertEquals(4, board.dailyDone)
        assertTrue(board.allDone)
        assertFalse(board.ledgerIsEmpty)
        assertFalse(board.neverPlayed)
    }

    @Test
    fun R6_1_dailyQuest_missedDayLeavesNoRecord() {
        val world = World()
        val q = world.daily("Q", created = dec(4))
        assertEquals(CardState.TODO, world.card(dec(4), q.id)?.state)
        world.completeOk(q.id, dec(4))
        world.completeOk(q.id, dec(5))
        assertEquals(CardState.TODO, world.card(dec(6), q.id)?.state)
        assertEquals(CardState.TODO, world.card(dec(7), q.id)?.state)
        assertTrue(world.ledger.none { it.date == dec(6) })
    }

    @Test
    fun R6_3_staleBoundary_onBoard_onceSectionAtSevenDays_staleAtEight() {
        val world = World()
        val q = world.once("Q", due = dec(3))
        val at7 = world.board(dec(10))
        assertEquals(listOf(q.id), at7.sections.single { it.kind == BoardSectionKind.ONCE }.cards.map { it.quest.id })
        assertEquals(CardTag.Due(DueStatus.Overdue(7)), world.card(dec(10), q.id)?.tag)
        assertTrue(world.card(dec(10), q.id)!!.isDueToday)
        assertEquals(1, at7.remaining)

        val at8 = world.board(dec(11))
        assertTrue(at8.sections.isEmpty())
        assertEquals(listOf(q.id), at8.staleCards.map { it.quest.id })
        assertEquals(CardTag.Due(DueStatus.Overdue(8)), at8.staleCards.single().tag)
        assertEquals(0, at8.remaining)
        assertEquals(0, at8.todoTotal)
        assertNull(at8.easiestTodoQuestId)
    }

    @Test
    fun R6_5_staleCards_areExcludedFromSummaryAndStartHere() {
        val world = World()
        world.once("stale", due = nov(20), difficulty = EASY)
        val a = world.daily("A", HARD)
        world.daily("B", HARD)
        val board = world.board(dec(5))
        assertEquals(a.id, board.startHereQuestId)
        assertEquals(2, board.todoTotal)
        assertEquals(2, board.remaining)
    }

    @Test
    fun R10_archivedQuestAndArchivedStat_areHiddenOnBoard() {
        val world = World()
        val body = world.addStat("체력")
        val withStat = world.daily("withStat", statId = body.id)
        val hidden = world.daily("hidden")
        world.archive(hidden.id)
        assertEquals(body, world.card(dec(5), withStat.id)?.stat)
        assertNull(world.card(dec(5), hidden.id))
        world.stats[0] = body.copy(archived = true)
        assertNull(world.card(dec(5), withStat.id)?.stat)
        assertNotNull(world.card(dec(5), withStat.id))
    }

    @Test
    fun R6_5_weeklyAndMainCardsCarryProgress() {
        val world = World()
        val w = world.weekly("W", target = 3)
        val m = world.main("M")
        world.completeOk(w.id, dec(1))
        world.completeOk(m.id, dec(1))
        val weekly = world.card(dec(5), w.id)!!
        val main = world.card(dec(5), m.id)!!
        assertEquals(WeeklyProgress(1, 3, false), weekly.weekly)
        assertNull(weekly.main)
        assertEquals(1, main.main?.doneSteps)
        assertEquals("B", main.main?.nextStep?.title)
        assertNull(main.main?.todayStep)
        assertNull(main.weekly)
    }
}
