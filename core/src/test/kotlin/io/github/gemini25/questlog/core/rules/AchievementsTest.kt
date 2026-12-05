package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.content.AchievementCatalog
import io.github.gemini25.questlog.core.content.AchievementMetric
import io.github.gemini25.questlog.core.model.Difficulty.EASY
import io.github.gemini25.questlog.core.model.Difficulty.HARD
import io.github.gemini25.questlog.core.model.XpEvent
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_FIRST
import io.github.gemini25.questlog.core.model.XpEventKind.DAILY_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.STEP_DONE
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.activeDaysLedger
import io.github.gemini25.questlog.core.testing.daysBetween
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.nov
import io.github.gemini25.questlog.core.testing.row
import io.github.gemini25.questlog.core.testing.seoulInstant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AchievementsTest {
    private fun progress(ledger: List<XpEvent>, id: String): AchievementProgress =
        Achievements.evaluate(ledger).single { it.def.id == id }

    private fun metric(ledger: List<XpEvent>, metric: AchievementMetric): Int =
        Achievements.metrics(ledger).getValue(metric)

    @Test
    fun R12_1_1_localTimeIsTheRecordedOne_evenAfterTimeZoneChange() {
        val world = World()
        val q = world.daily()
        world.completeOk(q.id, dec(4))
        world.complete(q.id, LocalDateTime.of(2026, 12, 5, 8, 30))
        val row = world.ledger.single { it.kind == DAILY_DONE && it.date == dec(5) }
        assertEquals(LocalTime.of(8, 30), row.localTime)
        // 같은 순간을 UTC-9에서 다시 읽으면 12/4 14:30이지만, 판정은 행의 localTime·date만 쓴다.
        assertEquals(LocalTime.of(14, 30), row.occurredAt.atZone(ZoneId.of("-09:00")).toLocalTime())
        assertEquals(0, metric(world.ledger, AchievementMetric.EARLY_DAYS))
        assertEquals(0, metric(world.ledger, AchievementMetric.LATE_SAVES))
        assertFalse(progress(world.ledger, "late_save").achieved)
    }

    @Test
    fun R12_1_1_lateFirstCompletionAfterActiveDay_isLateSave() {
        val ledger = listOf(
            row(1, dec(4), DAILY_DONE, questId = 1),
            row(2, dec(4), BONUS_DAY_FIRST),
            row(3, dec(5), DAILY_DONE, questId = 1, time = LocalTime.of(23, 10)),
            row(4, dec(5), BONUS_DAY_FIRST, time = LocalTime.of(23, 10)),
        )
        assertEquals(1, metric(ledger, AchievementMetric.LATE_SAVES))
        assertTrue(progress(ledger, "late_save").achieved)
    }

    @Test
    fun R12_1_1_earlierCompletionThatDay_meansNoLateSave_butCountsAsEarlyDay() {
        val ledger = listOf(
            row(1, dec(4), DAILY_DONE, questId = 1),
            row(2, dec(5), DAILY_DONE, questId = 2, time = LocalTime.of(23, 10)),
            row(3, dec(5), DAILY_DONE, questId = 1, time = LocalTime.of(7, 30)),
        )
        assertEquals(0, metric(ledger, AchievementMetric.LATE_SAVES))
        assertEquals(1, metric(ledger, AchievementMetric.EARLY_DAYS))
    }

    @Test
    fun R17_timeZoneChange_achievementsUseRecordedLocalTimeNotOccurredAt() {
        // 하와이에서 23:10에 탭한 행: occurredAt을 서울로 읽으면 다음 날 18:10이지만 localTime은 23:10 그대로다.
        val hawaii = ZoneId.of("Pacific/Honolulu")
        val tapped = LocalDateTime.of(2026, 12, 5, 23, 10).atZone(hawaii).toInstant()
        val late = row(3, dec(5), DAILY_DONE, questId = 1, time = LocalTime.of(23, 10)).copy(occurredAt = tapped)
        val ledger = listOf(row(1, dec(4), DAILY_DONE, questId = 1), late)
        assertEquals(LocalTime.of(18, 10), tapped.atZone(ZoneId.of("Asia/Seoul")).toLocalTime())
        assertEquals(1, metric(ledger, AchievementMetric.LATE_SAVES))
        val early = row(5, dec(6), DAILY_DONE, questId = 1, time = LocalTime.of(6, 0))
            .copy(occurredAt = seoulInstant(dec(6), LocalTime.of(23, 0)))
        assertEquals(1, metric(ledger + early, AchievementMetric.EARLY_DAYS))
    }

    @Test
    fun R12_1_firstStep_zeroRowsUnmet_oneRowMet() {
        assertEquals(0 to 1, progress(emptyList(), "first_step").let { it.current to it.target })
        assertFalse(progress(emptyList(), "first_step").achieved)
        val one = listOf(row(1, dec(5), DAILY_DONE, questId = 1), row(2, dec(5), BONUS_DAY_FIRST))
        assertTrue(progress(one, "first_step").achieved)
    }

    @Test
    fun R12_1_streak7_best6Unmet_best7Met() {
        val six = activeDaysLedger(*daysBetween(nov(30), dec(5)).toTypedArray())
        assertEquals(6 to 7, progress(six, "streak_7").let { it.current to it.target })
        assertFalse(progress(six, "streak_7").achieved)
        val seven = activeDaysLedger(*daysBetween(nov(30), dec(6)).toTypedArray())
        assertTrue(progress(seven, "streak_7").achieved)
    }

    @Test
    fun R12_1_unlockSurvivesUndo_andIsNotReportedAgain() {
        val world = World()
        val q = world.daily(difficulty = EASY)
        val inserted = world.completeOk(q.id, dec(5))
        val before = world.ledger - inserted.toSet()
        val outcome = Celebrations.outcome(before, inserted, dec(5), 1, null, emptySet())
        val unlocked = outcome.newAchievements.map { it.id }.toSet()
        assertEquals(setOf("first_step"), unlocked)

        world.undoOk(q.id, dec(5))
        assertFalse("first_step" in Achievements.achievedIds(world.ledger))
        assertEquals(emptyList(), Achievements.newlyUnlocked(world.ledger, unlocked))
        assertEquals(0, progress(world.ledger, "first_step").current)

        world.completeOk(q.id, dec(5))
        assertEquals(emptyList(), Achievements.newlyUnlocked(world.ledger, unlocked))
    }

    @Test
    fun R12_1_currentIsCappedAtTarget_andEvaluateFollowsCatalogOrder() {
        val ledger = activeDaysLedger(*daysBetween(nov(1), dec(5)).toTypedArray())
        val all = Achievements.evaluate(ledger)
        assertEquals(AchievementCatalog.all, all.map { it.def })
        assertEquals(3, all.single { it.def.id == "streak_3" }.current)
        assertEquals(35, all.single { it.def.id == "streak_100" }.current)
        assertEquals(35, metric(ledger, AchievementMetric.BEST_STREAK))
        val achieved = Achievements.achievedIds(ledger).toList()
        assertEquals(AchievementCatalog.all.map { it.id }.filter { it in achieved }, achieved)
        assertEquals(achieved, Achievements.newlyUnlocked(ledger, emptySet()).map { it.id })
        assertEquals(achieved.drop(1), Achievements.newlyUnlocked(ledger, setOf(achieved.first())).map { it.id })
    }

    @Test
    fun R12_1_metricsIgnoreQuestListAndToday_futureRowsCount() {
        val world = World()
        val q = world.daily()
        world.completeOk(q.id, dec(5))
        world.completeOk(q.id, dec(6))
        val before = Achievements.metrics(world.ledger)
        world.archive(q.id)
        world.quests.clear()
        assertEquals(before, Achievements.metrics(world.ledger))
        assertEquals(2, before.getValue(AchievementMetric.BEST_STREAK))
    }

    @Test
    fun content3_comeback_gapOfFourDaysCounts_threeDoesNot() {
        assertTrue(progress(activeDaysLedger(dec(1), dec(5)), "comeback").achieved)
        assertFalse(progress(activeDaysLedger(dec(1), dec(4)), "comeback").achieved)
    }

    @Test
    fun content3_weekendSaturdayAndSunday_countsOne() {
        assertEquals(1, metric(activeDaysLedger(dec(5), dec(6)), AchievementMetric.FULL_WEEKENDS))
        assertEquals(0, metric(activeDaysLedger(dec(6), dec(7)), AchievementMetric.FULL_WEEKENDS))
    }

    @Test
    fun content3_weekFull_sixOfSevenDays_is6of7() {
        val sixDays = activeDaysLedger(nov(30), dec(1), dec(2), dec(4), dec(5), dec(6))
        assertEquals(6 to 7, progress(sixDays, "week_full").let { it.current to it.target })
    }

    @Test
    fun content3_allTypes_dailyAndStepOnly_is2of4() {
        val ledger = listOf(
            row(1, dec(5), DAILY_DONE, questId = 1),
            row(2, dec(5), STEP_DONE, questId = 2, stepId = 1),
            row(3, dec(5), BONUS_DAY_FIRST),
        )
        assertEquals(2 to 4, progress(ledger, "all_types").let { it.current to it.target })
    }

    @Test
    fun R10_archivedStatXp_stillCountsForStatAchievements() {
        val world = World()
        val body = world.addStat("체력")
        val q = world.daily(statId = body.id)
        for (date in daysBetween(nov(1), nov(17))) {
            world.ledger += row(++world.lastEventId, date, DAILY_DONE, xp = 20, questId = q.id, statId = body.id)
            world.ledger += row(++world.lastEventId, date, BONUS_DAY_FIRST)
        }
        world.stats[0] = body.copy(archived = true)
        assertEquals(6, metric(world.ledger, AchievementMetric.TOP_STAT_LEVEL))
        assertTrue(progress(world.ledger, "stat_5").achieved)
        assertEquals(1, metric(world.ledger, AchievementMetric.STATS_AT_LEVEL_5))
    }

    @Test
    fun R12_1_topStatLevelWithoutStatRows_isOne() {
        assertEquals(1, metric(emptyList(), AchievementMetric.TOP_STAT_LEVEL))
        assertEquals(1, metric(activeDaysLedger(dec(5)), AchievementMetric.TOP_STAT_LEVEL))
        assertEquals(1, metric(emptyList(), AchievementMetric.LEVEL))
        assertEquals(0, metric(emptyList(), AchievementMetric.MAX_COMPLETIONS_IN_DAY))
        assertEquals(0, metric(emptyList(), AchievementMetric.MAX_ACTIVE_DAYS_IN_WEEK))
    }

    @Test
    fun R12_1_hardCompletionsCountRecordedXp30_notCurrentDifficulty() {
        val world = World()
        val q = world.daily(difficulty = HARD)
        world.completeOk(q.id, dec(4))
        world.update(q.id) { it.copy(difficulty = EASY) }
        world.completeOk(q.id, dec(5))
        assertEquals(1, metric(world.ledger, AchievementMetric.HARD_COMPLETIONS))
    }

    @Test
    fun R12_1_newYearCompletion() {
        val newYear = LocalDate.of(2027, 1, 1)
        val ledger = listOf(row(1, newYear, DAILY_DONE, questId = 1), row(2, newYear, BONUS_DAY_FIRST))
        assertTrue(progress(ledger, "new_year").achieved)
        assertFalse(progress(listOf(row(1, newYear.plusDays(1), DAILY_DONE, questId = 1)), "new_year").achieved)
    }
}
