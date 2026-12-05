package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.sprite.SpriteImage
import io.github.gemini25.questlog.designsystem.sprite.SpriteTint
import io.github.gemini25.questlog.designsystem.theme.LocalPixelSurface
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelSurface
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.drawPixelFrame
import io.github.gemini25.questlog.designsystem.theme.pixelFrame
import io.github.gemini25.questlog.designsystem.theme.uiDotPx
import kotlin.math.floor
import kotlin.math.roundToInt

/** 도장 칸의 상태. */
enum class StampState {
    /** 빈 칸(할 일). */
    EMPTY,

    /** 초록 체크 도장(오늘 완료). */
    STAMPED,

    /** 체크 + 자물쇠(이전 날 완료, 누를 수 없음). */
    LOCKED,
}

private val StampBoxSize = 28.dp
private val CheckTint = SpriteTint(PixelColors.green, PixelColors.greenDeep)

/**
 * 28dp 도장 칸(7.4절). `outline` 1d + 면(양피지 `paperShade`, 바랜 양피지 `paper`).
 * [StampState.EMPTY]에서 [StampState.STAMPED]로 바뀌는 순간 체크가 1틱 동안 36dp로 찍힌 뒤 24dp가 된다(8.3절).
 */
@Composable
fun StampBox(state: StampState, modifier: Modifier = Modifier) {
    val face = when (LocalPixelSurface.current) {
        PixelSurface.PAPER_DONE -> PixelColors.paper
        PixelSurface.PAPER -> PixelColors.paperShade
        else -> PixelColors.panelHi
    }
    val tick = rememberOneShotTick(
        key = state,
        lastTick = 1,
        shouldPlay = { previous, current -> previous == StampState.EMPTY && current == StampState.STAMPED },
    )
    Box(modifier.size(StampBoxSize).pixelFrame(fill = face), contentAlignment = Alignment.Center) {
        if (state != StampState.EMPTY) {
            if (tick == 0) {
                // 찍히는 순간의 큰 도장은 칸 밖으로 넘친다.
                SpriteImage("ui_check", 3.dp, Modifier.wrapContentSize(unbounded = true), tint = CheckTint)
            } else {
                SpriteImage("ui_check", 2.dp, tint = CheckTint)
            }
        }
        if (state == StampState.LOCKED) {
            SpriteImage(
                "ui_lock",
                1.dp,
                Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp),
                silhouette = PixelColors.inkSub,
            )
        }
    }
}

/**
 * 난이도 별 `★★☆`(글리프 3개, `label` 크기). 색은 재료의 `accent`.
 * [contentDescription](예 `난이도 보통`)이 있으면 글리프 대신 그것만 읽힌다.
 */
@Composable
fun DifficultyStars(stars: Int, modifier: Modifier = Modifier, contentDescription: String? = null) {
    val n = stars.coerceIn(1, 3)
    PixelText(
        "★".repeat(n) + "☆".repeat(3 - n),
        modifier = modifier.overrideDescription(contentDescription),
        style = PixelType.label,
        color = LocalPixelSurface.current.accent,
        maxLines = 1,
    )
}

/** 글리프 묶음을 설명 하나로 덮는다(7절 공통). */
internal fun Modifier.overrideDescription(description: String?): Modifier =
    if (description != null) clearAndSetSemantics { contentDescription = description } else this

/**
 * 진행 칸 `●●○`(또는 [square]면 `■■□`)을 [total]개. 채운 것은 재료의 `accent`, 빈 것은 `contentSub`.
 * [filled]는 `0..total`로 자른다.
 *
 * [blinkKey]가 바뀌면 7틱(560ms) 뒤에 새 값으로 바뀌며 전체가 1틱 꺼짐 / 1틱 켜짐을 2회 한다(8.3절).
 * 그 사이에는 이전 값을 보여 준다. [contentDescription]이 있으면 글리프 대신 그것만 읽힌다.
 */
@Composable
fun PipRow(
    filled: Int,
    total: Int,
    modifier: Modifier = Modifier,
    square: Boolean = false,
    blinkKey: Any? = null,
    contentDescription: String? = null,
) {
    val count = total.coerceAtLeast(0)
    val target = filled.coerceIn(0, count)
    // 깜박이기 전까지 보여 줄 이전 값. 깜박이지 않는 동안 적용이 끝난 뒤에만 갱신한다.
    val settled = remember { mutableIntStateOf(target) }
    val tick = rememberOneShotTick(key = blinkKey, lastTick = PIP_BLINK_END)
    val blinking = tick < PIP_BLINK_END
    SideEffect { if (!blinking) settled.intValue = target }
    val shown = if (blinking && tick < PIP_BLINK_START) settled.intValue.coerceIn(0, count) else target
    // 7틱부터 꺼짐(7) · 켜짐(8) · 꺼짐(9) · 켜짐(10).
    val off = blinking && tick >= PIP_BLINK_START && (tick - PIP_BLINK_START) % 2 == 0
    val surface = LocalPixelSurface.current
    val (full, empty) = if (square) "■" to "□" else "●" to "○"
    val text = buildAnnotatedString {
        repeat(count) { i ->
            val on = i < shown && !off
            withStyle(SpanStyle(color = if (on) surface.accent else surface.contentSub)) {
                append(if (on) full else empty)
            }
        }
    }
    BasicText(
        text,
        modifier = modifier.overrideDescription(contentDescription),
        style = PixelType.label,
        maxLines = 1,
        softWrap = false,
    )
}

private const val PIP_BLINK_START = 7
private const val PIP_BLINK_END = 11

/** XP 막대의 찬 너비(px): 2dp 격자로 내림하되 [progress] > 0이면 최소 1도트. */
internal fun xpFillPx(progress: Float, innerPx: Int, dotPx: Int): Int {
    val p = progress.coerceIn(0f, 1f)
    if (p <= 0f || innerPx <= 0) return 0
    val dots = floor(innerPx * p / dotPx).toInt()
    return (maxOf(1, dots) * dotPx).coerceAtMost(innerPx / dotPx * dotPx)
}

/**
 * 높이 12dp의 XP 막대(7.4절). `outline` 1d, 안쪽 8dp: 빈 부분 `bg`, 찬 부분은 위 6dp [tint]`.base` + 아래 2dp `.shade`.
 * 받은 폭 전체를 쓴다. [animateSteps]면 값이 늘 때 3틱 뒤부터 4계단으로 차오르고, 계단마다 찬 부분의
 * 오른쪽 끝 2dp가 `text`로 1틱 반짝인다(8.3절). 줄어들 때는 즉시.
 *
 * @param contentDescription 있으면(예 `다음 레벨까지 16 XP`) 그것만 읽힌다.
 */
@Composable
fun XpBar(
    progress: Float,
    modifier: Modifier = Modifier,
    tint: SpriteTint = SpriteTint(PixelColors.gold, PixelColors.goldShade),
    animateSteps: Boolean = true,
    contentDescription: String? = null,
) {
    val target = progress.coerceIn(0f, 1f)
    // 늘 때만 이전 값에서 4계단으로 차오르고, 줄 때는 곧바로 새 값이다.
    val frame = rememberOneShotFrame(
        key = target,
        lastTick = XP_STEP_END,
        shouldPlay = { previous, current -> animateSteps && previous is Float && current is Float && previous < current },
    )
    val tick = frame.tick
    val from = (frame.previousKey as? Float) ?: target
    val semantics = if (contentDescription != null) {
        Modifier.clearAndSetSemantics { this.contentDescription = contentDescription }
    } else {
        Modifier.clearAndSetSemantics { progressBarRangeInfo = ProgressBarRangeInfo(target, 0f..1f) }
    }
    Box(
        modifier
            .then(semantics)
            .fillMaxWidth()
            .height(12.dp)
            .drawBehind {
                val dot = uiDotPx()
                val inner = size.width.roundToInt() - 2 * dot
                val step = (tick - XP_STEP_START + 1).coerceIn(0, XP_STEPS)
                val shown = if (tick >= XP_STEP_END) target else from + (target - from) * step / XP_STEPS
                val fill = xpFillPx(shown, inner, dot)
                val flash = tick in XP_STEP_START..XP_STEP_END - 1 && fill > 0
                drawXpBar(fill, dot, tint, if (flash) PixelColors.text else null)
            },
    )
}

private const val XP_STEPS = 4
private const val XP_STEP_START = 3

// 3·4·5·6틱에 한 계단씩, 7틱에 마지막 반짝임이 꺼진다.
private const val XP_STEP_END = 7

private fun DrawScope.drawXpBar(fillPx: Int, dot: Int, tint: SpriteTint, flash: Color?) {
    val d = dot.toFloat()
    drawPixelFrame(0f, size.height, d, PixelColors.bg, PixelColors.outline, null)
    if (fillPx <= 0) return
    val innerH = size.height - 2 * d
    drawRect(tint.base, Offset(d, d), Size(fillPx.toFloat(), innerH - d))
    drawRect(tint.shade, Offset(d, d + innerH - d), Size(fillPx.toFloat(), d))
    if (flash != null) drawRect(flash, Offset(d + fillPx - d, d), Size(d, innerH))
}
