package io.github.gemini25.questlog.designsystem.theme

import androidx.compose.ui.graphics.Color
import io.github.gemini25.questlog.designsystem.component.BadgeTier
import io.github.gemini25.questlog.designsystem.sprite.SpriteTint

/**
 * 퀘스트 로그의 팔레트. 속성 이름이 곧 디자인 토큰이다.
 * 어두운 막(`outline` 80%)만 반투명이고, 그 밖의 색은 모두 불투명하다.
 */
object PixelColors {
    /** 모든 테두리·스프라이트 외곽선, 금·초록·빨강 면 위의 글자. */
    val outline = Color(0xFF14101C)

    /** 화면 바탕, 입력 칸 안쪽, 막대의 빈 부분. */
    val bg = Color(0xFF1E1829)

    /** 패널·탭 바·대화상자 면. */
    val panel = Color(0xFF2A2238)

    /** 보조 버튼 면, 선택 안 된 칩, 스낵바. */
    val panelHi = Color(0xFF3B3050)

    /** 패널 안쪽 선, 구분선, "능력치 없음". */
    val panelLine = Color(0xFF6A5C86)

    /** 안내 글, 비활성 글자, 실루엣. */
    val textDim = Color(0xFF9C8FB8)

    /** 밤 재료의 보조 글자. */
    val textSub = Color(0xFFBDB2D1)

    /** 밤·나무 재료의 본문 글자(크림색), 하이라이트 도트. */
    val text = Color(0xFFFBF3DC)

    /** 양피지 면. */
    val paper = Color(0xFFF2E4BF)

    /** 양피지의 접힌 선, 중립 꼬리표 면. */
    val paperShade = Color(0xFFE0CC9A)

    /** 바랜 양피지(완료 카드 면), 카드의 아랫단. */
    val paperDone = Color(0xFFC4AC78)

    /** 양피지 위의 본문 글자. */
    val ink = Color(0xFF2A1C12)

    /** 양피지 위의 보조 글자(세피아). */
    val inkSub = Color(0xFF523C28)

    /** 나무 게시판 면. */
    val wood = Color(0xFF5E3F26)

    /** 나무 팻말 면, 널빤지 하이라이트. */
    val woodHi = Color(0xFF7A5432)

    /** 널빤지 이음선, 팻말 아랫단. */
    val woodLo = Color(0xFF3A2618)

    /** 못. */
    val woodNail = Color(0xFF9C7245)

    /** 주 버튼 면, 선택 표시, XP 막대. */
    val gold = Color(0xFFFFD24A)

    /** 금색의 아랫단·그늘. */
    val goldShade = Color(0xFFD9962B)

    /** 양피지 위의 금색 글자·별. */
    val goldDeep = Color(0xFF7A4E10)

    /** 불꽃. */
    val ember = Color(0xFFF2783A)

    /** 불꽃 그늘, 잔불. */
    val emberDeep = Color(0xFFB8431F)

    /** 체크 도장, 달성 꼬리표, 켜진 스위치. */
    val green = Color(0xFF5CBF6A)

    /** 초록의 그늘, 양피지 위의 초록 글자. */
    val greenDeep = Color(0xFF1F5A30)

    /** 위험 버튼 면, 목도리·압정. */
    val red = Color(0xFFE5544B)

    /** 밤 재료 위의 오류 글자·오류 테두리. */
    val redSoft = Color(0xFFF0695F)

    /** 빨강의 아랫단·그늘, 양피지 위의 오류 글자. */
    val redDeep = Color(0xFF9E2B2B)

    /** 푸른 불꽃, 별 등급 휘장. */
    val frost = Color(0xFF5AD1E0)

    /** 푸른색의 그늘. */
    val frostDeep = Color(0xFF2A8FA8)

    /** 대화상자·축하 창 뒤의 어두운 막. 이 시스템에서 유일한 반투명 색. */
    val scrim = outline.copy(alpha = 0.8f)

    private val statTints = listOf(
        SpriteTint(Color(0xFFE8554E), Color(0xFFA73D38)),
        SpriteTint(Color(0xFF4FA3F0), Color(0xFF3975AD)),
        SpriteTint(Color(0xFFF2A53A), Color(0xFFAE772A)),
        SpriteTint(Color(0xFF62C26A), Color(0xFF478C4C)),
        SpriteTint(Color(0xFFA980F2), Color(0xFF7A5CAE)),
        SpriteTint(Color(0xFFF483B0), Color(0xFFB05E7F)),
        SpriteTint(Color(0xFF36C9B8), Color(0xFF279184)),
        SpriteTint(Color(0xFFA9B4C8), Color(0xFF7A8290)),
    )

    private val heatColors = listOf(panelHi, Color(0xFFA06A30), goldShade, gold)

    private val hairTints = listOf(
        SpriteTint(Color(0xFF7A4A2A), Color(0xFF5C3820)),
        SpriteTint(Color(0xFF3A3340), Color(0xFF2C2630)),
        SpriteTint(Color(0xFFE8B84A), Color(0xFFAE8A38)),
        SpriteTint(Color(0xFFC8503A), Color(0xFF963C2C)),
        SpriteTint(Color(0xFFC9CED8), Color(0xFF979AA2)),
        SpriteTint(Color(0xFF3C4E8C), Color(0xFF2D3A69)),
    )

    private val skinTints = listOf(
        SpriteTint(Color(0xFFFFE0C2), Color(0xFFCCB39B)),
        SpriteTint(Color(0xFFF4C39A), Color(0xFFC39C7B)),
        SpriteTint(Color(0xFFD69A6A), Color(0xFFAB7B55)),
        SpriteTint(Color(0xFF9C6540), Color(0xFF7D5133)),
    )

    /** 능력치 색 8종 중 [index]번. 범위를 벗어나면 `index.mod(8)`로 접는다. */
    fun stat(index: Int): SpriteTint = statTints[index.mod(STAT_COLOR_COUNT)]

    /** 모험 달력 칸의 색. [level]은 0..3으로 자른다. */
    fun heat(level: Int): Color = heatColors[level.coerceIn(0, heatColors.lastIndex)]

    /** 휘장 틀의 등급 색. */
    fun badge(tier: BadgeTier): SpriteTint = when (tier) {
        BadgeTier.BRONZE -> SpriteTint(Color(0xFFC47A3D), Color(0xFF8A4F24))
        BadgeTier.SILVER -> SpriteTint(Color(0xFFC9CED8), Color(0xFF979AA2))
        BadgeTier.GOLD -> SpriteTint(gold, goldShade)
        BadgeTier.STAR -> SpriteTint(frost, frostDeep)
    }

    /** 아바타 머리색 6종 중 [index]번(`h`/`H`). 범위를 벗어나면 접는다. */
    fun hair(index: Int): SpriteTint = hairTints[index.mod(HAIR_COLOR_COUNT)]

    /** 아바타 피부색 4종 중 [index]번(`f`/`F`). 범위를 벗어나면 접는다. */
    fun skin(index: Int): SpriteTint = skinTints[index.mod(SKIN_COLOR_COUNT)]

    /** 능력치 색의 개수. */
    const val STAT_COLOR_COUNT = 8

    /** 머리색의 개수. */
    const val HAIR_COLOR_COUNT = 6

    /** 피부색의 개수. */
    const val SKIN_COLOR_COUNT = 4
}
