package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_FIRST
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_MAIN_CLEAR
import io.github.gemini25.questlog.core.model.XpEventKind.DAILY_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.STEP_DONE
import io.github.gemini25.questlog.core.testing.SEOUL
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.seoulInstant
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ClockTest {
    @Test
    fun R5_oneTapUsesOneMoment_forDateAndLocalTime() {
        val world = World()
        val q = world.daily("Q")
        val at = LocalDateTime.of(2026, 12, 5, 23, 59, 58)
        assertIs<CompletePlan.Accepted>(world.complete(q.id, at))
        val done = world.ledger.first { it.kind == DAILY_DONE }
        assertEquals(dec(5), done.date)
        assertEquals(LocalTime.of(23, 59, 58), done.localTime)
        assertEquals(seoulInstant(at), done.occurredAt)
        assertTrue(world.ledger.all { it.date == dec(5) && it.occurredAt == done.occurredAt })
    }

    @Test
    fun R5_midnight_undoAfterMidnightChangesNothing_andBoardShowsNewDay() {
        val world = World()
        val q = world.daily("Q")
        world.complete(q.id, LocalDateTime.of(2026, 12, 5, 23, 59, 58))
        val before = world.ledger.toList()
        val tapNow = seoulInstant(LocalDateTime.of(2026, 12, 6, 0, 0, 2))
        val today = tapNow.atZone(SEOUL).toLocalDate()
        assertEquals(dec(6), today)
        assertEquals(UndoRejection.NOT_DONE_TODAY, world.undoRejected(q.id, today))
        assertEquals(before, world.ledger)
        assertEquals(CardState.TODO, world.card(dec(6), q.id)?.state)
        assertEquals(CardState.DONE_TODAY, world.card(dec(5), q.id)?.state)
    }

    @Test
    fun R5_1_clockRolledBack_definitionsApplyAsIs() {
        val world = World()
        val q = world.daily("Q")
        world.completeOk(q.id, dec(5))
        val totalBefore = LedgerQueries.totalXp(world.ledger)

        assertEquals(CardState.TODO, world.card(dec(3), q.id)?.state)
        val streak = Streaks.compute(world.ledger, dec(3))
        assertEquals(0, streak.current)
        assertEquals(StreakState.OUT, streak.state)
        assertEquals(1, streak.best)
        assertNull(streak.lastActiveDate)
        assertEquals(totalBefore, LedgerQueries.totalXp(world.ledger))
        assertEquals(0, world.board(dec(3)).completionsToday)
        assertEquals(0, world.board(dec(3)).todayXp)

        val inserted = world.completeOk(q.id, dec(3))
        assertEquals(listOf(DAILY_DONE, BONUS_DAY_FIRST), inserted.map { it.kind })
        assertTrue(inserted.all { it.date == dec(3) })
        assertEquals(1, Streaks.compute(world.ledger, dec(3)).current)

        assertEquals(CardState.DONE_TODAY, world.card(dec(5), q.id)?.state)
        assertEquals(CompleteRejection.ALREADY_DONE_TODAY, world.completeRejected(q.id, dec(5)))
        assertTrue(LedgerInvariants.violations(world.data).isEmpty())
    }

    @Test
    fun R5_1_undoingStepAfterRollback_removesFutureMainClearBonus() {
        val world = World()
        val q = world.main("Q", listOf("A", "B", "C"))
        world.completeOk(q.id, dec(3), world.stepId(q.id, "A"))
        world.completeOk(q.id, dec(4), world.stepId(q.id, "C"))
        world.completeOk(q.id, dec(5), world.stepId(q.id, "B"))
        assertEquals(listOf(dec(5) to 60), world.ledger.filter { it.kind == BONUS_MAIN_CLEAR }.map { it.date to it.xp })
        val untouched = world.ledger.filter { it.date == dec(3) || (it.date == dec(5) && it.kind != BONUS_MAIN_CLEAR) }

        val deleted = world.undoOk(q.id, dec(4), world.stepId(q.id, "C"))
        assertEquals(
            listOf(STEP_DONE to dec(4), BONUS_MAIN_CLEAR to dec(5), BONUS_DAY_FIRST to dec(4)),
            deleted.map { it.kind to it.date },
        )
        val progress = QuestRules.mainProgress(q.id, world.steps, world.ledger, dec(4))
        assertEquals(2 to 3, progress.doneSteps to progress.totalSteps)
        assertEquals(false, progress.cleared)
        assertTrue(LedgerInvariants.violations(world.data).isEmpty())
        assertEquals(untouched, world.ledger.sortedBy { it.id })
    }

    @Test
    fun R5_1_futureRows_weeklyCountOnceAndUndoability() {
        val world = World()
        val w = world.weekly("W", target = 3)
        val o = world.once("O")
        world.completeOk(w.id, dec(5))
        world.completeOk(o.id, dec(5))

        assertEquals(1, QuestRules.weeklyCount(w, world.ledger, dec(3)))
        assertEquals(CardState.TODO, world.card(dec(3), w.id)?.state)
        assertTrue(QuestRules.isFinished(o, world.ledger))
        assertNull(world.card(dec(3), o.id))
        assertEquals(UndoRejection.NOT_DONE_TODAY, world.undoRejected(o.id, dec(3)))
        assertEquals(UndoRejection.NOT_DONE_TODAY, world.undoRejected(w.id, dec(3)))
        assertEquals(CompleteRejection.ALREADY_FINISHED, world.completeRejected(o.id, dec(3)))
    }
}
