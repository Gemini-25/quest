package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.Difficulty.NORMAL
import io.github.gemini25.questlog.core.model.MainQuestStep
import io.github.gemini25.questlog.core.model.Quest
import io.github.gemini25.questlog.core.model.QuestType
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_FIRST
import io.github.gemini25.questlog.core.model.XpEventKind.DAILY_DONE
import io.github.gemini25.questlog.core.rules.QuestInputError.DONE_STEP_REMOVED
import io.github.gemini25.questlog.core.rules.QuestInputError.DUE_DATE_IN_PAST
import io.github.gemini25.questlog.core.rules.QuestInputError.LIMIT_REACHED
import io.github.gemini25.questlog.core.rules.QuestInputError.MEMO_TOO_LONG
import io.github.gemini25.questlog.core.rules.QuestInputError.NO_PENDING_STEP
import io.github.gemini25.questlog.core.rules.QuestInputError.STEPS_LOCKED
import io.github.gemini25.questlog.core.rules.QuestInputError.STEP_TITLE_EMPTY
import io.github.gemini25.questlog.core.rules.QuestInputError.STEP_TITLE_TOO_LONG
import io.github.gemini25.questlog.core.rules.QuestInputError.TITLE_EMPTY
import io.github.gemini25.questlog.core.rules.QuestInputError.TITLE_TOO_LONG
import io.github.gemini25.questlog.core.rules.QuestInputError.TOO_FEW_STEPS
import io.github.gemini25.questlog.core.rules.QuestInputError.TOO_MANY_STEPS
import io.github.gemini25.questlog.core.rules.QuestInputError.UNKNOWN_STEP_ID
import io.github.gemini25.questlog.core.rules.QuestInputError.WEEKLY_TARGET_OUT_OF_RANGE
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.inputsOf
import io.github.gemini25.questlog.core.testing.nov
import io.github.gemini25.questlog.core.testing.row
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EditRulesTest {
    private fun editInput(quest: Quest, steps: List<StepInput> = emptyList()) = QuestInput(
        title = quest.title,
        memo = quest.memo,
        type = quest.type,
        difficulty = quest.difficulty,
        statId = quest.statId,
        weeklyTarget = quest.weeklyTarget,
        dueDate = quest.dueDate,
        steps = steps,
    )

    private fun World.stepErrors(quest: Quest, vararg titles: String): Set<QuestInputError> =
        EditRules.validateQuestEdit(editInput(quest, inputsOf(quest.id, *titles)), quest, data, dec(5))

    private fun newInput(type: QuestType, title: String = "새 퀘스트", steps: List<String> = emptyList()) = QuestInput(
        title = title,
        type = type,
        difficulty = NORMAL,
        weeklyTarget = if (type == QuestType.WEEKLY) 3 else null,
        steps = steps.map { StepInput(null, it) },
    )

    @Test
    fun R10_stepRemoval_judgedOnTheWholeFormList() {
        val world = World()
        val q = world.main("Q", listOf("A", "B", "C"))
        world.completeOk(q.id, dec(1), world.stepId(q.id, "A"))
        assertEquals(emptySet(), world.stepErrors(q, "A", "C"))
        assertEquals(setOf(TOO_FEW_STEPS, NO_PENDING_STEP), world.stepErrors(q, "A"))
        assertEquals(setOf(DONE_STEP_REMOVED), world.stepErrors(q, "B", "C"))

        val r = world.main("R", listOf("A", "B", "C"))
        world.completeOk(r.id, dec(2), world.stepId(r.id, "A"))
        world.completeOk(r.id, dec(3), world.stepId(r.id, "B"))
        assertEquals(setOf(NO_PENDING_STEP), world.stepErrors(r, "A", "B"))
        assertEquals(emptySet(), world.stepErrors(r, "A", "B", "D"))
    }

    @Test
    fun R10_clearedMainOnSameDay_stepsLocked_butTitlesAndOrderEditable() {
        val world = World()
        val q = world.main("Q", listOf("A", "B", "C"))
        repeat(3) { world.completeOk(q.id, dec(5)) }
        assertTrue(STEPS_LOCKED in world.stepErrors(q, "A", "B"))
        assertEquals(setOf(STEPS_LOCKED), world.stepErrors(q, "A", "B", "C", "D"))
        assertEquals(emptySet(), world.stepErrors(q, "C", "A", "B"))
        val renamed = listOf(
            StepInput(world.stepId(q.id, "A"), "첫 단계"),
            StepInput(world.stepId(q.id, "B"), "B"),
            StepInput(world.stepId(q.id, "C"), "C"),
        )
        assertEquals(emptySet(), EditRules.validateQuestEdit(editInput(q, renamed), q, world.data, dec(5)))
        assertFalse(EditRules.canAddStep(q, renamed, world.data))
    }

    @Test
    fun R10_canRemoveStepRow_formRows() {
        val world = World()
        val q = world.main("Q", listOf("A", "B", "C"))
        world.completeOk(q.id, dec(1), world.stepId(q.id, "A"))
        val abc = editInput(q, world.inputsOf(q.id, "A", "B", "C"))
        assertTrue(EditRules.canRemoveStepRow(q, abc, 1, world.data, dec(5)))
        assertFalse(EditRules.canRemoveStepRow(q, abc, 0, world.data, dec(5)))
        val ac = editInput(q, world.inputsOf(q.id, "A", "C"))
        assertFalse(EditRules.canRemoveStepRow(q, ac, 1, world.data, dec(5)))

        world.completeOk(q.id, dec(2), world.stepId(q.id, "B"))
        val abcd = editInput(q, world.inputsOf(q.id, "A", "B", "C", "D"))
        assertTrue(EditRules.canRemoveStepRow(q, abcd, 2, world.data, dec(5)))
        val abc2 = editInput(q, world.inputsOf(q.id, "A", "B", "C"))
        assertFalse(EditRules.canRemoveStepRow(q, abc2, 2, world.data, dec(5)))

        val newTwo = newInput(QuestType.MAIN, steps = listOf("x", "y"))
        assertFalse(EditRules.canRemoveStepRow(null, newTwo, 0, world.data, dec(5)))
        val newThree = newInput(QuestType.MAIN, steps = listOf("x", "y", "z"))
        assertTrue(EditRules.canRemoveStepRow(null, newThree, 0, world.data, dec(5)))
        assertFailsWith<IllegalArgumentException> { EditRules.canRemoveStepRow(null, newThree, 3, world.data, dec(5)) }
    }

    @Test
    fun R10_planStepEdit_keepsExistingIds_example() {
        val world = World()
        val q = world.main("Q", listOf("A", "B", "C"))
        assertEquals(listOf(1L, 2L, 3L), world.stepsOf(q.id).map { it.id })
        val inputs = listOf(StepInput(3, "C"), StepInput(1, " A "), StepInput(null, " D "))
        val plan = EditRules.planStepEdit(q, inputs, world.data)
        assertEquals(
            listOf(MainQuestStep(3, q.id, "C", 0), MainQuestStep(1, q.id, "A", 1)),
            plan.updates,
        )
        assertEquals(listOf(StepInsert("D", 2)), plan.inserts)
        assertEquals(listOf(2L), plan.deleteIds)
    }

    @Test
    fun R10_savingStepEdits_keepsCompletedStepsCompleted() {
        val world = World()
        val q = world.main("Q", listOf("A", "B", "C"))
        val a = world.stepId(q.id, "A")
        world.completeOk(q.id, dec(4), a)
        val c = world.stepId(q.id, "C")
        world.editSteps(q.id, listOf(StepInput(c, "C"), StepInput(a, "A 고침"), StepInput(null, "D")))
        assertEquals(listOf("C", "A 고침", "D"), world.stepsOf(q.id).map { it.title })
        assertEquals(setOf(a), QuestRules.doneStepIds(q.id, world.ledger))
        val progress = QuestRules.mainProgress(q.id, world.steps, world.ledger, dec(5))
        assertEquals(1 to 3, progress.doneSteps to progress.totalSteps)
        assertEquals("C", progress.nextStep?.title)
        assertEquals(CompleteRejection.STEP_ALREADY_DONE, world.completeRejected(q.id, dec(5), a))
    }

    @Test
    fun R10_planStepEdit_rejectsInvalidInput() {
        val world = World()
        val q = world.main("Q", listOf("A", "B"))
        world.completeOk(q.id, dec(4), world.stepId(q.id, "A"))
        assertFailsWith<IllegalArgumentException> { EditRules.planStepEdit(q, world.inputsOf(q.id, "B"), world.data) }
        val daily = world.daily()
        assertFailsWith<IllegalArgumentException> { EditRules.planStepEdit(daily, emptyList(), world.data) }
    }

    @Test
    fun R10_checkStepDelete_examples() {
        val world = World()
        val q = world.main("Q", listOf("A", "B", "C"))
        val a = world.stepsOf(q.id)[0]
        val b = world.stepsOf(q.id)[1]
        world.completeOk(q.id, dec(1), a.id)
        assertEquals(StepDeleteCheck.ALLOWED, EditRules.checkStepDelete(b, world.data))
        assertEquals(StepDeleteCheck.STEP_DONE, EditRules.checkStepDelete(a, world.data))

        val two = world.main("two", listOf("A", "C"))
        world.completeOk(two.id, dec(1), world.stepId(two.id, "A"))
        assertEquals(StepDeleteCheck.TOO_FEW_STEPS, EditRules.checkStepDelete(world.stepsOf(two.id)[1], world.data))

        val three = world.main("three", listOf("A", "B", "C"))
        world.completeOk(three.id, dec(1), world.stepId(three.id, "A"))
        world.completeOk(three.id, dec(2), world.stepId(three.id, "B"))
        assertEquals(StepDeleteCheck.NO_PENDING_LEFT, EditRules.checkStepDelete(world.stepsOf(three.id)[2], world.data))

        world.completeOk(three.id, dec(3))
        assertEquals(StepDeleteCheck.QUEST_CLEARED, EditRules.checkStepDelete(world.stepsOf(three.id)[2], world.data))
    }

    @Test
    fun R10_canAddStep() {
        val world = World()
        val q = world.main("Q", listOf("A", "B"))
        val two = world.inputsOf(q.id, "A", "B")
        val ten = (1..10).map { StepInput(null, "S$it") }
        assertTrue(EditRules.canAddStep(null, two, world.data))
        assertFalse(EditRules.canAddStep(null, ten, world.data))
        assertTrue(EditRules.canAddStep(q, two, world.data))
        assertFalse(EditRules.canAddStep(q, ten, world.data))
        assertFalse(EditRules.canAddStep(world.daily(), two, world.data))
        world.archive(q.id)
        assertFalse(EditRules.canAddStep(world.quest(q.id), two, world.data))
    }

    @Test
    fun R10_deleteQuest_hardDeleteWithoutRows_archiveWithRows() {
        val world = World()
        val fresh = world.daily("fresh")
        assertEquals(DeleteMode.HARD_DELETE, EditRules.questDeleteMode(fresh.id, world.ledger))

        val veteran = world.daily("veteran")
        for (i in 0L until 23L) world.completeOk(veteran.id, nov(1).plusDays(i))
        assertEquals(23, world.ledger.count { it.kind == DAILY_DONE })
        assertEquals(DeleteMode.ARCHIVE, EditRules.questDeleteMode(veteran.id, world.ledger))
        val totalBefore = LedgerQueries.totalXp(world.ledger)
        val streakBefore = Streaks.compute(world.ledger, nov(23))
        world.archive(veteran.id)
        assertEquals(totalBefore, LedgerQueries.totalXp(world.ledger))
        assertEquals(streakBefore, Streaks.compute(world.ledger, nov(23)))
    }

    @Test
    fun R10_archivedQuestCompletedToday_keepsRows_cannotUndo_restoreBringsItBack() {
        val world = World()
        val q = world.daily("Q")
        world.completeOk(q.id, dec(5))
        world.archive(q.id)
        assertEquals(listOf(DAILY_DONE to 20, BONUS_DAY_FIRST to 10), world.kindsOn(dec(5)))
        assertEquals(listOf(dec(5)), LedgerQueries.activeDates(world.ledger))
        assertNull(world.card(dec(5), q.id))
        assertEquals(UndoRejection.QUEST_ARCHIVED, world.undoRejected(q.id, dec(5)))

        assertTrue(EditRules.canRestoreQuest(world.quest(q.id), world.data))
        world.restore(q.id)
        assertEquals(CardState.DONE_TODAY, world.card(dec(5), q.id)?.state)
        world.undoOk(q.id, dec(5))
        assertTrue(world.ledger.isEmpty())
    }

    @Test
    fun R10_deleteStat_archivesWhenRowsExist_xpStaysAndLinksDrop() {
        val world = World()
        val body = world.addStat("체력")
        world.addStat("지혜")
        val unused = world.addStat("빈칸")
        val linked = (1..4).map { world.daily("Q$it", statId = body.id) }
        for (i in 0L until 17L) {
            val date = nov(1).plusDays(i)
            world.ledger += row(
                ++world.lastEventId, date, DAILY_DONE, xp = 20, questId = linked[0].id, statId = body.id,
            )
            world.ledger += row(++world.lastEventId, date, BONUS_DAY_FIRST)
        }
        val bodyXp = LedgerQueries.xpByStat(world.ledger).getValue(body.id)
        assertEquals(340, bodyXp)
        assertEquals(6, StatLeveling.levelFor(bodyXp))
        assertEquals(DeleteMode.ARCHIVE, EditRules.statDeleteMode(body.id, world.ledger))
        assertEquals(DeleteMode.HARD_DELETE, EditRules.statDeleteMode(unused.id, world.ledger))
        assertEquals(4, EditRules.linkedQuestCount(body.id, world.quests))
        assertTrue(EditRules.canDeleteStat(world.stats))

        val totalBefore = LedgerQueries.totalXp(world.ledger)
        world.stats[0] = body.copy(archived = true)
        assertNull(EditRules.effectiveStatId(world.quest(linked[1].id), world.stats))
        linked.forEach { quest -> world.update(quest.id) { it.copy(statId = null) } }
        assertEquals(totalBefore, LedgerQueries.totalXp(world.ledger))
        assertEquals(340, LedgerQueries.xpByStat(world.ledger).getValue(body.id))
        val after = world.completeOk(linked[1].id, dec(5))
        assertNull(after.first().statId)
        assertEquals(0, EditRules.linkedQuestCount(body.id, world.quests))
    }

    @Test
    fun R10_statCountLimits() {
        val world = World()
        val first = world.addStat("하나")
        assertFalse(EditRules.canDeleteStat(world.stats))
        world.addStat("둘")
        assertTrue(EditRules.canDeleteStat(world.stats))
        repeat(5) { world.addStat("s$it") }
        assertTrue(EditRules.canAddStat(world.stats))
        world.addStat("여덟")
        assertFalse(EditRules.canAddStat(world.stats))
        world.stats[0] = first.copy(archived = true)
        assertTrue(EditRules.canAddStat(world.stats))
    }

    @Test
    fun R11_limits_example_withUndoOverflow() {
        val world = World()
        repeat(12) { world.daily("D$it") }
        assertFalse(EditRules.canCreate(world.data, QuestType.DAILY))
        assertTrue(EditRules.canCreate(world.data, QuestType.WEEKLY))
        assertEquals(setOf(LIMIT_REACHED), EditRules.validateNewQuest(newInput(QuestType.DAILY), world.data, dec(5)))

        val onces = (1..30).map { world.once("O$it") }
        assertFalse(EditRules.canCreate(world.data, QuestType.ONCE))
        world.completeOk(onces[0].id, dec(5))
        assertEquals(29, EditRules.activeCount(world.data, QuestType.ONCE))
        assertTrue(EditRules.canCreate(world.data, QuestType.ONCE))
        world.once("new")
        assertEquals(30, EditRules.activeCount(world.data, QuestType.ONCE))

        world.undoOk(onces[0].id, dec(5))
        assertEquals(31, EditRules.activeCount(world.data, QuestType.ONCE))
        assertFalse(EditRules.canCreate(world.data, QuestType.ONCE))
        world.archive(onces[1].id)
        assertEquals(30, EditRules.activeCount(world.data, QuestType.ONCE))
        assertFalse(EditRules.canCreate(world.data, QuestType.ONCE))
        assertFalse(EditRules.canRestoreQuest(world.quest(onces[1].id), world.data))
        world.archive(onces[2].id)
        assertTrue(EditRules.canCreate(world.data, QuestType.ONCE))
        assertTrue(EditRules.canRestoreQuest(world.quest(onces[1].id), world.data))
    }

    @Test
    fun R11_maxActivePerType_andFinishedQuestsRestoreFreely() {
        assertEquals(12, GameRules.maxActive(QuestType.DAILY))
        assertEquals(8, GameRules.maxActive(QuestType.WEEKLY))
        assertEquals(30, GameRules.maxActive(QuestType.ONCE))
        assertEquals(3, GameRules.maxActive(QuestType.MAIN))

        val world = World()
        val done = world.main("done", listOf("A", "B"))
        world.completeOk(done.id, dec(4))
        world.completeOk(done.id, dec(4))
        world.archive(done.id)
        repeat(3) { world.main("M$it") }
        assertFalse(EditRules.canCreate(world.data, QuestType.MAIN))
        assertTrue(EditRules.canRestoreQuest(world.quest(done.id), world.data))
    }

    @Test
    fun R11_validateNewQuest_fieldRules() {
        val world = World()
        fun errors(input: QuestInput) = EditRules.validateNewQuest(input, world.data, dec(5))
        assertEquals(emptySet(), errors(newInput(QuestType.DAILY)))
        assertEquals(setOf(TITLE_EMPTY), errors(newInput(QuestType.DAILY, title = "   ")))
        assertEquals(emptySet(), errors(newInput(QuestType.DAILY, title = "  " + "가".repeat(30) + "  ")))
        assertEquals(setOf(TITLE_TOO_LONG), errors(newInput(QuestType.DAILY, title = "가".repeat(31))))
        assertEquals(emptySet(), errors(newInput(QuestType.DAILY).copy(memo = "m".repeat(200))))
        assertEquals(setOf(MEMO_TOO_LONG), errors(newInput(QuestType.DAILY).copy(memo = "m".repeat(201))))
        for (n in listOf(null, 0, 7)) {
            assertEquals(
                setOf(WEEKLY_TARGET_OUT_OF_RANGE),
                errors(newInput(QuestType.WEEKLY).copy(weeklyTarget = n)),
                "N=$n",
            )
        }
        for (n in 1..6) assertEquals(emptySet(), errors(newInput(QuestType.WEEKLY).copy(weeklyTarget = n)))
        assertEquals(setOf(DUE_DATE_IN_PAST), errors(newInput(QuestType.ONCE).copy(dueDate = dec(4))))
        assertEquals(emptySet(), errors(newInput(QuestType.ONCE).copy(dueDate = dec(5))))
        assertEquals(
            setOf(DUE_DATE_IN_PAST),
            errors(newInput(QuestType.MAIN, steps = listOf("a", "b")).copy(dueDate = dec(1))),
        )

        assertEquals(emptySet(), errors(newInput(QuestType.MAIN, steps = listOf("a", "b"))))
        assertEquals(setOf(TOO_FEW_STEPS), errors(newInput(QuestType.MAIN, steps = listOf("a"))))
        assertEquals(emptySet(), errors(newInput(QuestType.MAIN, steps = (1..10).map { "s$it" })))
        assertEquals(setOf(TOO_MANY_STEPS), errors(newInput(QuestType.MAIN, steps = (1..11).map { "s$it" })))
        assertEquals(setOf(STEP_TITLE_EMPTY), errors(newInput(QuestType.MAIN, steps = listOf("a", "  "))))
        assertEquals(setOf(STEP_TITLE_TOO_LONG), errors(newInput(QuestType.MAIN, steps = listOf("a", "나".repeat(31)))))
        val withId = newInput(QuestType.MAIN, steps = listOf("a", "b"))
            .let { it.copy(steps = it.steps + StepInput(5, "c")) }
        assertEquals(setOf(UNKNOWN_STEP_ID), errors(withId))
    }

    @Test
    fun R11_validateQuestEdit_keepsPastDueDate_skipsLimit_typeFixed() {
        val world = World()
        val once = world.once("O", due = dec(1))
        repeat(29) { world.once("filler$it") }
        val data = world.data
        assertEquals(emptySet(), EditRules.validateQuestEdit(editInput(once), once, data, dec(5)))
        assertEquals(
            setOf(DUE_DATE_IN_PAST),
            EditRules.validateQuestEdit(editInput(once).copy(dueDate = dec(2)), once, data, dec(5)),
        )
        assertEquals(emptySet(), EditRules.validateQuestEdit(editInput(once).copy(dueDate = null), once, data, dec(5)))

        val weekly = world.weekly("W", target = 3)
        val asDaily = editInput(weekly).copy(type = QuestType.DAILY, weeklyTarget = 9)
        assertEquals(
            setOf(WEEKLY_TARGET_OUT_OF_RANGE),
            EditRules.validateQuestEdit(asDaily, weekly, world.data, dec(5)),
        )
    }

    @Test
    fun R11_validateQuestEdit_unknownOrDuplicateStepIds() {
        val world = World()
        val q = world.main("Q", listOf("A", "B"))
        val other = world.main("other", listOf("X", "Y"))
        val foreign = listOf(StepInput(world.stepId(q.id, "A"), "A"), StepInput(world.stepId(other.id, "X"), "X"))
        assertTrue(UNKNOWN_STEP_ID in EditRules.validateQuestEdit(editInput(q, foreign), q, world.data, dec(5)))
        val a = world.stepId(q.id, "A")
        val duplicate = listOf(StepInput(a, "A"), StepInput(a, "A"), StepInput(world.stepId(q.id, "B"), "B"))
        assertTrue(UNKNOWN_STEP_ID in EditRules.validateQuestEdit(editInput(q, duplicate), q, world.data, dec(5)))
    }

    @Test
    fun R11_textLengthCountsCodePoints_andNamesAreNormalized() {
        assertEquals(2, EditRules.length("한글"))
        assertEquals(2, EditRules.length("𝔸𝔹"))
        assertFalse(EditRules.isValidStatName("   "))
        assertTrue(EditRules.isValidStatName(" 체력 "))
        assertTrue(EditRules.isValidStatName("가나다라마바"))
        assertFalse(EditRules.isValidStatName("가나다라마바사"))
        assertEquals("모험가", EditRules.normalizeNickname(""))
        assertEquals("모험가", EditRules.normalizeNickname("   "))
        assertEquals("용사", EditRules.normalizeNickname(" 용사 "))
        assertEquals("가나다라마바사아", EditRules.normalizeNickname("가나다라마바사아자"))
        assertEquals("𝔸".repeat(8), EditRules.normalizeNickname("𝔸".repeat(9)))
    }

    @Test
    fun R11_sortOrderAndSoftHint() {
        val world = World()
        assertEquals(0, EditRules.nextSortOrder(world.data, QuestType.DAILY))
        val dailies = (1..6).map { world.daily("D$it") }
        assertFalse(EditRules.showDailySoftHint(world.data))
        world.daily("D7")
        assertTrue(EditRules.showDailySoftHint(world.data))
        world.update(dailies[0].id) { it.copy(sortOrder = 40, archived = true) }
        assertEquals(41, EditRules.nextSortOrder(world.data, QuestType.DAILY))
        assertFalse(EditRules.showDailySoftHint(world.data))
        assertEquals(0, EditRules.nextSortOrder(world.data, QuestType.MAIN))
    }
}
