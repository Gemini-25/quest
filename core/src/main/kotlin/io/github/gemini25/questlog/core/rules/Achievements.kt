package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.content.AchievementCatalog
import io.github.gemini25.questlog.core.content.AchievementDef
import io.github.gemini25.questlog.core.content.AchievementMetric
import io.github.gemini25.questlog.core.model.XpEvent
import io.github.gemini25.questlog.core.model.XpEventKind
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.temporal.ChronoUnit

/** 업적 하나의 진행도. current는 target에서 자른 측정값이다. */
data class AchievementProgress(
    val def: AchievementDef,
    /** min(측정값, target). */
    val current: Int,
    val target: Int,
) {
    val achieved: Boolean get() = current >= target
}

/** R12.1. 업적 판정. 모든 조건은 원장만의 함수다. */
object Achievements {
    private val EARLY_START: LocalTime = LocalTime.of(5, 0)
    private val EARLY_END: LocalTime = LocalTime.of(8, 0)
    private val LATE_START: LocalTime = LocalTime.of(23, 0)
    private const val COMEBACK_GAP_DAYS = 4L
    private const val LONG_RUN_DAYS = 7
    private const val STAT_LEVEL_5_XP = 200
    private const val HARD_XP = 30

    /**
     * R12.1. 모든 측정값을 원장에서 한 번에 계산한다. 퀘스트 목록·today·시간대에 의존하지 않는다(미래 행 포함).
     * EARLY_DAYS·LATE_SAVES의 현지 시각은 행의 localTime(R12.1.1). 날짜별 묶음은 항상 행의 date.
     */
    fun metrics(ledger: List<XpEvent>): Map<AchievementMetric, Int> {
        val completions = LedgerQueries.completions(ledger)
        val countByDate = LedgerQueries.completionCountByDate(ledger)
        val activeDates = countByDate.keys.sorted()
        val activeSet = countByDate.keys
        val runs = Streaks.runs(ledger)
        val statXp = LedgerQueries.xpByStat(ledger)
        fun count(kind: XpEventKind) = ledger.count { it.kind == kind }

        val values = mapOf(
            AchievementMetric.COMPLETIONS to completions.size,
            AchievementMetric.DAY_GOAL_COUNT to count(XpEventKind.BONUS_DAY_GOAL),
            AchievementMetric.WEEKLY_GOAL_COUNT to count(XpEventKind.BONUS_WEEKLY_GOAL),
            AchievementMetric.STEP_DONE_COUNT to count(XpEventKind.STEP_DONE),
            AchievementMetric.COMPLETION_KINDS to completions.map { it.kind }.distinct().size,
            AchievementMetric.BEST_STREAK to (runs.maxOfOrNull { it.length } ?: 0),
            AchievementMetric.ACTIVE_DAYS to activeDates.size,
            AchievementMetric.LEVEL to Leveling.levelFor(LedgerQueries.totalXp(ledger)),
            AchievementMetric.TOP_STAT_LEVEL to (statXp.values.maxOfOrNull { StatLeveling.levelFor(it) } ?: 1),
            AchievementMetric.STATS_AT_LEVEL_5 to statXp.values.count { it >= STAT_LEVEL_5_XP },
            AchievementMetric.DAILY_DONE_COUNT to count(XpEventKind.DAILY_DONE),
            AchievementMetric.ONCE_DONE_COUNT to count(XpEventKind.ONCE_DONE),
            AchievementMetric.MAIN_CLEAR_COUNT to count(XpEventKind.BONUS_MAIN_CLEAR),
            AchievementMetric.HARD_COMPLETIONS to completions.count { it.xp == HARD_XP },
            AchievementMetric.MAX_COMPLETIONS_IN_DAY to (countByDate.values.maxOrNull() ?: 0),
            AchievementMetric.MAX_ACTIVE_DAYS_IN_WEEK to
                (activeDates.groupingBy { Weeks.weekStart(it) }.eachCount().values.maxOrNull() ?: 0),
            AchievementMetric.FULL_WEEKENDS to activeDates.count {
                it.dayOfWeek == DayOfWeek.SATURDAY && it.plusDays(1) in activeSet
            },
            AchievementMetric.EARLY_DAYS to completions
                .filter { it.localTime >= EARLY_START && it.localTime < EARLY_END }
                .map { it.date }
                .distinct()
                .size,
            AchievementMetric.LATE_SAVES to lateSaves(completions, activeSet),
            AchievementMetric.COMEBACKS to activeDates.zipWithNext()
                .count { (previous, day) -> ChronoUnit.DAYS.between(previous, day) >= COMEBACK_GAP_DAYS },
            AchievementMetric.RUNS_OF_7 to runs.count { it.length >= LONG_RUN_DAYS },
            AchievementMetric.NEW_YEAR_COMPLETIONS to completions.count {
                it.date.month == Month.JANUARY && it.date.dayOfMonth == 1
            },
        )
        check(values.size == AchievementMetric.entries.size) { "every metric must have a value" }
        return values
    }

    /**
     * 44개의 진행도(AchievementCatalog.all의 순서).
     * 화면은 해금된 업적을 target/target으로 고정해 보여 주고 current는 미해금 칸에만 쓴다.
     */
    fun evaluate(ledger: List<XpEvent>): List<AchievementProgress> {
        val values = metrics(ledger)
        return AchievementCatalog.all.map { def ->
            val current = minOf(values.getValue(def.metric), def.target)
            AchievementProgress(def = def, current = current, target = def.target)
        }
    }

    /** 달성한 업적 id 집합(카탈로그 순서). */
    fun achievedIds(ledger: List<XpEvent>): Set<String> =
        evaluate(ledger).filter { it.achieved }.mapTo(linkedSetOf()) { it.def.id }

    /** 새 업적 = 달성했지만 unlockedIds에 없는 것(카탈로그 순서). :app이 AchievementUnlock으로 저장하고 연출을 한 번 띄운다. */
    fun newlyUnlocked(ledger: List<XpEvent>, unlockedIds: Set<String>): List<AchievementDef> =
        evaluate(ledger).filter { it.achieved && it.def.id !in unlockedIds }.map { it.def }

    /** 날짜 d의 가장 이른 완료((localTime, id) 순 첫 행)가 23:00 이후이고 d−1이 활동일인 d의 수. */
    private fun lateSaves(completions: List<XpEvent>, activeSet: Set<LocalDate>): Int =
        completions.groupBy { it.date }.count { (date, rows) ->
            val first = rows.minWithOrNull(compareBy({ it.localTime }, { it.id }))
            first != null && first.localTime >= LATE_START && date.minusDays(1) in activeSet
        }
}
