package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.pixelRaised

/** 증감 버튼의 글리프 방향. */
enum class StepperArrows {
    /** 감소 `◀`, 증가 `▶`. */
    HORIZONTAL,

    /** 감소 `▼`, 증가 `▲`. */
    VERTICAL,
}

/**
 * 값 하나를 버튼으로 늘리고 줄이는 칸(7.3절): `[감소 48dp] 값 [증가 48dp]`. 값은 `bodyBold`, 최소 너비 72dp, 가운데.
 * 버튼은 보조 버튼 모양 + 글리프이고, 비활성 쪽은 비활성 버튼 색이다.
 *
 * [onDecrementFar]·[onIncrementFar]가 있으면 양 끝에 `◀◀`·`▶▶` 버튼이 하나씩 더 붙는다.
 * 그 버튼의 대체 텍스트는 [decrementFarDescription]·[incrementFarDescription](없으면 가까운 쪽 설명)이다.
 */
@Composable
fun PixelStepper(
    value: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    decrementEnabled: Boolean = true,
    incrementEnabled: Boolean = true,
    arrows: StepperArrows = StepperArrows.HORIZONTAL,
    onDecrementFar: (() -> Unit)? = null,
    onIncrementFar: (() -> Unit)? = null,
    decrementDescription: String,
    incrementDescription: String,
    decrementFarDescription: String? = null,
    incrementFarDescription: String? = null,
) {
    val (down, up) = if (arrows == StepperArrows.HORIZONTAL) "◀" to "▶" else "▼" to "▲"
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (onDecrementFar != null) {
            StepButton(down + down, decrementFarDescription ?: decrementDescription, decrementEnabled, onDecrementFar)
        }
        StepButton(down, decrementDescription, decrementEnabled, onDecrement)
        PixelText(
            value,
            // 글자가 커져도 버튼은 줄지 않고 값이 남은 폭 안에서 줄바꿈한다.
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(min = 72.dp)
                .padding(horizontal = 4.dp),
            style = PixelType.bodyBold,
            textAlign = TextAlign.Center,
        )
        StepButton(up, incrementDescription, incrementEnabled, onIncrement)
        if (onIncrementFar != null) {
            StepButton(up + up, incrementFarDescription ?: incrementDescription, incrementEnabled, onIncrementFar)
        }
    }
}

/** 48dp 보조 버튼 모양의 글리프 버튼(면 44 + 아랫단 4). */
@Composable
internal fun StepButton(glyph: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val colors = buttonColors(PixelButtonKind.SECONDARY, enabled)
    Box(
        Modifier
            .semantics { contentDescription = description }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .pixelRaised(colors.face, colors.lip, pressed && enabled)
            .sizeIn(minWidth = 48.dp, minHeight = 44.dp)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        PixelText(
            glyph,
            modifier = Modifier.clearAndSetSemantics {},
            style = PixelType.bodyBold,
            color = colors.content,
            maxLines = 1,
        )
    }
}
