package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.content.AchievementCatalog
import io.github.gemini25.questlog.core.content.AvatarStage
import io.github.gemini25.questlog.core.content.AvatarStages
import io.github.gemini25.questlog.core.content.LevelTitles
import io.github.gemini25.questlog.core.model.XpEvent
import java.time.LocalDate

/** 칭호 선택 목록의 한 줄. */
data class TitleOption(
    /** "auto" 또는 업적 id — 설정 selectedTitle에 저장하는 값. */
    val key: String,
    /** 칭호 문구(auto면 현재 레벨 칭호). */
    val title: String,
    val unlocked: Boolean,
    /** 잠긴 칭호의 안내에 쓰는 업적 이름(auto면 null). */
    val achievementName: String?,
)

/** R12.2. 칭호. */
object Titles {
    const val AUTO = "auto"

    /** selectedTitle이 업적 id이고 unlockedIds에 있으며 그 업적에 칭호가 있으면 그 칭호, 그 밖에는 LevelTitles.forLevel(level). */
    fun resolve(selectedTitle: String, level: Int, unlockedIds: Set<String>): String {
        val chosen = if (selectedTitle in unlockedIds) AchievementCatalog.byId(selectedTitle)?.title else null
        return chosen ?: LevelTitles.forLevel(level)
    }

    /** "{칭호} {닉네임}". 예: display("불씨지기", "모험가") = "불씨지기 모험가". */
    fun display(title: String, nickname: String): String = "$title $nickname"

    /** 칭호 선택 목록: 맨 위 auto, 그 아래 AchievementCatalog.titled 19개(카탈로그 순서). */
    fun options(level: Int, unlockedIds: Set<String>): List<TitleOption> {
        val auto = TitleOption(key = AUTO, title = LevelTitles.forLevel(level), unlocked = true, achievementName = null)
        return listOf(auto) + AchievementCatalog.titled.map { def ->
            TitleOption(
                key = def.id,
                title = checkNotNull(def.title),
                unlocked = def.id in unlockedIds,
                achievementName = def.name,
            )
        }
    }
}

/** R12.3. 아바타 단계. */
object Avatars {
    /** minLevel ≤ level 인 마지막 단계. 예: 4 → 1단계, 5 → 2, 29 → 5, 30 → 6, 73 → 8. */
    fun stageFor(level: Int): AvatarStage {
        require(level >= 1) { "level must be >= 1: $level" }
        return AvatarStages.all.last { it.minLevel <= level }
    }

    /** 다음 단계(8단계면 null). 예: Lv.7 → 3단계(minLevel 10). */
    fun nextStage(level: Int): AvatarStage? {
        require(level >= 1) { "level must be >= 1: $level" }
        return AvatarStages.all.firstOrNull { it.minLevel > level }
    }
}

/** 게시판 머리·캐릭터 화면이 함께 쓰는 값. */
data class PlayerStatus(
    val totalXp: Int,
    val level: LevelProgress,
    /** Titles.resolve의 결과. */
    val title: String,
    val levelTitle: String,
    val avatarStage: AvatarStage,
    val nextAvatarStage: AvatarStage?,
    val streak: StreakInfo,
)

/** 플레이어 요약(레벨·칭호·아바타·스트릭). */
object Player {
    /** 원장 전체의 XP(미래 행 포함, R5.1)와 today 기준 스트릭. */
    fun status(ledger: List<XpEvent>, today: LocalDate, selectedTitle: String, unlockedIds: Set<String>): PlayerStatus {
        val totalXp = LedgerQueries.totalXp(ledger)
        val level = Leveling.progress(totalXp)
        return PlayerStatus(
            totalXp = totalXp,
            level = level,
            title = Titles.resolve(selectedTitle, level.level, unlockedIds),
            levelTitle = LevelTitles.forLevel(level.level),
            avatarStage = Avatars.stageFor(level.level),
            nextAvatarStage = Avatars.nextStage(level.level),
            streak = Streaks.compute(ledger, today),
        )
    }
}
