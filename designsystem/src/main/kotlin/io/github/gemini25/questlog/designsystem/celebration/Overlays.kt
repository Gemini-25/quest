package io.github.gemini25.questlog.designsystem.celebration

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.component.Avatar
import io.github.gemini25.questlog.designsystem.component.PanelAccent
import io.github.gemini25.questlog.designsystem.component.PixelButton
import io.github.gemini25.questlog.designsystem.component.PixelButtonSize
import io.github.gemini25.questlog.designsystem.component.PixelPanel
import io.github.gemini25.questlog.designsystem.component.PixelText
import io.github.gemini25.questlog.designsystem.component.PixelWindow
import io.github.gemini25.questlog.designsystem.component.consumeTaps
import io.github.gemini25.questlog.designsystem.component.rememberPixelTick
import io.github.gemini25.questlog.designsystem.component.windowPanelWidth
import io.github.gemini25.questlog.designsystem.component.windowTitle
import io.github.gemini25.questlog.designsystem.theme.LocalReduceMotion
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelMotion
import io.github.gemini25.questlog.designsystem.theme.PixelType
import kotlinx.coroutines.delay

// LevelUpOverlay 시간표(8.4절, 틱).
private const val LEVEL_TITLE_TICK = 3
private const val LEVEL_JUMP_TICK = 6
private const val LEVEL_LINE_TICK = 8
private const val LEVEL_CHANGE_TICK = 11
private const val LEVEL_BUTTON_TICK = 15
private const val LEVEL_NEW_LOOK_TICK = 17

// MainClearOverlay 시간표(8.4절, 틱).
private const val CLEAR_QUEST_TICK = 3
private const val CLEAR_JOURNEY_TICK = 6
private const val CLEAR_XP_TICK = 9
private const val CLEAR_END_TICK = 12

/** `★` 깜박임: 대각선 짝끼리 2틱마다. */
private const val STAR_BLINK_TICKS = 2

/** 레벨업 창의 아바타 도트(144dp). */
private val LevelAvatarDot = 6.dp
private val StarGap = 8.dp

/** 축하 창의 진행 상태: 0틱부터 [end]틱까지 오르고, 건너뛰면 곧바로 [end]. */
private class CelebrationClock(val end: Int, reduceMotion: Boolean) {
    var tick by mutableIntStateOf(if (reduceMotion) end else 0)
    var jumps by mutableIntStateOf(0)
    val ended: Boolean get() = tick >= end
    fun skip() {
        tick = end
    }
}

/** 시간표의 끝([end])이 바뀌면(단계 변화가 달라지면) 새 시계로 처음부터 재생한다. */
@Composable
private fun rememberCelebrationClock(end: Int, jumpTick: Int? = null): CelebrationClock {
    val reduceMotion = LocalReduceMotion.current
    val clock = remember(end) { CelebrationClock(end, reduceMotion) }
    LaunchedEffect(clock, reduceMotion) {
        if (reduceMotion) clock.skip()
        while (!clock.ended) {
            delay(PixelMotion.TICK_MS)
            if (clock.ended) break
            clock.tick += 1
            if (clock.tick == jumpTick) clock.jumps += 1
        }
    }
    return clock
}

/** 보이기 전에는 그리지 않고 의미 정보도 숨긴다. 자리는 처음부터 차지해 창 크기가 바뀌지 않는다. */
private fun Modifier.shownWhen(visible: Boolean): Modifier =
    drawWithContent { if (visible) drawContent() }
        .then(if (visible) Modifier else Modifier.clearAndSetSemantics {})

/**
 * 두 축하 창이 함께 쓰는 틀: [PixelWindow](막 누르기는 직접 처리) + 가운데 금 테 [PixelPanel](안쪽 여백 16dp).
 * 끝나기 전에 아무 곳이나 누르면(뒤로 가기 포함) [onSkip], 끝난 뒤 막·뒤로 가기는 [onDismiss].
 * 뜰 때 [titleFocus]로 제목에 포커스를 준다.
 */
@Composable
private fun CelebrationWindow(
    paneTitle: String,
    titleFocus: FocusRequester,
    ended: Boolean,
    onSkip: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val outside = { if (ended) onDismiss() else onSkip() }
    PixelWindow(onDismissRequest = outside, paneTitle = paneTitle, dismissOnScrimTap = false) {
        // 창 안의 컴포지션에서 요청해야 제목의 포커스 대상이 이미 붙어 있다.
        LaunchedEffect(Unit) { titleFocus.requestFocus() }
        BoxWithConstraints(Modifier.fillMaxSize().consumeTaps(outside)) {
            val minHeight = maxHeight
            Box(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                Box(Modifier.fillMaxWidth().heightIn(min = minHeight), contentAlignment = Alignment.Center) {
                    PixelPanel(
                        modifier
                            .windowPanelWidth()
                            .consumeTaps { if (!ended) onSkip() },
                        accent = PanelAccent.GOLD,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            content = content,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 레벨업 창(7.8절). 입력을 막고 자동으로 닫히지 않는다. 시간표는 8.4절:
 * 3틱 제목이 3계단으로 떨어짐 → 6틱 아바타 점프와 둘레 `★` 깜박임 → 8틱 [levelLine]과 첫 문구 →
 * 11틱 (단계가 바뀌면) 실루엣 깜박임 3회 뒤 17틱에 새 모습, 나머지 문구 → 15틱(단계 변화는 17틱) 버튼.
 * 버튼이 나오기 전에 아무 곳이나 누르면 끝 상태로 건너뛰고, 끝 상태의 버튼·막·뒤로 가기는 [onDismiss].
 * 연출 줄이기면 처음부터 끝 상태(아바타 정지, `★` 4개 모두 켜짐)다.
 *
 * @param levelLine `Lv.6 → Lv.7`.
 * @param messageLines 1~3줄.
 * @param stageBefore 아바타의 이전 단계, [stageAfter] 새 단계(같으면 모습이 바뀌지 않는다).
 */
@Composable
fun LevelUpOverlay(
    title: String,
    levelLine: String,
    messageLines: List<String>,
    buttonLabel: String,
    stageBefore: Int,
    stageAfter: Int,
    hairIndex: Int,
    skinIndex: Int,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val changes = stageBefore != stageAfter
    val clock = rememberCelebrationClock(
        end = if (changes) LEVEL_NEW_LOOK_TICK else LEVEL_BUTTON_TICK,
        jumpTick = LEVEL_JUMP_TICK,
    )
    val tick = clock.tick
    val reduceMotion = LocalReduceMotion.current
    val titleFocus = remember { FocusRequester() }
    CelebrationWindow(title, titleFocus, clock.ended, clock::skip, onDismiss, modifier) {
        val drop = when (tick) {
            LEVEL_TITLE_TICK -> -16
            LEVEL_TITLE_TICK + 1 -> -8
            LEVEL_TITLE_TICK + 2 -> 4
            else -> 0
        }
        PixelText(
            title,
            modifier = Modifier
                .windowTitle(titleFocus)
                .offset { IntOffset(0, drop.dp.roundToPx()) }
                .drawWithContent { if (tick >= LEVEL_TITLE_TICK) drawContent() },
            style = PixelType.headline,
            color = PixelColors.gold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        val blink = rememberPixelTick(STAR_BLINK_TICKS * 2)
        val starsOn = tick >= LEVEL_JUMP_TICK
        val flicker = changes && !clock.ended && tick >= LEVEL_CHANGE_TICK && (tick - LEVEL_CHANGE_TICK) % 2 == 0
        val stage = if (changes && !clock.ended) stageBefore else stageAfter
        StarredAvatar(
            starVisible = { corner ->
                when {
                    !starsOn -> false
                    reduceMotion -> true
                    // 대각선 짝: 왼쪽 위·오른쪽 아래(0, 3) ↔ 오른쪽 위·왼쪽 아래(1, 2).
                    else -> (corner == 0 || corner == 3) == (blink.value < STAR_BLINK_TICKS)
                }
            },
        ) {
            Avatar(
                stage = stage,
                hairIndex = hairIndex,
                skinIndex = skinIndex,
                dotSize = LevelAvatarDot,
                silhouette = if (flicker) PixelColors.text else null,
                jumpKey = clock.jumps,
            )
        }
        Spacer(Modifier.height(8.dp))
        PixelText(
            levelLine,
            modifier = Modifier.shownWhen(tick >= LEVEL_LINE_TICK),
            style = PixelType.title,
            color = PixelColors.text,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        messageLines.forEachIndexed { index, line ->
            PixelText(
                line,
                modifier = Modifier.shownWhen(tick >= if (index == 0) LEVEL_LINE_TICK else LEVEL_CHANGE_TICK),
                style = PixelType.body,
                color = PixelColors.textSub,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(16.dp))
        PixelButton(
            buttonLabel,
            onClick = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .shownWhen(clock.ended),
            size = PixelButtonSize.LARGE,
            enabled = clock.ended,
        )
    }
}

/** 아바타 둘레 네 모서리 바깥 8dp에 `★`(`title` 크기, `gold`). 모서리 번호: 0 왼쪽 위, 1 오른쪽 위, 2 왼쪽 아래, 3 오른쪽 아래. */
@Composable
private fun StarredAvatar(starVisible: (corner: Int) -> Boolean, avatar: @Composable () -> Unit) {
    val stars: @Composable () -> Unit = {
        repeat(4) { corner ->
            PixelText(
                "★",
                modifier = Modifier
                    .clearAndSetSemantics {}
                    .drawWithContent { if (starVisible(corner)) drawContent() },
                style = PixelType.title,
                color = PixelColors.gold,
                maxLines = 1,
            )
        }
    }
    Layout(contents = listOf(avatar, stars)) { (avatarMs, starMs), _ ->
        val a = avatarMs.first().measure(Constraints())
        val s = starMs.map { it.measure(Constraints()) }
        val sw = s.maxOf { it.width }
        val sh = s.maxOf { it.height }
        val gap = StarGap.roundToPx()
        val width = a.width + 2 * (gap + sw)
        val height = a.height + 2 * (gap + sh)
        layout(width, height) {
            val ax = gap + sw
            val ay = gap + sh
            a.place(ax, ay)
            s[0].place(ax - gap - sw, ay - gap - sh)
            s[1].place(ax + a.width + gap, ay - gap - sh)
            s[2].place(ax - gap - sw, ay + a.height + gap)
            s[3].place(ax + a.width + gap, ay + a.height + gap)
        }
    }
}

/**
 * 메인 퀘스트 완수 창(7.8절). 0틱 [title] → 3틱 [questTitle] → 6틱 [journeyLine] → 9틱 [xpLine] →
 * 12틱 [storyLine]과 버튼. 각 줄은 그 틱에 즉시 나타난다. 건너뛰기·닫기 규칙은 [LevelUpOverlay]와 같다.
 */
@Composable
fun MainClearOverlay(
    title: String,
    questTitle: String,
    journeyLine: String,
    xpLine: String,
    storyLine: String,
    buttonLabel: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clock = rememberCelebrationClock(end = CLEAR_END_TICK)
    val tick = clock.tick
    val titleFocus = remember { FocusRequester() }
    CelebrationWindow(title, titleFocus, clock.ended, clock::skip, onDismiss, modifier) {
        PixelText(
            title,
            modifier = Modifier.windowTitle(titleFocus),
            style = PixelType.title,
            color = PixelColors.gold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        PixelText(
            questTitle,
            modifier = Modifier.shownWhen(tick >= CLEAR_QUEST_TICK),
            style = PixelType.bodyBold,
            color = PixelColors.text,
            maxLines = 2,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        PixelText(
            journeyLine,
            modifier = Modifier.shownWhen(tick >= CLEAR_JOURNEY_TICK),
            style = PixelType.label,
            color = PixelColors.textSub,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        PixelText(
            xpLine,
            modifier = Modifier.shownWhen(tick >= CLEAR_XP_TICK),
            style = PixelType.bodyBold,
            color = PixelColors.gold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        PixelText(
            storyLine,
            modifier = Modifier.shownWhen(clock.ended),
            style = PixelType.body,
            color = PixelColors.textSub,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        PixelButton(
            buttonLabel,
            onClick = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .shownWhen(clock.ended),
            size = PixelButtonSize.LARGE,
            enabled = clock.ended,
        )
    }
}
