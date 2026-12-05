package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.celebration.XpFloatText
import io.github.gemini25.questlog.designsystem.sprite.SpriteImage
import io.github.gemini25.questlog.designsystem.sprite.SpriteTint
import io.github.gemini25.questlog.designsystem.theme.LocalPixelSurface
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelDot
import io.github.gemini25.questlog.designsystem.theme.PixelSurface
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.pixelRaised
import io.github.gemini25.questlog.designsystem.theme.uiDotPx
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 게시판 카드의 상태. `:core`의 `CardState`와 같은 이름이다. */
enum class QuestCardState {
    /** 할 일: 밝은 양피지 + 아랫단. 누르면 완료. */
    TODO,

    /** 오늘 완료: 내려앉은 바랜 양피지 + 체크 도장 + 취소선. 누르면 취소. */
    DONE_TODAY,

    /** 잠김 완료(주간 목표를 채움): 오늘 완료와 같은 모양. 누르면 흔들린다. */
    LOCKED_DONE,
}

/** 카드 제목 오른쪽의 꼬리표 한 장. */
@Immutable
data class QuestCardTag(val text: String, val kind: PixelTagKind)

/**
 * 완료로 떠오를 XP 줄 묶음. [id]가 바뀌면 한 번 재생한다.
 *
 * @property lines 첫 줄이 완료 XP(`+20 XP`), 나머지는 보너스 줄.
 */
@Immutable
data class XpBurst(val id: Long, val lines: List<String>)

private const val TOGGLE_GUARD_MS = 400L

/** 오른쪽 ▶ 영역의 너비(점선 포함). */
private val DetailWidth = 48.dp

/**
 * 게시판의 퀘스트 카드(7.4절). 본문을 누르면 [onToggle], 오른쪽 48dp `▶` 영역을 누르거나 카드를 길게 누르면 [onOpenDetail].
 * [onToggle] 뒤 400ms 동안 본문 입력을 무시한다. [QuestCardState.LOCKED_DONE]이면 본문을 누를 때 카드가
 * 좌우로 흔들리고 [onToggle]도 불린다(스낵바 안내는 부르는 쪽 몫).
 *
 * 카드 전체가 접근성 포커스 하나다: [contentDescription] + `onClick(label = toggleActionLabel)` +
 * customAction [detailActionLabel]. [toggleActionLabel]이 null이면 `disabled()`.
 *
 * @param stars 난이도 별 1..3.
 * @param statIconKey 메타 줄의 능력치 아이콘(12dp). 한 줄 폭에 이름까지 들어가지 않으면 아이콘만 그린다.
 * @param info 메타 줄 끝 항목(`2/3`, `3/6`). [infoPips]가 있으면 그 앞에 `■■□`를 붙인다.
 * @param infoPips 주간 진행 (shown, T).
 * @param subline 메인 퀘스트의 보조 줄(`다음: …`). 최대 2줄.
 * @param tag 제목 오른쪽 꼬리표. 제목 열에서 꼬리표를 뺀 폭이 절반보다 좁아지면(큰 글자) 제목 위 줄로 내린다.
 * @param xpBurst 바뀔 때마다 카드 오른쪽 위에서 [XpFloatText]를 재생한다(카드 밖으로 넘쳐 그린다).
 *   같은 id는 카드가 다시 만들어져도(화면 회전·탭 전환) 다시 재생하지 않는다.
 * @param onXpBurstFinished [xpBurst]의 마지막 줄이 사라지면(연출 줄이기면 곧바로) 불린다. 부르는 쪽은 이때 burst를 비운다.
 */
@Composable
fun QuestCard(
    title: String,
    state: QuestCardState,
    stars: Int,
    onToggle: () -> Unit,
    onOpenDetail: () -> Unit,
    contentDescription: String,
    toggleActionLabel: String?,
    detailActionLabel: String,
    modifier: Modifier = Modifier,
    statIconKey: String? = null,
    statTint: SpriteTint? = null,
    statName: String? = null,
    info: String? = null,
    infoPips: Pair<Int, Int>? = null,
    subline: String? = null,
    tag: QuestCardTag? = null,
    xpBurst: XpBurst? = null,
    onXpBurstFinished: () -> Unit = {},
) {
    val done = state != QuestCardState.TODO
    // 완료 순간(0틱)에는 내려앉기만 하고, 1틱에 면·취소선이 바뀐다(8.3절).
    val completeTick = rememberOneShotTick(
        key = state,
        lastTick = 1,
        shouldPlay = { previous, current -> previous == QuestCardState.TODO && current == QuestCardState.DONE_TODAY },
    )
    val looksDone = done && completeTick >= 1
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val surface = if (looksDone) PixelSurface.PAPER_DONE else PixelSurface.PAPER

    var shakeCount by remember { mutableIntStateOf(0) }
    val shakeTick = rememberOneShotTick(key = shakeCount, lastTick = 2)

    val scope = rememberCoroutineScope()
    var guarded by remember { mutableStateOf(false) }
    val currentState by rememberUpdatedState(state)
    val toggle: () -> Unit = {
        if (!guarded) {
            if (currentState == QuestCardState.LOCKED_DONE) shakeCount++
            onToggle()
            guarded = true
            scope.launch {
                delay(TOGGLE_GUARD_MS)
                guarded = false
            }
        }
    }

    Box(modifier.fillMaxWidth()) {
        CompositionLocalProvider(LocalPixelSurface provides surface) {
            Layout(
                content = {
                    Row(
                        Modifier
                            .clearAndSetSemantics {}
                            .combinedClickable(
                                interactionSource = interaction,
                                indication = null,
                                onLongClick = onOpenDetail,
                                onClick = toggle,
                            )
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StampBox(if (done) StampState.STAMPED else StampState.EMPTY)
                        Spacer(Modifier.width(8.dp))
                        QuestCardText(
                            title = title,
                            crossed = looksDone,
                            stars = stars,
                            statIconKey = statIconKey,
                            statTint = statTint,
                            statName = statName,
                            info = info,
                            infoPips = infoPips,
                            subline = subline,
                            tag = tag,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Box(
                        Modifier
                            .clearAndSetSemantics {}
                            .combinedClickable(
                                interactionSource = interaction,
                                indication = null,
                                onLongClick = onOpenDetail,
                                onClick = onOpenDetail,
                            ),
                    ) {
                        PixelDivider(
                            Modifier
                                .align(Alignment.CenterStart)
                                .width(PixelDot)
                                .fillMaxHeight(),
                            dotted = true,
                        )
                        Box(Modifier.fillMaxSize().padding(start = PixelDot), contentAlignment = Alignment.Center) {
                            PixelText("▶", style = PixelType.body, color = surface.contentSub, maxLines = 1)
                        }
                    }
                },
                modifier = Modifier
                    .offset {
                        val d = uiDotPx()
                        IntOffset(
                            when (shakeTick) {
                                0 -> -d
                                1 -> d
                                else -> 0
                            },
                            0,
                        )
                    }
                    .semantics(mergeDescendants = true) {
                        this.contentDescription = contentDescription
                        if (toggleActionLabel != null) {
                            onClick(label = toggleActionLabel) {
                                toggle()
                                true
                            }
                        } else {
                            disabled()
                        }
                        customActions = listOf(
                            CustomAccessibilityAction(detailActionLabel) {
                                onOpenDetail()
                                true
                            },
                        )
                    }
                    .pixelRaised(
                        face = if (looksDone) PixelColors.paperDone else PixelColors.paper,
                        lip = PixelColors.paperDone,
                        pressed = done || pressed,
                    )
                    .heightIn(min = 64.dp)
                    .padding(PixelDot),
            ) { (body, detail), constraints ->
                // 본문 높이를 먼저 재고 ▶ 영역을 그 높이에 맞춘다(고유 크기 측정은 FlowRow의 줄바꿈을 못 따라간다).
                val detailWidth = DetailWidth.roundToPx()
                val bodyWidth = (constraints.maxWidth - detailWidth).coerceAtLeast(0)
                val bodyPlaceable = body.measure(constraints.copy(minWidth = bodyWidth, maxWidth = bodyWidth))
                val height = bodyPlaceable.height
                val detailPlaceable = detail.measure(Constraints.fixed(detailWidth, height))
                layout(bodyWidth + detailWidth, height) {
                    bodyPlaceable.place(0, 0)
                    detailPlaceable.place(bodyWidth, 0)
                }
            }
        }
        if (xpBurst != null) {
            XpFloatText(
                xpBurst,
                Modifier
                    .align(Alignment.TopEnd)
                    .anchorTopEnd(),
                onFinished = onXpBurstFinished,
            )
        }
    }
}

/** 크기 0의 기준점에 내용의 오른쪽 위 모서리를 맞춰 넘쳐 그린다. */
private fun Modifier.anchorTopEnd(): Modifier = layout { measurable, _ ->
    val placeable = measurable.measure(Constraints())
    layout(0, 0) { placeable.place(-placeable.width - 8.dp.roundToPx(), 0) }
}

@Composable
private fun QuestCardText(
    title: String,
    crossed: Boolean,
    stars: Int,
    statIconKey: String?,
    statTint: SpriteTint?,
    statName: String?,
    info: String?,
    infoPips: Pair<Int, Int>?,
    subline: String?,
    tag: QuestCardTag?,
    modifier: Modifier = Modifier,
) {
    val surface = LocalPixelSurface.current
    val titleColor = if (crossed) PixelColors.inkSub else PixelColors.ink
    val metaColor = surface.contentSub
    Column(modifier) {
        val titleText: @Composable () -> Unit = {
            PixelText(title, style = PixelType.body, color = titleColor, maxLines = 2, strikethrough = crossed)
        }
        if (tag == null) {
            titleText()
        } else {
            TitleWithTag(titleText) { PixelTag(tag.text, tag.kind) }
        }
        val hasStat = statIconKey != null
        val hasInfo = info != null || infoPips != null
        FlowRow(itemVerticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DifficultyStars(stars)
                if (hasStat || hasInfo) MetaSeparator(metaColor)
            }
            if (statIconKey != null) {
                MetaStatItem(statIconKey, statTint, statName, separator = hasInfo, color = metaColor)
            }
            if (hasInfo) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (infoPips != null) {
                        PipRow(infoPips.first, infoPips.second, square = true)
                        if (info != null) PixelText(" ", style = PixelType.label, color = metaColor, maxLines = 1)
                    }
                    if (info != null) PixelText(info, style = PixelType.label, color = metaColor, maxLines = 1)
                }
            }
        }
        if (subline != null) {
            PixelText(
                subline,
                modifier = Modifier.padding(top = 2.dp),
                style = PixelType.label,
                color = metaColor,
                maxLines = 2,
            )
        }
    }
}

private val TagGap = 4.dp

/** 꼬리표를 제목 옆에 둘 수 있는지: 제목에 남는 폭이 제목 열의 절반 이상이어야 한다. */
internal fun tagFitsBesideTitle(columnWidth: Int, tagWidth: Int, gap: Int): Boolean =
    (columnWidth - tagWidth - gap) * 2 >= columnWidth

/**
 * 제목(최대 2줄)과 꼬리표. 보통은 `제목(남은 폭) 4dp 꼬리표(위 정렬)`로 한 줄에 두어 제목 두 줄이 모두 꼬리표 폭만큼
 * 좁아진다(7.4절). 글자가 커져 제목에 남는 폭이 절반보다 좁아지면 꼬리표를 제목 위 줄(왼쪽 정렬, 4dp 간격)로 내려
 * 제목이 열 폭 전체를 쓰게 한다.
 */
@Composable
private fun TitleWithTag(title: @Composable () -> Unit, tag: @Composable () -> Unit) {
    Layout(contents = listOf(title, tag)) { (titleMs, tagMs), constraints ->
        val gap = TagGap.roundToPx()
        val tagPlaceable = tagMs.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
        val width = if (constraints.hasBoundedWidth) {
            constraints.maxWidth
        } else {
            titleMs.first().maxIntrinsicWidth(Constraints.Infinity) + gap + tagPlaceable.width
        }
        if (tagFitsBesideTitle(width, tagPlaceable.width, gap)) {
            val titleWidth = width - tagPlaceable.width - gap
            val titlePlaceable = titleMs.first().measure(Constraints(maxWidth = titleWidth))
            layout(width, maxOf(titlePlaceable.height, tagPlaceable.height)) {
                titlePlaceable.place(0, 0)
                tagPlaceable.place(width - tagPlaceable.width, 0)
            }
        } else {
            val titlePlaceable = titleMs.first().measure(Constraints(maxWidth = width))
            layout(width, tagPlaceable.height + gap + titlePlaceable.height) {
                tagPlaceable.place(0, 0)
                titlePlaceable.place(0, tagPlaceable.height + gap)
            }
        }
    }
}

@Composable
private fun MetaSeparator(color: Color) {
    PixelText(" · ", style = PixelType.label, color = color, maxLines = 1)
}

/** 능력치 항목: 아이콘 12dp + 이름(+ 구분점). 한 줄 폭에 들어가지 않으면 이름을 뺀다. */
@Composable
private fun MetaStatItem(
    iconKey: String,
    tint: SpriteTint?,
    name: String?,
    separator: Boolean,
    color: Color,
) {
    val full: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SpriteImage(iconKey, 1.dp, tint = tint)
            if (name != null) {
                Spacer(Modifier.width(PixelDot))
                PixelText(name, style = PixelType.label, color = color, maxLines = 1)
            }
            if (separator) MetaSeparator(color)
        }
    }
    val short: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SpriteImage(iconKey, 1.dp, tint = tint)
            if (separator) MetaSeparator(color)
        }
    }
    Layout(contents = listOf(full, short)) { (fullMeasurables, shortMeasurables), constraints ->
        val loose = constraints.copy(minWidth = 0)
        val fullPlaceable = fullMeasurables.first().measure(loose.copy(maxWidth = Constraints.Infinity))
        val chosen = if (fullPlaceable.width <= constraints.maxWidth) {
            fullPlaceable
        } else {
            shortMeasurables.first().measure(loose)
        }
        layout(chosen.width, chosen.height) { chosen.place(0, 0) }
    }
}
