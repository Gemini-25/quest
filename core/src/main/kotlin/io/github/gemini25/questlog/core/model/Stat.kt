package io.github.gemini25.questlog.core.model

/** 능력치 정의. XP·레벨은 저장하지 않고 원장에서 파생한다(R4). */
data class Stat(
    val id: Long,
    /** 1~6자. */
    val name: String,
    /** 고를 수 있는 16종 아이콘 키 중 하나. */
    val iconKey: String,
    /** 0..7. */
    val colorIndex: Int,
    val sortOrder: Int,
    val archived: Boolean = false,
    /** 기본 능력치의 고정 키(body, wisdom, …). 사용자가 만든 능력치는 null. */
    val seedKey: String? = null,
)
