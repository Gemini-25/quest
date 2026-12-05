package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_FIRST
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_WEEKLY_GOAL
import io.github.gemini25.questlog.core.model.XpEventKind.WEEKLY_DONE
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.nov
import io.github.gemini25.questlog.core.testing.seoulInstant
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class WeeklyQuestTest {
    private fun World.weeklyBonuses() = ledger.filter { it.kind == BONUS_WEEKLY_GOAL }.sortedBy { it.id }

    @Test
    fun R6_2_basic_thirdCompletionGivesBonus_thenLockedUntilMonday() {
        val world = World()
        val q = world.weekly("Q", target = 3, created = nov(23))
        world.completeOk(q.id, nov(30))
        world.completeOk(q.id, dec(2))
        val inserted = world.completeOk(q.id, dec(4))
        assertEquals(
            listOf(WEEKLY_DONE to 20, BONUS_WEEKLY_GOAL to 15, BONUS_DAY_FIRST to 10),
            inserted.map { it.kind to it.xp },
        )
        assertEquals(dec(4), inserted[1].date)
        assertEquals(CardState.LOCKED_DONE, world.card(dec(5), q.id)?.state)
        assertEquals(CardState.TODO, world.card(dec(7), q.id)?.state)
        assertEquals(0, QuestRules.weeklyCount(q, world.ledger, dec(7)))
    }

    @Test
    fun R6_2_midWeekCreatedQuest_bonusUsesCappedTarget() {
        val world = World()
        val q = world.weekly("Q", target = 5, created = dec(4))
        world.completeOk(q.id, dec(4))
        world.completeOk(q.id, dec(5))
        world.completeOk(q.id, dec(6))
        assertEquals(listOf(dec(6) to 15), world.weeklyBonuses().map { it.date to it.xp })
        assertEquals(WeeklyProgress(0, 5, false), QuestRules.weeklyProgress(q, world.ledger, dec(7)))
    }

    @Test
    fun R6_2_sundayCreatedQuest_targetOne_bonusFive() {
        val world = World()
        val q = world.weekly("Q", target = 3, created = dec(6))
        val inserted = world.completeOk(q.id, dec(6))
        assertEquals(BONUS_WEEKLY_GOAL to 5, inserted[1].kind to inserted[1].xp)
    }

    @Test
    fun R6_2_weekBoundary_newWeekStartsAtZero_andLastWeeksBonusSurvivesUndo() {
        val world = World()
        val q = world.weekly("Q", target = 2, created = nov(23))
        world.completeOk(q.id, dec(5))
        world.completeOk(q.id, dec(6))
        assertEquals(listOf(dec(6) to 10), world.weeklyBonuses().map { it.date to it.xp })
        val monday = world.completeOk(q.id, dec(7))
        assertTrue(monday.none { it.kind == BONUS_WEEKLY_GOAL })
        assertEquals(WeeklyProgress(1, 2, false), QuestRules.weeklyProgress(q, world.ledger, dec(7)))
        world.undoOk(q.id, dec(7))
        assertEquals(listOf(dec(6) to 10), world.weeklyBonuses().map { it.date to it.xp })
    }

    @Test
    fun R6_2_oncePerDay_secondCompletionRejected() {
        val world = World()
        val q = world.weekly("Q", target = 3)
        world.completeOk(q.id, dec(2))
        assertEquals(CompleteRejection.ALREADY_DONE_TODAY, world.completeRejected(q.id, dec(2)))
    }

    @Test
    fun R6_2_noExtraCompletionAfterGoal() {
        val world = World()
        val q = world.weekly("Q", target = 2)
        world.completeOk(q.id, nov(30))
        world.completeOk(q.id, dec(1))
        assertEquals(CompleteRejection.WEEKLY_GOAL_REACHED, world.completeRejected(q.id, dec(2)))
        assertEquals(2, QuestRules.weeklyCount(q, world.ledger, dec(2)))
    }

    @Test
    fun R5_sundayNightAndMondayMidnight_landInDifferentWeeks() {
        val world = World()
        val late = world.weekly("late", target = 3)
        val early = world.weekly("early", target = 3)
        world.complete(late.id, LocalDateTime.of(2026, 12, 6, 23, 59))
        world.complete(early.id, LocalDateTime.of(2026, 12, 7, 0, 0))
        assertEquals(1, QuestRules.weeklyCount(late, world.ledger, dec(6)))
        assertEquals(0, QuestRules.weeklyCount(late, world.ledger, dec(7)))
        assertEquals(0, QuestRules.weeklyCount(early, world.ledger, dec(6)))
        assertEquals(1, QuestRules.weeklyCount(early, world.ledger, dec(7)))
    }

    @Test
    fun R8_weeklyGoal_sixTimesMondayToSaturday_bonus30() {
        val world = World()
        val q = world.weekly("Q", target = 6)
        for (offset in 0L..5L) world.completeOk(q.id, nov(30).plusDays(offset))
        assertEquals(listOf(dec(5) to 30), world.weeklyBonuses().map { it.date to it.xp })
        assertEquals(15, Bonuses.weeklyGoalXp(3))
        assertEquals(30, Bonuses.weeklyGoalXp(6))
        assertEquals(5, Bonuses.weeklyGoalXp(1))
    }

    @Test
    fun R9_3_weeklyBonusRevokedByUndoOnTheSameDay() {
        val world = World()
        val w = world.weekly("W", target = 3, created = nov(23))
        world.completeOk(w.id, nov(30))
        world.completeOk(w.id, dec(2))
        world.completeOk(w.id, dec(4))
        val deleted = world.undoOk(w.id, dec(4))
        assertEquals(listOf(WEEKLY_DONE, BONUS_WEEKLY_GOAL, BONUS_DAY_FIRST), deleted.map { it.kind })
        assertEquals(2, QuestRules.weeklyCount(w, world.ledger, dec(4)))
        assertTrue(world.weeklyBonuses().isEmpty())
    }

    @Test
    fun R9_3_weeklyBonusFromAnEarlierDayCannotBeRevoked() {
        val world = World()
        val w = world.weekly("W", target = 2, created = nov(23))
        world.completeOk(w.id, nov(30))
        world.completeOk(w.id, dec(2))
        assertEquals(listOf(dec(2) to 10), world.weeklyBonuses().map { it.date to it.xp })
        assertEquals(UndoRejection.NOT_DONE_TODAY, world.undoRejected(w.id, dec(3)))
        assertEquals(listOf(dec(2) to 10), world.weeklyBonuses().map { it.date to it.xp })
    }

    @Test
    fun R9_3_targetLoweredBetweenCompleteAndUndo_locksWithoutBonus() {
        val world = World()
        val w = world.weekly("W", target = 3, created = nov(23))
        world.completeOk(w.id, nov(30))
        world.completeOk(w.id, dec(1))
        world.completeOk(w.id, dec(3))
        assertEquals(listOf(dec(3) to 15), world.weeklyBonuses().map { it.date to it.xp })
        world.update(w.id) { it.copy(weeklyTarget = 2) }
        val deleted = world.undoOk(w.id, dec(3))
        assertEquals(listOf(WEEKLY_DONE, BONUS_WEEKLY_GOAL, BONUS_DAY_FIRST), deleted.map { it.kind })
        assertEquals(CardState.LOCKED_DONE, world.card(dec(3), w.id)?.state)
        assertTrue(world.weeklyBonuses().isEmpty())
    }

    @Test
    fun R10_raisingTargetReopensCard_withoutSecondBonus() {
        val world = World()
        val w = world.weekly("W", target = 3, created = nov(23))
        world.completeOk(w.id, nov(30))
        world.completeOk(w.id, dec(1))
        world.completeOk(w.id, dec(2))
        val ledgerBefore = world.ledger.toList()
        world.update(w.id) { it.copy(weeklyTarget = 5) }
        assertEquals(ledgerBefore, world.ledger)
        assertEquals(WeeklyProgress(3, 5, false), QuestRules.weeklyProgress(world.quest(w.id), world.ledger, dec(3)))
        assertEquals(CardState.TODO, world.card(dec(3), w.id)?.state)
        world.completeOk(w.id, dec(3))
        world.completeOk(w.id, dec(4))
        assertEquals(WeeklyProgress(5, 5, true), QuestRules.weeklyProgress(world.quest(w.id), world.ledger, dec(4)))
        assertEquals(listOf(dec(2) to 15), world.weeklyBonuses().map { it.date to it.xp })
    }

    @Test
    fun R10_loweringTargetLocksCard_withoutBonus() {
        val world = World()
        val w = world.weekly("W", target = 5, created = nov(23))
        world.completeOk(w.id, nov(30))
        world.completeOk(w.id, dec(2))
        val ledgerBefore = world.ledger.toList()
        world.update(w.id) { it.copy(weeklyTarget = 2) }
        assertEquals(ledgerBefore, world.ledger)
        assertEquals(CardState.LOCKED_DONE, world.card(dec(3), w.id)?.state)
        assertTrue(world.weeklyBonuses().isEmpty())
    }

    @Test
    fun R9_1_weeklyBonusCarriesQuestStat() {
        val world = World()
        val mind = world.addStat("마음")
        val w = world.weekly("W", target = 1, statId = mind.id)
        val plan = Planner.planComplete(
            world.data, w.id, null, dec(5),
            seoulInstant(dec(5), LocalTime.of(7, 30)),
            LocalTime.of(7, 30),
        )
        val inserts = assertIs<CompletePlan.Accepted>(plan).changes.inserts
        assertEquals(listOf(mind.id, mind.id, null), inserts.map { it.statId })
    }
}
