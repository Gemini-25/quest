package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_FIRST
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_GOAL
import io.github.gemini25.questlog.core.model.XpEventKind.DAILY_DONE
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.activeDaysLedger
import io.github.gemini25.questlog.core.testing.daysBetween
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.nov
import io.github.gemini25.questlog.core.testing.row
import kotlin.test.Test
import kotlin.test.assertEquals

class StreaksTest {
    private val threeDays = activeDaysLedger(nov(30), dec(1), dec(2))

    @Test
    fun R7_runEndingToday_isBurning() {
        val info = Streaks.compute(threeDays, dec(2))
        assertEquals(3, info.current)
        assertEquals(StreakState.BURNING, info.state)
        assertEquals(2, info.campfireStage)
    }

    @Test
    fun R7_runEndingYesterday_isEmber() {
        val info = Streaks.compute(threeDays, dec(3))
        assertEquals(3, info.current)
        assertEquals(StreakState.EMBER, info.state)
        assertEquals(2, info.campfireStage)
    }

    @Test
    fun R7_wholeEmptyDayPassed_isOut() {
        val info = Streaks.compute(threeDays, dec(4))
        assertEquals(0, info.current)
        assertEquals(StreakState.OUT, info.state)
        assertEquals(3, info.best)
        assertEquals(3, info.totalActiveDays)
        assertEquals(3, info.priorBest)
        assertEquals(0, info.campfireStage)
        assertEquals(dec(2), info.lastActiveDate)
    }

    @Test
    fun R7_priorBest_excludesCurrentRun() {
        val ledger = activeDaysLedger(*daysBetween(nov(23), nov(27)).toTypedArray(), dec(4), dec(5))
        val info = Streaks.compute(ledger, dec(5))
        assertEquals(2, info.current)
        assertEquals(5, info.best)
        assertEquals(7, info.totalActiveDays)
        assertEquals(5, info.priorBest)
    }

    @Test
    fun R7_priorBest_whileEmber_excludesRunEndingYesterday() {
        val ledger = activeDaysLedger(*daysBetween(nov(23), nov(27)).toTypedArray(), dec(3), dec(4))
        val info = Streaks.compute(ledger, dec(5))
        assertEquals(StreakState.EMBER, info.state)
        assertEquals(2, info.current)
        assertEquals(5, info.priorBest)
    }

    @Test
    fun R7_bonusRowsAlone_doNotMakeAnActiveDay() {
        val bonusesOnly = listOf(row(10, dec(4), BONUS_DAY_FIRST), row(11, dec(4), BONUS_DAY_GOAL, xp = 15))
        val ledger = activeDaysLedger(dec(3)) + bonusesOnly
        val info = Streaks.compute(ledger, dec(4))
        assertEquals(StreakState.EMBER, info.state)
        assertEquals(1, info.current)
        assertEquals(1, info.totalActiveDays)
        assertEquals(listOf(dec(3)), LedgerQueries.activeDates(ledger))
    }

    @Test
    fun R7_dayWithoutDailyQuests_weeklyCompletionKeepsFire() {
        val world = World()
        val weekly = world.weekly(target = 3)
        world.completeOk(weekly.id, dec(5))
        val info = Streaks.compute(world.ledger, dec(5))
        assertEquals(StreakState.BURNING, info.state)
        assertEquals(1, info.current)
    }

    @Test
    fun R7_undoingTodaysOnlyCompletion_returnsToEmberOrOut() {
        val world = World()
        val daily = world.daily()
        world.completeOk(daily.id, dec(4))
        world.completeOk(daily.id, dec(5))
        assertEquals(StreakInfoShape(2, StreakState.BURNING), shape(Streaks.compute(world.ledger, dec(5))))
        world.undoOk(daily.id, dec(5))
        assertEquals(StreakInfoShape(1, StreakState.EMBER), shape(Streaks.compute(world.ledger, dec(5))))

        val fresh = World()
        val other = fresh.daily()
        fresh.completeOk(other.id, dec(5))
        fresh.undoOk(other.id, dec(5))
        assertEquals(StreakInfoShape(0, StreakState.OUT), shape(Streaks.compute(fresh.ledger, dec(5))))
    }

    @Test
    fun R7_campfireStageTable() {
        val expected = mapOf(
            0 to 0, 1 to 1, 2 to 1, 3 to 2, 6 to 2, 7 to 3, 29 to 3, 30 to 4, 99 to 4, 100 to 5, 365 to 5,
        )
        for ((current, stage) in expected) assertEquals(stage, Streaks.campfireStage(current), "stage($current)")
    }

    @Test
    fun R18_2_emptyLedger() {
        assertEquals(
            StreakInfo(
                current = 0,
                state = StreakState.OUT,
                best = 0,
                totalActiveDays = 0,
                priorBest = 0,
                campfireStage = 0,
                lastActiveDate = null,
            ),
            Streaks.compute(emptyList(), dec(5)),
        )
        assertEquals(emptyList(), Streaks.runs(emptyList()))
    }

    @Test
    fun R18_2_futureRows_countForBestButNotForCurrent() {
        val ledger = activeDaysLedger(dec(2), dec(3), dec(5))
        val info = Streaks.compute(ledger, dec(3))
        assertEquals(2, info.current)
        assertEquals(StreakState.BURNING, info.state)
        assertEquals(2, info.best)
        assertEquals(3, info.totalActiveDays)
        assertEquals(dec(3), info.lastActiveDate)

        val extended = activeDaysLedger(dec(2), dec(3), dec(4))
        val rolledBack = Streaks.compute(extended, dec(3))
        assertEquals(2, rolledBack.current)
        assertEquals(3, rolledBack.best)
        assertEquals(0, rolledBack.priorBest)
        assertEquals(dec(3), rolledBack.lastActiveDate)
    }

    @Test
    fun R7_runsAndRunLengthEndingAt() {
        val ledger = activeDaysLedger(nov(23), nov(24), nov(26), dec(1), dec(2), dec(3))
        assertEquals(
            listOf(ActiveRun(nov(23), nov(24)), ActiveRun(nov(26), nov(26)), ActiveRun(dec(1), dec(3))),
            Streaks.runs(ledger),
        )
        assertEquals(listOf(2, 1, 3), Streaks.runs(ledger).map { it.length })
        assertEquals(2, Streaks.runLengthEndingAt(ledger, dec(2)))
        assertEquals(0, Streaks.runLengthEndingAt(ledger, nov(25)))
    }

    @Test
    fun R7_completionKindAndCountDoNotMatter() {
        val single = listOf(row(1, dec(5), DAILY_DONE, questId = 1), row(2, dec(5), BONUS_DAY_FIRST))
        val extra = listOf(row(10, dec(5), DAILY_DONE, questId = 2), row(11, dec(5), DAILY_DONE, questId = 3))
        val many = activeDaysLedger(dec(5)) + extra
        assertEquals(Streaks.compute(single, dec(5)).current, Streaks.compute(many, dec(5)).current)
    }

    private data class StreakInfoShape(val current: Int, val state: StreakState)

    private fun shape(info: StreakInfo) = StreakInfoShape(info.current, info.state)
}
