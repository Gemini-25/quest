package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.QuestType

/** 게임 규칙의 고정 숫자(10-game-rules.md 0절). */
object GameRules {
    // R8 보너스
    const val BONUS_DAY_FIRST_XP = 10
    const val BONUS_DAY_GOAL_XP = 15

    /** 오늘의 목표 = 하루 완료 3개. */
    const val DAY_GOAL_COUNT = 3

    /** 주간 목표 보너스 = 5 × T. */
    const val WEEKLY_BONUS_PER_TARGET = 5

    // R6
    const val WEEKLY_TARGET_MIN = 1
    const val WEEKLY_TARGET_MAX = 6
    const val WEEKLY_TARGET_DEFAULT = 3
    const val MAIN_STEPS_MIN = 2
    const val MAIN_STEPS_MAX = 10

    /** 기한이 8일 이상 지난 일회성 = 묵은 퀘스트. */
    const val STALE_OVERDUE_DAYS = 8

    // R11 한도
    const val MAX_ACTIVE_DAILY = 12
    const val MAX_ACTIVE_WEEKLY = 8
    const val MAX_ACTIVE_ONCE = 30
    const val MAX_ACTIVE_MAIN = 3
    const val MIN_ACTIVE_STATS = 1
    const val MAX_ACTIVE_STATS = 8
    const val TITLE_MAX = 30
    const val MEMO_MAX = 200
    const val STEP_TITLE_MAX = 30
    const val NICKNAME_MAX = 8
    const val STAT_NAME_MAX = 6

    /** 활성 일일이 이 수 이상이면 폼에 권유 문구(막지 않음). */
    const val DAILY_SOFT_HINT_COUNT = 7
    const val DEFAULT_NICKNAME = "모험가"

    // R13 통계
    const val HEATMAP_WEEKS = 16
    const val REPORT_WEEKS = 8
    const val RADAR_LOOKBACK_DAYS = 28L

    // R14 · R16
    /** 최고 기록 경신 연출의 최소 지난 기록. */
    const val RECORD_MIN_PRIOR_BEST = 3
    const val NOTIFY_GENTLE_IDLE_MIN = 3

    /** 이 값이면 PAUSING, 넘으면 SILENT. */
    const val NOTIFY_PAUSE_IDLE = 7

    /** 20:00. */
    const val DEFAULT_NOTIFICATION_MINUTE_OF_DAY = 1200

    /** R11. 종류별 활성 한도(12 / 8 / 30 / 3). */
    fun maxActive(type: QuestType): Int = when (type) {
        QuestType.DAILY -> MAX_ACTIVE_DAILY
        QuestType.WEEKLY -> MAX_ACTIVE_WEEKLY
        QuestType.ONCE -> MAX_ACTIVE_ONCE
        QuestType.MAIN -> MAX_ACTIVE_MAIN
    }
}
