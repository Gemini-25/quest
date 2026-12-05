package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_FIRST
import io.github.gemini25.questlog.core.testing.activeDaysLedger
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.row
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TitlesAndAvatarsTest {
    @Test
    fun R12_2_autoAtLevel7_isApprentice() {
        val title = Titles.resolve(Titles.AUTO, 7, emptySet())
        assertEquals("견습 모험가", Titles.display(title, "모험가"))
    }

    @Test
    fun R12_2_selectedUnlockedAchievementTitle() {
        val title = Titles.resolve("streak_7", 7, setOf("streak_7"))
        assertEquals("불씨지기 모험가", Titles.display(title, "모험가"))
    }

    @Test
    fun R12_2_selectedButNotUnlocked_fallsBackToLevelTitle() {
        assertEquals("견습", Titles.resolve("streak_7", 7, emptySet()))
        assertEquals("풋내기", Titles.resolve("level_5", 1, setOf("level_5")))
        assertEquals("전설의", Titles.resolve("nonexistent", 73, setOf("nonexistent")))
    }

    @Test
    fun R12_2_levelTitles_elevenBandsAtBoundaries() {
        val expected = mapOf(
            1 to "풋내기", 4 to "풋내기", 5 to "견습", 9 to "견습", 10 to "어엿한", 14 to "어엿한", 15 to "믿음직한",
            19 to "믿음직한", 20 to "노련한", 24 to "노련한", 25 to "이름난", 29 to "이름난", 30 to "빛나는", 34 to "빛나는",
            35 to "별을 좇는", 39 to "별을 좇는", 40 to "영웅이라 불리는", 44 to "영웅이라 불리는", 45 to "전설에 다가선",
            49 to "전설에 다가선", 50 to "전설의", 120 to "전설의",
        )
        for ((level, title) in expected) {
            assertEquals(title, Titles.resolve(Titles.AUTO, level, emptySet()), "Lv.$level")
        }
    }

    @Test
    fun R12_2_options_autoFirstThenNineteenTitledInCatalogOrder() {
        val options = Titles.options(12, setOf("done_50", "streak_3", "streak_7"))
        assertEquals(20, options.size)
        assertEquals(TitleOption("auto", "어엿한", unlocked = true, achievementName = null), options.first())
        assertEquals(TitleOption("done_50", "게시판 단골", unlocked = true, achievementName = "단골 모험가"), options[1])
        assertEquals(TitleOption("done_100", "약속을 지키는", unlocked = false, achievementName = "백 번의 약속"), options[2])
        val unlockedKeys = options.filter { it.unlocked && it.key != Titles.AUTO }.map { it.key }
        assertEquals(listOf("done_50", "streak_7"), unlockedKeys)
        assertEquals("streak_again", options.last().key)
    }

    @Test
    fun R12_3_avatarStageExamples() {
        assertEquals(1, Avatars.stageFor(4).stage)
        assertEquals(2, Avatars.stageFor(5).stage)
        assertEquals(5, Avatars.stageFor(29).stage)
        assertEquals(6, Avatars.stageFor(30).stage)
        assertEquals(8, Avatars.stageFor(73).stage)
    }

    @Test
    fun R12_3_nextStageHint_level7_nextAtLevel10() {
        assertEquals(10, Avatars.nextStage(7)?.minLevel)
        assertEquals(3, Avatars.nextStage(7)?.stage)
        assertEquals(50, Avatars.nextStage(49)?.minLevel)
        assertNull(Avatars.nextStage(50))
    }

    @Test
    fun R18_10_avatarStageBoundaries_eight() {
        val bounds = listOf(1 to 1, 5 to 2, 10 to 3, 15 to 4, 20 to 5, 30 to 6, 40 to 7, 50 to 8)
        for ((minLevel, stage) in bounds) {
            assertEquals(stage, Avatars.stageFor(minLevel).stage, "Lv.$minLevel")
            if (minLevel > 1) assertEquals(stage - 1, Avatars.stageFor(minLevel - 1).stage, "Lv.${minLevel - 1}")
        }
        assertFailsWith<IllegalArgumentException> { Avatars.stageFor(0) }
    }

    @Test
    fun player_status_combinesLevelTitleAvatarAndStreak() {
        val ledger = activeDaysLedger(dec(4), dec(5)) + row(10, dec(5), BONUS_DAY_FIRST, xp = 100)
        val status = Player.status(ledger, dec(5), "streak_7", emptySet())
        assertEquals(140, status.totalXp)
        assertEquals(LevelProgress(level = 4, xpIntoLevel = 48, xpForNext = 54, totalXp = 140), status.level)
        assertEquals("풋내기", status.title)
        assertEquals("풋내기", status.levelTitle)
        assertEquals(1, status.avatarStage.stage)
        assertEquals(5, status.nextAvatarStage?.minLevel)
        assertEquals(2, status.streak.current)
        assertEquals(StreakState.BURNING, status.streak.state)
        val chosen = Player.status(ledger, dec(5), "streak_7", setOf("streak_7"))
        assertEquals("불씨지기", chosen.title)
        assertEquals("풋내기", chosen.levelTitle)
    }

    @Test
    fun player_status_emptyLedger_isLevel1Stage1() {
        val status = Player.status(emptyList(), dec(5), Titles.AUTO, emptySet())
        assertEquals(0, status.totalXp)
        assertEquals(1, status.level.level)
        assertEquals("풋내기", status.title)
        assertEquals("길 떠난 여행자", status.avatarStage.name)
        assertEquals(StreakState.OUT, status.streak.state)
        assertTrue(status.nextAvatarStage != null)
    }
}
