package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelDot
import io.github.gemini25.questlog.designsystem.theme.drawPixelFrame
import io.github.gemini25.questlog.designsystem.theme.pixelFrame
import io.github.gemini25.questlog.designsystem.theme.uiDotPx

private val SwitchWidth = 48.dp
private val SwitchHeight = 28.dp
private const val KNOB_DOTS = 10

/**
 * [PixelListRow]가 trailing의 [PixelSwitch]에게서 받아 줄 전체의 토글로 쓰는 값.
 * [checked]가 null이면 trailing에 스위치가 없다. 콜백은 누를 때 읽으므로 상태로 두지 않는다
 * (매번 새로 만들어지는 람다가 줄을 다시 그리게 하지 않도록).
 */
@Stable
internal class RowSwitchHost {
    var checked: Boolean? by mutableStateOf(null)
    var enabled: Boolean by mutableStateOf(true)
    var onCheckedChange: (Boolean) -> Unit = {}
}

internal val LocalRowSwitchHost = staticCompositionLocalOf<RowSwitchHost?> { null }

/**
 * 켬/끔 스위치(7.3절). 그림은 48 × 28dp이고 손잡이는 중간 프레임 없이 즉시 옮겨 간다.
 * 꺼짐: 면 `panelHi` + 안쪽 선 `textDim`, `textSub` 손잡이가 왼쪽 / 켜짐: 면 `green`, `text` 손잡이가 오른쪽.
 *
 * [PixelListRow]의 trailing에 놓으면 줄 전체가 `toggleable(role = Role.Switch)`가 되고(터치 영역이 줄 높이),
 * 스위치 자신은 의미 정보를 지우고 입력을 받지 않는다.
 */
@Composable
fun PixelSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val host = LocalRowSwitchHost.current
    val behaviour = if (host != null) {
        // 줄은 이 스위치보다 먼저 그려지므로 적용이 끝난 뒤에 알려 다음 프레임에 줄이 토글이 된다.
        SideEffect {
            host.onCheckedChange = onCheckedChange
            host.checked = checked
            host.enabled = enabled
        }
        DisposableEffect(host) { onDispose { host.checked = null } }
        Modifier.clearAndSetSemantics {}
    } else {
        Modifier
            .semantics { this.contentDescription = contentDescription }
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = null,
                indication = null,
                onValueChange = onCheckedChange,
            )
    }
    Box(
        modifier
            .then(behaviour)
            .size(SwitchWidth, SwitchHeight)
            .drawBehind {
                val dot = uiDotPx().toFloat()
                val face = when {
                    !enabled -> PixelColors.panel
                    checked -> PixelColors.green
                    else -> PixelColors.panelHi
                }
                val line = when {
                    checked && enabled -> null
                    !enabled -> PixelColors.panelLine
                    else -> PixelColors.textDim
                }
                drawPixelFrame(0f, size.height, dot, face, PixelColors.outline, line)
                // 손잡이 20dp = 10도트. 모든 좌표를 도트의 정수 배로 둬 소수 밀도에서도 번지지 않게 한다.
                val d = dot.toInt()
                val knob = (KNOB_DOTS * d).toFloat()
                val inset = 2 * dot
                val x = if (checked) size.width - inset - knob else inset
                val knobColor = when {
                    !enabled -> PixelColors.textDim
                    checked -> PixelColors.text
                    else -> PixelColors.textSub
                }
                val y = ((size.height.toInt() - KNOB_DOTS * d) / 2).toFloat()
                drawRect(PixelColors.outline, Offset(x + dot, y), Size(knob - 2 * dot, knob))
                drawRect(PixelColors.outline, Offset(x, y + dot), Size(knob, knob - 2 * dot))
                drawRect(knobColor, Offset(x + dot, y + dot), Size(knob - 2 * dot, knob - 2 * dot))
            },
    )
}

/**
 * 48dp 고르기 칸(7.3절). `outline` 1d + 면 `panel`, 선택되면 안쪽 선 `gold` 1d. 내용(색 면 또는 아이콘)은 가운데에
 * 안쪽 선 안쪽(40dp)에 놓인다. 의미 정보는 `selectable(role = Role.RadioButton)` + [contentDescription].
 */
@Composable
fun PixelSwatch(
    selected: Boolean,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .semantics { this.contentDescription = contentDescription }
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                interactionSource = null,
                indication = null,
                onClick = onClick,
            )
            .size(48.dp)
            .pixelFrame(fill = PixelColors.panel, innerLine = if (selected) PixelColors.gold else null)
            .padding(PixelDot * 2),
        contentAlignment = Alignment.Center,
        content = content,
    )
}
