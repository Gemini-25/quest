package io.github.gemini25.questlog.designsystem.celebration

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.component.OutlinedPixelText
import io.github.gemini25.questlog.designsystem.component.XpBurst
import io.github.gemini25.questlog.designsystem.theme.LocalReduceMotion
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelMotion
import io.github.gemini25.questlog.designsystem.theme.PixelType
import kotlinx.coroutines.delay

/** 첫 줄이 나타나는 틱(160ms). */
private const val FIRST_LINE_TICK = 2

/** 다음 줄이 나타나기까지의 간격(틱). */
private const val LINE_INTERVAL_TICKS = 2

/** 한 줄이 떠오르는 틱 수(1틱에 4dp씩). */
private const val RISE_TICKS = 4

/** 한 줄의 수명: 나타남 → 4틱 상승 → 5틱 정지 → 사라짐. */
private const val LINE_LIFE_TICKS = 9

private val RiseStep = 4.dp

/** [index]번 줄이 보이는 틱 범위의 시작. */
internal fun xpLineAppearTick(index: Int): Int = FIRST_LINE_TICK + LINE_INTERVAL_TICKS * index

/** [lineCount]줄이 모두 사라지는 틱. */
internal fun xpBurstEndTick(lineCount: Int): Int = xpLineAppearTick(lineCount - 1) + LINE_LIFE_TICKS

/**
 * 떠오르는 XP 줄(8.3절). [burst]의 `id`가 바뀔 때마다 한 번 재생한다.
 * 첫 줄(`bodyBold`)은 2틱 뒤에, 나머지 줄(`labelBold`)은 2틱 간격으로 앞 줄 바로 아래에서 나타나
 * 1틱마다 4dp씩 4번 오른 뒤 5틱 머물고 사라진다. 모든 줄은 `gold` 외곽선 글자이고 오른쪽 정렬이다.
 *
 * 마지막으로 재생한 id는 저장 상태(`rememberSaveable`)에 남기므로, 화면 회전이나 탭 전환으로 다시 만들어져도
 * 같은 id는 다시 재생하지 않는다(그때는 곧바로 [onFinished]만 부른다).
 *
 * 레이아웃 크기는 모든 줄을 쌓은 크기이고, 떠오르는 줄은 그 위로 넘쳐 그린다.
 * 접근성 트리에서는 숨긴다(완료 결과는 스낵바가 읽어 준다). 연출 줄이기면 아무것도 그리지 않는다.
 *
 * @param onFinished 마지막 줄이 사라지면(연출 줄이기면 곧바로) 한 번 불린다. 부르는 쪽은 이때 burst를 비운다.
 */
@Composable
fun XpFloatText(burst: XpBurst?, modifier: Modifier = Modifier, onFinished: () -> Unit = {}) {
    val reduceMotion = LocalReduceMotion.current
    val finish by rememberUpdatedState(onFinished)
    val id = burst?.id
    val lines = burst?.lines.orEmpty()
    val end = xpBurstEndTick(lines.size)
    var playedId by rememberSaveable { mutableStateOf<Long?>(null) }
    // 이미 재생한 id로 다시 만들어지면 처음부터 끝 상태다.
    var tick by remember(id) { mutableIntStateOf(if (id != null && id == playedId) end else 0) }
    LaunchedEffect(id, reduceMotion) {
        if (burst == null || lines.isEmpty()) return@LaunchedEffect
        playedId = id
        if (reduceMotion) tick = end
        while (tick < end) {
            delay(PixelMotion.TICK_MS)
            tick += 1
        }
        finish()
    }
    if (burst == null || reduceMotion || tick >= end) return
    Layout(
        content = {
            lines.forEachIndexed { index, line ->
                OutlinedPixelText(
                    line,
                    style = if (index == 0) PixelType.bodyBold else PixelType.labelBold,
                    color = PixelColors.gold,
                )
            }
        },
        modifier = modifier.semantics { hideFromAccessibility() },
    ) { measurables, _ ->
        val placeables = measurables.map { it.measure(Constraints()) }
        val width = placeables.maxOfOrNull { it.width } ?: 0
        val height = placeables.sumOf { it.height }
        layout(width, height) {
            var y = 0
            placeables.forEachIndexed { index, placeable ->
                val age = tick - xpLineAppearTick(index)
                if (age in 0 until LINE_LIFE_TICKS) {
                    val rise = age.coerceAtMost(RISE_TICKS) * RiseStep.roundToPx()
                    placeable.place(width - placeable.width, y - rise)
                }
                y += placeable.height
            }
        }
    }
}
