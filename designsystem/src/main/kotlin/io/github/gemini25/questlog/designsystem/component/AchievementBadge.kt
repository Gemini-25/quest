package io.github.gemini25.questlog.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.sprite.SpriteLayer
import io.github.gemini25.questlog.designsystem.sprite.SpritePalette
import io.github.gemini25.questlog.designsystem.sprite.SpriteStack
import io.github.gemini25.questlog.designsystem.sprite.SpriteTint
import io.github.gemini25.questlog.designsystem.sprite.Sprites
import io.github.gemini25.questlog.designsystem.theme.PixelColors

/** 휘장 등급. 색으로만 구분되므로 대체 텍스트에 등급 이름을 반드시 넣는다. */
enum class BadgeTier { BRONZE, SILVER, GOLD, STAR }

/** 휘장의 해금 상태. */
enum class BadgeState {
    /** 해금: 등급 색 틀 + 아이콘 + (금·별) 덧그림. */
    UNLOCKED,

    /** 잠김: 어두운 틀 + `textDim` 아이콘 실루엣. */
    LOCKED,

    /** 숨김(미해금): 잠긴 틀 + 물음표 실루엣. */
    HIDDEN,
}

private const val BADGE_GRID = 16
private const val BADGE_ICON_OFFSET = 2

private val LockedFramePalette = SpritePalette(tint = SpriteTint(PixelColors.panelLine, PixelColors.panelLine))
private val LockedIconPalette = SpritePalette(silhouette = PixelColors.textDim)
private val GoldIconPalette = SpritePalette(tint = SpriteTint(PixelColors.gold, PixelColors.goldShade))

/**
 * 업적 휘장(6.2절) = 등급 틀 × 아이콘 12 × 12. 크기는 `16 × dotSize`(2dp 또는 3dp).
 *
 * 틴트 아이콘(`stat_*`·`ui_*`)은 금색으로, 종류·업적 아이콘은 고정 색 그대로 그린다.
 */
@Composable
fun AchievementBadge(
    tier: BadgeTier,
    iconKey: String,
    modifier: Modifier = Modifier,
    state: BadgeState = BadgeState.UNLOCKED,
    dotSize: Dp = 3.dp,
    contentDescription: String? = null,
) {
    val layers = remember(tier, iconKey, state) { badgeLayers(tier, iconKey, state) }
    SpriteStack(layers, BADGE_GRID, BADGE_GRID, dotSize, modifier, contentDescription)
}

/** 6.2절의 겹치는 순서: 틀 → 아이콘(2, 2) → 반짝임(금·별) → 십자 반짝임(별). */
internal fun badgeLayers(tier: BadgeTier, iconKey: String, state: BadgeState): List<SpriteLayer> {
    val frame = Sprites.orFallback("badge_frame")
    return when (state) {
        BadgeState.UNLOCKED -> buildList {
            add(SpriteLayer(frame, SpritePalette(tint = PixelColors.badge(tier))))
            add(SpriteLayer(Sprites.orFallback(iconKey), GoldIconPalette, BADGE_ICON_OFFSET, BADGE_ICON_OFFSET))
            if (tier == BadgeTier.GOLD || tier == BadgeTier.STAR) {
                add(SpriteLayer(Sprites.orFallback("badge_shine")))
            }
            if (tier == BadgeTier.STAR) add(SpriteLayer(Sprites.orFallback("badge_sparkle")))
        }
        BadgeState.LOCKED -> listOf(
            SpriteLayer(frame, LockedFramePalette),
            SpriteLayer(Sprites.orFallback(iconKey), LockedIconPalette, BADGE_ICON_OFFSET, BADGE_ICON_OFFSET),
        )
        BadgeState.HIDDEN -> listOf(
            SpriteLayer(frame, LockedFramePalette),
            SpriteLayer(Sprites.orFallback(Sprites.FALLBACK_KEY), LockedIconPalette, BADGE_ICON_OFFSET, BADGE_ICON_OFFSET),
        )
    }
}
