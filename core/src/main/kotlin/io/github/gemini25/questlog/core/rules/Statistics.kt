package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.Stat
import io.github.gemini25.questlog.core.model.XpEvent
import java.time.LocalDate
import java.time.YearMonth

/** 기록 화면의 요약 4칸. */
data class StatsSummary(
    val currentStreak: Int,
    val bestStreak: Int,
    val totalActiveDays: Int,
    val totalCompletions: Int,
)

/** 모험 달력의 칸 하나. level = heatLevel(count). */
data class HeatDay(val date: LocalDate, val count: Int, val level: Int, val isToday: Boolean)

/** 모험 달력의 열(한 주). */
data class HeatWeek(
    val weekStart: LocalDate,
    /** 월→일 7개. today보다 뒤의 날은 null. */
    val days: List<HeatDay?>,
    /** 이 열 위에 표시할 달(1..12). 첫 열이거나 weekStart의 달이 앞 열과 다르면 그 달, 아니면 null. */
    val monthLabel: Int?,
)

/** 주간 리포트의 막대 하나. */
data class WeekReport(
    val weekStart: LocalDate,
    val totalXp: Int,
    /** statId별 합. null 키 = "능력치 없음". XP가 있는 키만 들어 있다. */
    val xpByStat: Map<Long?, Int>,
    /** 0..7. */
    val activeDays: Int,
    val isCurrent: Boolean,
)

/** 하루 기록. */
data class DayRecord(
    val date: LocalDate,
    /** 그날의 모든 행, id 오름차순. */
    val events: List<XpEvent>,
    /** C(date). */
    val completions: Int,
    val xp: Int,
)

/** 캐릭터 화면의 능력치 한 줄. */
data class StatStanding(
    val stat: Stat,
    val xp: Int,
    /** StatLeveling.progress(xp). */
    val progress: LevelProgress,
    val rank: StatRank,
    val xpThisWeek: Int,
    /** date ≤ today − 28일 인 행만으로 계산한 레벨. */
    val levelFourWeeksAgo: Int,
)

/** R13. 통계. 전부 원장과 today만으로 계산한다. */
object Statistics {
    /** 요약 4칸. totalCompletions = 원장 전체의 완료 행 수. */
    fun summary(ledger: List<XpEvent>, today: LocalDate): StatsSummary {
        val streak = Streaks.compute(ledger, today)
        return StatsSummary(
            currentStreak = streak.current,
            bestStreak = streak.best,
            totalActiveDays = streak.totalActiveDays,
            totalCompletions = LedgerQueries.completions(ledger).size,
        )
    }

    /** 달력 칸의 단계: 0 → 0 · 1~2 → 1 · 3~5 → 2 · 6 이상 → 3. */
    fun heatLevel(count: Int): Int {
        require(count >= 0) { "count must be >= 0: $count" }
        return when {
            count == 0 -> 0
            count <= 2 -> 1
            count <= 5 -> 2
            else -> 3
        }
    }

    /**
     * 모험 달력. 열 weeks개(오래된 주 → 이번 주). 맨 오른쪽 열의 weekStart = Weeks.weekStart(today).
     * weeks는 :app이 화면 폭으로 정한다(1 이상).
     * 예: today 2026-12-05(토), weeks 16 → 첫 열 8/17(월), 마지막 열 11/30, 마지막 열의 일요일(12/6)은 null. weeks 15 → 첫 열 8/24.
     */
    fun heatmap(ledger: List<XpEvent>, today: LocalDate, weeks: Int = GameRules.HEATMAP_WEEKS): List<HeatWeek> {
        require(weeks >= 1) { "weeks must be >= 1: $weeks" }
        val counts = LedgerQueries.completionCountByDate(ledger)
        val lastStart = Weeks.weekStart(today)
        var previousMonth: YearMonth? = null
        return (weeks - 1 downTo 0).map { back ->
            val weekStart = lastStart.minusWeeks(back.toLong())
            val days = (0L until 7L).map { offset ->
                val date = weekStart.plusDays(offset)
                if (date > today) {
                    null
                } else {
                    val count = counts[date] ?: 0
                    HeatDay(date = date, count = count, level = heatLevel(count), isToday = date == today)
                }
            }
            val month = YearMonth.from(weekStart)
            val label = if (month != previousMonth) weekStart.monthValue else null
            previousMonth = month
            HeatWeek(weekStart = weekStart, days = days, monthLabel = label)
        }
    }

    /**
     * 주간 리포트. weeks개(오래된 주 → 이번 주). 각 주는 weekStart ≤ date ≤ min(weekEnd, today) 인 행만 본다.
     * 예: 11/30 주에 활동일 4일, 체력 120 + 지혜 60 + 능력치 없음 55 → totalXp 235, activeDays 4.
     */
    fun weeklyReport(ledger: List<XpEvent>, today: LocalDate, weeks: Int = GameRules.REPORT_WEEKS): List<WeekReport> {
        require(weeks >= 1) { "weeks must be >= 1: $weeks" }
        val currentStart = Weeks.weekStart(today)
        return (weeks - 1 downTo 0).map { back ->
            val weekStart = currentStart.minusWeeks(back.toLong())
            val last = minOf(Weeks.weekEnd(weekStart), today)
            val rows = ledger.filter { it.date >= weekStart && it.date <= last }.sortedBy { it.id }
            val byStat = linkedMapOf<Long?, Int>()
            for (row in rows) byStat[row.statId] = (byStat[row.statId] ?: 0) + row.xp
            WeekReport(
                weekStart = weekStart,
                totalXp = rows.sumOf { it.xp },
                xpByStat = byStat,
                activeDays = LedgerQueries.activeDates(rows).size,
                isCurrent = weekStart == currentStart,
            )
        }
    }

    /** 하루 기록. */
    fun dayRecord(ledger: List<XpEvent>, date: LocalDate): DayRecord {
        val events = ledger.filter { it.date == date }.sortedBy { it.id }
        return DayRecord(
            date = date,
            events = events,
            completions = events.count { it.kind.isCompletion },
            xp = events.sumOf { it.xp },
        )
    }

    /** 최근 기록: date ≤ today 인 행을 (date 내림차순, id 내림차순)으로 offset부터 limit개. 화면의 {시:분}은 행의 localTime. */
    fun recentEvents(ledger: List<XpEvent>, today: LocalDate, limit: Int, offset: Int = 0): List<XpEvent> {
        require(limit >= 0) { "limit must be >= 0: $limit" }
        require(offset >= 0) { "offset must be >= 0: $offset" }
        return ledger.filter { it.date <= today }
            .sortedWith(compareByDescending<XpEvent> { it.date }.thenByDescending { it.id })
            .drop(offset)
            .take(limit)
    }

    /** 이번 주 능력치 XP: weekStart(today) ≤ date ≤ today 인 행의 statId별 합(null 제외). */
    fun statXpThisWeek(ledger: List<XpEvent>, today: LocalDate): Map<Long, Int> {
        val start = Weeks.weekStart(today)
        return LedgerQueries.xpByStat(ledger.filter { it.date >= start && it.date <= today })
    }

    /** date 이하의 행만으로 계산한 능력치 레벨(statId → 레벨). 행이 없는 능력치는 들어 있지 않다(레벨 1로 취급). */
    fun statLevelsAsOf(ledger: List<XpEvent>, date: LocalDate): Map<Long, Int> =
        LedgerQueries.xpByStat(ledger.filter { it.date <= date }).mapValues { StatLeveling.levelFor(it.value) }

    /** 캐릭터 화면의 능력치 목록: 활성 능력치를 (sortOrder, id) 순으로. */
    fun statStandings(stats: List<Stat>, ledger: List<XpEvent>, today: LocalDate): List<StatStanding> {
        val xpByStat = LedgerQueries.xpByStat(ledger)
        val thisWeek = statXpThisWeek(ledger, today)
        val fourWeeksAgo = statLevelsAsOf(ledger, today.minusDays(GameRules.RADAR_LOOKBACK_DAYS))
        return stats.filter { !it.archived }
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
            .map { stat ->
                val xp = xpByStat[stat.id] ?: 0
                val progress = StatLeveling.progress(xp)
                StatStanding(
                    stat = stat,
                    xp = xp,
                    progress = progress,
                    rank = StatLeveling.rank(progress.level),
                    xpThisWeek = thisWeek[stat.id] ?: 0,
                    levelFourWeeksAgo = fourWeeksAgo[stat.id] ?: 1,
                )
            }
    }

    /** 수호 문양: 활성 능력치 중 레벨이 가장 높은 것(같으면 sortOrder, id가 앞선 것). 모든 활성 능력치의 XP가 0이면 null. */
    fun guardianStat(stats: List<Stat>, ledger: List<XpEvent>): Stat? {
        val xpByStat = LedgerQueries.xpByStat(ledger)
        val active = stats.filter { !it.archived }
        if (active.all { (xpByStat[it.id] ?: 0) == 0 }) return null
        return active.minWithOrNull(
            compareByDescending<Stat> { StatLeveling.levelFor(xpByStat[it.id] ?: 0) }
                .thenBy { it.sortOrder }
                .thenBy { it.id },
        )
    }

    /** 레이더의 바깥 눈금 = max(5, 5 × ceil(maxLevel / 5)). 예: 1 → 5, 5 → 5, 6 → 10, 12 → 15. */
    fun radarScale(maxLevel: Int): Int {
        require(maxLevel >= 1) { "maxLevel must be >= 1: $maxLevel" }
        return maxOf(5, (maxLevel + 4) / 5 * 5)
    }
}
