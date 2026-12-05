package io.github.gemini25.questlog.designsystem.chart

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.component.PixelText
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.uiDotPx

/**
 * 모험 달력의 칸 하나.
 *
 * @property level 0..3(`PixelColors.heat`).
 */
@Immutable
data class HeatCell(val level: Int, val isToday: Boolean = false, val contentDescription: String = "")

/**
 * 모험 달력의 한 주(열). [cells]는 월요일부터 일요일까지 7칸이고 null은 그리지 않는다(미래).
 *
 * @property monthLabel 달이 바뀌는 열 위에 쓰는 글(`12월`).
 */
@Immutable
data class HeatColumn(val monthLabel: String?, val cells: List<HeatCell?>)

/** TalkBack의 사용자 지정 동작 하나(`이전 날`, `다음 주` …). */
@Immutable
data class ChartAction(val label: String, val onAction: () -> Unit)

private val CellPitch = 18.dp
private val MonthRow = 16.dp
private const val MAX_COLUMNS = 16
private const val DAYS = 7

/**
 * 달력 칸의 px 크기. 칸 16dp·간격 2dp를 도트(`uiDotPx`)의 정수 배로 맞춘다: 간격 = 1도트,
 * 칸 사이 거리 = 18dp에 들어가는 도트 수(보통 9). 도트가 반올림으로 커지는 밀도에서도 전체 폭이
 * `18dp × (열 수 + 1)`을 넘지 않는다.
 */
internal data class HeatGeometry(val dot: Int, val pitch: Int) {
    val cell: Int get() = pitch - dot

    /** 요일 열(칸 폭)과 그 뒤 간격(2도트). */
    val gridLeft: Int get() = cell + 2 * dot

    companion object {
        fun of(density: Density): HeatGeometry {
            val dot = density.uiDotPx()
            val pitchDots = (with(density) { CellPitch.toPx() } / dot).toInt().coerceAtLeast(2)
            return HeatGeometry(dot, pitchDots * dot)
        }
    }
}

/** 주어진 폭에 들어가는 열 수: `min(16, ⌊(maxWidth − 18dp) ÷ 18dp⌋)`, 최소 1. */
fun heatmapColumnsFor(maxWidth: Dp): Int {
    val fit = ((maxWidth - CellPitch) / CellPitch).toInt()
    return fit.coerceIn(1, MAX_COLUMNS)
}

/**
 * 모험 달력(7.7절). 칸 16dp, 간격 2dp, 열 = 주(왼쪽이 과거), 행 = 월(위)~일(아래). 칸 색은 `PixelColors.heat(level)`이고
 * 테두리가 없다. 오늘 칸은 안쪽 `gold` 2dp 테두리, 선택한 칸은 `text` 2dp 테두리(오늘이면서 선택이면 `text`).
 * 전체 너비 = 18 × (열 수 + 1)dp. 칸을 누르면 누른 점에서 가장 가까운 칸 중심의 칸(그리지 않는 칸 제외)을 알린다.
 *
 * 전체가 접근성 포커스 하나다([contentDescription] + [actions]). 칸별 포커스는 만들지 않는다.
 *
 * @param weekdayLabels 7개(빈 문자열 허용). 왼쪽 16dp 열에 `label` `textDim`.
 * @param selected (열, 행).
 */
@Composable
fun HeatmapGrid(
    columns: List<HeatColumn>,
    weekdayLabels: List<String>,
    modifier: Modifier = Modifier,
    selected: Pair<Int, Int>? = null,
    onCellClick: ((column: Int, row: Int) -> Unit)? = null,
    contentDescription: String? = null,
    actions: List<ChartAction> = emptyList(),
) {
    val click by rememberUpdatedState(onCellClick)
    val currentColumns by rememberUpdatedState(columns)
    val geometry = HeatGeometry.of(LocalDensity.current)
    val grid: @Composable () -> Unit = {
        Spacer(
            Modifier
                .then(
                    if (onCellClick != null) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures { pos ->
                                val g = HeatGeometry.of(this)
                                nearestCell(currentColumns, pos, g.pitch.toFloat(), g.cell / 2f)?.let { (c, r) -> click?.invoke(c, r) }
                            }
                        }
                    } else {
                        Modifier
                    },
                )
                .drawBehind { drawCells(columns, selected, geometry) },
        )
    }
    val weekdays: @Composable () -> Unit = {
        repeat(DAYS) { i ->
            PixelText(weekdayLabels.getOrElse(i) { "" }, style = PixelType.label, color = PixelColors.textDim, maxLines = 1)
        }
    }
    val months: @Composable () -> Unit = {
        columns.forEach { column ->
            PixelText(column.monthLabel.orEmpty(), style = PixelType.label, color = PixelColors.textDim, maxLines = 1)
        }
    }
    Layout(
        contents = listOf(grid, weekdays, months),
        modifier = modifier.clearAndSetSemantics {
            if (contentDescription != null) this.contentDescription = contentDescription
            if (actions.isNotEmpty()) {
                customActions = actions.map { action ->
                    CustomAccessibilityAction(action.label) {
                        action.onAction()
                        true
                    }
                }
            }
        },
    ) { (gridMs, weekdayMs, monthMs), _ ->
        val pitch = geometry.pitch
        val cell = geometry.cell
        val n = columns.size
        val gridW = (pitch * n - (pitch - cell)).coerceAtLeast(0)
        val gridH = pitch * DAYS - (pitch - cell)
        val weekdayPlaceables = weekdayMs.map { it.measure(Constraints()) }
        val monthPlaceables = monthMs.map { it.measure(Constraints()) }
        val monthH = maxOf(MonthRow.roundToPx(), monthPlaceables.maxOfOrNull { it.height } ?: 0)
        val gridLeft = geometry.gridLeft
        val gridPlaceable = gridMs.first().measure(Constraints.fixed(gridW, gridH))
        val width = gridLeft + gridW
        val height = monthH + gridH
        layout(width, height) {
            gridPlaceable.place(gridLeft, monthH)
            weekdayPlaceables.forEachIndexed { i, p ->
                // 글자가 열보다 넓으면 왼쪽으로 넘친다(달력 칸과 겹치지 않게 오른쪽 끝을 맞춘다).
                p.place(cell - p.width, monthH + i * pitch + (cell - p.height) / 2)
            }
            monthPlaceables.forEachIndexed { i, p ->
                // 마지막 열 근처의 달 이름은 오른쪽 끝을 넘지 않게 왼쪽으로 민다.
                p.place(minOf(gridLeft + i * pitch, width - p.width), monthH - p.height)
            }
        }
    }
}

private fun DrawScope.drawCells(columns: List<HeatColumn>, selected: Pair<Int, Int>?, geometry: HeatGeometry) {
    val pitch = geometry.pitch.toFloat()
    val cell = geometry.cell.toFloat()
    val ring = geometry.dot.toFloat()
    columns.forEachIndexed { c, column ->
        column.cells.take(DAYS).forEachIndexed { r, heat ->
            if (heat == null) return@forEachIndexed
            val x = c * pitch
            val y = r * pitch
            drawRect(PixelColors.heat(heat.level), Offset(x, y), Size(cell, cell))
            val border: Color? = when {
                selected != null && selected.first == c && selected.second == r -> PixelColors.text
                heat.isToday -> PixelColors.gold
                else -> null
            }
            if (border != null) {
                drawRect(border, Offset(x, y), Size(cell, ring))
                drawRect(border, Offset(x, y + cell - ring), Size(cell, ring))
                drawRect(border, Offset(x, y + ring), Size(ring, cell - 2 * ring))
                drawRect(border, Offset(x + cell - ring, y + ring), Size(ring, cell - 2 * ring))
            }
        }
    }
}

/** [pos](격자 좌표)에서 가장 가까운 칸 중심의 칸. 그리지 않는 칸은 건너뛴다. */
internal fun nearestCell(columns: List<HeatColumn>, pos: Offset, pitch: Float, half: Float): Pair<Int, Int>? {
    var best: Pair<Int, Int>? = null
    var bestDistance = Float.MAX_VALUE
    columns.forEachIndexed { c, column ->
        column.cells.take(DAYS).forEachIndexed { r, heat ->
            if (heat != null) {
                val dx = c * pitch + half - pos.x
                val dy = r * pitch + half - pos.y
                val d = dx * dx + dy * dy
                if (d < bestDistance) {
                    bestDistance = d
                    best = c to r
                }
            }
        }
    }
    return best
}
