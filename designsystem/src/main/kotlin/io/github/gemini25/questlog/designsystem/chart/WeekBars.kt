package io.github.gemini25.questlog.designsystem.chart

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.component.PixelText
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.uiDotPx
import kotlin.math.roundToInt

/** 막대 한 조각: 능력치 색과 XP. "능력치 없음"은 `PixelColors.panelLine`. */
@Immutable
data class BarSegment(val color: Color, val value: Int)

/**
 * 주간 리포트의 막대 하나.
 *
 * @property segments 아래부터 쌓을 조각.
 * @property label 막대 아래 글(`4/7`, 이번 주는 `이번 주`).
 * @property sublabel 그 아래 줄(이번 주의 `4/7`).
 * @property contentDescription 이 막대의 대체 텍스트(막대마다 포커스 하나).
 */
@Immutable
data class WeekBar(
    val segments: List<BarSegment>,
    val label: String,
    val sublabel: String? = null,
    val isCurrent: Boolean = false,
    val contentDescription: String = "",
)

private val SlotWidth = 36.dp

// 막대 24dp, 그림 높이 96dp, 높이 격자 4dp를 도트 수로 잰다(소수 밀도에서도 도트 격자 위에 그린다).
private const val BAR_DOTS = 12
private const val PLOT_DOTS = 48
private const val GRID_DOTS = 2

/** 막대와 라벨 사이, 이웃 라벨 사이의 간격. */
private val LabelGap = 4.dp

/**
 * 막대 높이(px): `plot × (합계 ÷ 전체 최대 합계)`를 [grid] 격자로 반올림. 합계 > 0이면 최소 [grid],
 * 전체 최대가 0이면 모두 0.
 */
internal fun weekBarHeights(totals: List<Int>, plot: Int, grid: Int): List<Int> {
    val max = totals.maxOrNull() ?: 0
    if (max <= 0) return totals.map { 0 }
    return totals.map { total ->
        if (total <= 0) {
            0
        } else {
            val raw = plot.toDouble() * total / max
            maxOf(grid, (raw / grid).roundToInt() * grid)
        }
    }
}

/** 조각 높이(px): 각 조각을 [grid] 격자로 맞추고, 오차는 마지막(0이 아닌) 조각이 흡수한다. */
internal fun weekSegmentHeights(values: List<Int>, barHeight: Int, grid: Int): List<Int> {
    val total = values.filter { it > 0 }.sum()
    if (total <= 0 || barHeight <= 0) return values.map { 0 }
    val last = values.indexOfLast { it > 0 }
    val heights = IntArray(values.size)
    var used = 0
    values.forEachIndexed { i, v ->
        if (v <= 0) return@forEachIndexed
        heights[i] = if (i == last) {
            (barHeight - used).coerceAtLeast(0)
        } else {
            val h = ((barHeight.toDouble() * v / total) / grid).roundToInt() * grid
            h.coerceAtMost(barHeight - used)
        }
        used += heights[i]
    }
    return heights.toList()
}

/**
 * 막대 안 조각 하나의 세로 자리(px, 그림 위쪽이 0).
 *
 * @property separatorTop 이 조각 맨 아래 1d 구분선의 y. 바로 아래 조각과의 경계에 붙고 선 두께는 이 조각의
 *   높이에 들어간다(7.7절). 맨 아래 조각은 null.
 */
internal data class WeekBand(val index: Int, val top: Int, val height: Int, val separatorTop: Int?)

/** [segmentHeights](아래부터)를 높이 [plot]의 그림 바닥에서부터 쌓은 조각 자리. 높이 0인 조각은 빠진다. */
internal fun weekBands(segmentHeights: List<Int>, plot: Int, dot: Int): List<WeekBand> {
    val bands = ArrayList<WeekBand>()
    var bottom = plot
    segmentHeights.forEachIndexed { i, h ->
        if (h <= 0) return@forEachIndexed
        val top = bottom - h
        bands += WeekBand(i, top, h, if (bands.isEmpty()) null else bottom - dot)
        bottom = top
    }
    return bands
}

/**
 * 주간 리포트 막대(7.7절). 막대마다 폭 36dp의 칸(막대 24dp가 가운데), 그림 높이 96dp.
 * 조각은 아래부터 [WeekBar.segments] 순서로 쌓고 조각 사이에 `outline` 1d 가로선을 긋는다.
 * 막대 테두리는 `outline` 1d, 이번 주는 `gold`, 선택한 막대는 `text`. 합계 0인 주는 바닥에 2dp `panelHi` 선.
 * 막대 아래 4dp에 라벨(`textSub`, 이번 주는 `gold`). 칸 전체가 터치 영역이고 막대마다 접근성 포커스 하나다.
 * 이웃한 라벨이 4dp보다 가까워지면(큰 글자) 모든 칸을 그만큼 넓히고, 전체가 폭을 넘으면 가로로 밀린다.
 */
@Composable
fun WeekBars(
    bars: List<WeekBar>,
    modifier: Modifier = Modifier,
    selectedIndex: Int? = null,
    onBarClick: ((Int) -> Unit)? = null,
) {
    val click by rememberUpdatedState(onBarClick)
    val dot = LocalDensity.current.uiDotPx()
    // 높이·조각은 막대 목록과 밀도가 바뀔 때만 계산하고, 그리기는 그 결과만 쓴다.
    val bands = remember(bars, dot) {
        val heights = weekBarHeights(bars.map { b -> b.segments.sumOf { it.value.coerceAtLeast(0) } }, PLOT_DOTS * dot, GRID_DOTS * dot)
        bars.mapIndexed { i, bar ->
            val segmentHeights = weekSegmentHeights(bar.segments.map { it.value.coerceAtLeast(0) }, heights[i], GRID_DOTS * dot)
            weekBands(segmentHeights, PLOT_DOTS * dot, dot)
        }
    }
    val plots: @Composable () -> Unit = {
        bars.forEachIndexed { i, bar ->
            Spacer(Modifier.drawBehind { drawWeekBar(bar, bands[i], i == selectedIndex) })
        }
    }
    val labels: @Composable () -> Unit = {
        bars.forEach { bar ->
            val color = if (bar.isCurrent) PixelColors.gold else PixelColors.textSub
            Column(Modifier.clearAndSetSemantics {}, horizontalAlignment = Alignment.CenterHorizontally) {
                PixelText(bar.label, style = PixelType.label, color = color, maxLines = 1)
                if (bar.sublabel != null) PixelText(bar.sublabel, style = PixelType.label, color = color, maxLines = 1)
            }
        }
    }
    // 칸마다 그림·라벨 전체를 덮는 터치·접근성 영역.
    val slots: @Composable () -> Unit = {
        bars.forEachIndexed { i, bar ->
            Spacer(
                Modifier
                    .clearAndSetSemantics {
                        contentDescription = bar.contentDescription
                        selected = i == selectedIndex
                        if (onBarClick != null) {
                            onClick {
                                click?.invoke(i)
                                true
                            }
                        }
                    }
                    .then(
                        if (onBarClick != null) {
                            Modifier.pointerInput(i) { detectTapGestures { click?.invoke(i) } }
                        } else {
                            Modifier
                        },
                    ),
            )
        }
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val viewport = constraints.maxWidth
        // 칸이 화면보다 넓어지면(큰 글자) 가로로 밀리고, 처음에는 이번 주가 있는 오른쪽 끝을 보여 준다.
        val scroll = rememberScrollState(Int.MAX_VALUE)
        Layout(contents = listOf(plots, labels, slots), modifier = Modifier.horizontalScroll(scroll)) {
                (plotMs, labelMs, slotMs), _ ->
            val labelPlaceables = labelMs.map { it.measure(Constraints()) }
            val slot = weekSlotWidth(labelPlaceables.map { it.width }, SlotWidth.roundToPx(), LabelGap.roundToPx())
            val leftPad = ((labelPlaceables.firstOrNull()?.width ?: 0) - slot + 1).coerceAtLeast(0) / 2
            val rightPad = ((labelPlaceables.lastOrNull()?.width ?: 0) - slot + 1).coerceAtLeast(0) / 2
            val plotHeight = PLOT_DOTS * dot
            val labelTop = plotHeight + LabelGap.roundToPx()
            val height = labelTop + (labelPlaceables.maxOfOrNull { it.height } ?: 0)
            val plotPlaceables = plotMs.map { it.measure(Constraints.fixed(slot, plotHeight)) }
            val slotPlaceables = slotMs.map { it.measure(Constraints.fixed(slot, height)) }
            val total = leftPad + slot * bars.size + rightPad
            val width = if (viewport == Constraints.Infinity) total else maxOf(total, viewport)
            layout(width, height) {
                var x = (width - total) / 2 + leftPad
                bars.indices.forEach { i ->
                    plotPlaceables[i].place(x, 0)
                    labelPlaceables[i].place(x + (slot - labelPlaceables[i].width) / 2, labelTop)
                    slotPlaceables[i].place(x, 0)
                    x += slot
                }
            }
        }
    }
}

/** 칸 폭(px): 기본 [minSlot]에서, 이웃한 두 라벨이 [gap]보다 가까워지지 않을 만큼 넓힌다. */
internal fun weekSlotWidth(labelWidths: List<Int>, minSlot: Int, gap: Int): Int =
    labelWidths.zipWithNext { a, b -> (a + b + 1) / 2 + gap }.fold(minSlot, ::maxOf)

private fun DrawScope.drawWeekBar(bar: WeekBar, bands: List<WeekBand>, selected: Boolean) {
    val d = uiDotPx()
    val dot = d.toFloat()
    val plot = size.height
    val barW = (BAR_DOTS * d).toFloat()
    val left = ((size.width.toInt() - BAR_DOTS * d) / 2 / d * d).toFloat()
    if (bands.isEmpty()) {
        drawRect(PixelColors.panelHi, Offset(left, plot - dot), Size(barW, dot))
        return
    }
    val first = bands.first()
    val last = bands.last()
    bands.forEach { band ->
        val top = band.top.toFloat()
        val h = band.height.toFloat()
        drawCutBand(bar.segments[band.index].color, left, top, barW, h, dot, cutTop = band === last, cutBottom = band === first)
        band.separatorTop?.let { drawRect(PixelColors.outline, Offset(left, it.toFloat()), Size(barW, dot)) }
    }
    val border = when {
        selected -> PixelColors.text
        bar.isCurrent -> PixelColors.gold
        else -> PixelColors.outline
    }
    drawPixelFrameLine(left, last.top.toFloat(), barW, plot - last.top, dot, border)
}

/** 띠 하나를 칠하되, 막대의 맨 위·맨 아래 띠면 귀퉁이 1d를 비운다. */
private fun DrawScope.drawCutBand(
    color: Color,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    dot: Float,
    cutTop: Boolean,
    cutBottom: Boolean,
) {
    val top = if (cutTop) y + dot else y
    val bottom = if (cutBottom) y + h - dot else y + h
    if (bottom > top) drawRect(color, Offset(x, top), Size(w, bottom - top))
    if (cutTop) drawRect(color, Offset(x + dot, y), Size(w - 2 * dot, minOf(dot, h)))
    if (cutBottom) drawRect(color, Offset(x + dot, y + h - dot), Size(w - 2 * dot, minOf(dot, h)))
}

/** 귀퉁이를 자른 1d 테두리 선만 그린다. */
private fun DrawScope.drawPixelFrameLine(x: Float, y: Float, w: Float, h: Float, dot: Float, color: Color) {
    if (w < 2 * dot || h < 2 * dot) {
        drawRect(color, Offset(x, y), Size(w, h))
        return
    }
    drawRect(color, Offset(x + dot, y), Size(w - 2 * dot, dot))
    drawRect(color, Offset(x + dot, y + h - dot), Size(w - 2 * dot, dot))
    drawRect(color, Offset(x, y + dot), Size(dot, h - 2 * dot))
    drawRect(color, Offset(x + w - dot, y + dot), Size(dot, h - 2 * dot))
}
