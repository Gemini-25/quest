package io.github.gemini25.questlog.designsystem.sprite

/** 모든 스프라이트(70장)의 레지스트리. 키는 `40-design-system.md` 6.1절의 목록이다. */
object Sprites {
    /** 없는 키를 그릴 때 대신 쓰는 스프라이트. */
    const val FALLBACK_KEY = "ui_question"

    private val all: Map<String, PixelSprite> =
        iconSprites + campfireSprites + badgeSprites + avatarSprites + artSprites

    /** 키로 스프라이트를 찾는다. 없는 키면 null(그리는 쪽에서 `ui_question`으로 대신한다). */
    operator fun get(key: String): PixelSprite? = all[key]

    /** 등록된 모든 키. */
    val keys: Set<String> get() = all.keys

    internal fun orFallback(key: String): PixelSprite = all[key] ?: all.getValue(FALLBACK_KEY)
}
