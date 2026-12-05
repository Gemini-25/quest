package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.Difficulty.EASY
import io.github.gemini25.questlog.core.model.Difficulty.HARD
import io.github.gemini25.questlog.core.model.Difficulty.NORMAL
import io.github.gemini25.questlog.core.model.XpEventDraft
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_FIRST
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_GOAL
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_MAIN_CLEAR
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_WEEKLY_GOAL
import io.github.gemini25.questlog.core.model.XpEventKind.DAILY_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.ONCE_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.STEP_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.WEEKLY_DONE
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.seoulInstant
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CompletionTest {
    @Test
    fun R2_completionUsesCurrentDifficulty_pastRowsKeepTheirXp() {
        val world = World()
        val q = world.daily("Q", NORMAL)
        assertEquals(DAILY_DONE to 20, world.completeOk(q.id, dec(5)).first().let { it.kind to it.xp })
        world.update(q.id) { it.copy(difficulty = HARD) }
        assertEquals(30, world.completeOk(q.id, dec(6)).first().xp)
        assertEquals(20, world.rowsOn(dec(5)).first { it.kind == DAILY_DONE }.xp)
    }

    @Test
    fun R4_firstNormalCompletion_raisesLinkedStatToLevel2() {
        val world = World()
        val body = world.addStat("체력")
        val q = world.daily("Q", NORMAL, statId = body.id)
        world.completeOk(q.id, dec(5))
        val bodyXp = LedgerQueries.xpByStat(world.ledger).getValue(body.id)
        assertEquals(20, bodyXp)
        assertEquals(2, StatLeveling.levelFor(bodyXp))
    }

    @Test
    fun R4_dayBonusHasNoStat_totalGrowsMoreThanStat() {
        val world = World()
        val body = world.addStat("체력")
        val q = world.daily("Q", EASY, statId = body.id)
        val inserted = world.completeOk(q.id, dec(5))
        assertEquals(
            listOf(Triple(DAILY_DONE, 10, body.id), Triple(BONUS_DAY_FIRST, 10, null)),
            inserted.map { Triple(it.kind, it.xp, it.statId) },
        )
        assertEquals(20, LedgerQueries.totalXp(world.ledger))
        assertEquals(mapOf(body.id to 10), LedgerQueries.xpByStat(world.ledger))
    }

    @Test
    fun R17_questWithoutStat_countsOnlyTowardTotalXp() {
        val world = World()
        val q = world.daily("Q", NORMAL, statId = null)
        world.completeOk(q.id, dec(5))
        assertEquals(30, LedgerQueries.totalXp(world.ledger))
        assertTrue(LedgerQueries.xpByStat(world.ledger).isEmpty())
    }

    @Test
    fun R8_dayBonuses_firstAndGoalOnly_fourthCompletionGetsNoDayBonus() {
        val single = World()
        val only = single.daily("only", EASY)
        single.completeOk(only.id, dec(5))
        assertEquals(2, single.ledger.size)
        assertEquals(20, LedgerQueries.totalXp(single.ledger))

        val world = World()
        val easy = world.daily("easy", EASY)
        val normal1 = world.daily("normal1", NORMAL)
        val normal2 = world.daily("normal2", NORMAL)
        val hard = world.daily("hard", HARD)
        world.completeOk(easy.id, dec(5))
        world.completeOk(normal1.id, dec(5))
        world.completeOk(normal2.id, dec(5))
        assertEquals(5, world.ledger.size)
        assertEquals(75, LedgerQueries.totalXp(world.ledger))
        assertEquals(listOf(DAILY_DONE to 30), world.completeOk(hard.id, dec(5)).map { it.kind to it.xp })
        assertEquals(105, LedgerQueries.totalXp(world.ledger))
    }

    @Test
    fun R9_1_emptyLedgerEasyDaily_andThirdCompletionOnce_examples() {
        val world = World()
        val daily = world.daily("daily", EASY)
        assertEquals(
            listOf(DAILY_DONE to 10, BONUS_DAY_FIRST to 10),
            world.completeOk(daily.id, dec(5)).map { it.kind to it.xp },
        )
        val other = world.daily("other", EASY)
        world.completeOk(other.id, dec(5))
        val once = world.once("once", difficulty = NORMAL)
        assertEquals(
            listOf(ONCE_DONE to 20, BONUS_DAY_GOAL to 15),
            world.completeOk(once.id, dec(5)).map { it.kind to it.xp },
        )
    }

    @Test
    fun R9_1_insertOrder_completionThenQuestBonusThenDayBonuses() {
        val world = World()
        val main = world.main("M", listOf("A", "B"))
        world.completeOk(main.id, dec(5))
        val sunday = world.weekly("W", target = 3, created = dec(6))
        assertEquals(
            listOf(WEEKLY_DONE, BONUS_WEEKLY_GOAL, BONUS_DAY_FIRST),
            world.completeOk(sunday.id, dec(6)).map { it.kind },
        )
        val d = world.daily("D")
        world.completeOk(d.id, dec(6))
        assertEquals(
            listOf(STEP_DONE, BONUS_MAIN_CLEAR, BONUS_DAY_GOAL),
            world.completeOk(main.id, dec(6)).map { it.kind },
        )
    }

    @Test
    fun R9_1_draftFields_dateMomentStatAndStepIdHandling() {
        val world = World()
        val body = world.addStat("체력")
        val archivedStat = world.addStat("보관")
        world.stats[1] = archivedStat.copy(archived = true)
        val q = world.daily("Q", statId = body.id)
        val orphan = world.daily("orphan", statId = archivedStat.id)
        val missing = world.daily("missing", statId = 99)
        val now = seoulInstant(dec(5), LocalTime.of(21, 15, 30))
        val plan = Planner.planComplete(
            world.data, q.id, stepId = 777, today = dec(5), now = now, localTime = LocalTime.of(21, 15, 30),
        )
        val accepted = assertIs<CompletePlan.Accepted>(plan)
        assertTrue(accepted.changes.deleteIds.isEmpty())
        assertNull(accepted.completedStepId)
        assertEquals(
            XpEventDraft(dec(5), now, LocalTime.of(21, 15, 30), DAILY_DONE, q.id, null, 20, body.id),
            accepted.changes.inserts.first(),
        )
        assertTrue(accepted.changes.inserts.all { it.date == dec(5) && it.occurredAt == now })

        fun statOf(id: Long) = assertIs<CompletePlan.Accepted>(
            Planner.planComplete(world.data, id, null, dec(5), now, LocalTime.of(21, 15, 30)),
        ).changes.inserts.first().statId
        assertNull(statOf(orphan.id))
        assertNull(statOf(missing.id))
    }

    @Test
    fun R18_5_completeRejections_allSevenReasons() {
        val world = World()
        val daily = world.daily("daily")
        val weekly = world.weekly("weekly", target = 1)
        val once = world.once("once")
        val main = world.main("main", listOf("A", "B"))
        val other = world.main("other", listOf("X", "Y"))
        val archived = world.daily("archived")
        world.archive(archived.id)

        assertEquals(CompleteRejection.QUEST_NOT_FOUND, world.completeRejected(999, dec(5)))
        assertEquals(CompleteRejection.QUEST_ARCHIVED, world.completeRejected(archived.id, dec(5)))
        world.completeOk(daily.id, dec(5))
        assertEquals(CompleteRejection.ALREADY_DONE_TODAY, world.completeRejected(daily.id, dec(5)))
        world.completeOk(weekly.id, dec(4))
        assertEquals(CompleteRejection.WEEKLY_GOAL_REACHED, world.completeRejected(weekly.id, dec(5)))
        world.completeOk(once.id, dec(4))
        assertEquals(CompleteRejection.ALREADY_FINISHED, world.completeRejected(once.id, dec(5)))
        assertEquals(
            CompleteRejection.STEP_NOT_FOUND,
            world.completeRejected(main.id, dec(5), world.stepId(other.id, "X")),
        )
        val a = world.stepId(main.id, "A")
        world.completeOk(main.id, dec(5), a)
        assertEquals(CompleteRejection.STEP_ALREADY_DONE, world.completeRejected(main.id, dec(5), a))
        world.completeOk(main.id, dec(5))
        assertEquals(CompleteRejection.ALREADY_FINISHED, world.completeRejected(main.id, dec(6)))
    }

    @Test
    fun R9_1_archivedCheckComesBeforeAlreadyDone() {
        val world = World()
        val q = world.daily("Q")
        world.completeOk(q.id, dec(5))
        world.archive(q.id)
        assertEquals(CompleteRejection.QUEST_ARCHIVED, world.completeRejected(q.id, dec(5)))
    }
}
