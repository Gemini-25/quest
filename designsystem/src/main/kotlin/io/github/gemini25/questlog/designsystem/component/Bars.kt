package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.sprite.SpriteImage
import io.github.gemini25.questlog.designsystem.sprite.SpriteTint
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.uiDotPx

/** 하단 탭 한 칸. */
@Immutable
data class PixelTab(val iconKey: String, val label: String)

private val SelectedTabTint = SpriteTint(PixelColors.gold, PixelColors.goldShade)
private val TabTint = SpriteTint(PixelColors.textSub, PixelColors.panelLine)

/**
 * 하단 탭 바(7.5절). 최소 높이 56dp + 내비게이션 바 여백(배경은 인셋까지 칠하고 칸만 안쪽에 둔다).
 * 면 `panel`, 위쪽에 `outline` 2dp + `panelLine` 2dp 선. 칸 = 아이콘 24dp + 4dp + 이름(`label`).
 * 선택된 칸은 아이콘 `gold` 틴트, 이름 `gold` `labelBold`, 칸 맨 위 24 × 4dp `gold` 막대. 전환은 즉시다.
 */
@Composable
fun PixelTabBar(
    tabs: List<PixelTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .drawBehind {
                val dot = uiDotPx().toFloat()
                drawRect(PixelColors.panel)
                drawRect(PixelColors.outline, Offset.Zero, Size(size.width, dot))
                drawRect(PixelColors.panelLine, Offset(0f, dot), Size(size.width, dot))
            }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(top = 4.dp)
            .heightIn(min = 52.dp)
            .height(IntrinsicSize.Min)
            .selectableGroup(),
    ) {
        tabs.forEachIndexed { index, tab ->
            val selected = index == selectedIndex
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        interactionSource = null,
                        indication = null,
                        onClick = { onSelect(index) },
                    ),
            ) {
                if (selected) {
                    Spacer(
                        Modifier
                            .align(Alignment.TopCenter)
                            .width(24.dp)
                            .height(4.dp)
                            .drawBehind { drawRect(PixelColors.gold) },
                    )
                }
                Column(
                    Modifier
                        .align(Alignment.Center)
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SpriteImage(tab.iconKey, 2.dp, tint = if (selected) SelectedTabTint else TabTint)
                    PixelText(
                        tab.label,
                        style = if (selected) PixelType.labelBold else PixelType.label,
                        color = if (selected) PixelColors.gold else PixelColors.textSub,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * 상단 바(7.5절). 최소 높이 48dp + 상태 표시줄 여백, 면 `bg`. [onBack]이 있으면 왼쪽에 `◀` 아이콘 버튼.
 * 제목은 `title` 1줄 + `…`, [actions]는 오른쪽.
 *
 * @param backDescription `◀` 버튼의 대체 텍스트(`뒤로`).
 */
@Composable
fun PixelTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backDescription: String = "",
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier
            .fillMaxWidth()
            .drawBehind { drawRect(PixelColors.bg) }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .heightIn(min = 48.dp)
            .padding(start = if (onBack != null) 4.dp else 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            PixelIconButton(onClick = onBack, contentDescription = backDescription, glyph = "◀")
            Spacer(Modifier.width(4.dp))
        }
        PixelText(
            title,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = PixelType.title,
            color = PixelColors.text,
            maxLines = 1,
        )
        actions()
    }
}
