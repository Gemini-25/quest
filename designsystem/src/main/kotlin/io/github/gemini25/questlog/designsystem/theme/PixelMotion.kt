package io.github.gemini25.questlog.designsystem.theme

/**
 * 계단식 움직임의 시간 단위. 모든 지속 시간은 [TICK_MS]의 정수배이고,
 * 값은 틱마다 한 번에 바뀐다(보간 곡선·페이드 없음).
 */
object PixelMotion {
    /** 1틱 = 80ms. */
    const val TICK_MS: Long = 80L

    /** 모닥불 a ↔ b 교대 간격(틱). */
    const val CAMPFIRE_FRAME_TICKS = 3

    /** 아바타 숨쉬기 프레임 교대 간격(틱). */
    const val BREATH_FRAME_TICKS = 8

    /** 8단계 아바타 별 조각 교대 간격(틱). */
    const val AVATAR_FX_FRAME_TICKS = 6

    /** 아바타 점프가 떠 있는 시간(틱). */
    const val JUMP_TICKS = 2

    /** [ticks]틱의 길이(ms). */
    fun millis(ticks: Int): Long = ticks * TICK_MS
}
