package io.github.gemini25.questlog.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import io.github.gemini25.questlog.designsystem.theme.LocalReduceMotion
import io.github.gemini25.questlog.designsystem.theme.PixelMotion
import kotlinx.coroutines.delay

/**
 * 한 번 재생하는 연출의 한 순간.
 *
 * @property tick 0부터 끝 틱까지의 현재 틱.
 * @property previousKey 지금 재생(또는 끝난) 값 바로 앞의 키. 처음 값이면 null.
 */
@Immutable
internal data class OneShotFrame(val tick: Int, val previousKey: Any?)

/** 효과가 확정한 키와 틱. 컴포지션은 읽기만 하고 쓰기는 효과 안에서만 한다. */
@Stable
private class OneShotState(key: Any?, tick: Int) {
    var key by mutableStateOf(key)
    var previousKey by mutableStateOf<Any?>(null)
    var tick by mutableIntStateOf(tick)
}

/**
 * 한 번 재생하고 끝나는 연출(8.1절). [key]가 바뀌고 [shouldPlay]가 참이면 0부터 [lastTick]까지
 * 1틱(80ms)마다 하나씩 올라가고, 그 밖에는 [lastTick](끝 상태)에 머문다. 연출 줄이기면 언제나 [lastTick]이다.
 *
 * 새 키가 들어온 컴포지션은 효과가 그 키를 확정하기 전이라도 0틱(재생할 때)으로 계산하므로 끝 상태가
 * 한 프레임 비치지 않는다. 컴포지션 중에는 상태를 쓰지 않으므로 컴포지션이 버려져도 재생을 놓치지 않는다.
 *
 * @param playOnFirst 처음 컴포지션의 값도 재생한다.
 * @param shouldPlay 이전 키와 새 키를 받아 재생할지 정한다.
 */
@Composable
internal fun rememberOneShotFrame(
    key: Any?,
    lastTick: Int,
    playOnFirst: Boolean = false,
    shouldPlay: (previous: Any?, current: Any?) -> Boolean = { _, _ -> true },
): OneShotFrame {
    val reduceMotion = LocalReduceMotion.current
    val state = remember { OneShotState(key, if (playOnFirst && !reduceMotion) 0 else lastTick) }
    val play by rememberUpdatedState(shouldPlay)
    val committed = state.key
    val frame = when {
        reduceMotion -> OneShotFrame(lastTick, if (committed == key) state.previousKey else committed)
        committed != key -> OneShotFrame(if (play(committed, key)) 0 else lastTick, committed)
        else -> OneShotFrame(state.tick, state.previousKey)
    }
    LaunchedEffect(key, reduceMotion) {
        if (state.key != key) {
            val start = !reduceMotion && play(state.key, key)
            state.previousKey = state.key
            state.key = key
            state.tick = if (start) 0 else lastTick
        }
        if (reduceMotion) {
            state.tick = lastTick
            return@LaunchedEffect
        }
        while (state.tick < lastTick) {
            delay(PixelMotion.TICK_MS)
            state.tick += 1
        }
    }
    return frame
}

/** [rememberOneShotFrame]의 틱만. */
@Composable
internal fun rememberOneShotTick(
    key: Any?,
    lastTick: Int,
    playOnFirst: Boolean = false,
    shouldPlay: (previous: Any?, current: Any?) -> Boolean = { _, _ -> true },
): Int = rememberOneShotFrame(key, lastTick, playOnFirst, shouldPlay).tick
