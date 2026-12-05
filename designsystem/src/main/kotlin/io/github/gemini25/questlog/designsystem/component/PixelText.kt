package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import io.github.gemini25.questlog.designsystem.theme.LocalPixelSurface
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.uiDotPx
import kotlin.math.roundToInt

/**
 * 색을 정하지 않은 [PixelText]가 재료의 본문 색 대신 쓸 색. 대화상자 본문(`textSub`)처럼
 * 한 구역의 기본 글자색이 재료의 본문 색과 다를 때 컨테이너가 준다.
 */
internal val LocalPixelContentColor: ProvidableCompositionLocal<Color> = compositionLocalOf { Color.Unspecified }

/**
 * 도트 글자. [color]가 [Color.Unspecified]면 지금 재료([LocalPixelSurface])의 본문 색을 쓴다.
 * [maxLines]를 넘으면 `…`로 줄인다.
 *
 * @param strikethrough 각 줄의 세로 가운데에 2dp 선을 그 줄의 글자 폭만큼 직접 긋는다(완료 카드 제목).
 */
@Composable
fun PixelText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = PixelType.body,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    strikethrough: Boolean = false,
    textAlign: TextAlign? = null,
) {
    val local = LocalPixelContentColor.current
    val resolved = when {
        color.isSpecified -> color
        local.isSpecified -> local
        else -> LocalPixelSurface.current.content
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val strike = if (strikethrough) {
        Modifier.drawWithContent {
            drawContent()
            val result = layout ?: return@drawWithContent
            val thickness = uiDotPx().toFloat()
            for (line in 0 until result.lineCount) {
                // 정수 px에 맞춰 선 끝이 번지지 않게 한다.
                val left = result.getLineLeft(line).roundToInt().toFloat()
                val right = result.getLineRight(line).roundToInt().toFloat()
                if (right <= left) continue
                val mid = (result.getLineTop(line) + result.getLineBottom(line)) / 2f
                val top = (mid - thickness / 2f).roundToInt().toFloat()
                drawRect(resolved, Offset(left, top), Size(right - left, thickness))
            }
        }
    } else {
        Modifier
    }
    BasicText(
        text = text,
        modifier = modifier.then(strike),
        style = style.merge(
            TextStyle(color = resolved, textAlign = textAlign ?: TextAlign.Unspecified),
        ),
        onTextLayout = { layout = it },
        overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
        maxLines = maxLines,
    )
}

/**
 * 외곽선 글자(XP 줄). 같은 글자를 `outline` 색으로 8방향에 1d씩 옮겨 그린 뒤 본색으로 한 번 더 그린다.
 * 외곽선은 글자 상자 밖으로 1d 넘친다.
 */
@Composable
fun OutlinedPixelText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = PixelType.bodyBold,
    color: Color = PixelColors.gold,
) {
    Box(modifier) {
        for ((dx, dy) in OutlineDirections) {
            BasicText(
                text = text,
                style = style.merge(TextStyle(color = PixelColors.outline)),
                maxLines = 1,
                modifier = Modifier
                    .clearAndSetSemantics {}
                    .offset {
                        val d = uiDotPx()
                        IntOffset(dx * d, dy * d)
                    },
            )
        }
        BasicText(text = text, style = style.merge(TextStyle(color = color)), maxLines = 1)
    }
}

private val OutlineDirections = listOf(
    -1 to -1, 0 to -1, 1 to -1,
    -1 to 0, 1 to 0,
    -1 to 1, 0 to 1, 1 to 1,
)
