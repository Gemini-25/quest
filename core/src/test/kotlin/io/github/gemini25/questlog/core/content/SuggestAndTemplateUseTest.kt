package io.github.gemini25.questlog.core.content

import io.github.gemini25.questlog.core.model.Difficulty
import io.github.gemini25.questlog.core.model.QuestType
import io.github.gemini25.questlog.core.model.Stat
import io.github.gemini25.questlog.core.rules.EditRules
import io.github.gemini25.questlog.core.rules.QuestInput
import io.github.gemini25.questlog.core.rules.StepInput
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.dec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SuggestAndTemplateUseTest {
    private fun stat(id: Long, seedKey: String?, sortOrder: Int, archived: Boolean = false) =
        Stat(id, "s$id", "stat_heart", 0, sortOrder, archived, seedKey)

    @Test
    fun content2_3_examples_longestKeywordWins_tieGoesToUpperRow() {
        assertEquals("body", StatSuggester.suggestSeedKey("저녁 산책 30분"))
        assertEquals("focus", StatSuggester.suggestSeedKey("책상 정리"))
        assertEquals("bond", StatSuggester.suggestSeedKey("친구 선물 고르기"))
        assertNull(StatSuggester.suggestSeedKey("넷플릭스 보기"))
    }

    @Test
    fun content2_3_keywordsWithSpaces_codePointLength_andCaseInsensitivity() {
        assertEquals("body", StatSuggester.suggestSeedKey("물 마시기"))
        assertEquals("life", StatSuggester.suggestSeedKey("장 보러 가기"))
        assertEquals("mind", StatSuggester.suggestSeedKey("밤 10시 화면 끄기"))
        assertEquals("wisdom", StatSuggester.suggestSeedKey("영어 단어"))
        assertEquals("body", StatSuggester.suggestSeedKey("건강검진 예약"))
        assertEquals(StatSuggester.suggestSeedKey("YOGA 요가"), StatSuggester.suggestSeedKey("yoga 요가"))
        assertNull(StatSuggester.suggestSeedKey(""))
    }

    @Test
    fun content2_3_suggest_picksActiveStatWithSeedKey_orNothing() {
        val stats = listOf(
            stat(1, "body", 3),
            stat(2, "body", 1),
            stat(3, "wisdom", 0, archived = true),
            stat(4, null, 2),
        )
        assertEquals(2L, StatSuggester.suggest("30분 걷기", stats)?.id)
        assertNull(StatSuggester.suggest("책 읽기", stats))
        assertNull(StatSuggester.suggest("넷플릭스 보기", stats))
    }

    @Test
    fun content7_toInput_fillsFormFromTemplate() {
        val stats = listOf(stat(7, "wisdom", 1), stat(8, "body", 0))
        val workout = QuestTemplates.toInput(QuestTemplates.byId("body_workout")!!, stats)
        assertEquals(
            QuestInput(
                title = "근력 운동 30분",
                memo = "오늘 든 무게가 내일의 방패다.",
                type = QuestType.WEEKLY,
                difficulty = Difficulty.HARD,
                statId = 8,
                weeklyTarget = 3,
                dueDate = null,
                steps = emptyList(),
            ),
            workout,
        )
        val book = QuestTemplates.toInput(QuestTemplates.byId("main_book")!!, stats)
        assertEquals(7L, book.statId)
        assertEquals(
            listOf("읽을 책 고르기", "3분의 1 읽기", "3분의 2 읽기", "끝까지 읽기", "한 줄 감상 남기기").map { StepInput(null, it) },
            book.steps,
        )
        assertNull(QuestTemplates.toInput(QuestTemplates.byId("bond_greet")!!, stats).statId)
        assertNull(QuestTemplates.toInput(QuestTemplates.tutorial, stats).statId)
    }

    @Test
    fun content7_everyTemplateInput_passesNewQuestValidation() {
        val world = World()
        DefaultStats.all.forEach { world.addStat(it.name, it.seedKey) }
        for (template in QuestTemplates.all + QuestTemplates.tutorial) {
            val input = QuestTemplates.toInput(template, world.stats)
            assertEquals(emptySet(), EditRules.validateNewQuest(input, world.data, dec(5)), template.id)
            assertTrue(template.seedKey == null || input.statId != null, template.id)
        }
    }

    @Test
    fun content7_isPosted_activeUnfinishedQuestWithSameTrimmedTitle() {
        val world = World()
        val water = QuestTemplates.byId("body_water")!!
        val checkup = QuestTemplates.byId("body_checkup")!!
        assertFalse(QuestTemplates.isPosted(water, world.data))
        val daily = world.daily(title = " 물 6잔 마시기 ")
        assertTrue(QuestTemplates.isPosted(water, world.data))
        world.archive(daily.id)
        assertFalse(QuestTemplates.isPosted(water, world.data))
        val once = world.once(title = "건강검진 예약하기")
        assertTrue(QuestTemplates.isPosted(checkup, world.data))
        world.completeOk(once.id, dec(5))
        assertFalse(QuestTemplates.isPosted(checkup, world.data))
    }
}
