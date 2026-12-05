package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.pixelFrame
import io.github.gemini25.questlog.designsystem.theme.uiDotPx
import kotlin.math.roundToInt

private val SceneHeight = 128.dp
// 바닥 띠 16dp = 8도트.
private const val GROUND_BAND_DOTS = 8
private val FeetLift = 8.dp
private val EmblemGap = 12.dp
private const val AVATAR_CENTER = 0.35f
private const val CAMPFIRE_CENTER = 0.68f

// (너비에 대한 비율, y dp). 1·4·7번째는 십자, 나머지는 점.
private val Stars = listOf(
    0.08f to 12, 0.22f to 36, 0.37f to 8, 0.52f to 28,
    0.66f to 14, 0.81f to 40, 0.93f to 20, 0.45f to 52,
)
private val CrossStars = setOf(0, 3, 6)

/**
 * 캐릭터 화면의 모닥불 장면(6.4절). 높이 128dp, 너비는 받은 폭 전체.
 * 밤하늘(별 8개) + 바닥 띠 위에 아바타(가로 35%)와 모닥불(가로 68%)을 세우고, 수호 문양은 아바타 왼쪽 위에 둔다.
 *
 * @param avatar 96dp 아바타(`Avatar(dotSize = 4.dp)`).
 * @param campfire 64dp 모닥불(`Campfire(dotSize = 4.dp)`).
 * @param emblem 24dp 능력치 아이콘. 없으면 생략.
 */
@Composable
fun CampScene(
    modifier: Modifier = Modifier,
    avatar: @Composable () -> Unit,
    campfire: @Composable () -> Unit,
    emblem: (@Composable () -> Unit)? = null,
) {
    Layout(
        contents = listOf(avatar, campfire, emblem ?: {}),
        modifier = modifier
            .fillMaxWidth()
            .height(SceneHeight)
            .pixelFrame(fill = PixelColors.bg)
            .drawBehind { drawNightSky() },
    ) { (avatarMeasurables, campfireMeasurables, emblemMeasurables), constraints ->
        val loose = Constraints(maxWidth = constraints.maxWidth, maxHeight = constraints.maxHeight)
        val avatarPlaceables = avatarMeasurables.map { it.measure(loose) }
        val campfirePlaceables = campfireMeasurables.map { it.measure(loose) }
        val emblemPlaceables = emblemMeasurables.map { it.measure(loose) }
        val width = constraints.maxWidth
        val height = constraints.constrainHeight(SceneHeight.roundToPx())
        val dot = uiDotPx()
        val bottom = height - FeetLift.roundToPx()
        layout(width, height) {
            val avatarW = avatarPlaceables.maxOfOrNull { it.width } ?: 0
            val avatarH = avatarPlaceables.maxOfOrNull { it.height } ?: 0
            val avatarX = snap(width * AVATAR_CENTER - avatarW / 2f, dot)
            val avatarY = bottom - avatarH
            avatarPlaceables.forEach { it.place(avatarX, avatarY) }
            campfirePlaceables.forEach {
                it.place(snap(width * CAMPFIRE_CENTER - it.width / 2f, dot), bottom - it.height)
            }
            emblemPlaceables.forEach {
                it.place(avatarX - EmblemGap.roundToPx() - it.width, avatarY)
            }
        }
    }
}

private fun snap(px: Float, dot: Int): Int = (px / dot).roundToInt() * dot

private fun DrawScope.drawNightSky() {
    val dot = uiDotPx().toFloat()
    val w = size.width
    val h = size.height
    val band = GROUND_BAND_DOTS * dot
    drawRect(PixelColors.panelHi, Offset(dot, h - dot - band), Size(w - 2 * dot, band))
    drawRect(PixelColors.panelLine, Offset(dot, h - dot - band - dot), Size(w - 2 * dot, dot))
    Stars.forEachIndexed { i, (ratio, yDp) ->
        val x = snap(w * ratio, dot.toInt()).toFloat()
        val y = snap(yDp.dp.toPx(), dot.toInt()).toFloat()
        if (i in CrossStars) {
            drawCross(PixelColors.text, x, y, dot)
        } else {
            drawRect(PixelColors.textSub, Offset(x, y), Size(dot, dot))
        }
    }
}

private fun DrawScope.drawCross(color: Color, x: Float, y: Float, dot: Float) {
    drawRect(color, Offset(x, y), Size(dot, dot))
    drawRect(color, Offset(x - dot, y), Size(dot, dot))
    drawRect(color, Offset(x + dot, y), Size(dot, dot))
    drawRect(color, Offset(x, y - dot), Size(dot, dot))
    drawRect(color, Offset(x, y + dot), Size(dot, dot))
}
