package io.github.gemini25.questlog.core.content

/** 레벨 칭호 한 단계: minLevel 이상이면 이 칭호. */
data class LevelTitle(val minLevel: Int, val title: String)

/**
 * 20-content 4.1절. 11단계: 1 풋내기 · 5 견습 · 10 어엿한 · 15 믿음직한 · 20 노련한 · 25 이름난 · 30 빛나는 ·
 * 35 별을 좇는 · 40 영웅이라 불리는 · 45 전설에 다가선 · 50 전설의.
 */
object LevelTitles {
    val all: List<LevelTitle> = listOf(
        LevelTitle(1, "풋내기"),
        LevelTitle(5, "견습"),
        LevelTitle(10, "어엿한"),
        LevelTitle(15, "믿음직한"),
        LevelTitle(20, "노련한"),
        LevelTitle(25, "이름난"),
        LevelTitle(30, "빛나는"),
        LevelTitle(35, "별을 좇는"),
        LevelTitle(40, "영웅이라 불리는"),
        LevelTitle(45, "전설에 다가선"),
        LevelTitle(50, "전설의"),
    )

    /** minLevel ≤ level 인 마지막 항목의 칭호. level ≥ 1. */
    fun forLevel(level: Int): String {
        require(level >= 1) { "level must be >= 1: $level" }
        return all.last { it.minLevel <= level }.title
    }
}

/** 아바타 성장 단계 하나(20-content 4.2절). */
data class AvatarStage(
    /** 1..8. */
    val stage: Int,
    /** 1, 5, 10, 15, 20, 30, 40, 50. */
    val minLevel: Int,
    /** 길 떠난 여행자, 견습 모험가, …, 전설. */
    val name: String,
    /** "이 단계가 될 때의 한 줄". 1단계는 null. */
    val unlockLine: String?,
)

/** 20-content 4.2절. */
object AvatarStages {
    val all: List<AvatarStage> = listOf(
        AvatarStage(1, 1, "길 떠난 여행자", null),
        AvatarStage(2, 5, "견습 모험가", "배낭을 메고 지팡이를 쥐었다."),
        AvatarStage(3, 10, "어엿한 모험가", "가죽 조끼를 걸치고 허리에 검을 찼다."),
        AvatarStage(4, 15, "숲길 탐험가", "어깨에 망토가 걸렸다. 등불을 들고 밤길도 걷는다."),
        AvatarStage(5, 20, "노련한 탐험가", "흉갑과 방패를 갖추었다. 이제 노련한 티가 난다."),
        AvatarStage(6, 30, "은빛 기사", "은빛 갑옷이 햇빛을 받아 빛난다."),
        AvatarStage(7, 40, "이름난 영웅", "진홍 망토가 바람에 날린다. 사람들이 이름을 부른다."),
        AvatarStage(8, 50, "전설", "별빛 망토를 걸쳤다. 당신의 모험은 전설이 되었다."),
    )
}

/** 20-content 6.3절. 모닥불 단계 이름 6개(0..5): 장작, 불씨, 작은 불꽃, 모닥불, 큰 모닥불, 푸른 불꽃. */
object CampfireNames {
    val all: List<String> = listOf("장작", "불씨", "작은 불꽃", "모닥불", "큰 모닥불", "푸른 불꽃")

    /** stage(0..5)의 이름. */
    fun forStage(stage: Int): String {
        require(stage in all.indices) { "stage must be in 0..5: $stage" }
        return all[stage]
    }
}

/** 20-content 6.4절. */
object LevelUpLines {
    private val byMod: List<String> = listOf(
        "발걸음이 한결 가벼워졌다.",
        "어제의 나보다 조금 더 멀리 왔다.",
        "작은 완료가 쌓여 레벨이 되었다.",
        "게시판 앞에 서는 자세가 달라졌다.",
        "꾸준함은 배신하지 않는다.",
        "다음 고개가 벌써 눈에 들어온다.",
    )

    /**
     * n = toLevel − fromLevel(LevelUpEvent의 두 값 = 창의 "Lv.{이전} → Lv.{현재}"와 같은 두 값).
     * n ≥ 2 → "단숨에 {n}계단을 올랐다." / 아니면 toLevel mod 6의 문구(0 발걸음이… · 1 어제의 나보다… · … · 5 다음 고개가…).
     */
    fun lineFor(fromLevel: Int, toLevel: Int): String {
        require(fromLevel >= 1 && toLevel >= 1) { "levels must be >= 1: $fromLevel, $toLevel" }
        val n = toLevel - fromLevel
        return if (n >= 2) "단숨에 ${n}계단을 올랐다." else byMod[toLevel % 6]
    }
}

/** 20-content 8절. 모험 안내서의 8문장과 하단 표에 실을 레벨. */
object Guide {
    /** 번호 없이 순서대로. 화면이 1~8 번호를 붙인다. */
    val sentences: List<String> = listOf(
        "퀘스트를 완료하면 난이도만큼 XP를 받아요. (★ 10 · ★★ 20 · ★★★ 30)",
        "하루의 첫 완료에는 +10 XP, 세 번째 완료에는 +15 XP 보너스가 붙어요.",
        "주간 퀘스트의 이번 주 목표를 채우면 「이번 주 목표 횟수 × 5」 XP를, " +
            "메인 퀘스트의 모든 단계를 끝내면 「난이도 XP × 단계 수」만큼 보너스를 받아요. " +
            "주 중간에 만든 주간 퀘스트는 그 주의 목표 횟수가 남은 날 수까지로 줄어요.",
        "XP가 쌓이면 레벨이 올라요. 레벨이 높을수록 다음 레벨까지 필요한 XP가 조금씩 늘어나요.",
        "퀘스트 XP는 연결한 능력치에도 똑같이 쌓여요. 능력치는 「지금 레벨 × 20」 XP마다 올라요.",
        "하루에 퀘스트를 하나라도 완료하면 모닥불(연속 기록)이 이어져요.",
        "못 해도 잃는 건 없어요. 하루를 통째로 쉬면 연속 기록만 처음부터 다시 시작해요.",
        "오늘 완료한 것은 오늘 안에 언제든 취소할 수 있어요. 어제까지의 기록은 바뀌지 않아요.",
    )

    /** 하단 누적 XP 표의 레벨(값은 Leveling.cumulativeXp). */
    val tableLevels: List<Int> = listOf(2, 3, 4, 5, 6, 7, 8, 9, 10, 15, 20, 30, 50)
}
