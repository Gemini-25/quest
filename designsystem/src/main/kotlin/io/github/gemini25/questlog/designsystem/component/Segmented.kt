package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelDot
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.pixelFrame

/**
 * 세그먼트 한 칸.
 *
 * @property caption [label] 위에 `label` 크기로 붙는 한 줄(난이도 칸의 `★☆☆`).
 * @property enabled 거짓이면 글자가 `textDim`이고 눌리지 않는다.
 */
@Immutable
data class SegmentOption(val label: String, val caption: String? = null, val enabled: Boolean = true)

/**
 * 한 줄로 붙은 단일 선택 칸(7.3절). 전체를 `outline` 1d로 두르고 칸 사이도 1d. 칸 너비는 균등하고
 * 최소 높이는 48dp(위아래 4dp 고정)다. 칸 글자는 줄바꿈하지 않고 좁으면 `…`로 줄인다.
 *
 * @param enabled 거짓이면(수정 화면의 종류) 선택된 칸만 `panelHi`·`text`로 남기고 모두 눌리지 않는다.
 * @param role 칸의 역할. 화면 내용을 바꾸는 필터는 [Role.Tab].
 */
@Composable
fun PixelSegmented(
    options: List<SegmentOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: Role = Role.RadioButton,
) {
    Row(
        modifier
            .height(IntrinsicSize.Min)
            .selectableGroup()
            .pixelFrame(fill = PixelColors.outline)
            .padding(PixelDot),
        horizontalArrangement = Arrangement.spacedBy(PixelDot),
    ) {
        options.forEachIndexed { index, option ->
            val selected = index == selectedIndex
            val clickable = enabled && option.enabled
            val face = when {
                selected && enabled -> PixelColors.gold
                selected -> PixelColors.panelHi
                else -> PixelColors.panel
            }
            val textColor = when {
                selected && enabled -> PixelColors.outline
                selected -> PixelColors.text
                !clickable -> PixelColors.textDim
                else -> PixelColors.textSub
            }
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .selectable(
                        selected = selected,
                        enabled = clickable,
                        role = role,
                        interactionSource = null,
                        indication = null,
                        onClick = { onSelect(index) },
                    )
                    .drawBehind { drawRect(face) }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (option.caption != null) {
                    PixelText(option.caption, style = PixelType.label, color = textColor, maxLines = 1)
                }
                PixelText(
                    option.label,
                    style = if (selected) PixelType.bodyBold else PixelType.body,
                    color = textColor,
                    maxLines = 1,
                )
            }
        }
    }
}
