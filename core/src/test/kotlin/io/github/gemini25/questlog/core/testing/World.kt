package io.github.gemini25.questlog.core.testing

import io.github.gemini25.questlog.core.model.Difficulty
import io.github.gemini25.questlog.core.model.GameData
import io.github.gemini25.questlog.core.model.MainQuestStep
import io.github.gemini25.questlog.core.model.Quest
import io.github.gemini25.questlog.core.model.QuestType
import io.github.gemini25.questlog.core.model.Stat
import io.github.gemini25.questlog.core.model.XpEvent
import io.github.gemini25.questlog.core.model.XpEventDraft
import io.github.gemini25.questlog.core.model.XpEventKind
import io.github.gemini25.questlog.core.rules.Board
import io.github.gemini25.questlog.core.rules.BoardCard
import io.github.gemini25.questlog.core.rules.CompletePlan
import io.github.gemini25.questlog.core.rules.CompleteRejection
import io.github.gemini25.questlog.core.rules.EditRules
import io.github.gemini25.questlog.core.rules.LedgerChanges
import io.github.gemini25.questlog.core.rules.Planner
import io.github.gemini25.questlog.core.rules.QuestRules
import io.github.gemini25.questlog.core.rules.StepInput
import io.github.gemini25.questlog.core.rules.TodayBoard
import io.github.gemini25.questlog.core.rules.UndoPlan
import io.github.gemini25.questlog.core.rules.UndoRejection
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.test.assertIs

/**
 * :app의 저장소를 흉내 내는 테스트용 세계. 규칙은 전부 :core 함수로 판정하고,
 * 이 클래스는 id 부여(재사용 없는 증가 번호)와 계획의 적용만 한다.
 */
class World {
    val quests = mutableListOf<Quest>()
    val steps = mutableListOf<MainQuestStep>()
    val stats = mutableListOf<Stat>()
    val ledger = mutableListOf<XpEvent>()

    private var lastQuestId = 0L
    private var lastStepId = 0L
    private var lastStatId = 0L

    /** 원장 id의 마지막 값. 지운 행의 id는 다시 쓰지 않는다(AUTOINCREMENT). */
    var lastEventId = 0L

    val data: GameData get() = GameData(quests.toList(), steps.toList(), stats.toList(), ledger.toList())

    fun addStat(name: String = "체력", seedKey: String? = null): Stat {
        val stat = Stat(
            id = ++lastStatId,
            name = name,
            iconKey = "stat_heart",
            colorIndex = (lastStatId % 8).toInt(),
            sortOrder = stats.size,
            seedKey = seedKey,
        )
        stats += stat
        return stat
    }

    fun daily(
        title: String = "일일",
        difficulty: Difficulty = Difficulty.NORMAL,
        created: LocalDate = nov(23),
        statId: Long? = null,
    ): Quest = addQuest(
        Quest(0, title, type = QuestType.DAILY, difficulty = difficulty, statId = statId, createdDate = created),
    )

    fun weekly(
        title: String = "주간",
        target: Int = 3,
        difficulty: Difficulty = Difficulty.NORMAL,
        created: LocalDate = nov(23),
        statId: Long? = null,
    ): Quest = addQuest(
        Quest(
            0, title, type = QuestType.WEEKLY, difficulty = difficulty, statId = statId,
            weeklyTarget = target, createdDate = created,
        ),
    )

    fun once(
        title: String = "일회성",
        due: LocalDate? = null,
        difficulty: Difficulty = Difficulty.NORMAL,
        created: LocalDate = nov(23),
        statId: Long? = null,
    ): Quest = addQuest(
        Quest(
            0, title, type = QuestType.ONCE, difficulty = difficulty, statId = statId,
            dueDate = due, createdDate = created,
        ),
    )

    fun main(
        title: String = "메인",
        stepTitles: List<String> = listOf("A", "B", "C"),
        difficulty: Difficulty = Difficulty.NORMAL,
        created: LocalDate = nov(23),
        due: LocalDate? = null,
        statId: Long? = null,
    ): Quest {
        val quest = addQuest(
            Quest(
                0, title, type = QuestType.MAIN, difficulty = difficulty, statId = statId,
                dueDate = due, createdDate = created,
            ),
        )
        stepTitles.forEachIndexed { index, stepTitle ->
            steps += MainQuestStep(id = ++lastStepId, questId = quest.id, title = stepTitle, position = index)
        }
        return quest
    }

    /** sortOrder는 :app처럼 같은 종류의 최댓값 + 1로 매긴다. */
    private fun addQuest(template: Quest): Quest {
        val quest = template.copy(id = ++lastQuestId, sortOrder = EditRules.nextSortOrder(data, template.type))
        quests += quest
        return quest
    }

    fun quest(id: Long): Quest = quests.first { it.id == id }

    fun update(id: Long, transform: (Quest) -> Quest) {
        val index = quests.indexOfFirst { it.id == id }
        quests[index] = transform(quests[index])
    }

    fun archive(id: Long) = update(id) { it.copy(archived = true) }

    fun restore(id: Long) = update(id) { it.copy(archived = false) }

    fun stepsOf(questId: Long): List<MainQuestStep> = QuestRules.stepsOf(questId, steps)

    fun stepId(questId: Long, title: String): Long = stepsOf(questId).first { it.title == title }.id

    /** 한 순간(서울 현지 시각)에서 today·localTime을 만들어 완료를 계획하고, 받아들여지면 적용한다. */
    fun complete(questId: Long, at: LocalDateTime, stepId: Long? = null): CompletePlan {
        val now = seoulInstant(at)
        val local = now.atZone(SEOUL)
        val plan = Planner.planComplete(data, questId, stepId, local.toLocalDate(), now, local.toLocalTime())
        if (plan is CompletePlan.Accepted) apply(plan.changes)
        return plan
    }

    fun complete(questId: Long, date: LocalDate, stepId: Long? = null, time: LocalTime = MORNING): CompletePlan =
        complete(questId, LocalDateTime.of(date, time), stepId)

    /** 완료가 받아들여져야 하는 경우. 삽입된 행(id 포함)을 삽입 순서대로 돌려준다. */
    fun completeOk(questId: Long, date: LocalDate, stepId: Long? = null, time: LocalTime = MORNING): List<XpEvent> {
        val before = lastEventId
        assertIs<CompletePlan.Accepted>(complete(questId, date, stepId, time))
        return ledger.filter { it.id > before }.sortedBy { it.id }
    }

    fun completeRejected(questId: Long, date: LocalDate, stepId: Long? = null): CompleteRejection {
        val plan = complete(questId, date, stepId)
        return assertIs<CompletePlan.Rejected>(plan).reason
    }

    fun undo(questId: Long, today: LocalDate, stepId: Long? = null): UndoPlan {
        val plan = Planner.planUndo(data, questId, stepId, today)
        if (plan is UndoPlan.Accepted) apply(plan.changes)
        return plan
    }

    /** 취소가 받아들여져야 하는 경우. 지운 행을 deleteIds 순서대로 돌려준다. */
    fun undoOk(questId: Long, today: LocalDate, stepId: Long? = null): List<XpEvent> {
        val snapshot = ledger.associateBy { it.id }
        val plan = assertIs<UndoPlan.Accepted>(undo(questId, today, stepId))
        return plan.changes.deleteIds.map { snapshot.getValue(it) }
    }

    fun undoRejected(questId: Long, today: LocalDate, stepId: Long? = null): UndoRejection =
        assertIs<UndoPlan.Rejected>(undo(questId, today, stepId)).reason

    /** :app의 트랜잭션처럼 deleteIds를 지우고 inserts를 순서대로 넣는다. */
    fun apply(changes: LedgerChanges): List<XpEvent> {
        val deleted = changes.deleteIds.toSet()
        ledger.removeAll { it.id in deleted }
        val inserted = changes.inserts.map { it.toEvent(++lastEventId) }
        ledger += inserted
        return inserted
    }

    /** 수정 폼의 단계 목록을 저장한다(검증 → planStepEdit → 삭제·갱신·삽입). */
    fun editSteps(questId: Long, inputs: List<StepInput>) {
        val plan = EditRules.planStepEdit(quest(questId), inputs, data)
        steps.removeAll { it.id in plan.deleteIds }
        for (update in plan.updates) {
            steps[steps.indexOfFirst { it.id == update.id }] = update
        }
        for (insert in plan.inserts) {
            steps += MainQuestStep(++lastStepId, questId, insert.title, insert.position)
        }
    }

    fun rowsOn(date: LocalDate): List<XpEvent> = ledger.filter { it.date == date }.sortedBy { it.id }

    fun kindsOn(date: LocalDate): List<Pair<XpEventKind, Int>> = rowsOn(date).map { it.kind to it.xp }

    fun board(today: LocalDate): TodayBoard = Board.build(data, today)

    fun card(today: LocalDate, questId: Long): BoardCard? {
        val board = board(today)
        return (board.sections.flatMap { it.cards } + board.staleCards).firstOrNull { it.quest.id == questId }
    }
}

private val MORNING: LocalTime = LocalTime.of(9, 0)

fun XpEventDraft.toEvent(id: Long): XpEvent = XpEvent(
    id = id,
    date = date,
    occurredAt = occurredAt,
    localTime = localTime,
    kind = kind,
    questId = questId,
    stepId = stepId,
    xp = xp,
    statId = statId,
)

/** 여러 단계를 StepInput(id, title) 목록으로. */
fun World.inputsOf(questId: Long, vararg titles: String): List<StepInput> =
    titles.map { title -> StepInput(stepsOf(questId).firstOrNull { it.title == title }?.id, title) }
