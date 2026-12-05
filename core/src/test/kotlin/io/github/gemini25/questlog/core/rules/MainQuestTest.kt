package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.Difficulty
import io.github.gemini25.questlog.core.model.Difficulty.EASY
import io.github.gemini25.questlog.core.model.Difficulty.HARD
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_FIRST
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_GOAL
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_MAIN_CLEAR
import io.github.gemini25.questlog.core.model.XpEventKind.STEP_DONE
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.inputsOf
import io.github.gemini25.questlog.core.testing.row
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MainQuestTest {
    private fun World.clearBonuses(questId: Long) =
        ledger.filter { it.kind == BONUS_MAIN_CLEAR && it.questId == questId }

    @Test
    fun R6_4_stepsInAnyOrder_boardCompletesNextStep_andClears() {
        val world = World()
        val q = world.main("Q", listOf("A", "B", "C"))
        val a = world.stepId(q.id, "A")
        val b = world.stepId(q.id, "B")
        val c = world.stepId(q.id, "C")
        assertEquals(
            listOf(STEP_DONE to 20, BONUS_DAY_FIRST to 10),
            world.completeOk(q.id, dec(1), a).map { it.kind to it.xp },
        )
        world.completeOk(q.id, dec(3), c)
        val progress = QuestRules.mainProgress(q.id, world.steps, world.ledger, dec(3))
        assertEquals(b, progress.nextStep?.id)
        assertEquals(2 to 3, progress.doneSteps to progress.totalSteps)

        val boardTap = world.completeOk(q.id, dec(5))
        assertEquals(
            listOf(STEP_DONE to 20, BONUS_MAIN_CLEAR to 60, BONUS_DAY_FIRST to 10),
            boardTap.map { it.kind to it.xp },
        )
        assertEquals(b, boardTap[0].stepId)
        val card = world.card(dec(5), q.id)!!
        assertEquals(CardState.DONE_TODAY, card.state)
        assertEquals(3 to 3, card.main?.doneSteps to card.main?.totalSteps)
        assertEquals(CardTag.Cleared, card.tag)
        assertNull(world.card(dec(6), q.id))
    }

    @Test
    fun R6_4_severalStepsInOneDay_boardTapUndoesLatestRecorded() {
        val world = World()
        val q = world.main("Q", listOf("A", "B", "C"))
        val a = world.stepId(q.id, "A")
        val b = world.stepId(q.id, "B")
        world.ledger += listOf(
            row(101, dec(5), STEP_DONE, xp = 20, questId = q.id, stepId = a),
            row(102, dec(5), STEP_DONE, xp = 20, questId = q.id, stepId = b),
            row(103, dec(5), BONUS_DAY_FIRST),
        )
        world.lastEventId = 103
        assertEquals(b, world.card(dec(5), q.id)?.main?.todayStep?.id)
        val shuffled = world.data.copy(ledger = world.ledger.shuffled(Random(3)))
        val plan = assertIs<UndoPlan.Accepted>(Planner.planUndo(shuffled, q.id, null, dec(5)))
        assertEquals(102L, plan.undone.id)
        assertEquals(listOf(102L), plan.changes.deleteIds)
    }

    @Test
    fun R17_severalStepsInOneDay_eachCountsTowardDailyGoal() {
        val world = World()
        val q = world.main("Q", listOf("A", "B", "C", "D"))
        world.completeOk(q.id, dec(5))
        world.completeOk(q.id, dec(5))
        val third = world.completeOk(q.id, dec(5))
        assertEquals(listOf(STEP_DONE, BONUS_DAY_GOAL), third.map { it.kind })
        assertEquals(3, LedgerQueries.completionCount(world.ledger, dec(5)))
    }

    @Test
    fun R8_mainClear_hardSixSteps_bonusEqualsStepXp() {
        val world = World()
        val q = world.main("Q", (1..6).map { "S$it" }, difficulty = HARD)
        repeat(6) { world.completeOk(q.id, dec(1).plusDays(it.toLong())) }
        val stepXp = world.ledger.filter { it.kind == STEP_DONE }.sumOf { it.xp }
        assertEquals(180, stepXp)
        assertEquals(listOf(180), world.clearBonuses(q.id).map { it.xp })
        assertEquals(180, Bonuses.mainClearXp(HARD, 6))
        assertEquals(20, Bonuses.mainClearXp(EASY, 2))
        assertEquals(300, Bonuses.mainClearXp(HARD, 10))
    }

    @Test
    fun R8_bonusUsesValuesAtPaymentTime() {
        val world = World()
        val q = world.main("Q", listOf("A", "B", "C"), difficulty = Difficulty.NORMAL)
        world.completeOk(q.id, dec(3))
        world.completeOk(q.id, dec(4))
        world.update(q.id) { it.copy(difficulty = HARD) }
        val last = world.completeOk(q.id, dec(5))
        assertEquals(
            listOf(STEP_DONE to 30, BONUS_MAIN_CLEAR to 90, BONUS_DAY_FIRST to 10),
            last.map { it.kind to it.xp },
        )
        assertEquals(listOf(20, 20, 30), world.ledger.filter { it.kind == STEP_DONE }.sortedBy { it.id }.map { it.xp })
    }

    @Test
    fun R10_addedStepRaisesClearBonus() {
        val world = World()
        val q = world.main("Q", listOf("A", "B"))
        world.completeOk(q.id, dec(3), world.stepId(q.id, "A"))
        world.editSteps(q.id, world.inputsOf(q.id, "A", "B", "C"))
        assertEquals(3, world.stepsOf(q.id).size)
        world.completeOk(q.id, dec(4))
        assertTrue(world.clearBonuses(q.id).isEmpty())
        world.completeOk(q.id, dec(5))
        assertEquals(listOf(60), world.clearBonuses(q.id).map { it.xp })
    }

    @Test
    fun R9_3_mainClearRevokedByUndo_andRestoredByRedo() {
        val world = World()
        val q = world.main("Q", listOf("A", "B", "C"))
        val a = world.stepId(q.id, "A")
        val b = world.stepId(q.id, "B")
        val c = world.stepId(q.id, "C")
        world.completeOk(q.id, dec(1), a)
        world.completeOk(q.id, dec(5), b)
        world.completeOk(q.id, dec(5), c)
        assertEquals(1, world.clearBonuses(q.id).size)

        val deleted = world.undoOk(q.id, dec(5), b)
        assertEquals(listOf(STEP_DONE, BONUS_MAIN_CLEAR), deleted.map { it.kind })
        assertEquals(b, deleted[0].stepId)
        val progress = QuestRules.mainProgress(q.id, world.steps, world.ledger, dec(5))
        assertEquals(2, progress.doneSteps)
        assertFalse(progress.cleared)
        assertEquals(UndoRejection.NOT_DONE_TODAY, world.undoRejected(q.id, dec(5), a))

        world.completeOk(q.id, dec(5), b)
        assertEquals(1, world.clearBonuses(q.id).size)
        assertTrue(LedgerInvariants.violations(world.data).isEmpty())
    }

    @Test
    fun R17_clearedMain_isUndoableOnlyOnTheSameDay_thenReadOnly() {
        val world = World()
        val q = world.main("Q", listOf("A", "B"))
        world.completeOk(q.id, dec(4))
        world.completeOk(q.id, dec(5))
        val sameDay = QuestListing.build(world.data, dec(5))
        assertEquals(listOf(q.id), sameDay.finished.map { it.quest.id })
        assertTrue(sameDay.active.getValue(q.type).isEmpty())
        assertFalse(QuestRules.isReadOnly(q, world.ledger, dec(5)))
        assertEquals(CardState.DONE_TODAY, world.card(dec(5), q.id)?.state)

        assertTrue(QuestRules.isReadOnly(q, world.ledger, dec(6)))
        assertEquals(UndoRejection.NOT_DONE_TODAY, world.undoRejected(q.id, dec(6)))
        assertEquals(CompleteRejection.ALREADY_FINISHED, world.completeRejected(q.id, dec(6)))
    }

    @Test
    fun R18_5_clearedMainWithStepId_isRejectedAsStepAlreadyDone() {
        val world = World()
        val q = world.main("Q", listOf("A", "B"))
        world.completeOk(q.id, dec(5))
        world.completeOk(q.id, dec(5))
        assertEquals(CompleteRejection.STEP_ALREADY_DONE, world.completeRejected(q.id, dec(5), world.stepId(q.id, "A")))
        assertEquals(CompleteRejection.ALREADY_FINISHED, world.completeRejected(q.id, dec(5)))
    }

    @Test
    fun R6_4_boardTapOnDoneTodayCard_undoesLatestStepOnly() {
        val world = World()
        val q = world.main("Q", listOf("A", "B", "C"))
        world.completeOk(q.id, dec(5))
        world.completeOk(q.id, dec(5))
        val deleted = world.undoOk(q.id, dec(5))
        assertEquals(listOf(world.stepId(q.id, "B")), deleted.map { it.stepId })
        assertEquals("A", world.card(dec(5), q.id)?.main?.todayStep?.title)
        assertEquals("B", world.card(dec(5), q.id)?.main?.nextStep?.title)
    }
}
