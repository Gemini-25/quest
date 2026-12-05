package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.sprite.SpriteImage
import io.github.gemini25.questlog.designsystem.sprite.SpriteTint
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelDot
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.pixelFrame
import io.github.gemini25.questlog.designsystem.theme.uiDotPx

/**
 * 단일 선택 칩(7.3절). 최소 높이 40dp(터치 48dp는 foundation의 최소 터치 영역 확장), 좌우 여백 12dp, `outline` 1d.
 * 선택: 면 `gold`, 글자 `outline` `bodyBold` / 비선택: 면 `panelHi`, 글자 `text` `body`.
 * 여러 개는 `FlowRow`(가로·세로 8dp, `itemVerticalAlignment = Alignment.Bottom`)로 흘린다.
 *
 * @param iconKey 글자 앞 4dp에 놓는 24dp 스프라이트. [iconTint]가 없으면 글자색으로 칠한다.
 * @param badge 칩 오른쪽 위 모서리에 걸치는 금색 꼬리표(예: `추천`). 꼬리표가 칩 위로 튀어나온 만큼을 레이아웃
 *   높이에 넣으므로 윗줄의 칩을 덮지 않는다. 그래서 꼬리표 칩은 그만큼 키가 크다: 한 줄의 칩 몸체 아랫변이
 *   맞도록 `FlowRow`에 `itemVerticalAlignment = Alignment.Bottom`을 준다.
 */
@Composable
fun PixelChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconKey: String? = null,
    iconTint: SpriteTint? = null,
    badge: String? = null,
    enabled: Boolean = true,
) {
    val face = when {
        !enabled -> PixelColors.panel
        selected -> PixelColors.gold
        else -> PixelColors.panelHi
    }
    val content = when {
        !enabled -> PixelColors.textDim
        selected -> PixelColors.outline
        else -> PixelColors.text
    }
    val chip: @Composable () -> Unit = {
        Row(
            Modifier
                .pixelFrame(fill = face)
                .heightIn(min = 40.dp)
                .padding(PixelDot)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (iconKey != null) {
                SpriteImage(iconKey, 2.dp, tint = iconTint ?: SpriteTint(content, content))
                Spacer(Modifier.width(4.dp))
            }
            PixelText(text, style = if (selected) PixelType.bodyBold else PixelType.body, color = content, maxLines = 1)
        }
    }
    val tag: @Composable () -> Unit = { if (badge != null) PixelTag(badge, PixelTagKind.GOLD) }
    Layout(
        contents = listOf(chip, tag),
        modifier = modifier.selectable(
            selected = selected,
            enabled = enabled,
            role = Role.RadioButton,
            interactionSource = null,
            indication = null,
            onClick = onClick,
        ),
    ) { (chipMeasurables, tagMeasurables), constraints ->
        val tagPlaceable = tagMeasurables.firstOrNull()?.measure(Constraints())
        // 꼬리표의 세로 가운데가 칩 윗변에 걸린다(도트 격자로 내림). 튀어나온 만큼 칩을 아래로 내려 놓는다.
        val dot = uiDotPx()
        val overhang = if (tagPlaceable != null) tagPlaceable.height / 2 / dot * dot else 0
        val chipPlaceable = chipMeasurables.first().measure(
            constraints.copy(
                minHeight = (constraints.minHeight - overhang).coerceAtLeast(0),
                maxHeight = if (constraints.hasBoundedHeight) (constraints.maxHeight - overhang).coerceAtLeast(0) else constraints.maxHeight,
            ),
        )
        layout(chipPlaceable.width, chipPlaceable.height + overhang) {
            chipPlaceable.place(0, overhang)
            // 오른쪽 끝은 칩 오른쪽 끝보다 4dp 나간다(FlowRow의 가로 간격 8dp 안).
            tagPlaceable?.place(x = chipPlaceable.width - tagPlaceable.width + 4.dp.roundToPx(), y = 0)
        }
    }
}

/** 꼬리표의 색(7.3절). */
enum class PixelTagKind {
    /** 면 `gold` + 글자 `outline`: `여기서 시작`, `완수!`, `추천`. */
    GOLD,

    /** 면 `green` + 글자 `outline`: `이번 주 달성`. */
    GREEN,

    /** 면 `paperShade` + 글자 `ink`: 마감(`D-2`, `내일까지`, `오늘까지`). */
    NEUTRAL,

    /** 면 `paperDone` + 글자 `inkSub`: `기한 지남`. */
    SEPIA,
}

/** 꼬리표(7.3절). 최소 높이 20dp(글자 줄 높이 + 테두리), 좌우 여백 4dp, `outline` 1d, 글자 `labelBold`. */
@Composable
fun PixelTag(text: String, kind: PixelTagKind, modifier: Modifier = Modifier) {
    val (face, content) = when (kind) {
        PixelTagKind.GOLD -> PixelColors.gold to PixelColors.outline
        PixelTagKind.GREEN -> PixelColors.green to PixelColors.outline
        PixelTagKind.NEUTRAL -> PixelColors.paperShade to PixelColors.ink
        PixelTagKind.SEPIA -> PixelColors.paperDone to PixelColors.inkSub
    }
    Row(
        modifier
            .pixelFrame(fill = face)
            .heightIn(min = 20.dp)
            .padding(PixelDot)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PixelText(text, style = PixelType.labelBold, color = content, maxLines = 1)
    }
}
