package io.github.gemini25.questlog.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import io.github.gemini25.questlog.designsystem.R
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToLong

/**
 * 글자 크기를 Galmuri11의 도트 격자(1em = 12도트)에 맞추는 배율 계산.
 * 글자의 실제 크기는 언제나 `12 × k` px이고, 화면 밀도와 시스템 글자 크기에 따라 k만 바뀐다.
 */
object PixelTypeScale {
    /** 글리프 격자: 1em = 12도트. */
    const val EM_DOTS = 12

    /** 줄 높이: ascent 12 + descent 2 + lineGap 2 = 16도트. */
    const val LINE_DOTS = 16

    /** 토큰 순서([multipliers]의 칸 순서와 같다): label, body, title, headline, display. */
    private val BASE_SP = intArrayOf(12, 18, 24, 36, 48)

    private const val MIN_SCALE = 0.85f
    private const val MAX_SCALE_SMALL = 2.0f
    private const val MAX_SCALE_LARGE = 1.5f

    /** [multipliers] 결과의 칸 번호. */
    const val LABEL = 0
    const val BODY = 1
    const val TITLE = 2
    const val HEADLINE = 3
    const val DISPLAY = 4

    /**
     * `[label, body, title, headline, display]`의 도트 배율 k.
     * label은 0.5를 올리고 나머지는 0.5를 내리며, 앞 토큰보다 반드시 1 이상 크다.
     */
    fun multipliers(density: Float, fontScale: Float): IntArray {
        val result = IntArray(BASE_SP.size)
        for (i in BASE_SP.indices) {
            val maxScale = if (i <= BODY) MAX_SCALE_SMALL else MAX_SCALE_LARGE
            val scale = fontScale.coerceIn(MIN_SCALE, maxScale).toDouble()
            // 1.3f 같은 값이 이진수로 정확하지 않아 .5 경계에서 반올림이 뒤집히지 않게 소수 넷째 자리에서 맞춘다.
            val raw = (BASE_SP[i] * density.toDouble() * scale / EM_DOTS * 10_000).roundToLong() / 10_000.0
            var k = if (i == LABEL) floor(raw + 0.5).toInt() else ceil(raw - 0.5).toInt()
            k = maxOf(k, 1)
            if (i > 0 && k <= result[i - 1]) k = result[i - 1] + 1
            result[i] = k
        }
        return result
    }
}

/**
 * 타입 토큰. 지금의 밀도·글자 배율에 맞춰 글자 크기가 `12 × k` px, 줄 높이가 `16 × k` px인 [TextStyle]을 돌려준다.
 */
object PixelType {
    private val KoreanLocale = LocaleList("ko-KR")
    private val WordLineBreak = LineBreak(
        strategy = LineBreak.Strategy.Simple,
        strictness = LineBreak.Strictness.Strict,
        wordBreak = LineBreak.WordBreak.Phrase,
    )

    private val galmuri = FontFamily(
        Font(R.font.galmuri11, FontWeight.Normal),
        Font(R.font.galmuri11_bold, FontWeight.Bold),
    )

    /** 레벨업 창의 큰 숫자. 48sp / 64sp, 굵게. */
    val display: TextStyle
        @Composable @ReadOnlyComposable get() = style(PixelTypeScale.DISPLAY, FontWeight.Bold)

    /** `레벨 업!`, 온보딩 로고. 36sp / 48sp, 굵게. */
    val headline: TextStyle
        @Composable @ReadOnlyComposable get() = style(PixelTypeScale.HEADLINE, FontWeight.Bold)

    /** 화면 제목, 큰 숫자, `Lv.{n}`. 24sp / 32sp, 굵게. */
    val title: TextStyle
        @Composable @ReadOnlyComposable get() = style(PixelTypeScale.TITLE, FontWeight.Bold)

    /** 버튼 글자, 닉네임, 강조 줄. 18sp / 24sp, 굵게. */
    val bodyBold: TextStyle
        @Composable @ReadOnlyComposable get() = style(PixelTypeScale.BODY, FontWeight.Bold)

    /** 본문, 카드 제목, 입력 글자. 18sp / 24sp. */
    val body: TextStyle
        @Composable @ReadOnlyComposable get() = style(PixelTypeScale.BODY, FontWeight.Normal)

    /** 꼬리표, 숫자 라벨. 12sp / 16sp, 굵게. */
    val labelBold: TextStyle
        @Composable @ReadOnlyComposable get() = style(PixelTypeScale.LABEL, FontWeight.Bold)

    /** 메타 줄, 보조 설명, 탭 이름. 12sp / 16sp. */
    val label: TextStyle
        @Composable @ReadOnlyComposable get() = style(PixelTypeScale.LABEL, FontWeight.Normal)

    @Composable
    @ReadOnlyComposable
    private fun style(token: Int, weight: FontWeight): TextStyle {
        val density = LocalDensity.current
        val k = PixelTypeScale.multipliers(density.density, density.fontScale)[token]
        return textStyle(density, k, weight)
    }

    private fun textStyle(density: Density, k: Int, weight: FontWeight): TextStyle = with(density) {
        TextStyle(
            fontFamily = galmuri,
            fontWeight = weight,
            fontSize = (PixelTypeScale.EM_DOTS * k).toSp(),
            lineHeight = (PixelTypeScale.LINE_DOTS * k).toSp(),
            letterSpacing = 0.sp,
            fontSynthesis = FontSynthesis.None,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.None,
            ),
            textMotion = TextMotion.Static,
            // 한국어 문장을 음절 중간이 아니라 띄어쓰기 단위로 줄바꿈한다(긴 어절만 음절에서 끊긴다).
            localeList = KoreanLocale,
            lineBreak = WordLineBreak,
        )
    }
}
