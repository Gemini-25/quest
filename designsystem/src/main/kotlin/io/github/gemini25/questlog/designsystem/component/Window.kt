package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelType

/** 대화상자·축하 창 판의 최대 너비. 너비 = 화면 − 48dp(이 값까지). */
internal val WindowPanelMaxWidth = 320.dp

/**
 * [PixelDialog]와 축하 창(7.8절)이 함께 쓰는 창(7.5절). compose-ui `Dialog` 안에 화면 전체 크기의
 * 어두운 막(`outline` 80%)을 직접 그리고 그 위 가운데에 [content]를 둔다. 창 자체의 어둡게 하기는 끈다.
 * 별도 창이라 TalkBack 포커스가 뒤 화면으로 새지 않고, 뒤로 가기는 [onDismissRequest]로 온다.
 *
 * @param paneTitle 접근성 창 제목.
 * @param dismissOnScrimTap 막을 누르면 [onDismissRequest]. 거짓이면 막 누르기는 [content]가 직접 처리한다.
 */
@Composable
fun PixelWindow(
    onDismissRequest: () -> Unit,
    paneTitle: String,
    dismissOnScrimTap: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        SideEffect { (view.parent as? DialogWindowProvider)?.window?.setDimAmount(0f) }
        val scrimTap = if (dismissOnScrimTap) {
            Modifier.pointerInput(onDismissRequest) { detectTapGestures { onDismissRequest() } }
        } else {
            Modifier
        }
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind { drawRect(PixelColors.scrim) }
                .semantics { this.paneTitle = paneTitle }
                .then(scrimTap)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/** 창 안에서 판을 누른 것이 막 누르기로 새지 않게 탭을 삼킨다(의미 정보는 만들지 않는다). */
internal fun Modifier.consumeTaps(onTap: () -> Unit = {}): Modifier =
    pointerInput(onTap) { detectTapGestures { onTap() } }

/** 창 판의 너비: 화면 − 48dp, 최대 320dp. */
internal fun Modifier.windowPanelWidth(): Modifier =
    padding(horizontal = 24.dp, vertical = 24.dp)
        .widthIn(max = WindowPanelMaxWidth)
        .fillMaxWidth()

/**
 * 창이 뜰 때 접근성 포커스를 받을 제목. 입력 포커스를 옮기면 TalkBack이 그 자리로 간다.
 */
internal fun Modifier.windowTitle(focusRequester: FocusRequester): Modifier =
    semantics { heading() }
        .focusRequester(focusRequester)
        .focusable()

/**
 * 확인·입력 대화상자(7.5절). [PixelWindow] 안 가운데 [PixelPanel]이고, 너비 = 화면 − 48dp(최대 320dp).
 * 제목(`title`, 창 제목과 같고 뜰 때 접근성 포커스) → 12dp → [content](색을 정하지 않은 [PixelText]는 `textSub`,
 * 길면 이 부분만 스크롤) → 16dp → [buttons](세로로 쌓고 사이 8dp, 위가 주 동작, 각 버튼에 `Modifier.fillMaxWidth()`).
 * 막을 누르거나 뒤로 가기 → [onDismissRequest].
 */
@Composable
fun PixelDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    accent: PanelAccent = PanelAccent.NONE,
    buttons: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    PixelWindow(onDismissRequest = onDismissRequest, paneTitle = title) {
        PixelDialogPanel(title, modifier, accent, buttons, content)
    }
}

/** [PixelDialog]의 판. 창 없이 미리 보기에도 쓴다. */
@Composable
internal fun PixelDialogPanel(
    title: String,
    modifier: Modifier = Modifier,
    accent: PanelAccent = PanelAccent.NONE,
    buttons: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val titleFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { titleFocus.requestFocus() }
    PixelPanel(modifier.windowPanelWidth().consumeTaps(), accent = accent) {
        PixelText(
            title,
            modifier = Modifier.windowTitle(titleFocus),
            style = PixelType.title,
            color = PixelColors.text,
        )
        Spacer(Modifier.height(12.dp))
        CompositionLocalProvider(LocalPixelContentColor provides PixelColors.textSub) {
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                content = content,
            )
        }
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = buttons,
        )
    }
}
