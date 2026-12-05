package io.github.gemini25.questlog.core.testing

import io.github.gemini25.questlog.core.content.AchievementMetric
import io.github.gemini25.questlog.core.content.AchievementMetric.ACTIVE_DAYS
import io.github.gemini25.questlog.core.content.AchievementMetric.BEST_STREAK
import io.github.gemini25.questlog.core.content.AchievementMetric.COMEBACKS
import io.github.gemini25.questlog.core.content.AchievementMetric.COMPLETIONS
import io.github.gemini25.questlog.core.content.AchievementMetric.COMPLETION_KINDS
import io.github.gemini25.questlog.core.content.AchievementMetric.DAILY_DONE_COUNT
import io.github.gemini25.questlog.core.content.AchievementMetric.DAY_GOAL_COUNT
import io.github.gemini25.questlog.core.content.AchievementMetric.EARLY_DAYS
import io.github.gemini25.questlog.core.content.AchievementMetric.FULL_WEEKENDS
import io.github.gemini25.questlog.core.content.AchievementMetric.HARD_COMPLETIONS
import io.github.gemini25.questlog.core.content.AchievementMetric.LATE_SAVES
import io.github.gemini25.questlog.core.content.AchievementMetric.LEVEL
import io.github.gemini25.questlog.core.content.AchievementMetric.MAIN_CLEAR_COUNT
import io.github.gemini25.questlog.core.content.AchievementMetric.MAX_ACTIVE_DAYS_IN_WEEK
import io.github.gemini25.questlog.core.content.AchievementMetric.MAX_COMPLETIONS_IN_DAY
import io.github.gemini25.questlog.core.content.AchievementMetric.NEW_YEAR_COMPLETIONS
import io.github.gemini25.questlog.core.content.AchievementMetric.ONCE_DONE_COUNT
import io.github.gemini25.questlog.core.content.AchievementMetric.RUNS_OF_7
import io.github.gemini25.questlog.core.content.AchievementMetric.STATS_AT_LEVEL_5
import io.github.gemini25.questlog.core.content.AchievementMetric.STEP_DONE_COUNT
import io.github.gemini25.questlog.core.content.AchievementMetric.TOP_STAT_LEVEL
import io.github.gemini25.questlog.core.content.AchievementMetric.WEEKLY_GOAL_COUNT
import io.github.gemini25.questlog.core.model.XpEvent
import io.github.gemini25.questlog.core.model.XpEventKind
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_FIRST
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_GOAL
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_MAIN_CLEAR
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_WEEKLY_GOAL
import io.github.gemini25.questlog.core.model.XpEventKind.DAILY_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.ONCE_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.STEP_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.WEEKLY_DONE
import io.github.gemini25.questlog.core.rules.Leveling
import io.github.gemini25.questlog.core.rules.StatLeveling
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * 업적 경계 테스트용 원장. reached = true면 측정값이 target에 막 닿은 원장, false면 바로 직전(target − 1)인 원장을 만든다.
 * "직전" 원장에는 경계 바로 바깥의 행(04:59·08:00 완료, 이어지지 않는 주말, 3일 간격 등)을 함께 넣어 판정이 그것을 세지 않는지도 본다.
 */
object ThresholdLedgers {
    /** 2025-03-03(월). 연도 경계·새해와 멀리 떨어진 기준일. */
    private val BASE: LocalDate = LocalDate.of(2025, 3, 3)

    fun build(metric: AchievementMetric, target: Int, reached: Boolean): List<XpEvent> {
        val b = Builder()
        val n = if (reached) target else target - 1
        when (metric) {
            COMPLETIONS -> {
                repeat(n) { b.add(BASE.plusDays(it / 5L), DAILY_DONE, questId = it % 5L) }
                b.add(BASE, BONUS_DAY_FIRST)
            }
            DAY_GOAL_COUNT -> repeat(n) { b.add(BASE.plusDays(it.toLong()), BONUS_DAY_GOAL, xp = 15) }
            WEEKLY_GOAL_COUNT -> repeat(n) {
                b.add(BASE.plusWeeks(it.toLong()), BONUS_WEEKLY_GOAL, xp = 15, questId = 1)
            }
            STEP_DONE_COUNT -> {
                repeat(n) { b.add(BASE, STEP_DONE, questId = 1, stepId = it + 1L) }
                b.add(BASE, DAILY_DONE, questId = 2)
            }
            COMPLETION_KINDS -> {
                listOf(DAILY_DONE, WEEKLY_DONE, ONCE_DONE, STEP_DONE).take(n).forEachIndexed { i, kind ->
                    repeat(3) { b.add(BASE.plusDays(it.toLong()), kind, questId = i + 1L, stepId = it + 1L) }
                }
                b.add(BASE, BONUS_MAIN_CLEAR, xp = 60, questId = 9)
            }
            BEST_STREAK -> {
                // 하루 띄운 같은 길이의 두 구간: 합치지 않고 가장 긴 구간만 센다.
                b.activeDays(BASE, n)
                b.activeDays(BASE.plusDays(n + 1L), n)
            }
            ACTIVE_DAYS -> {
                repeat(n) { b.add(BASE.plusDays(2L * it), DAILY_DONE, questId = 1) }
                b.add(BASE.plusDays(2L * n + 1), BONUS_DAY_FIRST)
            }
            LEVEL -> {
                val xp = Leveling.cumulativeXp(target) - if (reached) 0 else 1
                b.add(BASE, BONUS_DAY_FIRST, xp = xp)
            }
            TOP_STAT_LEVEL -> {
                val xp = StatLeveling.cumulativeXp(target) - if (reached) 0 else 1
                b.add(BASE, DAILY_DONE, xp = xp, questId = 1, statId = 1)
                b.add(BASE, DAILY_DONE, xp = StatLeveling.cumulativeXp(target - 1), questId = 2, statId = 2)
            }
            STATS_AT_LEVEL_5 -> {
                repeat(n) { b.add(BASE, DAILY_DONE, xp = 200, questId = it + 1L, statId = it + 1L) }
                b.add(BASE, DAILY_DONE, xp = 199, questId = 99, statId = 99)
            }
            DAILY_DONE_COUNT -> b.countOf(n, DAILY_DONE, other = WEEKLY_DONE)
            ONCE_DONE_COUNT -> b.countOf(n, ONCE_DONE, other = STEP_DONE)
            MAIN_CLEAR_COUNT -> {
                repeat(n) { b.add(BASE.plusDays(it.toLong()), BONUS_MAIN_CLEAR, xp = 60, questId = it + 1L) }
                b.add(BASE, BONUS_WEEKLY_GOAL, xp = 15, questId = 50)
            }
            HARD_COMPLETIONS -> {
                repeat(n) { b.add(BASE.plusDays(it.toLong()), ONCE_DONE, xp = 30, questId = it + 1L) }
                b.add(BASE, DAILY_DONE, xp = 20, questId = 500)
                b.add(BASE, BONUS_MAIN_CLEAR, xp = 30, questId = 501)
            }
            MAX_COMPLETIONS_IN_DAY -> {
                repeat(n) { b.add(BASE, DAILY_DONE, questId = it + 1L) }
                repeat(target - 1) { b.add(BASE.plusDays(1), DAILY_DONE, questId = it + 1L) }
            }
            MAX_ACTIVE_DAYS_IN_WEEK -> {
                // 직전: 화~다음 주 월의 7일 연속(어느 한 주에서도 6일).
                if (reached) b.activeDays(BASE, target) else b.activeDays(BASE.plusDays(1), target)
            }
            FULL_WEEKENDS -> {
                val firstSaturday = BASE.with(DayOfWeek.SATURDAY)
                repeat(n) { b.activeDays(firstSaturday.plusWeeks(2L * it), 2) }
                val later = firstSaturday.plusWeeks(2L * n + 2)
                b.activeDays(later, 1)
                b.activeDays(later.plusWeeks(2).minusDays(1), 2)
                b.activeDays(later.plusWeeks(4).plusDays(1), 2)
            }
            EARLY_DAYS -> {
                repeat(n) {
                    val day = BASE.plusDays(it.toLong())
                    b.add(day, DAILY_DONE, questId = 1, time = LocalTime.of(5, 0))
                    b.add(day, DAILY_DONE, questId = 2, time = LocalTime.of(7, 59))
                }
                b.add(BASE.plusDays(n + 1L), DAILY_DONE, questId = 1, time = LocalTime.of(4, 59))
                b.add(BASE.plusDays(n + 2L), DAILY_DONE, questId = 1, time = LocalTime.of(8, 0))
            }
            LATE_SAVES -> {
                val day = BASE.plusDays(1)
                b.add(BASE, DAILY_DONE, questId = 1)
                if (reached) {
                    b.add(day, DAILY_DONE, questId = 1, time = LocalTime.of(23, 0))
                } else {
                    b.add(day, DAILY_DONE, questId = 1, time = LocalTime.of(22, 59))
                    b.add(day, DAILY_DONE, questId = 2, time = LocalTime.of(23, 30))
                    b.add(day.plusDays(2), DAILY_DONE, questId = 1, time = LocalTime.of(23, 30))
                }
            }
            COMEBACKS -> {
                b.activeDays(BASE, 1)
                b.activeDays(BASE.plusDays(3), 1)
                b.activeDays(BASE.plusDays(6), 1)
                if (reached) b.activeDays(BASE.plusDays(10), 1)
            }
            RUNS_OF_7 -> {
                repeat(n) { b.activeDays(BASE.plusDays(10L * it), 7) }
                b.activeDays(BASE.plusDays(10L * n), 6)
            }
            NEW_YEAR_COMPLETIONS -> {
                val newYear = LocalDate.of(2026, 1, 1)
                repeat(n) { b.add(newYear, DAILY_DONE, questId = it + 1L) }
                b.add(newYear, BONUS_DAY_FIRST)
                b.add(newYear.minusDays(1), DAILY_DONE, questId = 1)
                b.add(newYear.plusDays(1), DAILY_DONE, questId = 1)
                b.add(LocalDate.of(2026, 2, 1), DAILY_DONE, questId = 1)
            }
        }
        return b.rows
    }

    private class Builder {
        val rows = mutableListOf<XpEvent>()

        fun add(
            date: LocalDate,
            kind: XpEventKind,
            xp: Int = 10,
            questId: Long? = null,
            stepId: Long? = null,
            statId: Long? = null,
            time: LocalTime = LocalTime.of(12, 0),
        ) {
            rows += row(rows.size + 1L, date, kind, xp, questId, stepId, statId, time)
        }

        /** start부터 연속 days일 동안 하루 완료 1행. */
        fun activeDays(start: LocalDate, days: Int) {
            repeat(days) { add(start.plusDays(it.toLong()), DAILY_DONE, questId = 1) }
        }

        /** kind 행 n개와 세지 않아야 하는 다른 완료 kind 행 몇 개. */
        fun countOf(n: Int, kind: XpEventKind, other: XpEventKind) {
            repeat(n) { add(BASE.plusDays(it.toLong()), kind, questId = 1, stepId = it + 1L) }
            repeat(3) { add(BASE.plusDays(it.toLong()), other, questId = 2, stepId = 1000L + it) }
        }
    }
}
