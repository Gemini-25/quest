package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import io.github.gemini25.questlog.designsystem.theme.PixelColors

private enum class ScaffoldSlot { TopBar, BottomBar, BottomFixed, Snackbar, Fab, Banner, Content }

private val EdgeMargin = 16.dp
private val SlotGap = 8.dp

// 추가 버튼이 있을 때 본문 아래 여백: 16 + 56 + 16.
private val FabClearance = 88.dp

/**
 * 화면 뼈대(7.5절). 바탕 `bg`을 시스템 바 영역까지 칠하고(edge-to-edge) `WindowInsets.safeDrawing`으로 피한다.
 *
 * - [topBar]·[bottomBar]는 자기 배경을 인셋까지 칠하고 내용만 안쪽에 둔다([PixelTopBar]·[PixelTabBar]가 그렇게 한다).
 * - [snackbar]는 하단 바(또는 하단 고정 버튼, 둘 다 없으면 화면 아래) 위 8dp, 좌우 16dp.
 * - [floatingButton]은 오른쪽 아래 16dp. 스낵바가 보이면 스낵바 위 8dp로 즉시 올라간다.
 * - [banner]는 상단 바 아래 8dp, 좌우 16dp.
 * - [bottomFixed]는 입력 화면의 하단 고정 버튼. 키보드가 올라오면 키보드 바로 위에 붙는다.
 *
 * [content]에 넘기는 [PaddingValues]의 아래 값 = 하단 바·하단 고정 버튼·인셋 + (추가 버튼이 있으면 88dp)
 * + (스낵바가 보이면 스낵바 높이 + 8dp). 목록은 이 값을 아래 여백으로 써서 마지막 항목이 가리지 않게 한다.
 */
@Composable
fun PixelScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbar: @Composable () -> Unit = {},
    banner: @Composable () -> Unit = {},
    floatingButton: @Composable () -> Unit = {},
    bottomFixed: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val safe = WindowInsets.safeDrawing
    val keyboard = WindowInsets.ime.union(WindowInsets.navigationBars)
    SubcomposeLayout(modifier.drawBehind { drawRect(PixelColors.bg) }) { constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val insets = safe.asPaddingValues(this)
        val insetTop = insets.calculateTopPadding().roundToPx()
        val insetBottom = insets.calculateBottomPadding().roundToPx()
        val insetLeft = insets.calculateLeftPadding(layoutDirection).roundToPx()
        val insetRight = insets.calculateRightPadding(layoutDirection).roundToPx()
        val margin = EdgeMargin.roundToPx()
        val gap = SlotGap.roundToPx()
        val inner = loose.offset(horizontal = -(insetLeft + insetRight + 2 * margin))

        val top = subcompose(ScaffoldSlot.TopBar, topBar).map { it.measure(loose) }
        val topHeight = top.maxOfOrNull { it.height } ?: 0
        val bottom = subcompose(ScaffoldSlot.BottomBar, bottomBar).map { it.measure(loose) }
        val bottomHeight = bottom.maxOfOrNull { it.height } ?: 0
        val fixed = subcompose(ScaffoldSlot.BottomFixed, bottomFixed).map { it.measure(loose) }
        // 하단 고정 버튼은 키보드(또는 내비게이션 바) 바로 위에 붙는다. 하단 바가 있으면 그 위에 놓는다.
        val fixedInset = if (fixed.isEmpty() || bottomHeight > 0) 0 else keyboard.getBottom(this)
        val fixedHeight = (fixed.maxOfOrNull { it.height } ?: 0) + fixedInset
        val snack = subcompose(ScaffoldSlot.Snackbar, snackbar).map { it.measure(inner) }
        val snackHeight = snack.maxOfOrNull { it.height } ?: 0
        val fab = subcompose(ScaffoldSlot.Fab, floatingButton).map { it.measure(inner) }
        val fabHeight = fab.maxOfOrNull { it.height } ?: 0
        val bannerPlaceables = subcompose(ScaffoldSlot.Banner, banner).map { it.measure(inner) }

        // 아래에 붙는 것들의 높이. 하단 바·고정 버튼이 없으면 인셋만큼 비운다.
        val bottomEdge = maxOf(bottomHeight + fixedHeight, if (bottomHeight == 0 && fixedHeight == 0) insetBottom else 0)
        val topEdge = if (topHeight > 0) topHeight else insetTop
        val snackVisible = snackHeight > 0
        val contentBottom = bottomEdge +
            (if (fabHeight > 0) FabClearance.roundToPx() else 0) +
            (if (snackVisible) snackHeight + gap else 0)
        val ltr = layoutDirection == LayoutDirection.Ltr
        val padding = PaddingValues(
            start = (if (ltr) insetLeft else insetRight).toDp(),
            top = topEdge.toDp(),
            end = (if (ltr) insetRight else insetLeft).toDp(),
            bottom = contentBottom.toDp(),
        )
        val body = subcompose(ScaffoldSlot.Content) { content(padding) }
            .map { it.measure(Constraints.fixed(width, height)) }

        layout(width, height) {
            body.forEach { it.place(0, 0) }
            top.forEach { it.place(0, 0) }
            bottom.forEach { it.place(0, height - it.height) }
            fixed.forEach { it.place(0, height - bottomHeight - fixedInset - it.height) }
            val snackBottom = height - bottomEdge - gap
            snack.forEach { it.place(insetLeft + margin, snackBottom - it.height) }
            val fabBottom = if (snackVisible) snackBottom - snackHeight - gap else height - bottomEdge - margin
            fab.forEach { it.place(width - insetRight - margin - it.width, fabBottom - it.height) }
            bannerPlaceables.forEach { it.place(insetLeft + margin, topEdge + gap) }
        }
    }
}
