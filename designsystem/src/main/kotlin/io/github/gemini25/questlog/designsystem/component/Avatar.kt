package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import io.github.gemini25.questlog.designsystem.sprite.PixelSprite
import io.github.gemini25.questlog.designsystem.sprite.SpriteLayer
import io.github.gemini25.questlog.designsystem.sprite.SpritePalette
import io.github.gemini25.questlog.designsystem.sprite.Sprites
import io.github.gemini25.questlog.designsystem.sprite.SpriteImageLayer
import io.github.gemini25.questlog.designsystem.sprite.drawSpriteImages
import io.github.gemini25.questlog.designsystem.sprite.toImages
import io.github.gemini25.questlog.designsystem.sprite.spriteDotPx
import io.github.gemini25.questlog.designsystem.theme.LocalReduceMotion
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelMotion
import io.github.gemini25.questlog.designsystem.theme.uiDotPx
import kotlinx.coroutines.delay

/** 아바타 단계의 범위. */
const val AVATAR_MIN_STAGE = 1
const val AVATAR_MAX_STAGE = 8

private const val AVATAR_GRID = 24

// 숨쉬기 프레임 2에서 그대로 두는 다리·바닥(18~23행)의 첫 행.
private const val BREATH_SPLIT_ROW = 18

/**
 * 레벨에 따라 모습이 바뀌는 픽셀 아바타(5절). 크기는 `24 × dotSize`.
 *
 * @param stage 1..8로 자른다.
 * @param hairIndex 머리색 0..5, [skinIndex] 피부색 0..3.
 * @param animated 숨쉬기·별 조각 교대. 연출 줄이기면 프레임 1에서 멈춘다.
 * @param silhouette 있으면 애니메이션 없이 이 한 색으로 그린다(다음 모습 안내, 변신 깜박임).
 * @param jumpKey 값이 바뀔 때마다 8dp 점프를 한 번 재생한다(처음 값에서는 재생하지 않는다).
 */
@Composable
fun Avatar(
    stage: Int,
    hairIndex: Int,
    skinIndex: Int,
    dotSize: Dp,
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    silhouette: Color? = null,
    jumpKey: Any? = null,
    contentDescription: String? = null,
) {
    val s = stage.coerceIn(AVATAR_MIN_STAGE, AVATAR_MAX_STAGE)
    val reduceMotion = LocalReduceMotion.current
    val moving = animated && silhouette == null && !reduceMotion
    val breath = rememberPixelTick(if (moving) PixelMotion.BREATH_FRAME_TICKS * 2 else 1)
    val fx = rememberPixelTick(if (moving && s == AVATAR_MAX_STAGE) PixelMotion.AVATAR_FX_FRAME_TICKS * 2 else 1)

    // 숨쉬기 2프레임 × 별 조각 2프레임의 비트맵을 단계·팔레트가 바뀔 때만 준비한다(그리기는 고르기만 한다).
    val frames = remember(s, hairIndex, skinIndex, silhouette) {
        AvatarFrames(
            stage = s,
            palette = SpritePalette(
                hair = PixelColors.hair(hairIndex),
                skin = PixelColors.skin(skinIndex),
                silhouette = silhouette,
            ),
        )
    }

    var jumping by remember { mutableStateOf(false) }
    val lastJumpKey = remember { mutableStateOf(jumpKey) }
    LaunchedEffect(jumpKey) {
        if (jumpKey == lastJumpKey.value) return@LaunchedEffect
        lastJumpKey.value = jumpKey
        if (reduceMotion || silhouette != null) return@LaunchedEffect
        jumping = true
        delay(PixelMotion.millis(PixelMotion.JUMP_TICKS))
        jumping = false
    }

    val density = LocalDensity.current
    val dotPx = density.spriteDotPx(dotSize)
    val jumpPx = with(density) { uiDotPx() } * 4
    val semantics = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            role = Role.Image
        }
    } else {
        Modifier
    }
    Spacer(
        modifier
            .then(semantics)
            .layout { measurable, _ ->
                val size = AVATAR_GRID * dotPx
                val placeable = measurable.measure(Constraints.fixed(size, size))
                layout(size, size) { placeable.place(0, 0) }
            }
            .drawBehind {
                val layers = frames.layers(
                    breathFrame2 = breath.value >= PixelMotion.BREATH_FRAME_TICKS,
                    fxFrameB = fx.value >= PixelMotion.AVATAR_FX_FRAME_TICKS,
                )
                drawSpriteImages(layers, dotPx, offsetY = if (jumping) -jumpPx else 0)
            },
    )
}

/** 한 단계·팔레트의 그릴 준비가 끝난 프레임들. 효과 레이어는 8단계에만 있다. */
private class AvatarFrames(stage: Int, palette: SpritePalette) {
    private val withFx = stage == AVATAR_MAX_STAGE

    // [숨쉬기 프레임 2 여부 × 2 + 별 조각 프레임 b 여부]
    private val frames: List<List<SpriteImageLayer>> = List(4) { i ->
        buildList {
            add(SpriteLayer(AvatarArt.composite(stage, breathFrame2 = i >= 2), palette))
            if (withFx) add(SpriteLayer(Sprites.orFallback(if (i % 2 == 1) "avatar_s8_fx_b" else "avatar_s8_fx_a"), palette))
        }.toImages()
    }

    fun layers(breathFrame2: Boolean, fxFrameB: Boolean): List<SpriteImageLayer> =
        frames[(if (breathFrame2) 2 else 0) + (if (fxFrameB && withFx) 1 else 0)]
}

/** 아바타 레이어를 한 장으로 합친 격자. 단계·숨쉬기 프레임마다 한 번만 만든다. */
internal object AvatarArt {
    private val cache = HashMap<Pair<Int, Boolean>, PixelSprite>()

    /** 뒤 → 몸 → 앞 순서로 겹친 [stage]의 그림. [breathFrame2]면 0~17행을 1도트 아래로 내린다. */
    fun composite(stage: Int, breathFrame2: Boolean): PixelSprite = synchronized(cache) {
        cache.getOrPut(stage to breathFrame2) { build(stage, breathFrame2) }
    }

    // 아래에서 위로. 효과 레이어는 따로 그린다.
    private fun layerKeys(stage: Int): List<String> = listOfNotNull(
        "avatar_s${stage}_back".takeIf { Sprites[it] != null },
        "avatar_body",
        "avatar_s${stage}_front",
    )

    private fun build(stage: Int, breathFrame2: Boolean): PixelSprite {
        val flat = Array(AVATAR_GRID) { CharArray(AVATAR_GRID) { '.' } }
        for (key in layerKeys(stage)) {
            val layer = Sprites.orFallback(key)
            for (y in 0 until AVATAR_GRID) for (x in 0 until AVATAR_GRID) {
                val c = layer[x, y]
                if (c != '.') flat[y][x] = c
            }
        }
        if (!breathFrame2) return PixelSprite(AVATAR_GRID, AVATAR_GRID, flat.map { String(it) })
        val moved = Array(AVATAR_GRID) { CharArray(AVATAR_GRID) { '.' } }
        for (y in BREATH_SPLIT_ROW until AVATAR_GRID) flat[y].copyInto(moved[y])
        for (y in 0 until BREATH_SPLIT_ROW) for (x in 0 until AVATAR_GRID) {
            val c = flat[y][x]
            if (c != '.') moved[y + 1][x] = c
        }
        return PixelSprite(AVATAR_GRID, AVATAR_GRID, moved.map { String(it) })
    }
}
