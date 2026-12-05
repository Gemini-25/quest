package io.github.gemini25.questlog.core.model

import java.time.Instant

/** 업적 해금 기록. 한 번 저장되면 취소로도 지우지 않는다(R12.1). */
data class AchievementUnlock(val achievementId: String, val unlockedAt: Instant)

/** 규칙 함수에 넘기는 저장 데이터의 스냅숏. 한 트랜잭션 안에서 읽은 일관된 값이어야 한다. */
data class GameData(
    /** 보관된 것 포함. */
    val quests: List<Quest>,
    /** 모든 메인 퀘스트의 단계. */
    val steps: List<MainQuestStep>,
    /** 보관된 것 포함. */
    val stats: List<Stat>,
    /** 원장 전체. */
    val ledger: List<XpEvent>,
)
