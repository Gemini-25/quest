package io.github.gemini25.questlog.designsystem.chart

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.component.PixelText
import io.github.gemini25.questlog.designsystem.sprite.SpriteImage
import io.github.gemini25.questlog.designsystem.sprite.SpriteTint
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.uiDotPx
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 레이더의 축 하나.
 *
 * @property value 0f..1f. 가장 안쪽 고리보다 작으면 그 고리 위치에 찍는다.
 * @property previous 4주 전 값(0f..1f). 하나라도 있으면 점선 다각형을 겹친다.
 */
@Immutable
data class RadarAxis(
    val label: String,
    val iconKey: String,
    val tint: SpriteTint,
    val value: Float,
    val previous: Float? = null,
)

private val ChartHeight = 232.dp
private val CenterY = 116.dp
private val Radius = 60.dp
private val LabelRadius = 88.dp
private val IconSize = 24.dp

/** 도트 격자 위의 점. */
internal data class Dot(val x: Int, val y: Int)

/** 브레젠험 선: [a]에서 [b]까지 지나는 도트(양 끝 포함). */
internal fun bresenham(a: Dot, b: Dot): List<Dot> {
    val out = ArrayList<Dot>()
    var x = a.x
    var y = a.y
    val dx = abs(b.x - a.x)
    val dy = -abs(b.y - a.y)
    val sx = if (a.x < b.x) 1 else -1
    val sy = if (a.y < b.y) 1 else -1
    var err = dx + dy
    while (true) {
        out += Dot(x, y)
        if (x == b.x && y == b.y) break
        val e2 = 2 * err
        if (e2 >= dy) {
            err += dy
            x += sx
        }
        if (e2 <= dx) {
            err += dx
            y += sy
        }
    }
    return out
}

/** 첫 축은 12시, 시계 방향. [r]은 도트 단위 반지름. */
internal fun radarVertex(center: Dot, index: Int, count: Int, r: Double): Dot {
    val angle = -PI / 2 + 2 * PI * index / count
    return Dot(center.x + (r * cos(angle)).roundToInt(), center.y + (r * sin(angle)).roundToInt())
}

/** 다각형 [poly] 안에 도트 중심이 드는지(짝홀 규칙). */
internal fun insidePolygon(poly: List<Dot>, x: Int, y: Int): Boolean {
    val px = x + 0.5
    val py = y + 0.5
    var inside = false
    var j = poly.lastIndex
    for (i in poly.indices) {
        val xi = poly[i].x + 0.5
        val yi = poly[i].y + 0.5
        val xj = poly[j].x + 0.5
        val yj = poly[j].y + 0.5
        if ((yi > py) != (yj > py) && px < (xj - xi) * (py - yi) / (yj - yi) + xi) inside = !inside
        j = i
    }
    return inside
}

/**
 * 능력치 레이더(7.7절). 높이 232dp(라벨이 크면 그만큼 늘어난다), 너비 전체, 중심 = (너비 ÷ 2, 116dp), 반지름 60dp.
 * 축 수 = `axes.size`(3~8), 첫 축은 12시, 시계 방향. 모든 선·면을 2dp 도트 격자에 계단식(브레젠험)으로 그린다:
 * 고리·축(`panelLine`) → 현재 값 안쪽 체커보드(`goldShade`) → 4주 전 점선(`textSub`) → 현재 값 변(`gold`) + 꼭짓점 사각.
 * 꼭짓점 라벨은 중심에서 88dp 떨어진 아이콘 24dp와 이름(`label` `textSub`, 아이콘이 중심보다 위면 위에, 아니면 아래에).
 *
 * @param rings 같은 간격의 고리 수.
 * @param contentDescription 있으면 전체를 이 설명 하나로 읽는다.
 */
@Composable
fun RadarChart(
    axes: List<RadarAxis>,
    rings: Int,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    // 그림 칸은 높이 232dp로 재고 라벨이 위로 넘치는 만큼 내려 놓으므로 중심이 자기 안에서 늘 116dp다.
    // 도트 목록은 크기·축·고리 수가 바뀔 때만 다시 만든다.
    val canvas: @Composable () -> Unit = {
        Spacer(
            Modifier.drawWithCache {
                val dot = uiDotPx()
                val plots = radarPlots(axes, rings, Dot((size.width / 2f / dot).roundToInt(), CenterY.roundToPx() / dot), Radius.roundToPx() / dot)
                val d = dot.toFloat()
                onDrawBehind {
                    plots.forEach { (p, color) -> drawRect(color, Offset(p.x * d, p.y * d), Size(d, d)) }
                }
            },
        )
    }
    val icons: @Composable () -> Unit = {
        axes.forEach { SpriteImage(it.iconKey, 2.dp, tint = it.tint) }
    }
    val labels: @Composable () -> Unit = {
        axes.forEach { PixelText(it.label, style = PixelType.label, color = PixelColors.textSub, maxLines = 1) }
    }
    val semantics = if (contentDescription != null) {
        Modifier.clearAndSetSemantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Layout(contents = listOf(canvas, icons, labels), modifier = modifier.then(semantics)) { (canvasMs, iconMs, labelMs), constraints ->
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else 2 * (LabelRadius + IconSize).roundToPx()
        val dot = uiDotPx()
        val n = axes.size
        val iconPlaceables = iconMs.map { it.measure(Constraints()) }
        val labelPlaceables = labelMs.map { it.measure(Constraints()) }
        val cxDot = (width / 2f / dot).roundToInt()
        val cyDot = CenterY.roundToPx() / dot
        val labelDots = LabelRadius.roundToPx() / dot
        // 중심 116dp 기준의 자리를 먼저 구하고, 라벨이 위·아래로 넘치는 만큼 높이를 늘린다.
        val iconCenters = List(n) { i -> radarVertex(Dot(cxDot, cyDot), i, n, labelDots.toDouble()) }
        val above = List(n) { i -> iconCenters[i].y < cyDot }
        var minTop = 0
        var maxBottom = ChartHeight.roundToPx()
        iconCenters.forEachIndexed { i, c ->
            val icon = iconPlaceables[i]
            val label = labelPlaceables[i]
            val iconTop = c.y * dot + dot / 2 - icon.height / 2
            val labelTop = if (above[i]) iconTop - label.height else iconTop + icon.height
            minTop = minOf(minTop, iconTop, labelTop)
            maxBottom = maxOf(maxBottom, iconTop + icon.height, labelTop + label.height)
        }
        val shift = ((-minTop + dot - 1) / dot) * dot
        val height = maxBottom + shift
        val canvasPlaceable = canvasMs.first().measure(Constraints.fixed(width, ChartHeight.roundToPx()))
        layout(width, height) {
            canvasPlaceable.place(0, shift)
            iconCenters.forEachIndexed { i, c ->
                val icon = iconPlaceables[i]
                val label = labelPlaceables[i]
                val cx = c.x * dot + dot / 2
                val iconLeft = cx - icon.width / 2
                val iconTop = c.y * dot + dot / 2 - icon.height / 2 + shift
                icon.place(iconLeft, iconTop)
                val labelLeft = (cx - label.width / 2).coerceIn(0, (width - label.width).coerceAtLeast(0))
                val labelTop = if (above[i]) iconTop - label.height else iconTop + icon.height
                label.place(labelLeft, labelTop)
            }
        }
    }
}

/** 7.7절의 그리는 순서대로 쌓은 (도트, 색) 목록. 뒤의 것이 앞의 것을 덮는다. */
internal fun radarPlots(axes: List<RadarAxis>, rings: Int, center: Dot, r: Int): List<Pair<Dot, Color>> {
    val n = axes.size
    if (n < 3) return emptyList()
    val out = ArrayList<Pair<Dot, Color>>()
    val ringCount = rings.coerceAtLeast(1)
    fun polygon(values: List<Double>): List<Dot> = values.mapIndexed { i, v -> radarVertex(center, i, n, r * v) }
    fun edges(poly: List<Dot>): List<Dot> = poly.indices.flatMap { i ->
        bresenham(poly[i], poly[(i + 1) % poly.size]).dropLast(1)
    }

    // 1. 고리와 축.
    for (k in 1..ringCount) {
        edges(polygon(List(n) { k.toDouble() / ringCount })).forEach { out += it to PixelColors.panelLine }
    }
    for (i in 0 until n) {
        bresenham(center, radarVertex(center, i, n, r.toDouble())).forEach { out += it to PixelColors.panelLine }
    }
    val floor = 1.0 / ringCount
    val current = polygon(axes.map { maxOf(it.value.toDouble().coerceIn(0.0, 1.0), floor) })
    // 2. 현재 값 안쪽: (x + y)가 짝수인 도트만.
    for (y in current.minOf { it.y }..current.maxOf { it.y }) {
        for (x in current.minOf { it.x }..current.maxOf { it.x }) {
            if ((x + y) % 2 == 0 && insidePolygon(current, x, y)) out += Dot(x, y) to PixelColors.goldShade
        }
    }
    // 3. 4주 전: 도트 하나 건너 하나.
    if (axes.any { it.previous != null }) {
        val previous = polygon(axes.map { maxOf((it.previous ?: 0f).toDouble().coerceIn(0.0, 1.0), floor) })
        edges(previous).forEachIndexed { i, p -> if (i % 2 == 0) out += p to PixelColors.textSub }
    }
    // 4. 현재 값의 변과 꼭짓점(3 × 3도트: outline 테두리 + gold 가운데).
    edges(current).forEach { out += it to PixelColors.gold }
    current.forEach { v ->
        for (dy in -1..1) for (dx in -1..1) {
            out += Dot(v.x + dx, v.y + dy) to if (dx == 0 && dy == 0) PixelColors.gold else PixelColors.outline
        }
    }
    return out
}
