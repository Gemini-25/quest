package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.theme.LocalPixelSurface
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelDot
import io.github.gemini25.questlog.designsystem.theme.PixelSurface
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.pixelFrame

/**
 * 화면 아래 한 줄 알림(7.5절). 최소 높이 48dp, `outline` 1d + 면 `panelHi`.
 * 글은 `body` `text`(최대 3줄, 넘치면 끝 `…`), 오른쪽 [actionLabel]은 `bodyBold` `gold`이고 줄이지 않는다(터치 48dp).
 * 처음 나타날 때 제자리보다 8dp 아래에서 1틱 뒤 제자리로 온다(8.5절). 새 알림으로 바꿀 때는 부르는 쪽이
 * `key(…)`로 감싸 다시 나타나게 한다. `liveRegion = Polite`.
 */
@Composable
fun PixelSnackbar(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val tick = rememberOneShotTick(key = Unit, lastTick = 1, playOnFirst = true)
    CompositionLocalProvider(LocalPixelSurface provides PixelSurface.NIGHT) {
        Row(
            modifier
                .offset { IntOffset(0, if (tick < 1) 8.dp.roundToPx() else 0) }
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite }
                .pixelFrame(fill = PixelColors.panelHi)
                .heightIn(min = 48.dp)
                .padding(PixelDot)
                .padding(start = 12.dp, end = if (actionLabel != null) 0.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PixelText(
                message,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp),
                style = PixelType.body,
                color = PixelColors.text,
                maxLines = 3,
            )
            if (actionLabel != null) {
                PixelTextButton(actionLabel, onClick = { onAction?.invoke() })
            }
        }
    }
}

/**
 * 화면 위에서 내려오는 알림(7.5절). 금 테 [PixelPanel] 한 줄: [leading](휘장·모닥불 32dp) + 8dp +
 * 첫 줄 `bodyBold` `gold` + 둘째 줄 `label` `textSub`(각 1줄 + `…`). [onClick]이 있으면 전체가 터치 영역이다.
 * 나타날 때 24dp 위에서 1틱마다 8dp씩 3계단 내려오고, [visible]이 거짓이 되면 같은 3계단으로 올라간 뒤
 * 사라진다(8.5절). `liveRegion = Polite`.
 *
 * @param visible 거짓으로 바꾸면 퇴장 연출을 한 뒤 그리지 않는다. 퇴장이 끝날 때까지(4틱) 컴포지션에 남겨 둔다.
 *   처음부터 거짓이면 아무것도 그리지 않는다.
 */
@Composable
fun PixelBanner(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    leading: @Composable () -> Unit = {},
    visible: Boolean = true,
) {
    val tick = rememberOneShotTick(key = visible, lastTick = BANNER_EXIT_END, playOnFirst = visible)
    val gone = !visible && tick >= BANNER_EXIT_END
    val click = if (onClick != null && !gone) {
        Modifier.clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    val step = 8.dp
    PixelPanel(
        modifier
            .offset {
                val steps = if (visible) BANNER_STEPS - minOf(tick, BANNER_STEPS) else minOf(tick, BANNER_STEPS)
                IntOffset(0, -steps * step.roundToPx())
            }
            .drawWithContent { if (!gone) drawContent() }
            .fillMaxWidth()
            .then(
                if (gone) {
                    Modifier.clearAndSetSemantics {}
                } else {
                    Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                },
            )
            .then(click),
        accent = PanelAccent.GOLD,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        // leading이 비어 있으면 간격도 생기지 않게 spacedBy를 쓴다.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            leading()
            Column(Modifier.weight(1f)) {
                PixelText(title, style = PixelType.bodyBold, color = PixelColors.gold, maxLines = 1)
                if (subtitle != null) {
                    PixelText(subtitle, style = PixelType.label, color = PixelColors.textSub, maxLines = 1)
                }
            }
        }
    }
}

private const val BANNER_STEPS = 3

// 퇴장: 1·2·3틱에 한 계단씩 오르고 4틱에 사라진다.
private const val BANNER_EXIT_END = BANNER_STEPS + 1
