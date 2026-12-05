package io.github.gemini25.questlog.core.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/** R1.1. isCompletion = "완료 행"인가(스트릭·C(d)·취소의 대상). */
enum class XpEventKind(val isCompletion: Boolean) {
    DAILY_DONE(true),
    WEEKLY_DONE(true),
    ONCE_DONE(true),
    STEP_DONE(true),
    BONUS_DAY_FIRST(false),
    BONUS_DAY_GOAL(false),
    BONUS_WEEKLY_GOAL(false),
    BONUS_MAIN_CLEAR(false),
}

/** 원장의 한 행. 삽입과 삭제만 있고 수정은 없다. xp·statId·localTime은 기록 시점의 값이다. */
data class XpEvent(
    /** 저장소가 매기는 증가 번호(재사용 없음). 클수록 나중에 기록된 행. */
    val id: Long,
    /** 규칙이 쓰는 유일한 날짜. */
    val date: LocalDate,
    /** 기록 시각(정렬·디버그용. 규칙 판정에는 쓰지 않는다). */
    val occurredAt: Instant,
    /** 탭한 순간의 기기 현지 시각. */
    val localTime: LocalTime,
    val kind: XpEventKind,
    val questId: Long?,
    val stepId: Long?,
    /** 양의 정수. */
    val xp: Int,
    val statId: Long?,
)

/** 아직 저장되지 않은 행(id 없음). Planner가 만들고 :app이 삽입한다. */
data class XpEventDraft(
    val date: LocalDate,
    val occurredAt: Instant,
    val localTime: LocalTime,
    val kind: XpEventKind,
    val questId: Long?,
    val stepId: Long?,
    val xp: Int,
    val statId: Long?,
)
