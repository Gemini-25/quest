package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.content.AchievementCatalog
import io.github.gemini25.questlog.core.model.Difficulty.EASY
import io.github.gemini25.questlog.core.model.Difficulty.HARD
import io.github.gemini25.questlog.core.model.Difficulty.NORMAL
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_FIRST
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_GOAL
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_MAIN_CLEAR
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_WEEKLY_GOAL
import io.github.gemini25.questlog.core.model.XpEventKind.DAILY_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.STEP_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.WEEKLY_DONE
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.daysBetween
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.nov
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CelebrationsTest {
    /**
     * :app의 완료 탭처럼 직전 원장을 잡아 두고 완료한 뒤 사건을 판정한다.
     * unlockedIds를 주지 않으면 직전까지 달성한 업적이 모두 저장돼 있다고 본다(앱 시작·완료마다 저장하므로).
     */
    private fun World.completeAndJudge(
        questId: Long,
        date: LocalDate,
        celebratedLevel: Int = 1,
        recordCelebratedOn: LocalDate? = null,
        unlockedIds: Set<String>? = null,
        stepId: Long? = null,
    ): CompletionOutcome {
        val before = ledger.toList()
        val unlocked = unlockedIds ?: Achievements.achievedIds(before)
        val inserted = completeOk(questId, date, stepId)
        return Celebrations.outcome(before, inserted, date, celebratedLevel, recordCelebratedOn, unlocked)
    }

    private fun World.totalXp() = LedgerQueries.totalXp(ledger)

    /** 12/1~12/4 보통 일일 A(하루 30 XP) + 12/5 쉬움 일일 E(20 XP) = 140 XP(Lv.4), 12/5는 이미 첫 완료가 있다. */
    private fun worldAt140(): Triple<World, Long, Long> {
        val world = World()
        val a = world.daily("A", NORMAL)
        val e = world.daily("E", EASY)
        for (date in daysBetween(dec(1), dec(4))) world.completeOk(a.id, date)
        world.completeOk(e.id, dec(5))
        assertEquals(140, world.totalXp())
        return Triple(world, a.id, e.id)
    }

    @Test
    fun R14_levelUpWithStageAndTitle_thenUndoAndRedoDoesNotRepeat() {
        val (world, a, _) = worldAt140()
        val outcome = world.completeAndJudge(a, dec(5), celebratedLevel = 4)
        assertEquals(160, world.totalXp())
        assertEquals(4 to 5, outcome.levelBefore to outcome.levelAfter)
        val levelUp = assertNotNull(outcome.levelUp)
        assertEquals(4 to 5, levelUp.fromLevel to levelUp.toLevel)
        assertEquals(2, levelUp.stageChange?.stage)
        assertEquals("견습", levelUp.titleChange)
        val celebratedLevel = levelUp.toLevel

        world.undoOk(a, dec(5))
        assertEquals(140, world.totalXp())
        val again = world.completeAndJudge(a, dec(5), celebratedLevel = celebratedLevel)
        assertEquals(4 to 5, again.levelBefore to again.levelAfter)
        assertNull(again.levelUp)
    }

    @Test
    fun R14_previousLevelIsCelebratedLevel_noStageChangeBetween5And6() {
        val world = World()
        val main = world.main(stepTitles = listOf("A", "B", "C"), difficulty = HARD)
        val e = world.daily("E", EASY)
        world.completeOk(main.id, dec(1))
        world.completeOk(main.id, dec(2))
        for (date in daysBetween(dec(3), dec(5))) world.completeOk(e.id, date)
        assertEquals(140, world.totalXp())
        val outcome = world.completeAndJudge(main.id, dec(5), celebratedLevel = 5)
        assertEquals(260, world.totalXp())
        assertEquals(4 to 6, outcome.levelBefore to outcome.levelAfter)
        val levelUp = assertNotNull(outcome.levelUp)
        assertEquals(5 to 6, levelUp.fromLevel to levelUp.toLevel)
        assertNull(levelUp.stageChange)
        assertNull(levelUp.titleChange)
        assertEquals(listOf("발걸음이 한결 가벼워졌다."), levelUp.messageLines)
    }

    @Test
    fun R14_recordBroken_onceADay_notOnTheNextDay() {
        val world = World()
        val q = world.daily(difficulty = EASY)
        for (date in daysBetween(nov(23), nov(27)) + daysBetween(nov(30), dec(4))) world.completeOk(q.id, date)
        val first = world.completeAndJudge(q.id, dec(5))
        assertTrue(first.streakExtended)
        assertEquals(6, first.streakAfter.current)
        assertEquals(5, first.streakAfter.priorBest)
        assertTrue(first.recordBroken)
        val recordCelebratedOn = dec(5)

        world.undoOk(q.id, dec(5))
        val redo = world.completeAndJudge(q.id, dec(5), recordCelebratedOn = recordCelebratedOn)
        assertTrue(redo.streakExtended)
        assertTrue(Celebrations.isRecord(redo.streakAfter, dec(5), null))
        assertFalse(redo.recordBroken)

        val nextDay = world.completeAndJudge(q.id, dec(6), recordCelebratedOn = recordCelebratedOn)
        assertEquals(7, nextDay.streakAfter.current)
        assertFalse(nextDay.recordBroken)
    }

    @Test
    fun R14_revalidate_undoDuringWait_dropsLevelUpAndMainClear() {
        val (world, a, _) = worldAt140()
        val outcome = world.completeAndJudge(a, dec(5), celebratedLevel = 4)
        val pending = PendingCelebrations().plus(outcome)
        assertTrue(pending.levelUp)
        world.undoOk(a, dec(5))
        val queue = Celebrations.revalidate(pending, world.data, dec(5), celebratedLevel = 4, recordCelebratedOn = null)
        assertNull(queue.levelUp)
        assertNull(queue.record)
        assertEquals(listOf("level_5"), pending.achievements.map { it.id })
        assertEquals(pending.achievements, queue.achievements)

        val mainWorld = World()
        val m = mainWorld.main(stepTitles = listOf("A", "B"), difficulty = NORMAL)
        mainWorld.completeOk(m.id, dec(5))
        val clear = mainWorld.completeAndJudge(m.id, dec(5))
        assertTrue(clear.mainCleared)
        val clearPending = PendingCelebrations().plus(clear)
        assertEquals(listOf(m.id), clearPending.mainClearQuestIds)
        val beforeUndo = Celebrations.revalidate(clearPending, mainWorld.data, dec(5), 1, null)
        assertEquals(listOf(m.id), beforeUndo.mainClearQuestIds)
        mainWorld.undoOk(m.id, dec(5))
        val afterUndo = Celebrations.revalidate(clearPending, mainWorld.data, dec(5), 1, null)
        assertEquals(emptyList(), afterUndo.mainClearQuestIds)
    }

    @Test
    fun R14_xpLines_inInsertionOrder_andEventFlags() {
        val world = World()
        val body = world.addStat("체력")
        val d1 = world.daily("D1", EASY)
        val d2 = world.daily("D2", EASY)
        val w = world.weekly(target = 1, difficulty = NORMAL, statId = body.id)
        world.completeOk(d1.id, dec(5))
        world.completeOk(d2.id, dec(5))
        val outcome = world.completeAndJudge(w.id, dec(5))
        assertEquals(
            listOf(XpLine(WEEKLY_DONE, 20), XpLine(BONUS_WEEKLY_GOAL, 5), XpLine(BONUS_DAY_GOAL, 15)),
            outcome.xpLines,
        )
        assertEquals(40, outcome.totalGained)
        assertTrue(outcome.weeklyGoalReached)
        assertTrue(outcome.dayGoalReached)
        assertFalse(outcome.streakExtended)
        assertFalse(outcome.mainCleared)
        assertNull(outcome.mainClearQuestId)
        assertEquals(StatLevelUp(body.id, fromLevel = 1, toLevel = 2), outcome.statLevelUp)
    }

    @Test
    fun R14_xpLinesFollowIds_evenIfInsertedListIsShuffled() {
        val world = World()
        val q = world.daily(difficulty = EASY)
        val before = world.ledger.toList()
        val inserted = world.completeOk(q.id, dec(5))
        val outcome = Celebrations.outcome(before, inserted.reversed(), dec(5), 1, null, emptySet())
        assertEquals(listOf(XpLine(DAILY_DONE, 10), XpLine(BONUS_DAY_FIRST, 10)), outcome.xpLines)
        assertTrue(outcome.streakExtended)
        assertEquals(1, outcome.streakAfter.current)
        assertEquals(1 to 2, outcome.levelBefore to outcome.levelAfter)
        assertEquals(listOf("first_step"), outcome.newAchievements.map { it.id })
        assertNull(outcome.statLevelUp)
    }

    @Test
    fun R14_mainClear_flagsQuestAndLines() {
        val world = World()
        val m = world.main(stepTitles = listOf("A", "B", "C"), difficulty = NORMAL)
        world.completeOk(m.id, dec(1))
        world.completeOk(m.id, dec(3))
        val outcome = world.completeAndJudge(m.id, dec(5))
        assertEquals(
            listOf(XpLine(STEP_DONE, 20), XpLine(BONUS_MAIN_CLEAR, 60), XpLine(BONUS_DAY_FIRST, 10)),
            outcome.xpLines,
        )
        assertTrue(outcome.mainCleared)
        assertEquals(m.id, outcome.mainClearQuestId)
        assertEquals(listOf("level_5", "main_clear_1"), outcome.newAchievements.map { it.id })
    }

    /** mainClearQuestId는 스펙 밖 필드라 mainCleared와 어긋나지 않는지, plus가 완수 순서대로 모으는지 직접 확인한다. */
    @Test
    fun R14_mainClearQuestId_followsMainCleared_andPlusKeepsClearOrder() {
        val world = World()
        val m1 = world.main("M1", stepTitles = listOf("A", "B"), difficulty = EASY)
        val m2 = world.main("M2", stepTitles = listOf("A", "B"), difficulty = EASY)
        val d = world.daily(difficulty = EASY)
        world.completeOk(m1.id, dec(4))
        world.completeOk(m2.id, dec(4))
        val daily = world.completeAndJudge(d.id, dec(5))
        val second = world.completeAndJudge(m2.id, dec(5))
        val first = world.completeAndJudge(m1.id, dec(5))
        assertFalse(daily.mainCleared)
        assertNull(daily.mainClearQuestId)
        assertEquals(true to m2.id, second.mainCleared to second.mainClearQuestId)
        assertEquals(true to m1.id, first.mainCleared to first.mainClearQuestId)
        val pending = listOf(daily, second, first, second).fold(PendingCelebrations()) { acc, o -> acc.plus(o) }
        assertEquals(listOf(m2.id, m1.id), pending.mainClearQuestIds)
        assertFailsWith<IllegalArgumentException> { second.copy(mainCleared = false) }
    }

    @Test
    fun R14_statLevelUp_onlyForCompletionRowStat() {
        val world = World()
        val body = world.addStat("체력")
        val q = world.daily(difficulty = NORMAL, statId = body.id)
        val first = world.completeAndJudge(q.id, dec(4))
        assertEquals(StatLevelUp(body.id, 1, 2), first.statLevelUp)
        val second = world.completeAndJudge(q.id, dec(5))
        assertNull(second.statLevelUp)
        val third = world.completeAndJudge(q.id, dec(6))
        assertEquals(StatLevelUp(body.id, 2, 3), third.statLevelUp)
    }

    @Test
    fun R14_levelUpBelowCelebratedLevel_isSilent_multiLevelJumpIsOneEvent() {
        val (world, a, _) = worldAt140()
        assertNull(world.completeAndJudge(a, dec(5), celebratedLevel = 7).levelUp)
        val event = Celebrations.levelUpEvent(5, 8)
        assertEquals(listOf("단숨에 3계단을 올랐다."), event.messageLines)
        assertNull(event.stageChange)
    }

    @Test
    fun R14_levelUpEvent_examples() {
        assertEquals(
            LevelUpEvent(5, 6, stageChange = null, titleChange = null, messageLines = listOf("발걸음이 한결 가벼워졌다.")),
            Celebrations.levelUpEvent(5, 6),
        )
        val four = Celebrations.levelUpEvent(4, 5)
        assertEquals("견습 모험가", four.stageChange?.name)
        assertEquals("견습", four.titleChange)
        assertEquals(listOf("모습이 달라졌다: 「견습 모험가」", "배낭을 메고 지팡이를 쥐었다.", "새 칭호: 「견습」"), four.messageLines)
        val missed = Celebrations.levelUpEvent(9, 25)
        assertEquals(5, missed.stageChange?.stage)
        assertEquals("이름난", missed.titleChange)
        assertEquals(
            listOf("모습이 달라졌다: 「노련한 탐험가」", "흉갑과 방패를 갖추었다. 이제 노련한 티가 난다.", "새 칭호: 「이름난」"),
            missed.messageLines,
        )
        val titleOnly = Celebrations.levelUpEvent(24, 25)
        assertNull(titleOnly.stageChange)
        assertEquals(listOf("어제의 나보다 조금 더 멀리 왔다.", "새 칭호: 「이름난」"), titleOnly.messageLines)
        assertFailsWith<IllegalArgumentException> { Celebrations.levelUpEvent(5, 5) }
    }

    @Test
    fun R14_isRecord_conditions() {
        fun streak(state: StreakState, current: Int, priorBest: Int) =
            StreakInfo(
                current, state, maxOf(current, priorBest), current + priorBest, priorBest,
                Streaks.campfireStage(current), dec(5),
            )
        assertTrue(Celebrations.isRecord(streak(StreakState.BURNING, 4, 3), dec(5), null))
        assertFalse(Celebrations.isRecord(streak(StreakState.BURNING, 3, 2), dec(5), null))
        assertFalse(Celebrations.isRecord(streak(StreakState.BURNING, 5, 3), dec(5), null))
        assertFalse(Celebrations.isRecord(streak(StreakState.EMBER, 4, 3), dec(5), null))
        assertFalse(Celebrations.isRecord(streak(StreakState.BURNING, 4, 3), dec(5), dec(5)))
        assertTrue(Celebrations.isRecord(streak(StreakState.BURNING, 4, 3), dec(5), dec(4)))
    }

    @Test
    fun R14_pending_accumulatesWithoutDuplicates_andRevalidateKeepsAchievements() {
        val world = World()
        val m = world.main(stepTitles = listOf("A", "B"), difficulty = EASY)
        val d = world.daily(difficulty = EASY)
        val o1 = world.completeAndJudge(m.id, dec(5))
        val unlocked = o1.newAchievements.map { it.id }.toSet()
        val o2 = world.completeAndJudge(m.id, dec(5), unlockedIds = unlocked)
        val unlocked2 = unlocked + o2.newAchievements.map { it.id }
        world.undoOk(m.id, dec(5))
        val o3 = world.completeAndJudge(m.id, dec(5), unlockedIds = unlocked2)
        val o4 = world.completeAndJudge(d.id, dec(5), unlockedIds = unlocked2)
        val pending = listOf(o1, o2, o3, o4).fold(PendingCelebrations()) { acc, o -> acc.plus(o) }
        assertEquals(listOf(m.id), pending.mainClearQuestIds)
        val expected = AchievementCatalog.all.filter { it.id in unlocked2 + o4.newAchievements.map { a -> a.id } }
        assertEquals(expected, pending.achievements)
        assertEquals(pending.achievements.distinct(), pending.achievements)
        world.undoOk(d.id, dec(5))
        world.undoOk(m.id, dec(5))
        val queue =
            Celebrations.revalidate(pending, world.data, dec(5), celebratedLevel = 99, recordCelebratedOn = null)
        assertEquals(emptyList(), queue.mainClearQuestIds)
        assertEquals(pending.achievements, queue.achievements)
        assertFalse(queue.isEmpty)
    }

    @Test
    fun R14_revalidate_recordBanner_onlyWhileConditionHolds() {
        val world = World()
        val q = world.daily(difficulty = EASY)
        for (date in daysBetween(nov(23), nov(27)) + daysBetween(nov(30), dec(4))) world.completeOk(q.id, date)
        val pending = PendingCelebrations().plus(world.completeAndJudge(q.id, dec(5)))
        assertTrue(pending.recordBroken)
        val shown = Celebrations.revalidate(pending, world.data, dec(5), 99, recordCelebratedOn = null)
        assertEquals(6, shown.record?.current)
        assertNull(Celebrations.revalidate(pending, world.data, dec(5), 99, recordCelebratedOn = dec(5)).record)
        world.undoOk(q.id, dec(5))
        assertNull(Celebrations.revalidate(pending, world.data, dec(5), 99, recordCelebratedOn = null).record)
    }

    @Test
    fun R17_undoLowersLevelSilently_unlockKept_noRepeatOnRegain() {
        val (world, a, _) = worldAt140()
        val outcome = world.completeAndJudge(a, dec(5), celebratedLevel = 4)
        assertEquals(listOf("level_5"), outcome.newAchievements.map { it.id })
        val unlocked = Achievements.achievedIds(world.ledger)
        world.undoOk(a, dec(5))
        assertEquals(4, Leveling.levelFor(world.totalXp()))
        assertEquals(1, Avatars.stageFor(4).stage)
        assertFalse("level_5" in Achievements.achievedIds(world.ledger))
        val regain = world.completeAndJudge(a, dec(5), celebratedLevel = 5, unlockedIds = unlocked)
        assertNull(regain.levelUp)
        assertEquals(emptyList(), regain.newAchievements)
    }
}
