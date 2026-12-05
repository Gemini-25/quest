package io.github.gemini25.questlog.designsystem.theme

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

/** 연출 줄이기. 참이면 늘 도는 움직임을 멈추고 한 번 재생하는 연출은 끝 상태로 보여 준다. */
val LocalReduceMotion: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }

private val PixelSelectionColors = TextSelectionColors(
    handleColor = PixelColors.gold,
    backgroundColor = PixelColors.panelLine,
)

/**
 * 앱 전체를 감싸는 밤 테마. 시스템 다크/라이트·다이내믹 컬러를 따르지 않는다.
 *
 * @param reduceMotion "설정값 OR 시스템 애니메이션 배율 0". `:app`이 계산해 넘긴다.
 */
@Composable
fun PixelTheme(reduceMotion: Boolean = false, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalReduceMotion provides reduceMotion,
        LocalPixelSurface provides PixelSurface.NIGHT,
        // 늘어나는 오버스크롤은 도트 격자를 소수 배율로 늘려 그리므로 끈다.
        LocalOverscrollFactory provides null,
        LocalTextSelectionColors provides PixelSelectionColors,
        content = content,
    )
}
