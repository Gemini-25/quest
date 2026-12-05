package io.github.gemini25.questlog.core.testing

import io.github.gemini25.questlog.core.model.XpEvent
import io.github.gemini25.questlog.core.model.XpEventKind
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** 테스트의 기기 시간대. Instant는 항상 이 시간대의 현지 시각에서 만든다. */
val SEOUL: ZoneId = ZoneId.of("Asia/Seoul")

/** 2026년 11월 d일. */
fun nov(day: Int): LocalDate = LocalDate.of(2026, 11, day)

/** 2026년 12월 d일. */
fun dec(day: Int): LocalDate = LocalDate.of(2026, 12, day)

/** 서울 현지 시각 → Instant. */
fun seoulInstant(at: LocalDateTime): Instant = at.atZone(SEOUL).toInstant()

fun seoulInstant(date: LocalDate, time: LocalTime): Instant = seoulInstant(LocalDateTime.of(date, time))

/** 원장 행을 직접 만든다(퀘스트 시뮬레이션이 필요 없는 원장 계산 테스트용). */
fun row(
    id: Long,
    date: LocalDate,
    kind: XpEventKind,
    xp: Int = 10,
    questId: Long? = null,
    stepId: Long? = null,
    statId: Long? = null,
    time: LocalTime = LocalTime.of(12, 0),
): XpEvent = XpEvent(
    id = id,
    date = date,
    occurredAt = seoulInstant(date, time),
    localTime = time,
    kind = kind,
    questId = questId,
    stepId = stepId,
    xp = xp,
    statId = statId,
)

/** 각 날짜에 일일 완료 1행 + 첫 퀘스트 보너스 1행을 둔 원장(정상 흐름과 같은 모양). */
fun activeDaysLedger(vararg dates: LocalDate): List<XpEvent> {
    var id = 0L
    return dates.sorted().flatMap { date ->
        listOf(
            row(++id, date, XpEventKind.DAILY_DONE, xp = 10, questId = 1),
            row(++id, date, XpEventKind.BONUS_DAY_FIRST, xp = 10),
        )
    }
}

/** start..end(양 끝 포함)의 날짜들. */
fun daysBetween(start: LocalDate, end: LocalDate): List<LocalDate> =
    generateSequence(start) { it.plusDays(1) }.takeWhile { it <= end }.toList()
