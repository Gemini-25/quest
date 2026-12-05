package io.github.gemini25.questlog.designsystem.chart

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartMathTest {

    @Test
    fun heatmapColumnsFor_matchesSpecExamples() {
        assertEquals(16, heatmapColumnsFor(328.dp))
        assertEquals(15, heatmapColumnsFor(288.dp))
        assertEquals(15, heatmapColumnsFor(300.dp))
        assertEquals(1, heatmapColumnsFor(17.dp))
    }

    @Test
    fun weekBarHeights_scaleToMaxOnGridWithMinimum() {
        assertEquals(listOf(96, 48, 4, 0), weekBarHeights(listOf(100, 50, 1, 0), plot = 96, grid = 4))
        assertEquals(listOf(0, 0), weekBarHeights(listOf(0, 0), plot = 96, grid = 4))
        weekBarHeights(listOf(7, 13, 29, 31), plot = 192, grid = 8).forEach { assertEquals(0, it % 8) }
    }

    @Test
    fun weekSegmentHeights_fillBarExactly() {
        val heights = weekSegmentHeights(listOf(10, 0, 7, 3), barHeight = 96, grid = 4)
        assertEquals(96, heights.sum())
        assertEquals(0, heights[1])
        heights.dropLast(1).forEach { assertEquals(0, it % 4) }
        assertEquals(listOf(0, 0), weekSegmentHeights(listOf(0, 0), barHeight = 96, grid = 4))
    }

    @Test
    fun weekBands_putSeparatorAtBottomOfUpperSegment() {
        // 아래 조각 36px(60..96), 빈 조각, 위 조각 20px(40..60), 맨 위 조각 8px(32..40). 도트 2px.
        val bands = weekBands(listOf(36, 0, 20, 8), plot = 96, dot = 2)
        assertEquals(listOf(0, 2, 3), bands.map { it.index })
        assertEquals(WeekBand(0, 60, 36, null), bands[0])
        assertEquals(WeekBand(2, 40, 20, 58), bands[1])
        assertEquals(WeekBand(3, 32, 8, 38), bands[2])
        // 구분선은 위 조각 안(높이에 포함)에서 바로 아래 조각과의 경계에 붙는다.
        for ((lower, upper) in bands.zipWithNext()) {
            val line = upper.separatorTop!!
            assertEquals(lower.top, line + 2)
            assertTrue(line >= upper.top && line + 2 <= upper.top + upper.height)
        }
        assertEquals(emptyList<WeekBand>(), weekBands(listOf(0, 0), plot = 96, dot = 2))
    }

    @Test
    fun heatGeometry_snapsCellsToDotGridWithinSpecWidth() {
        assertEquals(HeatGeometry(dot = 4, pitch = 36), HeatGeometry.of(Density(2f)))
        assertEquals(32, HeatGeometry.of(Density(2f)).cell)
        assertEquals(40, HeatGeometry.of(Density(2f)).gridLeft)
        // 420dpi: 도트 5px → 칸 8도트, 간격 1도트.
        assertEquals(HeatGeometry(dot = 5, pitch = 45), HeatGeometry.of(Density(2.625f)))
        // 440dpi: 도트가 6px로 반올림돼도 칸 사이 거리는 18dp(49.5px)를 넘지 않는다.
        assertEquals(HeatGeometry(dot = 6, pitch = 48), HeatGeometry.of(Density(2.75f)))
        assertEquals(HeatGeometry(dot = 6, pitch = 54), HeatGeometry.of(Density(3f)))
    }

    @Test
    fun weekSlotWidth_growsOnlyWhenNeighbourLabelsCollide() {
        assertEquals(72, weekSlotWidth(listOf(44, 44, 84), minSlot = 72, gap = 8))
        assertEquals(82, weekSlotWidth(listOf(44, 64, 84), minSlot = 72, gap = 8))
        assertEquals(72, weekSlotWidth(listOf(200), minSlot = 72, gap = 8))
    }

    @Test
    fun bresenham_includesBothEndsAndSteps() {
        assertEquals(listOf(Dot(0, 0), Dot(1, 1), Dot(2, 2)), bresenham(Dot(0, 0), Dot(2, 2)))
        val line = bresenham(Dot(5, 1), Dot(0, 3))
        assertEquals(Dot(5, 1), line.first())
        assertEquals(Dot(0, 3), line.last())
        assertEquals(6, line.size)
    }

    @Test
    fun radarVertex_firstAxisAtTwelveClockwise() {
        val c = Dot(50, 50)
        assertEquals(Dot(50, 20), radarVertex(c, 0, 4, 30.0))
        assertEquals(Dot(80, 50), radarVertex(c, 1, 4, 30.0))
        assertEquals(Dot(50, 80), radarVertex(c, 2, 4, 30.0))
    }

    @Test
    fun insidePolygon_usesDotCenters() {
        val square = listOf(Dot(0, 0), Dot(10, 0), Dot(10, 10), Dot(0, 10))
        assertTrue(insidePolygon(square, 5, 5))
        assertFalse(insidePolygon(square, 12, 5))
    }

    @Test
    fun nearestCell_skipsUndrawnCells() {
        val columns = listOf(
            HeatColumn(null, List(7) { HeatCell(0) }),
            HeatColumn(null, List(7) { r -> if (r < 3) HeatCell(1) else null }),
        )
        assertEquals(0 to 0, nearestCell(columns, Offset(2f, 2f), pitch = 18f, half = 8f))
        assertEquals(1 to 2, nearestCell(columns, Offset(26f, 44f), pitch = 18f, half = 8f))
        // 둘째 열의 4행 이후는 그리지 않으므로 첫째 열로 간다.
        assertEquals(0 to 5, nearestCell(columns, Offset(24f, 98f), pitch = 18f, half = 8f))
        assertNull(nearestCell(emptyList(), Offset.Zero, pitch = 18f, half = 8f))
    }
}
