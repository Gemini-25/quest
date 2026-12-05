package io.github.gemini25.questlog.designsystem.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** UI 도트 한 칸(2dp). 테두리·안쪽 선·아랫단의 두께 단위. */
val PixelDot = 2.dp

/** UI 도트 한 칸의 px. `round(2 × density)`, 최소 1. */
fun Density.uiDotPx(): Int = maxOf(1, (PixelDot.value * density).roundToInt())

/** 누를 수 있는 면의 아랫단 두께(도트 수). 4dp = 2도트. */
const val PIXEL_LIP_DOTS = 2

/**
 * 3.2절의 테두리: 바깥 `outline` 1d, 네 귀퉁이 1d × 1d는 비우고, 안쪽 면은 [fill]로 칠한다.
 * [innerLine]이 있으면 테두리 바로 안쪽에 1d 선을 한 바퀴 더 그린다(이 선의 귀퉁이는 자르지 않는다).
 * 그리기만 한다. 내용의 안쪽 여백은 부르는 쪽이 준다.
 */
fun Modifier.pixelFrame(
    fill: Color,
    border: Color = PixelColors.outline,
    innerLine: Color? = null,
): Modifier = drawBehind {
    drawPixelFrame(
        top = 0f,
        bottom = size.height,
        dot = uiDotPx().toFloat(),
        fill = fill,
        border = border,
        innerLine = innerLine,
    )
}

/**
 * 3.3절의 올라온 면. 레이아웃 높이 = 내용 높이 + 아랫단 4dp이고, 두 상태에서 높이가 같다.
 * 올라온 상태에서는 면 아래에 [lip] 아랫단이 보이고, [pressed]면 면과 내용이 4dp 내려앉아 아랫단이 사라진다.
 * 테두리는 `outline` 1d(귀퉁이 자름)이고 안쪽 여백은 부르는 쪽이 준다.
 */
fun Modifier.pixelRaised(face: Color, lip: Color, pressed: Boolean): Modifier =
    drawBehind {
        val dot = uiDotPx().toFloat()
        val lipPx = dot * PIXEL_LIP_DOTS
        if (pressed) {
            drawPixelFrame(lipPx, size.height, dot, face, PixelColors.outline, null)
        } else {
            drawPixelFrame(0f, size.height, dot, face, PixelColors.outline, null)
            drawRect(lip, Offset(dot, size.height - dot - lipPx), Size(size.width - 2 * dot, lipPx))
        }
    }.layout { measurable, constraints ->
        val lipPx = uiDotPx() * PIXEL_LIP_DOTS
        val inner = constraints.copy(
            minHeight = (constraints.minHeight - lipPx).coerceAtLeast(0),
            maxHeight = if (constraints.hasBoundedHeight) {
                (constraints.maxHeight - lipPx).coerceAtLeast(0)
            } else {
                constraints.maxHeight
            },
        )
        val placeable = measurable.measure(inner)
        layout(placeable.width, placeable.height + lipPx) {
            placeable.place(0, if (pressed) lipPx else 0)
        }
    }

/** [top]..[bottom] 사이에 귀퉁이를 자른 1d 테두리와 면(그리고 안쪽 선)을 그린다. */
internal fun DrawScope.drawPixelFrame(
    top: Float,
    bottom: Float,
    dot: Float,
    fill: Color,
    border: Color,
    innerLine: Color?,
) {
    val w = size.width
    val h = bottom - top
    if (w < 2 * dot || h < 2 * dot) return
    drawRect(fill, Offset(dot, top + dot), Size(w - 2 * dot, h - 2 * dot))
    drawRect(border, Offset(dot, top), Size(w - 2 * dot, dot))
    drawRect(border, Offset(dot, bottom - dot), Size(w - 2 * dot, dot))
    drawRect(border, Offset(0f, top + dot), Size(dot, h - 2 * dot))
    drawRect(border, Offset(w - dot, top + dot), Size(dot, h - 2 * dot))
    if (innerLine != null && w >= 4 * dot && h >= 4 * dot) {
        drawRect(innerLine, Offset(dot, top + dot), Size(w - 2 * dot, dot))
        drawRect(innerLine, Offset(dot, bottom - 2 * dot), Size(w - 2 * dot, dot))
        drawRect(innerLine, Offset(dot, top + 2 * dot), Size(dot, h - 4 * dot))
        drawRect(innerLine, Offset(w - 2 * dot, top + 2 * dot), Size(dot, h - 4 * dot))
    }
}
