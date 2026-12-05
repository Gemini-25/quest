package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.Stat
import io.github.gemini25.questlog.core.model.XpEvent
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_FIRST
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_GOAL
import io.github.gemini25.questlog.core.model.XpEventKind.DAILY_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.ONCE_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.WEEKLY_DONE
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.activeDaysLedger
import io.github.gemini25.questlog.core.testing.daysBetween
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.nov
import io.github.gemini25.questlog.core.testing.row
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StatisticsTest {
    private fun stat(id: Long, sortOrder: Int, archived: Boolean = false) =
        Stat(id, "s$id", "stat_heart", 0, sortOrder, archived)

    /** 11/30 주: 월·화·목·토 활동, 체력(1) 120 + 지혜(2) 60 + 능력치 없음 55 = 235. */
    private val reportWeek: List<XpEvent> = listOf(
        row(1, nov(30), DAILY_DONE, xp = 30, questId = 1, statId = 1),
        row(2, nov(30), BONUS_DAY_FIRST, xp = 10),
        row(3, dec(1), DAILY_DONE, xp = 30, questId = 1, statId = 1),
        row(4, dec(1), WEEKLY_DONE, xp = 30, questId = 2, statId = 2),
        row(5, dec(1), BONUS_DAY_FIRST, xp = 10),
        row(6, dec(3), DAILY_DONE, xp = 30, questId = 1, statId = 1),
        row(7, dec(3), WEEKLY_DONE, xp = 30, questId = 2, statId = 2),
        row(8, dec(3), BONUS_DAY_FIRST, xp = 10),
        row(9, dec(5), DAILY_DONE, xp = 30, questId = 1, statId = 1),
        row(10, dec(5), BONUS_DAY_FIRST, xp = 10),
        row(11, dec(5), ONCE_DONE, xp = 15, questId = 3),
    )

    @Test
    fun R13_heatmap_sixteenWeeksEndingThisWeek_futureCellsEmpty() {
        val map = Statistics.heatmap(activeDaysLedger(dec(5)), dec(5))
        assertEquals(16, map.size)
        assertEquals(nov(30), map.last().weekStart)
        assertEquals(LocalDate.of(2026, 8, 17), map.first().weekStart)
        assertEquals(LocalDate.of(2026, 8, 23), map.first().days.last()?.date)
        assertEquals(112, map.sumOf { it.days.size })
        assertNull(map.last().days[6])
        assertEquals(dec(5), map.last().days[5]?.date)
        assertTrue(map.last().days[5]!!.isToday)
        assertEquals(111, map.sumOf { week -> week.days.count { it != null } })
        assertEquals(1, map.flatMap { it.days }.count { it?.isToday == true })
    }

    @Test
    fun R13_heatmap_narrowScreen_15weeks_startsAug24() {
        val map = Statistics.heatmap(emptyList(), dec(5), weeks = 15)
        assertEquals(15, map.size)
        assertEquals(LocalDate.of(2026, 8, 24), map.first().weekStart)
        assertFailsWith<IllegalArgumentException> { Statistics.heatmap(emptyList(), dec(5), weeks = 0) }
        assertEquals(listOf(nov(30)), Statistics.heatmap(emptyList(), dec(5), weeks = 1).map { it.weekStart })
    }

    @Test
    fun R13_heatmap_monthLabels_onFirstColumnAndWhenMonthChanges() {
        val labels = Statistics.heatmap(emptyList(), dec(5)).map { it.weekStart to it.monthLabel }
        assertEquals(LocalDate.of(2026, 8, 17) to 8, labels[0])
        assertNull(labels[1].second)
        assertEquals(
            listOf(8, 9, 10, 11),
            labels.mapNotNull { it.second },
        )
        assertEquals(LocalDate.of(2026, 8, 31) to null, labels[2])
        assertEquals(LocalDate.of(2026, 9, 7) to 9, labels[3])
    }

    @Test
    fun R18_11_heatLevelBoundaries() {
        val expected = mapOf(0 to 0, 1 to 1, 2 to 1, 3 to 2, 5 to 2, 6 to 3, 40 to 3)
        for ((count, level) in expected) assertEquals(level, Statistics.heatLevel(count), "C=$count")
        assertFailsWith<IllegalArgumentException> { Statistics.heatLevel(-1) }
    }

    @Test
    fun R18_11_heatmapCellsCarryCompletionCountAndLevel() {
        val ledger = (1..6).flatMap { listOf(row(it.toLong(), dec(3), DAILY_DONE, questId = it.toLong())) } +
            row(20, dec(3), BONUS_DAY_FIRST) + row(21, dec(3), BONUS_DAY_GOAL, xp = 15) +
            (1..3).map { row(30L + it, dec(2), DAILY_DONE, questId = it.toLong()) } +
            row(40, dec(1), BONUS_DAY_FIRST)
        val week = Statistics.heatmap(ledger, dec(5), weeks = 1).single().days
        assertEquals(listOf(0, 0, 3, 6, 0, 0), week.take(6).map { it!!.count })
        assertEquals(listOf(0, 0, 2, 3, 0, 0), week.take(6).map { it!!.level })
    }

    @Test
    fun R13_weeklyReport_thisWeekTotalsByStatAndActiveDays() {
        val reports = Statistics.weeklyReport(reportWeek, dec(5))
        assertEquals(8, reports.size)
        val current = reports.last()
        assertEquals(nov(30), current.weekStart)
        assertTrue(current.isCurrent)
        assertEquals(235, current.totalXp)
        assertEquals(mapOf<Long?, Int>(1L to 120, 2L to 60, null to 55), current.xpByStat)
        assertEquals(4, current.activeDays)
        assertEquals(LocalDate.of(2026, 10, 12), reports.first().weekStart)
        assertTrue(reports.dropLast(1).none { it.isCurrent })
        assertTrue(reports.dropLast(1).all { it.totalXp == 0 && it.xpByStat.isEmpty() && it.activeDays == 0 })
    }

    @Test
    fun R18_11_weeklyReport_sumsMatchLedger_andExcludeFutureRows() {
        val world = World()
        val q = world.daily()
        for (date in daysBetween(nov(2), dec(5))) world.completeOk(q.id, date)
        val future = row(999, dec(6), DAILY_DONE, xp = 30, questId = 9)
        val reports = Statistics.weeklyReport(world.ledger + future, dec(5))
        assertEquals(LedgerQueries.totalXp(world.ledger), reports.sumOf { it.totalXp })
        assertEquals(LedgerQueries.activeDates(world.ledger).size, reports.sumOf { it.activeDays })
        assertEquals(listOf(0, 0, 0, 7, 7, 7, 7, 6), reports.map { it.activeDays })
        for (report in reports) assertEquals(report.totalXp, report.xpByStat.values.sum())
    }

    @Test
    fun R13_dayRecord_rowsInIdOrder_completionsAndXp() {
        val shuffled = reportWeek.shuffled(java.util.Random(7))
        val record = Statistics.dayRecord(shuffled, dec(5))
        assertEquals(listOf(9L, 10L, 11L), record.events.map { it.id })
        assertEquals(2, record.completions)
        assertEquals(55, record.xp)
        assertEquals(DayRecord(dec(4), emptyList(), 0, 0), Statistics.dayRecord(reportWeek, dec(4)))
    }

    @Test
    fun R13_recentEvents_newestFirst_pagedAndUpToToday() {
        val ledger = reportWeek + row(50, dec(6), DAILY_DONE, questId = 1)
        val firstPage = Statistics.recentEvents(ledger, dec(5), limit = 4)
        assertEquals(listOf(11L, 10L, 9L, 8L), firstPage.map { it.id })
        assertEquals(listOf(7L, 6L), Statistics.recentEvents(ledger, dec(5), limit = 2, offset = 4).map { it.id })
        assertEquals(11, Statistics.recentEvents(ledger, dec(5), limit = 100).size)
        assertEquals(50L, Statistics.recentEvents(ledger, dec(6), limit = 1).single().id)
    }

    @Test
    fun R13_summary_currentBestDaysAndCompletions() {
        val summary = Statistics.summary(reportWeek, dec(5))
        assertEquals(
            StatsSummary(currentStreak = 1, bestStreak = 2, totalActiveDays = 4, totalCompletions = 7),
            summary,
        )
    }

    @Test
    fun R13_statXpThisWeek_andRadarFourWeeksAgo() {
        val ledger = listOf(
            row(1, nov(6), DAILY_DONE, xp = 200, questId = 1, statId = 1),
            row(2, nov(7), DAILY_DONE, xp = 100, questId = 1, statId = 1),
            row(3, nov(29), DAILY_DONE, xp = 20, questId = 1, statId = 1),
            row(4, nov(30), DAILY_DONE, xp = 20, questId = 1, statId = 1),
            row(5, dec(5), DAILY_DONE, xp = 30, questId = 2, statId = 2),
            row(6, dec(5), BONUS_DAY_FIRST, xp = 10),
            row(7, dec(6), DAILY_DONE, xp = 30, questId = 2, statId = 2),
        )
        assertEquals(mapOf(1L to 20, 2L to 30), Statistics.statXpThisWeek(ledger, dec(5)))
        assertEquals(mapOf(1L to 5), Statistics.statLevelsAsOf(ledger, nov(6)))
        assertEquals(mapOf(1L to 6), Statistics.statLevelsAsOf(ledger, dec(5).minusDays(28)))
        val standings = Statistics.statStandings(
            listOf(stat(2, sortOrder = 0), stat(1, sortOrder = 1), stat(3, sortOrder = 2), stat(4, 3, archived = true)),
            ledger,
            dec(5),
        )
        assertEquals(listOf(2L, 1L, 3L), standings.map { it.stat.id })
        val body = standings[1]
        assertEquals(340, body.xp)
        assertEquals(StatLeveling.progress(340), body.progress)
        assertEquals(StatRank.SKILLED, body.rank)
        assertEquals(20, body.xpThisWeek)
        assertEquals(6, body.levelFourWeeksAgo)
        val wisdom = standings[0]
        assertEquals(60, wisdom.xp)
        assertEquals(30, wisdom.xpThisWeek)
        assertEquals(1, wisdom.levelFourWeeksAgo)
        assertEquals(StatRank.NOVICE, standings[2].rank)
        assertEquals(0, standings[2].xp)
    }

    @Test
    fun R17_archivedStat_hiddenFromStandings_xpKeptAndBackOnRestore() {
        val ledger = (0L until 17L).map {
            row(it + 1, nov(1).plusDays(it), DAILY_DONE, xp = 20, questId = 1, statId = 1)
        }
        val archived = listOf(stat(1, 0, archived = true), stat(2, 1))
        assertEquals(listOf(2L), Statistics.statStandings(archived, ledger, dec(5)).map { it.stat.id })
        assertEquals(340, LedgerQueries.xpByStat(ledger).getValue(1L))
        val restored = Statistics.statStandings(listOf(stat(1, 0), stat(2, 1)), ledger, dec(5))
        assertEquals(6, restored.first().progress.level)
    }

    @Test
    fun guardianStat_highestLevelActive_tieBySortOrder_nullWhenAllZero() {
        val stats = listOf(stat(1, sortOrder = 2), stat(2, sortOrder = 1), stat(3, sortOrder = 0, archived = true))
        assertNull(Statistics.guardianStat(stats, emptyList()))
        val onlyArchived = listOf(row(1, dec(5), DAILY_DONE, xp = 900, questId = 1, statId = 3))
        assertNull(Statistics.guardianStat(stats, onlyArchived))
        val tie = listOf(
            row(1, dec(5), DAILY_DONE, xp = 25, questId = 1, statId = 1),
            row(2, dec(5), DAILY_DONE, xp = 30, statId = 2),
        )
        assertEquals(2L, Statistics.guardianStat(stats, tie)?.id)
        val higher = tie + row(3, dec(5), DAILY_DONE, xp = 40, questId = 1, statId = 1)
        assertEquals(1L, Statistics.guardianStat(stats, higher)?.id)
    }

    @Test
    fun radarScale_examples() {
        assertEquals(5, Statistics.radarScale(1))
        assertEquals(5, Statistics.radarScale(5))
        assertEquals(10, Statistics.radarScale(6))
        assertEquals(15, Statistics.radarScale(12))
        assertEquals(15, Statistics.radarScale(15))
        assertFailsWith<IllegalArgumentException> { Statistics.radarScale(0) }
    }

    @Test
    fun R5_1_futureRows_statisticsDrawOnlyUpToToday() {
        val world = World()
        val q = world.daily()
        world.completeOk(q.id, dec(5))
        world.completeOk(q.id, dec(3))
        val heat = Statistics.heatmap(world.ledger, dec(3), weeks = 1).single().days
        assertEquals(listOf(0, 0, 0, 1), heat.take(4).map { it!!.count })
        assertTrue(heat.drop(4).all { it == null })
        assertEquals(1, Statistics.weeklyReport(world.ledger, dec(3)).last().activeDays)
        assertTrue(Statistics.recentEvents(world.ledger, dec(3), limit = 10).all { it.date <= dec(3) })
        val summary = Statistics.summary(world.ledger, dec(3))
        assertEquals(2, summary.totalActiveDays)
        assertEquals(2, summary.totalCompletions)
        assertEquals(1, summary.currentStreak)
    }
}
