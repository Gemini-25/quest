package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.Difficulty.EASY
import io.github.gemini25.questlog.core.model.Difficulty.NORMAL
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_FIRST
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_GOAL
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_WEEKLY_GOAL
import io.github.gemini25.questlog.core.model.XpEventKind.DAILY_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.WEEKLY_DONE
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.dec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class UndoTest {
    @Test
    fun R9_3_dayBonusesFollowUndo_andRepeatedRedoGivesSameResult() {
        val world = World()
        val a = world.daily("A", EASY)
        val b = world.daily("B", NORMAL)
        val c = world.daily("C", NORMAL)
        world.completeOk(a.id, dec(5))
        world.completeOk(b.id, dec(5))
        world.completeOk(c.id, dec(5))
        assertEquals(5, world.ledger.size)
        assertEquals(75, LedgerQueries.totalXp(world.ledger))

        val deletedB = world.undoOk(b.id, dec(5))
        assertEquals(listOf(DAILY_DONE to 20, BONUS_DAY_GOAL to 15), deletedB.map { it.kind to it.xp })
        assertEquals(3, world.ledger.size)
        assertEquals(40, LedgerQueries.totalXp(world.ledger))

        world.undoOk(a.id, dec(5))
        world.undoOk(c.id, dec(5))
        assertTrue(world.ledger.isEmpty())

        repeat(3) {
            world.completeOk(a.id, dec(5))
            assertEquals(2, world.ledger.size)
            assertEquals(20, LedgerQueries.totalXp(world.ledger))
            world.undoOk(a.id, dec(5))
        }
        world.completeOk(a.id, dec(5))
        assertEquals(listOf(DAILY_DONE to 10, BONUS_DAY_FIRST to 10), world.kindsOn(dec(5)))
        assertTrue(LedgerInvariants.violations(world.data).isEmpty())
    }

    @Test
    fun R9_2_yesterdaysCompletion_cannotBeUndone() {
        val world = World()
        val q = world.daily("Q")
        world.completeOk(q.id, dec(4))
        val before = world.ledger.toList()
        assertEquals(UndoRejection.NOT_DONE_TODAY, world.undoRejected(q.id, dec(5)))
        assertEquals(before, world.ledger)
    }

    @Test
    fun R18_5_undoRejections_allThreeReasons() {
        val world = World()
        val q = world.daily("Q")
        val archived = world.daily("archived")
        world.completeOk(archived.id, dec(5))
        world.archive(archived.id)
        assertEquals(UndoRejection.QUEST_NOT_FOUND, world.undoRejected(999, dec(5)))
        assertEquals(UndoRejection.QUEST_ARCHIVED, world.undoRejected(archived.id, dec(5)))
        assertEquals(UndoRejection.NOT_DONE_TODAY, world.undoRejected(q.id, dec(5)))
        val main = world.main("M", listOf("A", "B"))
        world.completeOk(main.id, dec(5), world.stepId(main.id, "A"))
        assertEquals(UndoRejection.NOT_DONE_TODAY, world.undoRejected(main.id, dec(5), world.stepId(main.id, "B")))
        val once = world.once("O")
        assertEquals(UndoRejection.NOT_DONE_TODAY, world.undoRejected(once.id, dec(5)))
    }

    @Test
    fun R9_2_deleteOrder_targetThenQuestBonusThenGoalThenFirst() {
        val world = World()
        val d1 = world.daily("D1")
        val d2 = world.daily("D2")
        val w = world.weekly("W", target = 1)
        world.completeOk(d1.id, dec(5))
        world.completeOk(d2.id, dec(5))
        val inserted = world.completeOk(w.id, dec(5))
        assertEquals(listOf(WEEKLY_DONE, BONUS_WEEKLY_GOAL, BONUS_DAY_GOAL), inserted.map { it.kind })
        val plan = assertIs<UndoPlan.Accepted>(Planner.planUndo(world.data, w.id, null, dec(5)))
        assertEquals(inserted.map { it.id }, plan.changes.deleteIds)
        assertTrue(plan.changes.inserts.isEmpty())
        assertEquals(inserted[0], plan.undone)

        val solo = World()
        val q = solo.daily("Q")
        val rows = solo.completeOk(q.id, dec(5))
        assertEquals(
            rows.map { it.id },
            assertIs<UndoPlan.Accepted>(Planner.planUndo(solo.data, q.id, null, dec(5))).changes.deleteIds,
        )
    }

    @Test
    fun R9_3_undo_neverTouchesEarlierDays() {
        val world = World()
        val q = world.daily("Q")
        val w = world.weekly("W", target = 2)
        world.completeOk(q.id, dec(4))
        world.completeOk(w.id, dec(4))
        val past = world.ledger.toList()
        world.completeOk(q.id, dec(5))
        world.completeOk(w.id, dec(5))
        world.undoOk(w.id, dec(5))
        world.undoOk(q.id, dec(5))
        assertEquals(past, world.ledger)
    }

    @Test
    fun R17_undoCanLowerLevel_silently() {
        val world = World()
        val quests = (1..4).map { world.daily("D$it", NORMAL) }
        quests.take(3).forEach { world.completeOk(it.id, dec(4)) }
        world.completeOk(quests[0].id, dec(5))
        world.completeOk(quests[1].id, dec(5))
        assertEquals(135, LedgerQueries.totalXp(world.ledger))
        assertEquals(4, Leveling.levelFor(LedgerQueries.totalXp(world.ledger)))
        world.completeOk(quests[2].id, dec(5))
        assertEquals(5, Leveling.levelFor(LedgerQueries.totalXp(world.ledger)))
        world.undoOk(quests[2].id, dec(5))
        assertEquals(4, Leveling.levelFor(LedgerQueries.totalXp(world.ledger)))
    }
}
