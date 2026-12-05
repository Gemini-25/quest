package io.github.gemini25.questlog.core.content

import io.github.gemini25.questlog.core.model.Stat
import io.github.gemini25.questlog.core.rules.EditRules
import java.util.Locale

/** 기본 능력치 하나(20-content 2.1절). description은 저장하지 않고 seedKey로 찾아 보여 준다. */
data class DefaultStat(
    val seedKey: String,
    val name: String,
    val description: String,
    val iconKey: String,
    val colorIndex: Int,
)

/**
 * 20-content 2.1절. 순서 그대로 6개: body 체력 · wisdom 지혜 · focus 집중 · life 생활 · mind 마음 · bond 인연.
 * 첫 실행 때 sortOrder 0..5로 만든다.
 */
object DefaultStats {
    val all: List<DefaultStat> = listOf(
        DefaultStat("body", "체력", "몸을 움직이고 돌보는 힘", "stat_heart", 0),
        DefaultStat("wisdom", "지혜", "배우고 익히는 힘", "stat_book", 1),
        DefaultStat("focus", "집중", "해야 할 일을 끝까지 해내는 힘", "stat_target", 2),
        DefaultStat("life", "생활", "일상과 살림을 가꾸는 힘", "stat_house", 3),
        DefaultStat("mind", "마음", "쉬고 돌아보며 마음을 가꾸는 힘", "stat_moon", 4),
        DefaultStat("bond", "인연", "사람들과 따뜻하게 이어지는 힘", "stat_letter", 5),
    )

    /** seedKey가 같은 기본 능력치. 없으면 null. */
    fun bySeedKey(seedKey: String): DefaultStat? = all.firstOrNull { it.seedKey == seedKey }
}

/** 20-content 2.2절. 고를 수 있는 아이콘 16종(표의 왼쪽 열 위→아래, 오른쪽 열 위→아래 순)과 색 8종. */
object StatAppearance {
    const val COLOR_COUNT = 8

    /** 아이콘 키 → 대체 텍스트. 키 순서가 iconKeys의 순서다. */
    val iconNames: Map<String, String> = linkedMapOf(
        "stat_heart" to "하트",
        "stat_book" to "책",
        "stat_target" to "과녁",
        "stat_house" to "집",
        "stat_moon" to "초승달",
        "stat_letter" to "편지",
        "stat_sword" to "검",
        "stat_shield" to "방패",
        "stat_star" to "별",
        "stat_note" to "음표",
        "stat_brush" to "붓",
        "stat_coin" to "동전",
        "stat_leaf" to "새싹",
        "stat_potion" to "물약",
        "stat_boot" to "장화",
        "stat_gem" to "보석",
    )

    val iconKeys: List<String> = iconNames.keys.toList()

    /** colorIndex 0..7의 이름. */
    val colorNames: List<String> = listOf("빨강", "파랑", "호박", "풀빛", "보라", "분홍", "청록", "은회")
}

/** 20-content 2.3절. 제목 키워드 → 능력치 추천(고정 표). */
object StatSuggester {
    /** (seedKey, 키워드 목록) — 표의 행 순서(body, wisdom, focus, life, mind, bond). */
    val keywords: List<Pair<String, List<String>>> = listOf(
        "body" to listOf(
            "운동", "걷기", "걷", "달리기", "러닝", "조깅", "스트레칭", "헬스", "요가", "수영",
            "근력", "산책", "계단", "물 마시", "물", "잠자리", "수면", "식단", "건강검진", "비타민",
        ),
        "wisdom" to listOf(
            "독서", "책", "읽기", "공부", "강의", "수업", "단어", "영어", "외국어", "시험", "자격증", "문제집", "복습", "예습",
        ),
        "focus" to listOf(
            "업무", "보고서", "메일", "회의", "계획", "과제", "집중", "할 일", "마감", "미루", "책상", "이력서", "발표",
        ),
        "life" to listOf(
            "청소", "빨래", "설거지", "정리", "가계부", "장보기", "장 보", "분리수거", "이불", "요리", "저축", "공과금", "옷장",
            "냉장고",
        ),
        "mind" to listOf("명상", "일기", "감사", "휴식", "취미", "음악", "그림", "악기", "글쓰기", "하늘", "화면 끄기"),
        "bond" to listOf("연락", "전화", "안부", "가족", "친구", "부모님", "선물", "인사", "칭찬", "약속", "편지"),
    )

    /**
     * 제목에 포함된 키워드 중 가장 긴 것의 seedKey. 길이가 같으면 표에서 위에 있는 seedKey. 없으면 null.
     * 영문은 대소문자를 구분하지 않는다. 길이는 코드 포인트 수.
     * 예: "저녁 산책 30분" → body / "책상 정리" → focus / "친구 선물 고르기" → bond / "넷플릭스 보기" → null.
     */
    fun suggestSeedKey(title: String): String? {
        val haystack = title.lowercase(Locale.ROOT)
        var bestSeedKey: String? = null
        var bestLength = 0
        for ((seedKey, words) in keywords) {
            for (word in words) {
                val length = EditRules.length(word)
                // 엄격한 '>'라서 길이가 같으면 먼저 본(표에서 위에 있는) 행이 남는다.
                if (length > bestLength && haystack.contains(word.lowercase(Locale.ROOT))) {
                    bestSeedKey = seedKey
                    bestLength = length
                }
            }
        }
        return bestSeedKey
    }

    /** suggestSeedKey의 seedKey를 가진 활성 능력치(여럿이면 sortOrder가 앞선 것). 없으면 null. */
    fun suggest(title: String, stats: List<Stat>): Stat? {
        val seedKey = suggestSeedKey(title) ?: return null
        return activeStatForSeed(seedKey, stats)
    }
}

/** seedKey가 같은 활성 능력치 중 (sortOrder, id)가 앞선 것. */
internal fun activeStatForSeed(seedKey: String, stats: List<Stat>): Stat? =
    stats.filter { !it.archived && it.seedKey == seedKey }.minWithOrNull(compareBy({ it.sortOrder }, { it.id }))
