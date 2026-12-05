package io.github.gemini25.questlog.core.content

import io.github.gemini25.questlog.core.model.Difficulty
import io.github.gemini25.questlog.core.model.QuestType
import io.github.gemini25.questlog.core.rules.EditRules
import io.github.gemini25.questlog.core.rules.GameRules
import io.github.gemini25.questlog.core.rules.Leveling
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 50-core-api 14절의 콘텐츠 검사. */
class ContentCatalogTest {
    private val seedKeys = DefaultStats.all.map { it.seedKey }.toSet()

    @Test
    fun defaultStats_sixInOrder_withDistinctColorsAndIcons() {
        assertEquals(listOf("body", "wisdom", "focus", "life", "mind", "bond"), DefaultStats.all.map { it.seedKey })
        assertEquals(listOf("체력", "지혜", "집중", "생활", "마음", "인연"), DefaultStats.all.map { it.name })
        assertEquals((0..5).toList(), DefaultStats.all.map { it.colorIndex })
        assertTrue(DefaultStats.all.all { it.iconKey in StatAppearance.iconKeys })
        assertTrue(DefaultStats.all.all { EditRules.isValidStatName(it.name) })
        assertEquals("배우고 익히는 힘", DefaultStats.bySeedKey("wisdom")?.description)
        assertNull(DefaultStats.bySeedKey("luck"))
    }

    @Test
    fun statAppearance_sixteenIconsEightColors() {
        assertEquals(16, StatAppearance.iconKeys.size)
        assertEquals(16, StatAppearance.iconKeys.toSet().size)
        assertEquals(StatAppearance.iconKeys, StatAppearance.iconNames.keys.toList())
        assertEquals(listOf("stat_heart", "stat_book", "stat_target"), StatAppearance.iconKeys.take(3))
        assertEquals("stat_gem", StatAppearance.iconKeys.last())
        assertEquals("초승달", StatAppearance.iconNames["stat_moon"])
        assertEquals(StatAppearance.COLOR_COUNT, StatAppearance.colorNames.size)
        assertEquals("은회", StatAppearance.colorNames[7])
    }

    @Test
    fun keywordTable_countsPerRow_noDuplicates_seedKeysKnown() {
        assertEquals(
            listOf("body" to 20, "wisdom" to 14, "focus" to 13, "life" to 14, "mind" to 11, "bond" to 11),
            StatSuggester.keywords.map { (seed, words) -> seed to words.size },
        )
        val all = StatSuggester.keywords.flatMap { it.second }
        assertEquals(83, all.size)
        assertEquals(all.size, all.toSet().size)
        assertTrue(StatSuggester.keywords.all { it.first in seedKeys })
        assertTrue(all.all { it.isNotBlank() && it == it.trim() })
    }

    @Test
    fun templates_56_inTableOrder_withValidShapes() {
        val all = QuestTemplates.all
        assertEquals(56, all.size)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(48, all.count { it.type != QuestType.MAIN })
        assertEquals(8, all.count { it.type == QuestType.MAIN })
        assertEquals(TemplateCategory.entries.flatMap { cat -> List(8) { cat } }, all.map { it.category })
        for (category in TemplateCategory.entries) assertEquals(8, QuestTemplates.byCategory(category).size)
        for (t in all) {
            assertTrue(EditRules.length(t.title) in 1..GameRules.TITLE_MAX, t.id)
            assertEquals(t.title.trim(), t.title, t.id)
            assertTrue(EditRules.length(t.flavor) in 1..GameRules.MEMO_MAX, t.id)
            assertTrue(t.seedKey in seedKeys, t.id)
            assertEquals(t.type == QuestType.MAIN, t.category == TemplateCategory.MAIN, t.id)
            if (t.category != TemplateCategory.MAIN) {
                assertEquals(t.category.seedKey, t.seedKey, t.id)
                assertTrue(t.id.startsWith(t.category.seedKey + "_"), t.id)
            }
            if (t.type == QuestType.WEEKLY) {
                assertTrue(t.weeklyTarget in GameRules.WEEKLY_TARGET_MIN..GameRules.WEEKLY_TARGET_MAX, t.id)
            } else {
                assertNull(t.weeklyTarget, t.id)
            }
            if (t.type == QuestType.MAIN) {
                assertTrue(t.stepTitles.size in GameRules.MAIN_STEPS_MIN..GameRules.MAIN_STEPS_MAX, t.id)
                assertTrue(t.stepTitles.all { EditRules.length(it) in 1..GameRules.STEP_TITLE_MAX }, t.id)
            } else {
                assertTrue(t.stepTitles.isEmpty(), t.id)
            }
        }
    }

    @Test
    fun templates_spotValues() {
        val water = QuestTemplates.byId("body_water")!!
        assertEquals(QuestTemplate(
            id = "body_water",
            category = TemplateCategory.BODY,
            title = "물 6잔 마시기",
            type = QuestType.DAILY,
            difficulty = Difficulty.EASY,
            seedKey = "body",
            weeklyTarget = null,
            stepTitles = emptyList(),
            flavor = "모험가의 물통은 늘 차 있어야 한다.",
        ), water)
        val study = QuestTemplates.byId("wisdom_study")!!
        assertEquals(QuestType.WEEKLY to 5, study.type to study.weeklyTarget)
        assertEquals(Difficulty.HARD, study.difficulty)
        val cert = QuestTemplates.byId("main_certificate")!!
        assertEquals("wisdom", cert.seedKey)
        assertEquals(6, cert.stepTitles.size)
        assertEquals("시험 일정 확인하고 접수하기", cert.stepTitles.first())
        val mainStepCounts = QuestTemplates.byCategory(TemplateCategory.MAIN).map { it.stepTitles.size }
        assertEquals(listOf(6, 4, 5, 5, 5, 4, 5, 5), mainStepCounts)
        assertEquals("bond_gift", QuestTemplates.byCategory(TemplateCategory.BOND).last().id)
        assertNull(QuestTemplates.byId("tutorial"))
        assertNull(QuestTemplates.byId("nope"))
    }

    @Test
    fun onboardingAndTutorial() {
        assertEquals(
            listOf(
                "body_water", "life_bed", "mind_gratitude", "body_stretch",
                "wisdom_read", "focus_top3", "body_walk", "mind_diary",
            ),
            QuestTemplates.onboardingIds,
        )
        assertTrue(QuestTemplates.onboardingIds.all { QuestTemplates.byId(it)?.type == QuestType.DAILY })
        assertEquals(3, QuestTemplates.ONBOARDING_PRESELECTED)
        assertEquals(5, QuestTemplates.ONBOARDING_MAX)
        val tutorial = QuestTemplates.tutorial
        assertEquals("tutorial", tutorial.id)
        assertEquals("모험 일지 펼치기", tutorial.title)
        assertEquals(QuestType.ONCE, tutorial.type)
        assertEquals(Difficulty.EASY, tutorial.difficulty)
        assertNull(tutorial.seedKey)
        assertEquals("카드를 누르면 완료, 다시 누르면 취소예요.", tutorial.flavor)
        assertTrue(QuestTemplates.all.none { it.id == tutorial.id || it.title == tutorial.title })
    }

    @Test
    fun achievements_44_hidden3_titled19_perCategoryCounts() {
        val all = AchievementCatalog.all
        assertEquals(44, all.size)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(listOf("day_10", "late_save", "new_year"), all.filter { it.hidden }.map { it.id })
        assertEquals(
            listOf(5, 4, 6, 4, 5, 5, 6, 9),
            AchievementCategory.entries.map { cat -> all.count { it.category == cat } },
        )
        assertEquals(all.sortedBy { it.category.ordinal }, all)
        assertEquals(19, AchievementCatalog.titled.size)
        assertEquals(
            listOf(
                "게시판 단골", "약속을 지키는", "천 번을 해낸", "불씨지기", "횃불지기", "등불지기", "꺼지지 않는 불꽃",
                "백 날을 걸은", "사계절을 걸은", "한 우물을 판", "달인", "팔방미인", "해결사", "길을 끝까지 걸은",
                "길을 아는", "큰 산을 넘은", "새벽을 여는", "다시 일어선", "칠전팔기",
            ),
            AchievementCatalog.titled.map { it.title },
        )
        assertTrue(all.filter { it.category == AchievementCategory.LEVEL }.all { it.title == null })
        assertTrue(all.all { it.target >= 1 && it.name.isNotBlank() && it.condition.isNotBlank() })
        assertEquals("first_step", all.first().id)
        assertEquals("new_year", all.last().id)
        assertNull(AchievementCatalog.byId("nope"))
    }

    @Test
    fun achievements_metricTargetTable() {
        val expected = mapOf(
            "first_step" to (AchievementMetric.COMPLETIONS to 1),
            "day_goal_1" to (AchievementMetric.DAY_GOAL_COUNT to 1),
            "weekly_goal_1" to (AchievementMetric.WEEKLY_GOAL_COUNT to 1),
            "main_step_1" to (AchievementMetric.STEP_DONE_COUNT to 1),
            "all_types" to (AchievementMetric.COMPLETION_KINDS to 4),
            "done_10" to (AchievementMetric.COMPLETIONS to 10),
            "done_50" to (AchievementMetric.COMPLETIONS to 50), "done_100" to (AchievementMetric.COMPLETIONS to 100),
            "done_1000" to (AchievementMetric.COMPLETIONS to 1000), "streak_3" to (AchievementMetric.BEST_STREAK to 3),
            "streak_7" to (AchievementMetric.BEST_STREAK to 7), "streak_14" to (AchievementMetric.BEST_STREAK to 14),
            "streak_30" to (AchievementMetric.BEST_STREAK to 30),
            "streak_100" to (AchievementMetric.BEST_STREAK to 100),
            "streak_365" to (AchievementMetric.BEST_STREAK to 365), "days_30" to (AchievementMetric.ACTIVE_DAYS to 30),
            "days_100" to (AchievementMetric.ACTIVE_DAYS to 100), "days_365" to (AchievementMetric.ACTIVE_DAYS to 365),
            "goal_days_30" to (AchievementMetric.DAY_GOAL_COUNT to 30), "level_5" to (AchievementMetric.LEVEL to 5),
            "level_10" to (AchievementMetric.LEVEL to 10), "level_20" to (AchievementMetric.LEVEL to 20),
            "level_30" to (AchievementMetric.LEVEL to 30), "level_50" to (AchievementMetric.LEVEL to 50),
            "stat_5" to (AchievementMetric.TOP_STAT_LEVEL to 5), "stat_10" to (AchievementMetric.TOP_STAT_LEVEL to 10),
            "stat_20" to (AchievementMetric.TOP_STAT_LEVEL to 20),
            "stat_wide_3" to (AchievementMetric.STATS_AT_LEVEL_5 to 3),
            "stat_wide_5" to (AchievementMetric.STATS_AT_LEVEL_5 to 5),
            "daily_100" to (AchievementMetric.DAILY_DONE_COUNT to 100),
            "weekly_goal_10" to (AchievementMetric.WEEKLY_GOAL_COUNT to 10),
            "once_25" to (AchievementMetric.ONCE_DONE_COUNT to 25),
            "main_clear_1" to (AchievementMetric.MAIN_CLEAR_COUNT to 1),
            "main_clear_3" to (AchievementMetric.MAIN_CLEAR_COUNT to 3),
            "hard_30" to (AchievementMetric.HARD_COMPLETIONS to 30),
            "day_5" to (AchievementMetric.MAX_COMPLETIONS_IN_DAY to 5),
            "day_10" to (AchievementMetric.MAX_COMPLETIONS_IN_DAY to 10),
            "week_full" to (AchievementMetric.MAX_ACTIVE_DAYS_IN_WEEK to 7),
            "weekend_4" to (AchievementMetric.FULL_WEEKENDS to 4), "early_7" to (AchievementMetric.EARLY_DAYS to 7),
            "late_save" to (AchievementMetric.LATE_SAVES to 1), "comeback" to (AchievementMetric.COMEBACKS to 1),
            "streak_again" to (AchievementMetric.RUNS_OF_7 to 2),
            "new_year" to (AchievementMetric.NEW_YEAR_COMPLETIONS to 1),
        )
        assertEquals(expected.keys.toList(), AchievementCatalog.all.map { it.id })
        for (def in AchievementCatalog.all) assertEquals(expected.getValue(def.id), def.metric to def.target, def.id)
    }

    @Test
    fun achievements_spotValues() {
        assertEquals(
            AchievementDef(
                id = "late_save",
                category = AchievementCategory.RHYTHM,
                name = "아슬아슬",
                tier = AchievementTier.BRONZE,
                iconKey = "stat_moon",
                metric = AchievementMetric.LATE_SAVES,
                target = 1,
                condition = "밤 11시 이후의 첫 완료로 모닥불을 지킴",
                description = "자정 직전, 불씨를 지켜 냈다.",
                title = null,
                hidden = true,
            ),
            AchievementCatalog.byId("late_save"),
        )
        val done1000 = AchievementCatalog.byId("done_1000")!!
        assertEquals("퀘스트 1,000개 완료", done1000.condition)
        assertEquals(AchievementTier.STAR, done1000.tier)
        assertEquals("ach_stamp", done1000.iconKey)
        assertEquals("ach_crown", AchievementCatalog.byId("level_50")!!.iconKey)
        assertEquals("stat_gem", AchievementCatalog.byId("stat_wide_5")!!.iconKey)
        assertEquals("ach_flame", AchievementCatalog.byId("streak_365")!!.iconKey)
        assertEquals("모험한 날 30일(연속이 아니어도 됨)", AchievementCatalog.byId("days_30")!!.condition)
    }

    @Test
    fun levelTitles_eleven_avatarStages_eight_campfireNames_six() {
        assertEquals(listOf(1, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50), LevelTitles.all.map { it.minLevel })
        assertEquals("영웅이라 불리는", LevelTitles.forLevel(44))
        assertEquals(listOf(1, 5, 10, 15, 20, 30, 40, 50), AvatarStages.all.map { it.minLevel })
        assertEquals((1..8).toList(), AvatarStages.all.map { it.stage })
        assertNull(AvatarStages.all.first().unlockLine)
        assertTrue(AvatarStages.all.drop(1).all { !it.unlockLine.isNullOrBlank() })
        assertEquals("전설", AvatarStages.all.last().name)
        assertEquals(listOf("장작", "불씨", "작은 불꽃", "모닥불", "큰 모닥불", "푸른 불꽃"), CampfireNames.all)
        assertEquals("푸른 불꽃", CampfireNames.forStage(5))
        assertFailsWith<IllegalArgumentException> { CampfireNames.forStage(6) }
        assertFailsWith<IllegalArgumentException> { LevelTitles.forLevel(0) }
    }

    @Test
    fun guide_eightSentences_andTableLevels() {
        assertEquals(8, Guide.sentences.size)
        assertEquals("퀘스트를 완료하면 난이도만큼 XP를 받아요. (★ 10 · ★★ 20 · ★★★ 30)", Guide.sentences.first())
        assertEquals(
            "주간 퀘스트의 이번 주 목표를 채우면 「이번 주 목표 횟수 × 5」 XP를, 메인 퀘스트의 모든 단계를 끝내면 " +
                "「난이도 XP × 단계 수」만큼 보너스를 받아요. 주 중간에 만든 주간 퀘스트는 그 주의 목표 횟수가 남은 날 수까지로 줄어요.",
            Guide.sentences[2],
        )
        assertEquals(listOf(2, 3, 4, 5, 6, 7, 8, 9, 10, 15, 20, 30, 50), Guide.tableLevels)
        assertEquals(
            listOf(20, 50, 92, 146, 214, 296, 394, 508, 640, 1596, 3140, 8490, 31740),
            Guide.tableLevels.map { Leveling.cumulativeXp(it) },
        )
    }

    @Test
    fun levelUpLines_byMod6_andMultiLevelJump() {
        assertEquals("발걸음이 한결 가벼워졌다.", LevelUpLines.lineFor(5, 6))
        assertEquals("어제의 나보다 조금 더 멀리 왔다.", LevelUpLines.lineFor(6, 7))
        assertEquals("작은 완료가 쌓여 레벨이 되었다.", LevelUpLines.lineFor(7, 8))
        assertEquals("게시판 앞에 서는 자세가 달라졌다.", LevelUpLines.lineFor(8, 9))
        assertEquals("꾸준함은 배신하지 않는다.", LevelUpLines.lineFor(9, 10))
        assertEquals("다음 고개가 벌써 눈에 들어온다.", LevelUpLines.lineFor(10, 11))
        assertEquals("단숨에 2계단을 올랐다.", LevelUpLines.lineFor(5, 7))
        assertEquals("단숨에 12계단을 올랐다.", LevelUpLines.lineFor(1, 13))
    }
}
