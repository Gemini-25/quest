package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.Difficulty
import io.github.gemini25.questlog.core.model.GameData
import io.github.gemini25.questlog.core.model.MainQuestStep
import io.github.gemini25.questlog.core.model.Quest
import io.github.gemini25.questlog.core.model.QuestType
import io.github.gemini25.questlog.core.model.Stat
import io.github.gemini25.questlog.core.model.XpEvent
import java.time.LocalDate

/** 폼의 단계 한 줄. id = null이면 새로 추가한 줄, 아니면 기존 단계의 id. */
data class StepInput(val id: Long?, val title: String)

/** 폼에서 올라오는 값(저장 전). */
data class QuestInput(
    val title: String,
    val memo: String = "",
    val type: QuestType,
    val difficulty: Difficulty,
    val statId: Long? = null,
    val weeklyTarget: Int? = null,
    val dueDate: LocalDate? = null,
    /** MAIN만. 수정 후의 전체 단계. 리스트 순서가 최종 순서(position = index). */
    val steps: List<StepInput> = emptyList(),
)

/** 폼 검증 오류(안내 문구는 :app이 고른다). */
enum class QuestInputError {
    TITLE_EMPTY,
    TITLE_TOO_LONG,
    MEMO_TOO_LONG,
    WEEKLY_TARGET_OUT_OF_RANGE,
    DUE_DATE_IN_PAST,
    TOO_FEW_STEPS,
    TOO_MANY_STEPS,
    STEP_TITLE_EMPTY,
    STEP_TITLE_TOO_LONG,
    LIMIT_REACHED,

    /** 그 퀘스트의 단계가 아닌 id, 같은 id가 두 번, 또는 새 퀘스트인데 id != null. */
    UNKNOWN_STEP_ID,

    /** STEP_DONE 행이 있는 원래 단계가 입력에 없다. */
    DONE_STEP_REMOVED,

    /** (완수하지 않은 메인) 입력에 STEP_DONE이 없는 단계(id = null 포함)가 0개. */
    NO_PENDING_STEP,

    /** (완수한 메인 = BONUS_MAIN_CLEAR 있음) 입력의 id 집합이 원래와 다르거나 id = null인 줄이 있다. */
    STEPS_LOCKED,
}

/** R10. 기록이 없으면 실제 삭제, 있으면 보관. */
enum class DeleteMode { HARD_DELETE, ARCHIVE }

/** R10. 저장된 단계 하나의 삭제 검사 결과. */
enum class StepDeleteCheck { ALLOWED, STEP_DONE, TOO_FEW_STEPS, NO_PENDING_LEFT, QUEST_CLEARED }

/** 새 단계 한 줄(저장할 제목과 position). */
data class StepInsert(val title: String, val position: Int)

/** 단계 편집의 저장 계획. :app이 한 트랜잭션에서 deleteIds를 지우고, updates를 갱신하고, inserts를 넣는다. */
data class StepEditPlan(
    /** 남는 기존 단계: id·questId 유지, title(trim)·position(= 입력 index)만 새 값. */
    val updates: List<MainQuestStep>,
    /** id = null인 줄: title(trim), position = 입력 index. */
    val inserts: List<StepInsert>,
    /** 원래 단계 중 입력에 없는 것(검증을 통과했다면 전부 미완료 단계). */
    val deleteIds: List<Long>,
)

/** R10·R11. 편집 가능 여부와 입력 검증. 실제 저장은 :app이 한다. */
object EditRules {
    /** 글자 수 = 유니코드 코드 포인트 수. */
    fun length(text: String): Int = text.codePointCount(0, text.length)

    /** R11. 그 종류의 활성 퀘스트 수(보관되지 않고 끝나지 않은 것). */
    fun activeCount(data: GameData, type: QuestType): Int =
        data.quests.count { it.type == type && !it.archived && !QuestRules.isFinished(it, data.ledger) }

    /** activeCount < GameRules.maxActive(type). */
    fun canCreate(data: GameData, type: QuestType): Boolean = activeCount(data, type) < GameRules.maxActive(type)

    /** 활성 일일 퀘스트가 7개 이상인가(폼의 권유 문구. 막지 않는다). */
    fun showDailySoftHint(data: GameData): Boolean =
        activeCount(data, QuestType.DAILY) >= GameRules.DAILY_SOFT_HINT_COUNT

    /**
     * R11. 새 퀘스트 검증. 오류가 없으면 빈 집합.
     * 제목: trim 후 0자 → TITLE_EMPTY, 30자 초과 → TITLE_TOO_LONG. 메모 200자 초과 → MEMO_TOO_LONG.
     * WEEKLY: weeklyTarget이 1..6이 아님 → WEEKLY_TARGET_OUT_OF_RANGE. ONCE·MAIN: dueDate < today → DUE_DATE_IN_PAST.
     * MAIN: 단계 수·제목 검사, id != null인 줄 → UNKNOWN_STEP_ID. 그 종류의 한도가 참 → LIMIT_REACHED.
     */
    fun validateNewQuest(input: QuestInput, data: GameData, today: LocalDate): Set<QuestInputError> {
        val errors = commonErrors(input, input.type, today, keptDueDate = null)
        if (input.type == QuestType.MAIN) {
            errors += stepShapeErrors(input.steps)
            if (input.steps.any { it.id != null }) errors += QuestInputError.UNKNOWN_STEP_ID
        }
        if (!canCreate(data, input.type)) errors += QuestInputError.LIMIT_REACHED
        return errors
    }

    /**
     * R10·R11. 수정 검증. validateNewQuest와 같되: 종류는 original.type으로 고정, LIMIT_REACHED를 검사하지 않고,
     * dueDate가 original.dueDate와 같으면 과거여도 허용한다.
     * MAIN의 단계는 input.steps를 "수정 후의 전체 단계"로 보고 원래 단계·원장과 비교한다
     * (UNKNOWN_STEP_ID, DONE_STEP_REMOVED, 완수했으면 STEPS_LOCKED, 아니면 NO_PENDING_STEP).
     * 예: A(완료)·B·C → 입력 [A, C] 통과 / [A] → {TOO_FEW_STEPS, NO_PENDING_STEP} / [B, C] → {DONE_STEP_REMOVED}.
     */
    fun validateQuestEdit(input: QuestInput, original: Quest, data: GameData, today: LocalDate): Set<QuestInputError> {
        val errors = commonErrors(input, original.type, today, keptDueDate = original.dueDate)
        if (original.type == QuestType.MAIN) errors += editStepErrors(original, input.steps, data)
        return errors
    }

    /**
     * 폼의 단계 줄 × 판정: steps에서 index 줄을 뺀 목록으로 검증했을 때 새 오류가 생기지 않는가
     * (errors(뺀 목록) − errors(steps) 가 비어 있음). original == null이면 validateNewQuest, 아니면 validateQuestEdit로 검증한다.
     */
    fun canRemoveStepRow(original: Quest?, input: QuestInput, index: Int, data: GameData, today: LocalDate): Boolean {
        require(index in input.steps.indices) { "index out of range: $index" }
        val removed = input.copy(steps = input.steps.filterIndexed { i, _ -> i != index })
        fun errorsOf(candidate: QuestInput) = if (original == null) {
            validateNewQuest(candidate, data, today)
        } else {
            validateQuestEdit(candidate, original, data, today)
        }
        return (errorsOf(removed) - errorsOf(input)).isEmpty()
    }

    /**
     * R10. 단계 편집의 저장 계획. validateQuestEdit에 단계 관련 오류가 없을 때만 부른다(있으면 require 실패).
     * 기존 단계는 id를 유지한 채 title·position만 갱신한다.
     * 예: 원래 A(id 1, pos 0)·B(2, 1)·C(3, 2), 입력 [C, A, 새 D]
     *     → updates [C(pos 0), A(pos 1)], inserts [D(pos 2)], deleteIds [2].
     */
    fun planStepEdit(original: Quest, steps: List<StepInput>, data: GameData): StepEditPlan {
        require(original.type == QuestType.MAIN) { "quest ${original.id} is not a main quest" }
        val errors = editStepErrors(original, steps, data)
        require(errors.isEmpty()) { "step input is invalid: $errors" }
        val originalSteps = QuestRules.stepsOf(original.id, data.steps)
        val byId = originalSteps.associateBy { it.id }
        val updates = mutableListOf<MainQuestStep>()
        val inserts = mutableListOf<StepInsert>()
        steps.forEachIndexed { index, row ->
            val title = row.title.trim()
            if (row.id == null) {
                inserts += StepInsert(title, index)
            } else {
                updates += byId.getValue(row.id).copy(title = title, position = index)
            }
        }
        val keptIds = steps.mapNotNull { it.id }.toSet()
        return StepEditPlan(
            updates = updates,
            inserts = inserts,
            deleteIds = originalSteps.filter { it.id !in keptIds }.map { it.id },
        )
    }

    /** 새 퀘스트의 sortOrder = 같은 종류(보관 포함)의 최댓값 + 1. 없으면 0. */
    fun nextSortOrder(data: GameData, type: QuestType): Int =
        data.quests.filter { it.type == type }.maxOfOrNull { it.sortOrder }?.plus(1) ?: 0

    /** R10. 퀘스트 삭제 방식: questId가 같은 원장 행이 있으면 ARCHIVE, 없으면 HARD_DELETE. */
    fun questDeleteMode(questId: Long, ledger: List<XpEvent>): DeleteMode =
        if (LedgerQueries.hasQuestRows(ledger, questId)) DeleteMode.ARCHIVE else DeleteMode.HARD_DELETE

    /** R10. 복원 가능한가: 끝난 퀘스트는 항상 true, 아니면 canCreate(data, quest.type). */
    fun canRestoreQuest(quest: Quest, data: GameData): Boolean =
        QuestRules.isFinished(quest, data.ledger) || canCreate(data, quest.type)

    /**
     * R10. 폼의 [+ 단계 추가] 활성 여부. original == null(새 퀘스트)이면 steps.size < 10.
     * 아니면 original이 MAIN이고 보관되지 않았고 BONUS_MAIN_CLEAR가 없고 steps.size < 10.
     */
    fun canAddStep(original: Quest?, steps: List<StepInput>, data: GameData): Boolean {
        if (steps.size >= GameRules.MAIN_STEPS_MAX) return false
        if (original == null) return true
        return original.type == QuestType.MAIN && !original.archived &&
            !QuestRules.hasMainClear(original.id, data.ledger)
    }

    /**
     * R10. 저장된 상태 기준의 단계 하나 삭제 검사(위에서부터): 퀘스트가 완수됨 → QUEST_CLEARED / 그 단계에 STEP_DONE 있음 → STEP_DONE /
     * 삭제 후 전체 단계 < 2 → TOO_FEW_STEPS / 삭제 후 미완료 단계 0 → NO_PENDING_LEFT / 그 밖 → ALLOWED.
     * 폼(저장 전 추가·삭제가 섞임)에서는 canRemoveStepRow를 쓴다.
     */
    fun checkStepDelete(step: MainQuestStep, data: GameData): StepDeleteCheck {
        if (QuestRules.hasMainClear(step.questId, data.ledger)) return StepDeleteCheck.QUEST_CLEARED
        val done = QuestRules.doneStepIds(step.questId, data.ledger)
        if (step.id in done) return StepDeleteCheck.STEP_DONE
        val remaining = QuestRules.stepsOf(step.questId, data.steps).filter { it.id != step.id }
        if (remaining.size < GameRules.MAIN_STEPS_MIN) return StepDeleteCheck.TOO_FEW_STEPS
        if (remaining.none { it.id !in done }) return StepDeleteCheck.NO_PENDING_LEFT
        return StepDeleteCheck.ALLOWED
    }

    /** 완료 행에 기록할 statId: quest.statId의 능력치가 있고 보관되지 않았으면 그 id, 아니면 null. */
    fun effectiveStatId(quest: Quest, stats: List<Stat>): Long? = activeStat(quest, stats)?.id

    /** R10. 능력치 삭제 방식: statId가 같은 원장 행이 있으면 ARCHIVE, 없으면 HARD_DELETE. */
    fun statDeleteMode(statId: Long, ledger: List<XpEvent>): DeleteMode =
        if (LedgerQueries.hasStatRows(ledger, statId)) DeleteMode.ARCHIVE else DeleteMode.HARD_DELETE

    /** 활성 능력치 수 ≥ 2 일 때만 삭제(보관)할 수 있다. */
    fun canDeleteStat(stats: List<Stat>): Boolean = stats.count { !it.archived } > GameRules.MIN_ACTIVE_STATS

    /** 활성 능력치 수 < 8 일 때만 추가·복원할 수 있다. */
    fun canAddStat(stats: List<Stat>): Boolean = stats.count { !it.archived } < GameRules.MAX_ACTIVE_STATS

    /** trim 후 1~6자. */
    fun isValidStatName(name: String): Boolean = length(name.trim()) in 1..GameRules.STAT_NAME_MAX

    /** trim 후 비어 있으면 "모험가", 8자를 넘으면 앞 8자. */
    fun normalizeNickname(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return GameRules.DEFAULT_NICKNAME
        if (length(trimmed) <= GameRules.NICKNAME_MAX) return trimmed
        return trimmed.substring(0, trimmed.offsetByCodePoints(0, GameRules.NICKNAME_MAX))
    }

    /** 이 능력치에 연결된 퀘스트 수(보관 포함). 확인 대화상자의 {n}. */
    fun linkedQuestCount(statId: Long, quests: List<Quest>): Int = quests.count { it.statId == statId }

    /** 제목·메모·목표 횟수·마감일. keptDueDate와 같은 마감일은 과거여도 허용한다. */
    private fun commonErrors(
        input: QuestInput,
        type: QuestType,
        today: LocalDate,
        keptDueDate: LocalDate?,
    ): MutableSet<QuestInputError> {
        val errors = linkedSetOf<QuestInputError>()
        val titleLength = length(input.title.trim())
        if (titleLength == 0) errors += QuestInputError.TITLE_EMPTY
        if (titleLength > GameRules.TITLE_MAX) errors += QuestInputError.TITLE_TOO_LONG
        if (length(input.memo) > GameRules.MEMO_MAX) errors += QuestInputError.MEMO_TOO_LONG
        if (type == QuestType.WEEKLY &&
            input.weeklyTarget !in GameRules.WEEKLY_TARGET_MIN..GameRules.WEEKLY_TARGET_MAX
        ) {
            errors += QuestInputError.WEEKLY_TARGET_OUT_OF_RANGE
        }
        val due = input.dueDate
        if ((type == QuestType.ONCE || type == QuestType.MAIN) && due != null && due < today && due != keptDueDate) {
            errors += QuestInputError.DUE_DATE_IN_PAST
        }
        return errors
    }

    /** 단계 수와 단계 제목. */
    private fun stepShapeErrors(steps: List<StepInput>): Set<QuestInputError> {
        val errors = linkedSetOf<QuestInputError>()
        if (steps.size < GameRules.MAIN_STEPS_MIN) errors += QuestInputError.TOO_FEW_STEPS
        if (steps.size > GameRules.MAIN_STEPS_MAX) errors += QuestInputError.TOO_MANY_STEPS
        for (step in steps) {
            val length = length(step.title.trim())
            if (length == 0) errors += QuestInputError.STEP_TITLE_EMPTY
            if (length > GameRules.STEP_TITLE_MAX) errors += QuestInputError.STEP_TITLE_TOO_LONG
        }
        return errors
    }

    /** 수정 폼의 단계 목록 전체를 원래 단계·원장과 비교한다(R10 "폼의 단계 편집은 한 번에 저장한다"). */
    private fun editStepErrors(original: Quest, steps: List<StepInput>, data: GameData): Set<QuestInputError> {
        val errors = linkedSetOf<QuestInputError>()
        errors += stepShapeErrors(steps)
        val originalIds = QuestRules.stepsOf(original.id, data.steps).map { it.id }.toSet()
        val inputIds = steps.mapNotNull { it.id }
        if (inputIds.any { it !in originalIds } || inputIds.size != inputIds.toSet().size) {
            errors += QuestInputError.UNKNOWN_STEP_ID
        }
        val done = QuestRules.doneStepIds(original.id, data.ledger) intersect originalIds
        if (done.any { it !in inputIds }) errors += QuestInputError.DONE_STEP_REMOVED
        if (QuestRules.hasMainClear(original.id, data.ledger)) {
            if (inputIds.toSet() != originalIds || steps.any { it.id == null }) errors += QuestInputError.STEPS_LOCKED
        } else if (steps.none { it.id == null || it.id !in done }) {
            errors += QuestInputError.NO_PENDING_STEP
        }
        return errors
    }
}
