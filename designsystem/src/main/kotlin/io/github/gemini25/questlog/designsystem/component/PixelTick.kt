package io.github.gemini25.questlog.designsystem.component

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import io.github.gemini25.questlog.designsystem.theme.LocalReduceMotion
import io.github.gemini25.questlog.designsystem.theme.PixelMotion

/**
 * 늘 도는 움직임의 공용 틱(8.1절). 0, 1, 2, … 를 [periodTicks]로 나눈 나머지.
 * [LocalReduceMotion]이 참이거나 [periodTicks]가 1 이하면 루프를 시작하지 않고 0에 머문다.
 *
 * 프레임 시각은 `withInfiniteAnimationFrameMillis`로 받으므로 Compose 테스트의 무한 애니메이션 정책을 따른다.
 */
@Composable
fun rememberPixelTick(periodTicks: Int): State<Int> {
    val reduceMotion = LocalReduceMotion.current
    val tick = remember { mutableIntStateOf(0) }
    LaunchedEffect(periodTicks, reduceMotion) {
        tick.intValue = 0
        if (reduceMotion || periodTicks <= 1) return@LaunchedEffect
        var start = -1L
        while (true) {
            withInfiniteAnimationFrameMillis { frameMillis ->
                if (start < 0) start = frameMillis
                tick.intValue = (((frameMillis - start) / PixelMotion.TICK_MS) % periodTicks).toInt()
            }
        }
    }
    return tick
}
