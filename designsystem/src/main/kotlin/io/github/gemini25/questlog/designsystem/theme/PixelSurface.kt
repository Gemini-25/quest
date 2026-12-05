package io.github.gemini25.questlog.designsystem.theme

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 컨테이너의 재료. 글자·별·아이콘은 [LocalPixelSurface]로 지금 재료를 읽고 그 짝의 색을 고른다.
 *
 * @property content 본문 글자색.
 * @property contentSub 보조 글자색.
 * @property accent 강조(별·칭호·글자 버튼)색.
 * @property positive 긍정(달성) 글자색.
 * @property danger 오류 글자색.
 */
enum class PixelSurface(
    val content: Color,
    val contentSub: Color,
    val accent: Color,
    val positive: Color,
    val danger: Color,
) {
    /** 밤: `bg`·`panel`·`panelHi` 면. */
    NIGHT(
        content = PixelColors.text,
        contentSub = PixelColors.textSub,
        accent = PixelColors.gold,
        positive = PixelColors.green,
        danger = PixelColors.redSoft,
    ),

    // 나무 위에는 긍정·오류 글자를 두지 않는다. 혹시 쓰더라도 읽히도록 본문 색으로 둔다.
    /** 나무: `wood`·`woodHi` 면. */
    WOOD(
        content = PixelColors.text,
        contentSub = PixelColors.text,
        accent = PixelColors.gold,
        positive = PixelColors.text,
        danger = PixelColors.text,
    ),

    /** 양피지: `paper`·`paperShade` 면. */
    PAPER(
        content = PixelColors.ink,
        contentSub = PixelColors.inkSub,
        accent = PixelColors.goldDeep,
        positive = PixelColors.greenDeep,
        danger = PixelColors.redDeep,
    ),

    /** 바랜 양피지: `paperDone` 면. 4.5:1을 넘는 `ink`·`inkSub`만 쓴다. */
    PAPER_DONE(
        content = PixelColors.ink,
        contentSub = PixelColors.inkSub,
        accent = PixelColors.inkSub,
        positive = PixelColors.inkSub,
        danger = PixelColors.inkSub,
    ),
}

/** 지금 그리고 있는 재료. 기본은 [PixelSurface.NIGHT]. */
val LocalPixelSurface: ProvidableCompositionLocal<PixelSurface> =
    staticCompositionLocalOf { PixelSurface.NIGHT }
