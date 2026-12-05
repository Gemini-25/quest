package io.github.gemini25.questlog.core.model

import java.time.LocalDate

/** 퀘스트 종류. 생성 후 바꿀 수 없다(R6). */
enum class QuestType(val label: String) {
    DAILY("일일"),
    WEEKLY("주간"),
    ONCE("일회성"),
    MAIN("메인"),
}

/** R2. baseXp = 완료 1회의 XP. guide = 폼에 보여 주는 기준 문구. */
enum class Difficulty(val baseXp: Int, val stars: Int, val label: String, val guide: String) {
    EASY(10, 1, "쉬움", "5분 안팎, 마음먹으면 바로 되는 일"),
    NORMAL(20, 2, "보통", "15~30분, 약간의 의지가 필요한 일"),
    HARD(30, 3, "어려움", "1시간 이상이거나 자꾸 미루게 되는 일"),
}

/** 저장된 퀘스트 하나. 누적 카운터는 없고 진행 상태는 전부 원장에서 파생한다. */
data class Quest(
    val id: Long,
    /** 앞뒤 공백 없는 1~30자. */
    val title: String,
    /** 0~200자. */
    val memo: String = "",
    /** 생성 후 불변. */
    val type: QuestType,
    val difficulty: Difficulty,
    /** 연결 능력치. null = "없음". */
    val statId: Long? = null,
    /** WEEKLY만 1..6. 그 밖의 종류는 null. */
    val weeklyTarget: Int? = null,
    /** ONCE·MAIN만. 그 밖의 종류는 null. */
    val dueDate: LocalDate? = null,
    /** 만든 날의 today. */
    val createdDate: LocalDate,
    val archived: Boolean = false,
    /** 같은 종류 안의 순서. */
    val sortOrder: Int = 0,
)

/** 메인 퀘스트의 단계 하나. */
data class MainQuestStep(
    val id: Long,
    val questId: Long,
    /** 1~30자. */
    val title: String,
    /** 오름차순이 단계 순서(같으면 id). */
    val position: Int,
)
