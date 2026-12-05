package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.MainQuestStep
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.nov
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QuestRulesTest {
    @Test
    fun R6_2_midWeekCreatedQuest_targetIsCappedByDaysLeft() {
        val world = World()
        val friday = world.weekly(target = 5, created = dec(4))
        for (day in listOf(dec(4), dec(5), dec(6))) assertEquals(3, QuestRules.weeklyTarget(friday, day))
        assertEquals(5, QuestRules.weeklyTarget(friday, dec(7)))
        val sunday = world.weekly(target = 3, created = dec(6))
        assertEquals(1, QuestRules.weeklyTarget(sunday, dec(6)))
        assertEquals(3, QuestRules.weeklyTarget(sunday, dec(7)))
    }

    @Test
    fun R18_3_weeklyTarget_everyWeekdayTimesEveryN_creationWeekAndNextWeek() {
        val world = World()
        for (offset in 0L..6L) {
            val created = nov(30).plusDays(offset)
            val daysLeft = 7 - offset.toInt()
            for (n in 1..6) {
                val quest = world.weekly(target = n, created = created)
                for (day in generateSequence(created) { it.plusDays(1) }.takeWhile { it <= dec(6) }) {
                    assertEquals(
                        minOf(n, daysLeft),
                        QuestRules.weeklyTarget(quest, day),
                        "created $created, N=$n, on $day",
                    )
                }
                for (day in listOf(dec(7), dec(10), dec(13), dec(14))) {
                    assertEquals(n, QuestRules.weeklyTarget(quest, day), "created $created, N=$n, on $day")
                }
            }
        }
    }

    @Test
    fun R6_2_weeklyTarget_outOfRangeValuesAreClamped() {
        val world = World()
        val base = world.weekly(target = 3, created = nov(23))
        assertEquals(3, QuestRules.weeklyTarget(base.copy(weeklyTarget = null), dec(5)))
        assertEquals(1, QuestRules.weeklyTarget(base.copy(weeklyTarget = 0), dec(5)))
        assertEquals(6, QuestRules.weeklyTarget(base.copy(weeklyTarget = 9), dec(5)))
    }

    @Test
    fun R6_3_dueStatus_displayExample() {
        assertEquals(DueStatus.DueIn(2), QuestRules.dueStatus(dec(7), dec(5)))
        assertEquals(DueStatus.DueIn(1), QuestRules.dueStatus(dec(7), dec(6)))
        assertEquals(DueStatus.DueToday, QuestRules.dueStatus(dec(7), dec(7)))
        assertEquals(DueStatus.Overdue(1), QuestRules.dueStatus(dec(7), dec(8)))
        assertEquals(DueStatus.Overdue(2), QuestRules.dueStatus(dec(3), dec(5)))
        assertEquals(DueStatus.None, QuestRules.dueStatus(null, dec(5)))
    }

    @Test
    fun R18_4_staleBoundary_sevenVersusEightDaysOverdue() {
        val world = World()
        val once = world.once(due = dec(3))
        assertFalse(QuestRules.isStale(once, world.ledger, dec(10)))
        assertTrue(QuestRules.isStale(once, world.ledger, dec(11)))
        val main = world.main(due = nov(20))
        assertFalse(QuestRules.isStale(main, world.ledger, dec(11)))
        val noDue = world.once(due = null)
        assertFalse(QuestRules.isStale(noDue, world.ledger, dec(11)))
    }

    @Test
    fun R6_3_staleIncludesTodaysCompletionOnly() {
        val world = World()
        val once = world.once(due = nov(30))
        world.completeOk(once.id, dec(8))
        assertTrue(QuestRules.isStale(once, world.ledger, dec(8)))
        assertFalse(QuestRules.isStale(once, world.ledger, dec(9)))
    }

    @Test
    fun R6_3_finishedAndReadOnly_onceAndMain() {
        val world = World()
        val once = world.once()
        val daily = world.daily()
        world.completeOk(once.id, dec(5))
        world.completeOk(daily.id, dec(5))
        assertTrue(QuestRules.isFinished(once, world.ledger))
        assertEquals(dec(5), QuestRules.finishedDate(once, world.ledger))
        assertFalse(QuestRules.isReadOnly(once, world.ledger, dec(5)))
        assertTrue(QuestRules.isReadOnly(once, world.ledger, dec(6)))
        assertFalse(QuestRules.isFinished(daily, world.ledger))
        assertNull(QuestRules.finishedDate(daily, world.ledger))
        assertFalse(QuestRules.isReadOnly(daily, world.ledger, dec(6)))

        val main = world.main(stepTitles = listOf("A", "B"))
        world.completeOk(main.id, dec(5))
        assertFalse(QuestRules.isFinished(main, world.ledger))
        world.completeOk(main.id, dec(5))
        assertTrue(QuestRules.isFinished(main, world.ledger))
        assertFalse(QuestRules.isReadOnly(main, world.ledger, dec(5)))
        assertTrue(QuestRules.isReadOnly(main, world.ledger, dec(6)))
    }

    @Test
    fun R6_4_stepsOrderedByPositionThenId_andNextStepIsFirstPending() {
        val steps = listOf(
            MainQuestStep(id = 5, questId = 1, title = "C", position = 2),
            MainQuestStep(id = 9, questId = 1, title = "B2", position = 1),
            MainQuestStep(id = 3, questId = 1, title = "B1", position = 1),
            MainQuestStep(id = 7, questId = 1, title = "A", position = 0),
            MainQuestStep(id = 8, questId = 2, title = "other", position = 0),
        )
        assertEquals(listOf("A", "B1", "B2", "C"), QuestRules.stepsOf(1, steps).map { it.title })
        assertEquals(7L, QuestRules.nextStep(1, steps, emptyList())?.id)
    }

    @Test
    fun R18_4_cardStateTable_everyCell() {
        val world = World()
        val daily = world.daily()
        val weeklyTodo = world.weekly(target = 3)
        val weeklyDone = world.weekly(target = 3)
        val weeklyLocked = world.weekly(target = 1)
        val onceTodo = world.once()
        val onceToday = world.once()
        val onceEarlier = world.once()
        val mainTodo = world.main(stepTitles = listOf("A", "B"))
        val mainToday = world.main(stepTitles = listOf("A", "B"))
        val mainClearedEarlier = world.main(stepTitles = listOf("A", "B"))
        val mainClearedToday = world.main(stepTitles = listOf("A", "B"))
        val archived = world.daily()

        world.completeOk(onceEarlier.id, dec(3))
        world.completeOk(weeklyLocked.id, dec(3))
        world.completeOk(mainClearedEarlier.id, dec(3))
        world.completeOk(mainClearedEarlier.id, dec(3))
        world.completeOk(mainClearedToday.id, dec(4))
        world.completeOk(weeklyDone.id, dec(5))
        world.completeOk(onceToday.id, dec(5))
        world.completeOk(mainToday.id, dec(5))
        world.completeOk(mainClearedToday.id, dec(5))
        world.archive(archived.id)

        val data = world.data
        fun state(id: Long) = QuestRules.cardState(world.quest(id), data, dec(5))
        assertEquals(CardState.TODO, state(daily.id))
        assertEquals(CardState.TODO, state(weeklyTodo.id))
        assertEquals(CardState.DONE_TODAY, state(weeklyDone.id))
        assertEquals(CardState.LOCKED_DONE, state(weeklyLocked.id))
        assertEquals(CardState.TODO, state(onceTodo.id))
        assertEquals(CardState.DONE_TODAY, state(onceToday.id))
        assertNull(state(onceEarlier.id))
        assertEquals(CardState.TODO, state(mainTodo.id))
        assertEquals(CardState.DONE_TODAY, state(mainToday.id))
        assertNull(state(mainClearedEarlier.id))
        assertEquals(CardState.DONE_TODAY, state(mainClearedToday.id))
        assertNull(state(archived.id))

        world.completeOk(daily.id, dec(5))
        assertEquals(CardState.DONE_TODAY, QuestRules.cardState(world.quest(daily.id), world.data, dec(5)))
    }

    @Test
    fun R18_4_isDueToday_weeklySlackZeroAndOne() {
        val world = World()
        // 12/5(토) daysLeft 2. W1: T 3, count 1 → 여유 0. W2: T 3, count 2 → 여유 1.
        val w1 = world.weekly(target = 3)
        val w2 = world.weekly(target = 3)
        world.completeOk(w1.id, dec(1))
        world.completeOk(w2.id, dec(1))
        world.completeOk(w2.id, dec(2))
        val data = world.data
        assertTrue(QuestRules.isDueToday(w1, data, dec(5)))
        assertFalse(QuestRules.isDueToday(w2, data, dec(5)))
    }

    @Test
    fun R18_4_isDueToday_onceByDueDate_mainNever_doneNever() {
        val world = World()
        val dueToday = world.once(due = dec(5))
        val dueTomorrow = world.once(due = dec(6))
        val noDue = world.once(due = null)
        val overdue7 = world.once(due = nov(28))
        val overdue8 = world.once(due = nov(27))
        val main = world.main(due = dec(5))
        val daily = world.daily()
        val dailyDone = world.daily()
        world.completeOk(dailyDone.id, dec(5))
        val data = world.data
        assertTrue(QuestRules.isDueToday(dueToday, data, dec(5)))
        assertFalse(QuestRules.isDueToday(dueTomorrow, data, dec(5)))
        assertFalse(QuestRules.isDueToday(noDue, data, dec(5)))
        assertTrue(QuestRules.isDueToday(overdue7, data, dec(5)))
        assertFalse(QuestRules.isDueToday(overdue8, data, dec(5)))
        assertFalse(QuestRules.isDueToday(main, data, dec(5)))
        assertTrue(QuestRules.isDueToday(daily, data, dec(5)))
        assertFalse(QuestRules.isDueToday(dailyDone, data, dec(5)))
    }

    @Test
    fun R6_2_weeklyProgress_shownIsCappedByTarget() {
        val world = World()
        val weekly = world.weekly(target = 3)
        world.completeOk(weekly.id, nov(30))
        world.completeOk(weekly.id, dec(1))
        world.completeOk(weekly.id, dec(2))
        val lowered = world.quest(weekly.id).copy(weeklyTarget = 2)
        val progress = QuestRules.weeklyProgress(lowered, world.ledger, dec(3))
        assertEquals(WeeklyProgress(count = 3, target = 2, goalReached = true), progress)
        assertEquals(2, progress.shown)
    }
}
