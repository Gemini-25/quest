package io.github.gemini25.questlog.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import io.github.gemini25.questlog.designsystem.sprite.ArtColors
import io.github.gemini25.questlog.designsystem.sprite.SpriteLayer
import io.github.gemini25.questlog.designsystem.sprite.SpritePalette
import io.github.gemini25.questlog.designsystem.sprite.SpriteStack
import io.github.gemini25.questlog.designsystem.sprite.Sprites
import io.github.gemini25.questlog.designsystem.theme.LocalReduceMotion
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelMotion

/** 모닥불(연속 기록)의 상태. */
enum class CampfireState {
    /** 오늘 완료가 있다: 프레임 a·b가 번갈아 타오른다. */
    BURNING,

    /** 어제까지 이어졌고 오늘은 아직: 프레임 a를 잔불 색으로 멈춰 그린다. */
    EMBER,

    /** 꺼짐: 단계와 무관하게 장작만. */
    OUT,
}

/** 모닥불 단계의 범위. */
const val CAMPFIRE_MAX_STAGE = 5

private const val CAMPFIRE_GRID = 16

// 잔불: 밝은 색을 한 단계씩 어둡게 바꾼다(6.3절).
private val EmberPalette = SpritePalette(
    overrides = mapOf(
        'W' to PixelColors.ember,
        'Y' to PixelColors.emberDeep,
        'O' to PixelColors.redDeep,
        'C' to PixelColors.frostDeep,
        'c' to ArtColors.nightSkyShade,
    ),
)

/**
 * 모닥불(6.3절). 크기는 `16 × dotSize`.
 *
 * @param stage 0..5로 자른다(장작 · 불씨 · 작은 불꽃 · 모닥불 · 큰 모닥불 · 푸른 불꽃).
 */
@Composable
fun Campfire(
    stage: Int,
    state: CampfireState,
    dotSize: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val s = stage.coerceIn(0, CAMPFIRE_MAX_STAGE)
    val flickers = state == CampfireState.BURNING && s > 0 && !LocalReduceMotion.current
    val tick = rememberPixelTick(if (flickers) PixelMotion.CAMPFIRE_FRAME_TICKS * 2 else 1)
    val frameB = tick.value >= PixelMotion.CAMPFIRE_FRAME_TICKS
    val layers = remember(s, state, frameB) {
        listOf(SpriteLayer(Sprites.orFallback(campfireKey(s, state, frameB)), campfirePalette(state)))
    }
    SpriteStack(layers, CAMPFIRE_GRID, CAMPFIRE_GRID, dotSize, modifier, contentDescription)
}

/** 단계·상태·프레임에 맞는 스프라이트 키. */
internal fun campfireKey(stage: Int, state: CampfireState, frameB: Boolean): String = when {
    state == CampfireState.OUT || stage == 0 -> "campfire_0"
    state == CampfireState.BURNING && frameB -> "campfire_${stage}_b"
    else -> "campfire_${stage}_a"
}

private fun campfirePalette(state: CampfireState): SpritePalette =
    if (state == CampfireState.EMBER) EmberPalette else SpritePalette()
