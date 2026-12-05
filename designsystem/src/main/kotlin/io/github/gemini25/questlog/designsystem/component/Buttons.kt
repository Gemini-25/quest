package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.sprite.SpriteImage
import io.github.gemini25.questlog.designsystem.sprite.SpriteTint
import io.github.gemini25.questlog.designsystem.theme.LocalPixelSurface
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelDot
import io.github.gemini25.questlog.designsystem.theme.PixelSurface
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.pixelRaised
import io.github.gemini25.questlog.designsystem.theme.uiDotPx

/** 버튼의 재료(3.3절). */
enum class PixelButtonKind {
    /** 금색 주 버튼. */
    PRIMARY,

    /** `panelHi` 보조 버튼. */
    SECONDARY,

    /** 빨간 위험 버튼(삭제·초기화). 글자는 `outline`. */
    DANGER,
}

/** 버튼의 최소 높이. */
enum class PixelButtonSize {
    /** 최소 48dp(면 44 + 아랫단 4). */
    REGULAR,

    /** 최소 56dp(면 52 + 아랫단 4). 화면 아래 고정 버튼. */
    LARGE,
}

/** 올라온 면의 색 셋(3.3절 표). */
internal data class RaisedColors(val face: Color, val lip: Color, val content: Color)

internal fun buttonColors(kind: PixelButtonKind, enabled: Boolean): RaisedColors = when {
    !enabled -> RaisedColors(PixelColors.panel, PixelColors.bg, PixelColors.textDim)
    kind == PixelButtonKind.PRIMARY -> RaisedColors(PixelColors.gold, PixelColors.goldShade, PixelColors.outline)
    kind == PixelButtonKind.SECONDARY -> RaisedColors(PixelColors.panelHi, PixelColors.bg, PixelColors.text)
    else -> RaisedColors(PixelColors.red, PixelColors.redDeep, PixelColors.outline)
}

/**
 * 아랫단이 있는 버튼(3.3절). 누르는 동안 면이 4dp 내려앉고, 레이아웃 높이는 두 상태에서 같다.
 * 글자는 `bodyBold` 가운데, 좌우 여백 16dp. 글자가 넘치면 세로로 늘어난다(최소 높이만 정한다).
 *
 * @param caption 글자 아래 `labelBold` 한 줄(예: `완수 보너스 +180 XP`). 있으면 높이가 16dp 늘어난다.
 */
@Composable
fun PixelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: PixelButtonKind = PixelButtonKind.PRIMARY,
    size: PixelButtonSize = PixelButtonSize.REGULAR,
    enabled: Boolean = true,
    caption: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val colors = buttonColors(kind, enabled)
    val faceMin = if (size == PixelButtonSize.LARGE) 52.dp else 44.dp
    val vertical = if (size == PixelButtonSize.LARGE) 12.dp else 8.dp
    val extra = if (caption != null) 16.dp else 0.dp
    Column(
        modifier
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .pixelRaised(colors.face, colors.lip, pressed && enabled)
            .sizeIn(minWidth = 48.dp, minHeight = faceMin + extra)
            .padding(PixelDot)
            .padding(horizontal = 16.dp, vertical = vertical),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PixelText(text, style = PixelType.bodyBold, color = colors.content, textAlign = TextAlign.Center)
        if (caption != null) {
            PixelText(caption, style = PixelType.labelBold, color = colors.content, textAlign = TextAlign.Center)
        }
    }
}

/**
 * 면 없는 글자 버튼. 글자 `bodyBold`, 색은 지금 재료의 `accent`. 누르는 동안 글자가 2dp 내려간다. 터치 높이 48dp.
 */
@Composable
fun PixelTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val surface = LocalPixelSurface.current
    val color = if (enabled) surface.accent else disabledContent(surface)
    Box(
        modifier
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        PixelText(
            text,
            modifier = Modifier.offset { IntOffset(0, if (pressed && enabled) uiDotPx() else 0) },
            style = PixelType.bodyBold,
            color = color,
            maxLines = 1,
        )
    }
}

/** 재료 위의 비활성 글자색. 양피지에는 `textDim`이 읽히지 않으므로 `inkSub`를 쓴다. */
internal fun disabledContent(surface: PixelSurface): Color = when (surface) {
    PixelSurface.PAPER, PixelSurface.PAPER_DONE -> PixelColors.inkSub
    else -> PixelColors.textDim
}

/**
 * 48dp 터치 영역의 아이콘 버튼. 스프라이트 24dp(틴트: 재료의 `content`/`contentSub`) 또는 글리프(`bodyBold`).
 * 누르는 동안 2dp 내려가고 뒤에 40dp 사각(`panelHi`, 양피지에서는 `paperShade`)이 깔린다.
 * TalkBack은 글리프 대신 [contentDescription]만 읽는다.
 *
 * @param iconKey 스프라이트 키. [glyph]와 둘 중 하나만 준다.
 */
@Composable
fun PixelIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    iconKey: String? = null,
    glyph: String? = null,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val surface = LocalPixelSurface.current
    val down = pressed && enabled
    val backdrop = when (surface) {
        PixelSurface.PAPER, PixelSurface.PAPER_DONE -> PixelColors.paperShade
        PixelSurface.WOOD -> PixelColors.wood
        PixelSurface.NIGHT -> PixelColors.panelHi
    }
    Box(
        modifier
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .size(48.dp)
            .drawBehind {
                if (down) {
                    val inset = (2 * uiDotPx()).toFloat()
                    drawCutRect(backdrop, Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val shift = Modifier.offset { IntOffset(0, if (down) uiDotPx() else 0) }
        if (iconKey != null) {
            val tint = if (enabled) {
                SpriteTint(surface.content, surface.contentSub)
            } else {
                SpriteTint(disabledContent(surface), disabledContent(surface))
            }
            SpriteImage(iconKey, 2.dp, modifier = shift, tint = tint)
        } else if (glyph != null) {
            PixelText(
                glyph,
                modifier = shift.clearAndSetSemantics {},
                style = PixelType.bodyBold,
                color = if (enabled) surface.content else disabledContent(surface),
                maxLines = 1,
            )
        }
    }
}

/**
 * 추가 버튼: 56 × 56dp(면 52 + 아랫단 4), 면 `gold`, 아랫단 `goldShade`, 스프라이트 24dp를 `outline` 한 색으로.
 */
@Composable
fun PixelFab(
    iconKey: String,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier
            .semantics { this.contentDescription = contentDescription }
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .pixelRaised(PixelColors.gold, PixelColors.goldShade, pressed)
            .size(52.dp),
        contentAlignment = Alignment.Center,
    ) {
        SpriteImage(iconKey, 2.dp, silhouette = PixelColors.outline)
    }
}

/** [topLeft]에서 [size] 크기로 귀퉁이 1d를 자른 단색 사각(테두리 없음). */
internal fun DrawScope.drawCutRect(color: Color, topLeft: Offset, size: Size) {
    val dot = uiDotPx().toFloat()
    if (size.width < 2 * dot || size.height < 2 * dot) return
    drawRect(color, Offset(topLeft.x + dot, topLeft.y), Size(size.width - 2 * dot, size.height))
    drawRect(color, Offset(topLeft.x, topLeft.y + dot), Size(size.width, size.height - 2 * dot))
}
