package io.github.gemini25.questlog.designsystem.chart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.component.PixelText
import io.github.gemini25.questlog.designsystem.sprite.SpriteImage
import io.github.gemini25.questlog.designsystem.sprite.SpriteTint
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.pixelFrame
import io.github.gemini25.questlog.designsystem.theme.uiDotPx

/** 범례 견본의 모양. */
sealed interface LegendSwatch {
    /** 능력치 아이콘 12dp. */
    @Immutable
    data class Icon(val iconKey: String, val tint: SpriteTint) : LegendSwatch

    /** 12dp 칸 + `outline` 1d("능력치 없음"). */
    @Immutable
    data class Box(val color: Color) : LegendSwatch

    /** 16 × 2dp 선(레이더의 `지금`·`4주 전`). [dotted]면 2dp 긋고 2dp 비운다. */
    @Immutable
    data class Line(val color: Color, val dotted: Boolean) : LegendSwatch
}

/** 범례 항목 하나. */
@Immutable
data class LegendItem(val swatch: LegendSwatch, val label: String)

/**
 * 차트 범례(7.7절). `FlowRow`(가로 8dp, 세로 4dp)에 견본 + 4dp + 이름(`label` `textSub`)을 흘린다.
 * 견본은 장식이라 이름만 읽힌다.
 */
@Composable
fun ChartLegend(items: List<LegendItem>, modifier: Modifier = Modifier) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (val swatch = item.swatch) {
                    is LegendSwatch.Icon -> SpriteImage(swatch.iconKey, 1.dp, tint = swatch.tint)
                    is LegendSwatch.Box -> Spacer(Modifier.size(12.dp).pixelFrame(fill = swatch.color))
                    is LegendSwatch.Line -> Spacer(
                        Modifier
                            .size(width = 16.dp, height = 2.dp)
                            .drawBehind {
                                val dot = uiDotPx().toFloat()
                                if (!swatch.dotted) {
                                    drawRect(swatch.color)
                                } else {
                                    var x = 0f
                                    while (x < size.width) {
                                        drawRect(swatch.color, Offset(x, 0f), Size(minOf(dot, size.width - x), size.height))
                                        x += 2 * dot
                                    }
                                }
                            },
                    )
                }
                Spacer(Modifier.width(4.dp))
                PixelText(item.label, style = PixelType.label, color = PixelColors.textSub, maxLines = 1)
            }
        }
    }
}
