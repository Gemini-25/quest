package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.Difficulty
import io.github.gemini25.questlog.core.model.MainQuestStep
import io.github.gemini25.questlog.core.model.QuestType
import io.github.gemini25.questlog.core.model.XpEvent
import io.github.gemini25.questlog.core.model.XpEventKind
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.nov
import io.github.gemini25.questlog.core.testing.seoulInstant
import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * R18.6 속성 테스트. 빈 원장에서 시작해 :app이 실제로 할 수 있는 조작(생성·편집·보관·삭제·능력치 정리·완료·취소·날짜 경과)만
 * 무작위로 적용하고, 매 조작 뒤 I1·I2·I3·I6(violations)과 I4(과거 행 불변)를, 모든 완료 직후 I5를 확인한다.
 */
class LedgerPropertyTest {
    @Test
    fun R18_6_randomReachableSequences_keepInvariants_andUndoRestoresLedger() {
        val seeds = Random(20_261_205)
        val coverage = Coverage()
        repeat(SEQUENCES) { index ->
            Simulation(Random(seeds.nextLong()), "sequence $index", coverage).run(OPERATIONS_PER_SEQUENCE)
        }
        assertTrue(coverage.i5Checks >= SEQUENCES, "I5 checks: ${coverage.i5Checks}")
        assertTrue(coverage.undosApplied > 0)
        for (kind in XpEventKind.entries) {
            assertTrue((coverage.inserted[kind] ?: 0) > 0, "never inserted $kind")
        }
        assertTrue(coverage.stepEdits > 0 && coverage.hardDeletes > 0 && coverage.statArchives > 0)
    }

    private class Coverage {
        var i5Checks = 0
        var undosApplied = 0
        var stepEdits = 0
        var hardDeletes = 0
        var statArchives = 0
        val inserted = mutableMapOf<XpEventKind, Int>()
    }

    private class Simulation(private val random: Random, private val name: String, private val coverage: Coverage) {
        private val world = World()
        private var today: LocalDate = nov(9).plusDays(random.nextLong(0, 21))
        private var titleCounter = 0
        private var opIndex = 0

        fun run(operations: Int) {
            repeat(3 + random.nextInt(4)) { world.addStat("능력$it") }
            repeat(operations) {
                opIndex = it
                val roll = random.nextInt(100)
                if (roll >= 88) {
                    advanceDay()
                } else {
                    val pastBefore = pastRows()
                    when (roll) {
                        in 0 until 14 -> createQuest()
                        in 14 until 24 -> editQuest()
                        in 24 until 30 -> archiveDeleteOrRestore()
                        in 30 until 33 -> tidyStats()
                        in 33 until 72 -> complete()
                        else -> undo()
                    }
                    assertEquals(pastBefore, pastRows(), context("I4: past rows changed"))
                }
                checkInvariants()
            }
        }

        private fun pastRows(): Set<XpEvent> = world.ledger.filter { it.date < today }.toSet()

        private fun context(message: String) = "$name, op $opIndex, today $today: $message"

        private fun checkInvariants() {
            val data = world.data
            val violations = LedgerInvariants.violations(data)
            if (violations.isNotEmpty()) {
                fail(context("violations $violations\nledger ${world.ledger.sortedBy { it.id }}"))
            }
            val board = Board.build(data, today)
            assertTrue(board.remaining <= board.todoTotal, context("remaining > todoTotal"))
            QuestListing.build(data, today)
            for (quest in data.quests) checkNotNullDetail(QuestDetails.build(data, quest.id, today))
        }

        private fun checkNotNullDetail(detail: QuestDetail?) {
            if (detail == null) fail(context("detail missing"))
        }

        private fun advanceDay() {
            today = today.plusDays(if (random.nextInt(10) == 0) random.nextLong(2, 4) else 1)
        }

        private fun randomDifficulty() = Difficulty.entries[random.nextInt(Difficulty.entries.size)]

        private fun randomActiveStatId(): Long? {
            val active = world.stats.filter { !it.archived }
            return if (active.isEmpty() || random.nextInt(5) == 0) null else active[random.nextInt(active.size)].id
        }

        private fun randomDue(): LocalDate? = if (random.nextBoolean()) null else today.plusDays(random.nextLong(0, 10))

        private fun createQuest() {
            val type = QuestType.entries[random.nextInt(QuestType.entries.size)]
            val stepCount = if (type == QuestType.MAIN) 2 + random.nextInt(4) else 0
            val input = QuestInput(
                title = "퀘스트${++titleCounter}",
                type = type,
                difficulty = randomDifficulty(),
                statId = randomActiveStatId(),
                weeklyTarget = if (type == QuestType.WEEKLY) 1 + random.nextInt(6) else null,
                dueDate = if (type == QuestType.ONCE || type == QuestType.MAIN) randomDue() else null,
                steps = (1..stepCount).map { StepInput(null, "단계$it") },
            )
            if (EditRules.validateNewQuest(input, world.data, today).isNotEmpty()) return
            val quest = when (type) {
                QuestType.DAILY -> world.daily(input.title, input.difficulty, today, input.statId)
                QuestType.WEEKLY ->
                    world.weekly(input.title, input.weeklyTarget!!, input.difficulty, today, input.statId)
                QuestType.ONCE -> world.once(input.title, input.dueDate, input.difficulty, today, input.statId)
                QuestType.MAIN -> {
                    val titles = input.steps.map { it.title }
                    world.main(input.title, titles, input.difficulty, today, input.dueDate, input.statId)
                }
            }
            assertEquals(today, quest.createdDate)
        }

        private fun editQuest() {
            val candidates = world.quests.filter { !it.archived && !QuestRules.isReadOnly(it, world.ledger, today) }
            if (candidates.isEmpty()) return
            val original = candidates[random.nextInt(candidates.size)]
            var input = QuestInput(
                title = original.title,
                memo = original.memo,
                type = original.type,
                difficulty = original.difficulty,
                statId = original.statId,
                weeklyTarget = original.weeklyTarget,
                dueDate = original.dueDate,
                steps = world.stepsOf(original.id).map { StepInput(it.id, it.title) },
            )
            when (random.nextInt(5)) {
                0 -> input = input.copy(difficulty = randomDifficulty())
                1 -> input = input.copy(statId = randomActiveStatId())
                2 -> if (original.type == QuestType.WEEKLY) input = input.copy(weeklyTarget = 1 + random.nextInt(6))
                3 -> if (original.type != QuestType.DAILY && original.type != QuestType.WEEKLY) {
                    input = input.copy(dueDate = randomDue())
                }
                else -> if (original.type == QuestType.MAIN) input = input.copy(steps = mutateSteps(input.steps))
            }
            if (EditRules.validateQuestEdit(input, original, world.data, today).isNotEmpty()) return
            world.update(original.id) {
                it.copy(
                    difficulty = input.difficulty,
                    statId = input.statId,
                    weeklyTarget = input.weeklyTarget,
                    dueDate = input.dueDate,
                )
            }
            if (original.type == QuestType.MAIN) {
                val before = world.stepsOf(original.id).map { it.id to it.title }
                world.editSteps(original.id, input.steps)
                if (before != world.stepsOf(original.id).map { it.id to it.title }) coverage.stepEdits++
            }
        }

        private fun mutateSteps(steps: List<StepInput>): List<StepInput> {
            val rows = steps.toMutableList()
            repeat(1 + random.nextInt(2)) {
                when (random.nextInt(4)) {
                    0 -> if (rows.isNotEmpty()) rows.removeAt(random.nextInt(rows.size))
                    1 -> rows.add(random.nextInt(rows.size + 1), StepInput(null, "새 단계${++titleCounter}"))
                    2 -> rows.shuffle(random)
                    else -> if (rows.isNotEmpty()) {
                        val index = random.nextInt(rows.size)
                        rows[index] = rows[index].copy(title = "고친 단계${++titleCounter}")
                    }
                }
            }
            return rows
        }

        private fun archiveDeleteOrRestore() {
            if (world.quests.isEmpty()) return
            val quest = world.quests[random.nextInt(world.quests.size)]
            when {
                quest.archived -> if (EditRules.canRestoreQuest(quest, world.data)) world.restore(quest.id)
                random.nextBoolean() -> world.archive(quest.id)
                EditRules.questDeleteMode(quest.id, world.ledger) == DeleteMode.HARD_DELETE -> {
                    world.quests.removeAll { it.id == quest.id }
                    world.steps.removeAll { it.questId == quest.id }
                    coverage.hardDeletes++
                }
                else -> world.archive(quest.id)
            }
        }

        private fun tidyStats() {
            val archived = world.stats.filter { it.archived }
            if (archived.isNotEmpty() && random.nextBoolean()) {
                if (EditRules.canAddStat(world.stats)) {
                    val stat = archived[random.nextInt(archived.size)]
                    world.stats[world.stats.indexOf(stat)] = stat.copy(archived = false)
                }
                return
            }
            if (!EditRules.canDeleteStat(world.stats)) return
            val active = world.stats.filter { !it.archived }
            val stat = active[random.nextInt(active.size)]
            when (EditRules.statDeleteMode(stat.id, world.ledger)) {
                DeleteMode.HARD_DELETE -> world.stats.remove(stat)
                DeleteMode.ARCHIVE -> world.stats[world.stats.indexOf(stat)] = stat.copy(archived = true)
            }
            for (quest in world.quests.filter { it.statId == stat.id }) {
                world.update(quest.id) { it.copy(statId = null) }
            }
            coverage.statArchives++
        }

        private fun pickQuestId(): Long = when {
            world.quests.isEmpty() || random.nextInt(25) == 0 -> MISSING_QUEST_ID
            else -> world.quests[random.nextInt(world.quests.size)].id
        }

        private fun pickStepId(questId: Long): Long? {
            val quest = world.quests.firstOrNull { it.id == questId } ?: return null
            if (quest.type != QuestType.MAIN || random.nextBoolean()) return null
            val pool: List<MainQuestStep> = if (random.nextInt(10) == 0) world.steps else world.stepsOf(questId)
            return if (pool.isEmpty()) null else pool[random.nextInt(pool.size)].id
        }

        private fun complete() {
            val questId = pickQuestId()
            val stepId = pickStepId(questId)
            val time = LocalTime.of(random.nextInt(24), random.nextInt(60))
            val plan = Planner.planComplete(world.data, questId, stepId, today, seoulInstant(today, time), time)
            if (plan !is CompletePlan.Accepted) return
            assertTrue(plan.changes.deleteIds.isEmpty(), context("complete deletes rows"))
            assertTrue(
                plan.changes.inserts.all { it.date == today && it.localTime == time },
                context("inserted row not on today"),
            )
            assertTrue(plan.changes.inserts.first().kind.isCompletion, context("first insert is not a completion"))

            val before = world.ledger.toList()
            val inserted = world.apply(plan.changes)
            inserted.forEach { coverage.inserted.merge(it.kind, 1, Int::plus) }
            val violations = LedgerInvariants.violations(world.data)
            if (violations.isNotEmpty()) fail(context("after complete: $violations"))

            val quest = world.quest(questId)
            val undoStepId = if (quest.type == QuestType.MAIN && random.nextBoolean()) plan.completedStepId else null
            val undoPlan = assertIs<UndoPlan.Accepted>(
                Planner.planUndo(world.data, questId, undoStepId, today),
                context("I5: undo right after complete was rejected"),
            )
            assertEquals(inserted.first(), undoPlan.undone, context("I5: wrong target"))
            assertEquals(inserted.map { it.id }.toSet(), undoPlan.changes.deleteIds.toSet(), context("I5: deleteIds"))
            val restored = world.ledger.filter { it.id !in undoPlan.changes.deleteIds.toSet() }
            assertEquals(before.sortedBy { it.id }, restored.sortedBy { it.id }, context("I5: ledger not restored"))
            coverage.i5Checks++

            if (random.nextInt(4) == 0) {
                world.apply(undoPlan.changes)
                coverage.undosApplied++
            }
        }

        private fun undo() {
            val questId = pickQuestId()
            val stepId = pickStepId(questId)
            val plan = Planner.planUndo(world.data, questId, stepId, today)
            if (plan !is UndoPlan.Accepted) return
            assertTrue(plan.changes.inserts.isEmpty(), context("undo inserts rows"))
            assertEquals(today, plan.undone.date, context("undo target not on today"))
            assertTrue(plan.undone.kind.isCompletion, context("undo target is not a completion"))
            val byId = world.ledger.associateBy { it.id }
            assertTrue(
                plan.changes.deleteIds.all { byId.getValue(it).date >= today },
                context("undo deletes past rows"),
            )
            world.apply(plan.changes)
            coverage.undosApplied++
        }
    }

    private companion object {
        const val SEQUENCES = 320
        const val OPERATIONS_PER_SEQUENCE = 60
        const val MISSING_QUEST_ID = 999L
    }
}
