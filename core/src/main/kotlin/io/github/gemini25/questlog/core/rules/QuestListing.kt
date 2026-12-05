package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.GameData
import io.github.gemini25.questlog.core.model.Quest
import io.github.gemini25.questlog.core.model.QuestType
import io.github.gemini25.questlog.core.model.Stat
import java.time.LocalDate

/** 퀘스트 탭의 한 줄. */
data class QuestListItem(
    val quest: Quest,
    val stat: Stat?,
    val weekly: WeeklyProgress?,
    val main: MainProgress?,
    val finishedDate: LocalDate?,
)

/** 퀘스트 탭(`quests`)의 세 목록. */
data class QuestLists(
    /** 보관되지 않고 끝나지 않은 것. 네 종류의 키가 항상 있다. (sortOrder, id) 순. */
    val active: Map<QuestType, List<QuestListItem>>,
    /** 보관되지 않고 끝난 ONCE·MAIN(오늘 끝낸 것 포함). finishedDate 최근순(같으면 id 내림차순). */
    val finished: List<QuestListItem>,
    /** 보관된 것. (종류 순서, sortOrder, id) 순. */
    val archived: List<QuestListItem>,
)

/** R6.3·R6.4·R11. 퀘스트 탭의 목록 구성. */
object QuestListing {
    /** 진행 중(종류별)·완료·보관함 목록. today는 주간 진행·오늘 완료 단계 계산에만 쓴다. */
    fun build(data: GameData, today: LocalDate): QuestLists {
        val items = data.quests.map { item(it, data, today) }
        val active = items.filter { !it.quest.archived && it.finishedDate == null }
        val active4 = QuestType.entries.associateWith { type ->
            active.filter { it.quest.type == type }.sortedWith(compareBy({ it.quest.sortOrder }, { it.quest.id }))
        }
        val finished = items.filter { !it.quest.archived && it.finishedDate != null }
            .sortedWith(compareByDescending<QuestListItem> { it.finishedDate }.thenByDescending { it.quest.id })
        val archived = items.filter { it.quest.archived }
            .sortedWith(compareBy({ it.quest.type.ordinal }, { it.quest.sortOrder }, { it.quest.id }))
        return QuestLists(active = active4, finished = finished, archived = archived)
    }

    private fun item(quest: Quest, data: GameData, today: LocalDate): QuestListItem = QuestListItem(
        quest = quest,
        stat = activeStat(quest, data.stats),
        weekly = if (quest.type == QuestType.WEEKLY) QuestRules.weeklyProgress(quest, data.ledger, today) else null,
        main = if (quest.type == QuestType.MAIN) {
            QuestRules.mainProgress(quest.id, data.steps, data.ledger, today)
        } else {
            null
        },
        finishedDate = QuestRules.finishedDate(quest, data.ledger),
    )
}
