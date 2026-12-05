package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.Difficulty
import io.github.gemini25.questlog.core.model.GameData
import io.github.gemini25.questlog.core.model.MainQuestStep
import io.github.gemini25.questlog.core.model.Quest
import io.github.gemini25.questlog.core.model.QuestType
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_FIRST
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_GOAL
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_MAIN_CLEAR
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_WEEKLY_GOAL
import io.github.gemini25.questlog.core.model.XpEventKind.DAILY_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.ONCE_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.STEP_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.WEEKLY_DONE
import io.github.gemini25.questlog.core.rules.LedgerInvariants.Invariant
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.nov
import io.github.gemini25.questlog.core.testing.row
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WeeksAndLedgerTest {
    @Test
    fun R5_weekStartEndAndDaysLeft_examples() {
        assertEquals(nov(30), Weeks.weekStart(dec(5)))
        assertEquals(dec(6), Weeks.weekEnd(dec(5)))
        assertEquals(3, Weeks.daysLeftInWeek(dec(4)))
        assertEquals(1, Weeks.daysLeftInWeek(dec(6)))
        assertEquals(7, Weeks.daysLeftInWeek(nov(30)))
    }

    @Test
    fun R5_everyWeekday_mapsToMondayStartedWeek() {
        val days = (0L..6L).map { nov(30).plusDays(it) }
        assertEquals(listOf(7, 6, 5, 4, 3, 2, 1), days.map { Weeks.daysLeftInWeek(it) })
        assertTrue(days.all { Weeks.weekStart(it) == nov(30) && Weeks.weekEnd(it) == dec(6) })
        assertTrue(Weeks.isSameWeek(nov(30), dec(6)))
        assertFalse(Weeks.isSameWeek(dec(6), dec(7)))
        assertEquals(dec(7), Weeks.weekStart(dec(13)))
    }

    @Test
    fun R1_2_completionCountAndDayXp_example() {
        val ledger = listOf(
            row(1, dec(5), DAILY_DONE, xp = 10, questId = 1),
            row(2, dec(5), WEEKLY_DONE, xp = 20, questId = 2),
            row(3, dec(5), BONUS_DAY_FIRST, xp = 10),
        )
        assertEquals(2, LedgerQueries.completionCount(ledger, dec(5)))
        assertEquals(40, LedgerQueries.xpOn(ledger, dec(5)))
        assertEquals(listOf(dec(5)), LedgerQueries.activeDates(ledger))
        assertFalse(LedgerQueries.completionCount(ledger, dec(5)) >= GameRules.DAY_GOAL_COUNT)
    }

    @Test
    fun R1_2_totalXpAndStatXp_sumRowsAndSkipNullStats() {
        val ledger = listOf(
            row(1, dec(4), DAILY_DONE, xp = 20, questId = 1, statId = 7),
            row(2, dec(4), BONUS_DAY_FIRST, xp = 10),
            row(3, dec(5), ONCE_DONE, xp = 30, questId = 2, statId = 8),
            row(4, dec(5), BONUS_DAY_FIRST, xp = 10),
            row(5, dec(5), DAILY_DONE, xp = 20, questId = 1, statId = 7),
        )
        assertEquals(90, LedgerQueries.totalXp(ledger))
        assertEquals(mapOf(7L to 40, 8L to 30), LedgerQueries.xpByStat(ledger))
        assertTrue(LedgerQueries.xpByStat(ledger).values.sum() <= LedgerQueries.totalXp(ledger))
        assertEquals(mapOf(dec(4) to 1, dec(5) to 2), LedgerQueries.completionCountByDate(ledger))
        assertEquals(listOf(1L, 3L, 5L), LedgerQueries.completions(ledger).map { it.id })
        assertTrue(LedgerQueries.hasQuestRows(ledger, 2))
        assertFalse(LedgerQueries.hasQuestRows(ledger, 3))
        assertTrue(LedgerQueries.hasStatRows(ledger, 8))
        assertFalse(LedgerQueries.hasStatRows(ledger, 9))
    }

    @Test
    fun R1_ledgerQueries_doNotDependOnListOrder() {
        val ledger = (1L..30L).map { id ->
            val kind = if (id % 4 == 0L) BONUS_DAY_FIRST else DAILY_DONE
            row(id, nov(20).plusDays(id % 9), kind, xp = id.toInt(), questId = id % 3, statId = id % 2)
        }
        val shuffled = ledger.shuffled(Random(7))
        assertEquals(LedgerQueries.activeDates(ledger), LedgerQueries.activeDates(shuffled))
        assertEquals(LedgerQueries.completionCountByDate(ledger), LedgerQueries.completionCountByDate(shuffled))
        assertEquals(LedgerQueries.xpByStat(ledger), LedgerQueries.xpByStat(shuffled))
        assertEquals(Streaks.compute(ledger, dec(1)), Streaks.compute(shuffled, dec(1)))
    }

    @Test
    fun R1_1_uniquenessKeys() {
        assertEquals("DAILY_DONE|1|2026-12-05", LedgerInvariants.uniquenessKey(row(1, dec(5), DAILY_DONE, questId = 1)))
        assertEquals(
            "WEEKLY_DONE|2|2026-12-05",
            LedgerInvariants.uniquenessKey(row(1, dec(5), WEEKLY_DONE, questId = 2)),
        )
        assertEquals("ONCE_DONE|3", LedgerInvariants.uniquenessKey(row(1, dec(5), ONCE_DONE, questId = 3)))
        assertEquals("STEP_DONE|9", LedgerInvariants.uniquenessKey(row(1, dec(5), STEP_DONE, questId = 4, stepId = 9)))
        assertEquals("BONUS_DAY_FIRST|2026-12-05", LedgerInvariants.uniquenessKey(row(1, dec(5), BONUS_DAY_FIRST)))
        assertEquals("BONUS_DAY_GOAL|2026-12-05", LedgerInvariants.uniquenessKey(row(1, dec(5), BONUS_DAY_GOAL)))
        assertEquals(
            "BONUS_WEEKLY_GOAL|2|2026-11-30",
            LedgerInvariants.uniquenessKey(row(1, dec(5), BONUS_WEEKLY_GOAL, questId = 2)),
        )
        assertEquals(
            "BONUS_MAIN_CLEAR|4",
            LedgerInvariants.uniquenessKey(row(1, dec(5), BONUS_MAIN_CLEAR, questId = 4)),
        )
    }

    @Test
    fun R9_3_violations_emptyForConsistentData() {
        val main = mainQuest(id = 4)
        val steps = listOf(MainQuestStep(41, 4, "A", 0), MainQuestStep(42, 4, "B", 1))
        val ledger = listOf(
            row(1, dec(5), STEP_DONE, questId = 4, stepId = 41),
            row(2, dec(5), BONUS_DAY_FIRST),
            row(3, dec(5), STEP_DONE, questId = 4, stepId = 42),
            row(4, dec(5), BONUS_MAIN_CLEAR, xp = 40, questId = 4),
            row(5, dec(5), DAILY_DONE, questId = 1),
            row(6, dec(5), BONUS_DAY_GOAL, xp = 15),
        )
        assertEquals(emptyList(), LedgerInvariants.violations(GameData(listOf(main), steps, emptyList(), ledger)))
        assertEquals(
            emptyList(),
            LedgerInvariants.violations(GameData(emptyList(), emptyList(), emptyList(), emptyList())),
        )
    }

    @Test
    fun R9_3_violations_detectEachInvariant() {
        val missingFirst = listOf(row(1, dec(5), DAILY_DONE, questId = 1))
        assertEquals(
            listOf(Invariant.I1_DAY_BONUS),
            invariantsOf(GameData(emptyList(), emptyList(), emptyList(), missingFirst)),
        )

        val goalTooEarly = listOf(
            row(1, dec(5), DAILY_DONE, questId = 1),
            row(2, dec(5), BONUS_DAY_FIRST),
            row(3, dec(5), BONUS_DAY_GOAL),
        )
        assertEquals(
            listOf(Invariant.I1_DAY_BONUS),
            invariantsOf(GameData(emptyList(), emptyList(), emptyList(), goalTooEarly)),
        )

        val duplicate = listOf(
            row(1, dec(5), DAILY_DONE, questId = 1),
            row(2, dec(5), DAILY_DONE, questId = 1),
            row(3, dec(5), BONUS_DAY_FIRST),
        )
        assertEquals(
            listOf(Invariant.I2_UNIQUENESS),
            invariantsOf(GameData(emptyList(), emptyList(), emptyList(), duplicate)),
        )

        val orphanWeekly = listOf(
            row(1, dec(4), WEEKLY_DONE, questId = 2),
            row(2, dec(4), BONUS_DAY_FIRST),
            row(3, dec(5), BONUS_WEEKLY_GOAL, questId = 2),
        )
        assertEquals(
            listOf(Invariant.I3_QUEST_BONUS_HAS_COMPLETION),
            invariantsOf(GameData(emptyList(), emptyList(), emptyList(), orphanWeekly)),
        )

        val main = mainQuest(id = 4)
        val steps = listOf(MainQuestStep(41, 4, "A", 0), MainQuestStep(42, 4, "B", 1))
        val clearedTooEarly = listOf(
            row(1, dec(5), STEP_DONE, questId = 4, stepId = 41),
            row(2, dec(5), BONUS_DAY_FIRST),
            row(3, dec(5), BONUS_MAIN_CLEAR, questId = 4),
        )
        assertEquals(
            listOf(Invariant.I6_MAIN_CLEAR),
            invariantsOf(GameData(listOf(main), steps, emptyList(), clearedTooEarly)),
        )

        val allDoneNoBonus = listOf(
            row(1, dec(5), STEP_DONE, questId = 4, stepId = 41),
            row(2, dec(5), BONUS_DAY_FIRST),
            row(3, dec(5), STEP_DONE, questId = 4, stepId = 42),
        )
        assertEquals(
            listOf(Invariant.I6_MAIN_CLEAR),
            invariantsOf(GameData(listOf(main), steps, emptyList(), allDoneNoBonus)),
        )
    }

    private fun invariantsOf(data: GameData) = LedgerInvariants.violations(data).map { it.invariant }

    private fun mainQuest(id: Long) =
        Quest(id, "메인", type = QuestType.MAIN, difficulty = Difficulty.NORMAL, createdDate = nov(23))
}
