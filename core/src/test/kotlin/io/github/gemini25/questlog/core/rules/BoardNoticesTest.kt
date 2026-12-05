package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.Difficulty.EASY
import io.github.gemini25.questlog.core.model.Difficulty.NORMAL
import io.github.gemini25.questlog.core.model.GameData
import io.github.gemini25.questlog.core.model.Stat
import io.github.gemini25.questlog.core.model.XpEventKind.DAILY_DONE
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.activeDaysLedger
import io.github.gemini25.questlog.core.testing.daysBetween
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.nov
import io.github.gemini25.questlog.core.testing.row
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class BoardNoticesTest {
    private fun ledgerOnly(vararg days: LocalDate) =
        GameData(emptyList(), emptyList(), emptyList(), activeDaysLedger(*days))

    @Test
    fun R15_comeback_shownUntilClosed_returnsForANewLastActiveDay() {
        val days = daysBetween(nov(20), nov(30)).toTypedArray()
        val data = ledgerOnly(*days)
        val card = BoardNotices.pick(data, dec(5), comebackSeenFor = null, recapSeenFor = null)
        assertEquals(
            BoardNotice.Comeback(lastActive = nov(30), lastRunLength = 11, best = 11, totalActiveDays = 11),
            card,
        )

        val comebackSeenFor = nov(30)
        assertNull(BoardNotices.pick(data, dec(6), comebackSeenFor, recapSeenFor = nov(30)))
        assertIs<BoardNotice.WeeklyRecap>(BoardNotices.pick(data, dec(6), comebackSeenFor, recapSeenFor = null))

        val later = ledgerOnly(*days, dec(6))
        val again = BoardNotices.pick(later, dec(9), comebackSeenFor, recapSeenFor = dec(7))
        assertEquals(
            BoardNotice.Comeback(lastActive = dec(6), lastRunLength = 1, best = 11, totalActiveDays = 12),
            again,
        )
    }

    @Test
    fun R15_comeback_disappearsOnFirstCompletionToday_andNeedsPastActivity() {
        val world = World()
        val q = world.daily()
        for (date in daysBetween(nov(20), nov(30))) world.completeOk(q.id, date)
        assertIs<BoardNotice.Comeback>(BoardNotices.pick(world.data, dec(5), null, null))
        world.completeOk(q.id, dec(5))
        assertIs<BoardNotice.WeeklyRecap>(BoardNotices.pick(world.data, dec(5), null, null))
        assertNull(BoardNotices.pick(world.data, dec(5), null, recapSeenFor = nov(30)))
        assertNull(BoardNotices.pick(GameData(emptyList(), emptyList(), emptyList(), emptyList()), dec(5), null, null))
        // 어제 활동했으면 스트릭이 OUT이 아니므로 복귀 카드가 없다(지난주 활동도 없어 결산도 없다).
        assertNull(BoardNotices.pick(ledgerOnly(dec(4)), dec(5), null, null))
    }

    @Test
    fun R15_weeklyRecap_lastWeekTotals_topStat_sameCardLaterInTheWeek() {
        val world = World()
        val body = world.addStat("체력", "body")
        val wisdom = world.addStat("지혜", "wisdom")
        val mind = world.addStat("마음", "mind")
        val workout = world.daily("운동", NORMAL, statId = body.id)
        val stretch = world.daily("스트레칭", EASY, statId = body.id)
        val reading = world.daily("독서", NORMAL, statId = wisdom.id)
        val meditate = world.daily("명상", NORMAL, statId = mind.id)
        val checkup = world.once("건강검진", difficulty = NORMAL, statId = body.id)
        for (date in daysBetween(nov(30), dec(2))) {
            listOf(workout, stretch, reading, meditate).forEach { world.completeOk(it.id, date) }
        }
        listOf(workout, stretch, reading, checkup).forEach { world.completeOk(it.id, dec(3)) }
        listOf(workout, reading).forEach { world.completeOk(it.id, dec(4)) }

        val expected = BoardNotice.WeeklyRecap(
            thisWeekStart = dec(7),
            activeDays = 5,
            completions = 18,
            xp = 430,
            topStat = body,
            topStatXp = 160,
        )
        // 복귀 카드는 이미 닫았다(comebackSeenFor = 12/4). 주간 결산은 닫기 전까지 그 주 내내 같다.
        assertEquals(expected, BoardNotices.pick(world.data, dec(7), comebackSeenFor = dec(4), recapSeenFor = null))
        assertEquals(expected, BoardNotices.pick(world.data, dec(9), comebackSeenFor = dec(4), recapSeenFor = nov(30)))
        assertNull(BoardNotices.pick(world.data, dec(9), comebackSeenFor = dec(4), recapSeenFor = dec(7)))
        assertNull(BoardNotices.pick(world.data, dec(14), comebackSeenFor = dec(4), recapSeenFor = null))
    }

    @Test
    fun R15_comebackTakesPriorityOverRecap() {
        val data = ledgerOnly(dec(1), dec(2))
        assertIs<BoardNotice.Comeback>(BoardNotices.pick(data, dec(9), null, null))
        val closed = BoardNotices.pick(data, dec(9), comebackSeenFor = dec(2), recapSeenFor = null)
        assertIs<BoardNotice.WeeklyRecap>(closed)
    }

    @Test
    fun R15_weeklyRecap_topStatTieBySortOrderThenId_archivedIncluded_noStatXpMeansNull() {
        val stats = listOf(
            Stat(1, "a", "stat_heart", 0, sortOrder = 2),
            Stat(2, "b", "stat_book", 1, sortOrder = 1, archived = true),
            Stat(3, "c", "stat_moon", 2, sortOrder = 1),
        )
        val ledger = listOf(
            row(1, dec(1), DAILY_DONE, xp = 30, questId = 1, statId = 1),
            row(2, dec(1), DAILY_DONE, xp = 30, questId = 2, statId = 2),
            row(3, dec(2), DAILY_DONE, xp = 30, questId = 3, statId = 3),
            row(4, dec(2), DAILY_DONE, xp = 30, questId = 4, statId = 77),
        )
        val recap = assertIs<BoardNotice.WeeklyRecap>(
            BoardNotices.pick(GameData(emptyList(), emptyList(), stats, ledger), dec(7), dec(2), null),
        )
        assertEquals(2L, recap.topStat?.id)
        assertEquals(30, recap.topStatXp)
        val noStat = listOf(row(1, dec(1), DAILY_DONE, xp = 30, questId = 1))
        val plain = assertIs<BoardNotice.WeeklyRecap>(
            BoardNotices.pick(GameData(emptyList(), emptyList(), stats, noStat), dec(7), dec(1), null),
        )
        assertNull(plain.topStat)
        assertEquals(0, plain.topStatXp)
    }
}
