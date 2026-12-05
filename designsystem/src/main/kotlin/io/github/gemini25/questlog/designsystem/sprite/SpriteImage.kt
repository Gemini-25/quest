package io.github.gemini25.questlog.designsystem.sprite

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/** 스프라이트 한 도트의 px. `max(1, round(dotSize × density))`. */
fun Density.spriteDotPx(dotSize: Dp): Int = maxOf(1, (dotSize.value * density).roundToInt())

/**
 * 스프라이트 한 장을 도트 격자 그대로 그린다. 크기는 `격자 × dotPx`(px)로 스스로 정한다.
 *
 * @param key [Sprites]의 키. 없는 키면 `ui_question`을 그린다.
 * @param dotSize 한 도트의 크기. 1·2·3·4·6dp만 쓴다.
 * @param tint `1`/`2` 글자의 색. 없으면 `text`/`textSub`.
 * @param silhouette 있으면 투명이 아닌 모든 도트를 이 색으로 그린다.
 * @param contentDescription null이면 장식으로 보고 접근성 트리에서 숨긴다.
 */
@Composable
fun SpriteImage(
    key: String,
    dotSize: Dp,
    modifier: Modifier = Modifier,
    tint: SpriteTint? = null,
    silhouette: Color? = null,
    contentDescription: String? = null,
) {
    val sprite = Sprites.orFallback(key)
    val layers = remember(sprite, tint, silhouette) {
        listOf(SpriteLayer(sprite, SpritePalette(tint = tint, silhouette = silhouette)))
    }
    SpriteStack(layers, sprite.width, sprite.height, dotSize, modifier, contentDescription)
}

/** 같은 원점에 겹쳐 그릴 스프라이트 한 장. [dx]·[dy]는 도트 단위 위치. */
@Immutable
internal data class SpriteLayer(
    val sprite: PixelSprite,
    val palette: SpritePalette = SpritePalette(),
    val dx: Int = 0,
    val dy: Int = 0,
)

/** [layers]를 아래에서 위로 겹쳐 그리는 `gridWidth × gridHeight` 도트 크기의 그림. */
@Composable
internal fun SpriteStack(
    layers: List<SpriteLayer>,
    gridWidth: Int,
    gridHeight: Int,
    dotSize: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val dotPx = LocalDensity.current.spriteDotPx(dotSize)
    // 비트맵은 레이어가 바뀔 때만 찾는다. 그리기(틱마다 다시 그리는 화면 포함)는 할당 없이 그 목록만 쓴다.
    val images = remember(layers) { layers.toImages() }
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
                val w = gridWidth * dotPx
                val h = gridHeight * dotPx
                val placeable = measurable.measure(Constraints.fixed(w, h))
                layout(w, h) { placeable.place(0, 0) }
            }
            .drawBehind { drawSpriteImages(images, dotPx) },
    )
}

/** 그릴 준비가 끝난 레이어 한 장: 격자 크기(1도트 = 1px)의 비트맵과 도트 단위 위치. */
@Immutable
internal class SpriteImageLayer(val image: ImageBitmap, val width: Int, val height: Int, val dx: Int, val dy: Int)

/** (스프라이트, 팔레트)마다 캐시된 비트맵을 찾아 그릴 준비를 한다. 컴포지션에서 한 번만 부른다. */
internal fun List<SpriteLayer>.toImages(): List<SpriteImageLayer> = map { layer ->
    SpriteImageLayer(layer.sprite.toImageBitmap(layer.palette), layer.sprite.width, layer.sprite.height, layer.dx, layer.dy)
}

/** 레이어들을 (0, 0)에서부터 `dotPx` 배율로 그린다. 확대는 최근접 이웃(필터 없음)이다. */
internal fun DrawScope.drawSpriteImages(layers: List<SpriteImageLayer>, dotPx: Int, offsetY: Int = 0) {
    for (i in layers.indices) {
        val layer = layers[i]
        drawImage(
            image = layer.image,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(layer.width, layer.height),
            dstOffset = IntOffset(layer.dx * dotPx, layer.dy * dotPx + offsetY),
            dstSize = IntSize(layer.width * dotPx, layer.height * dotPx),
            filterQuality = FilterQuality.None,
        )
    }
}
