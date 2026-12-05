package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.sprite.SpriteImage
import io.github.gemini25.questlog.designsystem.theme.LocalPixelSurface
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelType

/**
 * 빈 상태(7.5절). 가운데 정렬 세로 쌓기: 그림([artKey], 192 × 96dp) → 12dp → 제목 `bodyBold` → 4dp →
 * 설명 `body`(재료의 `contentSub`) → 16dp → [actions](사이 8dp). 그림이 없으면 제목부터.
 */
@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    artKey: String? = null,
    actions: @Composable ColumnScope.() -> Unit = {},
) {
    val surface = LocalPixelSurface.current
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (artKey != null) {
            SpriteImage(artKey, 4.dp)
            Spacer(Modifier.height(12.dp))
        }
        PixelText(title, style = PixelType.bodyBold, color = surface.content, textAlign = TextAlign.Center)
        if (description != null) {
            Spacer(Modifier.height(4.dp))
            PixelText(description, style = PixelType.body, color = surface.contentSub, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(16.dp))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = actions,
        )
    }
}

/**
 * 밤 재료의 목록 줄(7.5절). 최소 높이 56dp, 좌우 12dp. 제목 `body`, 부제 `label` `textSub`.
 * [trailing]에는 [PixelSwitch]·값 글자·글리프 `▶`를 놓는다. 줄 사이 구분선([PixelDivider])은 부르는 쪽이 놓는다.
 * [onClick]이 있으면 누르는 동안 면이 `panelHi`다.
 *
 * [trailing]이 [PixelSwitch]면 줄 전체가 `toggleable(role = Role.Switch)`가 되어 줄 어디를 눌러도 토글되고,
 * TalkBack은 줄을 스위치 하나로 읽는다(이때 [onClick]은 쓰지 않는다).
 */
@Composable
fun PixelListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    leading: @Composable () -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val host = remember { RowSwitchHost() }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val switchChecked = host.checked
    val behaviour = when {
        switchChecked != null -> Modifier.toggleable(
            value = switchChecked,
            enabled = host.enabled,
            role = Role.Switch,
            interactionSource = interaction,
            indication = null,
            onValueChange = { host.onCheckedChange(it) },
        )
        onClick != null -> Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            role = Role.Button,
            onClick = onClick,
        )
        else -> Modifier
    }
    val active = switchChecked != null && host.enabled || switchChecked == null && onClick != null
    CompositionLocalProvider(LocalRowSwitchHost provides host) {
        Row(
            modifier
                .fillMaxWidth()
                .then(behaviour)
                .drawBehind { if (pressed && active) drawRect(PixelColors.panelHi) }
                .heightIn(min = 56.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            leading()
            Column(Modifier.weight(1f)) {
                PixelText(title, style = PixelType.body)
                if (subtitle != null) PixelText(subtitle, style = PixelType.label, color = PixelColors.textSub)
            }
            trailing()
        }
    }
}
