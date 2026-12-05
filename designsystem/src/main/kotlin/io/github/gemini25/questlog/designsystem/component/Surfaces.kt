package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.theme.LocalPixelSurface
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelDot
import io.github.gemini25.questlog.designsystem.theme.PixelSurface
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.drawPixelFrame
import io.github.gemini25.questlog.designsystem.theme.pixelFrame
import io.github.gemini25.questlog.designsystem.theme.pixelRaised
import io.github.gemini25.questlog.designsystem.theme.uiDotPx

/** 패널의 안쪽 선 색. */
enum class PanelAccent {
    /** 안쪽 선 `panelLine`. */
    NONE,

    /** 안쪽 선 `gold`(축하·배너·강조). */
    GOLD,
}

/**
 * 밤 패널(3.4절): `outline` 1d + 안쪽 선 1d + 면 `panel`. 재료는 [PixelSurface.NIGHT]다.
 * [contentPadding]은 바깥 테두리 안쪽에서 잰다.
 */
@Composable
fun PixelPanel(
    modifier: Modifier = Modifier,
    accent: PanelAccent = PanelAccent.NONE,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val line = if (accent == PanelAccent.GOLD) PixelColors.gold else PixelColors.panelLine
    CompositionLocalProvider(LocalPixelSurface provides PixelSurface.NIGHT) {
        Column(
            modifier
                .pixelFrame(fill = PixelColors.panel, innerLine = line)
                .padding(PixelDot)
                .padding(contentPadding),
            content = content,
        )
    }
}

/**
 * 평평한 양피지(3.4절): `outline` 1d + 면 `paper` + 면의 맨 아래 1d `paperShade`(접힌 선).
 * [done]이면 면이 `paperDone`이고 재료가 [PixelSurface.PAPER_DONE]이다.
 * [onClick]이 있으면 누르는 동안 면이 `paperShade`가 된다(물결 없음).
 */
@Composable
fun ParchmentSurface(
    modifier: Modifier = Modifier,
    done: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val face = when {
        onClick != null && pressed -> PixelColors.paperShade
        done -> PixelColors.paperDone
        else -> PixelColors.paper
    }
    val click = if (onClick != null) {
        Modifier.clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    CompositionLocalProvider(LocalPixelSurface provides if (done) PixelSurface.PAPER_DONE else PixelSurface.PAPER) {
        Column(
            modifier
                .then(click)
                .drawBehind {
                    val dot = uiDotPx().toFloat()
                    drawPixelFrame(0f, size.height, dot, face, PixelColors.outline, null)
                    if (!done && face == PixelColors.paper) {
                        drawRect(PixelColors.paperShade, Offset(dot, size.height - 2 * dot), Size(size.width - 2 * dot, dot))
                    }
                }
                .padding(PixelDot)
                .padding(contentPadding),
            content = content,
        )
    }
}

// 널빤지 무늬(3.4절)는 모두 도트 단위로 잰다: 널빤지 48dp, 이음선 112·232dp + 240dp·n, 못 4dp, 이음선과 못 사이 8dp.
private const val PLANK_DOTS = 24
private const val SEAM_EVEN_DOTS = 56
private const val SEAM_ODD_DOTS = 116
private const val SEAM_PERIOD_DOTS = 120
private const val NAIL_GAP_DOTS = 4
private const val NAIL_DOTS = 2

/**
 * 나무 게시판(3.4절). 높이 48dp의 가로 널빤지가 이어지고, 무늬는 이 컴포저블 자신의 좌표에 고정된다.
 * 재료는 [PixelSurface.WOOD]다.
 *
 * 안쪽 여백이 없다: 팻말 선이 화면 끝까지 닿도록 자식이 각자 여백을 준다(카드는 좌우 16dp).
 * 게시판의 `Column(Modifier.verticalScroll(…))` 안에 자식으로 놓아 스크롤과 함께 움직이게 하고,
 * `LazyColumn`의 항목·배경으로는 쓰지 않는다.
 */
@Composable
fun WoodBoard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalPixelSurface provides PixelSurface.WOOD) {
        Column(modifier.drawBehind { drawPlanks() }, content = content)
    }
}

private fun DrawScope.drawPlanks() {
    drawRect(PixelColors.wood)
    val d = uiDotPx()
    val dot = d.toFloat()
    val plank = (PLANK_DOTS * d).toFloat()
    val nail = (NAIL_DOTS * d).toFloat()
    val nailGap = (NAIL_GAP_DOTS * d).toFloat()
    var index = 0
    var top = 0f
    while (top < size.height) {
        drawRect(PixelColors.woodHi, Offset(0f, top), Size(size.width, dot))
        val bottom = minOf(top + plank, size.height)
        drawRect(PixelColors.woodLo, Offset(0f, bottom - dot), Size(size.width, dot))
        var seam = ((if (index % 2 == 0) SEAM_EVEN_DOTS else SEAM_ODD_DOTS) * d).toFloat()
        // 못의 세로 가운데가 널빤지 가운데에 온다.
        val nailY = top + (PLANK_DOTS / 2 - NAIL_DOTS / 2) * d
        while (seam < size.width + nailGap + nail) {
            drawRect(PixelColors.woodLo, Offset(seam, top + dot), Size(dot, bottom - top - 2 * dot))
            if (nailY + nail <= bottom - dot) {
                drawRect(PixelColors.woodNail, Offset(seam - nailGap - nail, nailY), Size(nail, nail))
                drawRect(PixelColors.woodNail, Offset(seam + dot + nailGap, nailY), Size(nail, nail))
            }
            seam += SEAM_PERIOD_DOTS * d
        }
        top += plank
        index++
    }
}

/**
 * 나무 팻말(3.4절). 팻말(`outline` 1d + 면 `woodHi` + 아래 1d `woodLo`) 오른쪽으로 화면(창의 루트) 오른쪽 끝까지
 * 2dp `woodLo` 선이 세로 가운데에 이어진다. 선은 자기 칸 밖(게시판의 좌우 여백)까지 넘쳐 그린다.
 * 최소 높이 28dp이고 글자가 커지면 늘어난다.
 *
 * [onClick]이 있으면 누를 수 있는 팻말이다(3.3절): 면 아래에 4dp `woodLo` 아랫단이 있고, 누르는 동안 면이
 * `wood`가 되며 4dp 내려앉는다(레이아웃 높이는 그대로). 터치 높이는 48dp.
 *
 * @param trailingGlyph 글자 뒤 4dp에 붙는 글리프(`▼`/`▲`).
 * @param stateDescription 누를 수 있는 팻말의 상태(`"접힘"`/`"펼침"`).
 */
@Composable
fun WoodSign(
    text: String,
    modifier: Modifier = Modifier,
    trailingGlyph: String? = null,
    onClick: (() -> Unit)? = null,
    stateDescription: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressable = onClick != null
    val click = if (onClick != null) {
        Modifier
            .heightIn(min = 48.dp)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { if (stateDescription != null) this.stateDescription = stateDescription }
    } else {
        Modifier
    }
    val sign = if (pressable) {
        Modifier.pixelRaised(face = if (pressed) PixelColors.wood else PixelColors.woodHi, lip = PixelColors.woodLo, pressed = pressed)
    } else {
        Modifier.drawBehind {
            val dot = uiDotPx().toFloat()
            drawPixelFrame(0f, size.height, dot, PixelColors.woodHi, PixelColors.outline, null)
            drawRect(PixelColors.woodLo, Offset(dot, size.height - 2 * dot), Size(size.width - 2 * dot, dot))
        }
    }
    // 선이 자기 칸 오른쪽에서 루트 오른쪽 끝까지 더 그려야 할 길이(px).
    var lineOverflow by remember { mutableFloatStateOf(0f) }
    CompositionLocalProvider(LocalPixelSurface provides PixelSurface.WOOD) {
        Row(modifier.fillMaxWidth().then(click), verticalAlignment = Alignment.CenterVertically) {
            Row(
                sign
                    .heightIn(min = 28.dp)
                    .padding(PixelDot)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PixelText(text, style = PixelType.label, color = PixelColors.text, maxLines = 1)
                if (trailingGlyph != null) {
                    Spacer(Modifier.width(4.dp))
                    PixelText(trailingGlyph, style = PixelType.label, color = PixelColors.text, maxLines = 1)
                }
            }
            Box(
                Modifier
                    .weight(1f)
                    .height(PixelDot)
                    .onGloballyPositioned { coordinates ->
                        val rootWidth = coordinates.findRootCoordinates().size.width
                        val right = coordinates.positionInRoot().x + coordinates.size.width
                        lineOverflow = (rootWidth - right).coerceAtLeast(0f)
                    }
                    .drawBehind { drawRect(PixelColors.woodLo, Offset.Zero, Size(size.width + lineOverflow, size.height)) },
            )
        }
    }
}

/**
 * 2dp 구분선(7.2절). 밤에서는 `panelHi`, 양피지에서는 `paperShade`.
 * [dotted]면 4dp 긋고 4dp 비운다(양피지에서는 `inkSub`).
 *
 * 기본은 받은 폭 전체의 가로선이다. 세로선이 필요하면 `Modifier.width(2.dp).fillMaxHeight()`처럼
 * 높이가 폭보다 긴 크기를 주면 세로로 그린다.
 */
@Composable
fun PixelDivider(modifier: Modifier = Modifier, dotted: Boolean = false) {
    val color = dividerColor(LocalPixelSurface.current, dotted)
    Spacer(
        modifier
            .fillMaxWidth()
            .height(PixelDot)
            .drawBehind { drawDivider(color, dotted) },
    )
}

private fun dividerColor(surface: PixelSurface, dotted: Boolean): Color = when (surface) {
    PixelSurface.NIGHT -> PixelColors.panelHi
    PixelSurface.WOOD -> PixelColors.woodLo
    PixelSurface.PAPER, PixelSurface.PAPER_DONE -> if (dotted) PixelColors.inkSub else PixelColors.paperShade
}

private fun DrawScope.drawDivider(color: Color, dotted: Boolean) {
    val vertical = size.height > size.width
    if (!dotted) {
        drawRect(color)
        return
    }
    val dash = (uiDotPx() * 2).toFloat()
    val length = if (vertical) size.height else size.width
    var at = 0f
    while (at < length) {
        val run = minOf(dash, length - at)
        if (vertical) {
            drawRect(color, Offset(0f, at), Size(size.width, run))
        } else {
            drawRect(color, Offset(at, 0f), Size(run, size.height))
        }
        at += dash * 2
    }
}
