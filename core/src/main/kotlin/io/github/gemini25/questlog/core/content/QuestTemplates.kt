package io.github.gemini25.questlog.core.content

import io.github.gemini25.questlog.core.content.TemplateCategory.BODY
import io.github.gemini25.questlog.core.content.TemplateCategory.BOND
import io.github.gemini25.questlog.core.content.TemplateCategory.FOCUS
import io.github.gemini25.questlog.core.content.TemplateCategory.LIFE
import io.github.gemini25.questlog.core.content.TemplateCategory.MIND
import io.github.gemini25.questlog.core.content.TemplateCategory.WISDOM
import io.github.gemini25.questlog.core.model.Difficulty
import io.github.gemini25.questlog.core.model.Difficulty.EASY
import io.github.gemini25.questlog.core.model.Difficulty.HARD
import io.github.gemini25.questlog.core.model.Difficulty.NORMAL
import io.github.gemini25.questlog.core.model.GameData
import io.github.gemini25.questlog.core.model.QuestType
import io.github.gemini25.questlog.core.model.Stat
import io.github.gemini25.questlog.core.rules.QuestInput
import io.github.gemini25.questlog.core.rules.QuestRules
import io.github.gemini25.questlog.core.rules.StepInput

/** 템플릿 화면의 분류 탭. label은 고정 문구다(사용자가 능력치 이름을 바꿔도 그대로). */
enum class TemplateCategory(val label: String, val seedKey: String?) {
    BODY("체력", "body"),
    WISDOM("지혜", "wisdom"),
    FOCUS("집중", "focus"),
    LIFE("생활", "life"),
    MIND("마음", "mind"),
    BOND("인연", "bond"),
    MAIN("메인", null),
}

/** 추천 퀘스트 템플릿 하나(20-content 7절). */
data class QuestTemplate(
    /** body_water, …, main_certificate, … */
    val id: String,
    val category: TemplateCategory,
    val title: String,
    val type: QuestType,
    val difficulty: Difficulty,
    /** 연결할 기본 능력치. 메인 템플릿은 표의 "능력치" 칸. */
    val seedKey: String?,
    /** WEEKLY만("주간 3회" → 3). */
    val weeklyTarget: Int?,
    /** MAIN만. */
    val stepTitles: List<String>,
    /** 한 줄. 만든 퀘스트의 memo 기본값. */
    val flavor: String,
)

/** 20-content 7절(56개)과 9절. */
object QuestTemplates {
    const val ONBOARDING_PRESELECTED = 3
    const val ONBOARDING_MAX = 5

    /** 표의 순서: 체력 8 → 지혜 8 → 집중 8 → 생활 8 → 마음 8 → 인연 8 → 메인 8. */
    val all: List<QuestTemplate> = listOf(
        daily(BODY, "body_water", "물 6잔 마시기", EASY, "모험가의 물통은 늘 차 있어야 한다."),
        daily(BODY, "body_stretch", "아침 스트레칭 5분", EASY, "굳은 몸으로는 문도 못 연다."),
        daily(BODY, "body_stairs", "계단으로 다니기", EASY, "탑은 한 층씩 오르는 법."),
        daily(BODY, "body_walk", "30분 걷기", NORMAL, "지도는 발로 그리는 것이다."),
        daily(BODY, "body_sleep", "자정 전에 잠자리에 들기", NORMAL, "잘 쉰 자가 멀리 간다."),
        weekly(BODY, "body_workout", "근력 운동 30분", HARD, 3, "오늘 든 무게가 내일의 방패다."),
        weekly(BODY, "body_run", "달리기 20분", HARD, 2, "숨이 찰 때부터가 훈련이다."),
        once(BODY, "body_checkup", "건강검진 예약하기", EASY, "장비 점검은 출발 전에."),
        daily(WISDOM, "wisdom_read", "책 10쪽 읽기", EASY, "한 장을 넘길 때마다 지도가 넓어진다."),
        daily(WISDOM, "wisdom_words", "외국어 단어 10개 외우기", EASY, "낯선 땅의 말은 가장 가벼운 짐이다."),
        daily(WISDOM, "wisdom_article", "관심 분야 글 한 편 읽기", EASY, "소문 말고 기록을 읽어라."),
        daily(WISDOM, "wisdom_notes", "오늘 배운 것 세 줄로 정리하기", NORMAL, "적지 않은 지식은 안개처럼 흩어진다."),
        weekly(WISDOM, "wisdom_lecture", "온라인 강의 1강 듣기", NORMAL, 3, "스승은 멀리 있어도 된다."),
        weekly(WISDOM, "wisdom_study", "집중해서 공부 1시간", HARD, 5, "모래시계를 한 번 뒤집는 동안만."),
        weekly(WISDOM, "wisdom_workbook", "문제집 한 단원 풀기", HARD, 2, "풀어 본 문제만이 내 것이다."),
        once(WISDOM, "wisdom_wishlist", "배우고 싶은 것 목록 만들기", EASY, "가고 싶은 곳을 알아야 길이 보인다."),
        daily(FOCUS, "focus_top3", "오늘 할 일 3가지 적기", EASY, "싸움의 절반은 목록을 적는 데서 끝난다."),
        daily(FOCUS, "focus_desk", "책상 위 치우고 시작하기", EASY, "빈 책상은 좋은 출발선이다."),
        daily(FOCUS, "focus_pomodoro", "25분 집중 한 판", NORMAL, "딱 한 판만. 그 한 판이 흐름을 만든다."),
        daily(FOCUS, "focus_frog", "가장 미루던 일 먼저 하기", HARD, "가장 무거운 문부터 연다."),
        weekly(FOCUS, "focus_inbox", "받은 메일함 비우기", NORMAL, 2, "밀린 전갈에 답할 시간이다."),
        weekly(FOCUS, "focus_deepwork", "휴대폰 없이 1시간 일하기", HARD, 3, "조용한 곳에서만 들리는 소리가 있다."),
        weekly(FOCUS, "focus_plan", "다음 주 계획 세우기", NORMAL, 1, "지도를 펴는 자가 길을 정한다."),
        once(FOCUS, "focus_overdue", "미뤄 둔 일 하나 끝내기", HARD, "묵은 일일수록 끝냈을 때 가볍다."),
        daily(LIFE, "life_bed", "이불 정리하기", EASY, "하루의 첫 승리는 침대 위에서."),
        daily(LIFE, "life_dishes", "설거지 바로 하기", EASY, "쌓인 그릇은 저절로 줄지 않는다."),
        daily(LIFE, "life_tidy", "10분 정리 정돈", EASY, "딱 10분, 눈에 보이는 곳부터."),
        daily(LIFE, "life_ledger", "오늘 쓴 돈 기록하기", EASY, "주머니 사정은 적어야 보인다."),
        weekly(LIFE, "life_laundry", "빨래 돌리고 개기", NORMAL, 2, "깨끗한 옷은 내일의 갑옷이다."),
        weekly(LIFE, "life_groceries", "장 보고 냉장고 정리하기", NORMAL, 1, "보급이 끊기면 원정도 끝난다."),
        weekly(LIFE, "life_clean", "화장실 청소하기", HARD, 1, "먼지와의 전투, 이번 주의 큰 판."),
        once(LIFE, "life_closet", "옷장 정리하기", HARD, "짐이 가벼워야 멀리 간다."),
        daily(MIND, "mind_gratitude", "감사한 일 한 가지 적기", EASY, "작은 등불 하나면 밤길이 다르다."),
        daily(MIND, "mind_meditate", "명상 5분", EASY, "가만히 앉는 것도 수련이다."),
        daily(MIND, "mind_sky", "하늘 한 번 올려다보기", EASY, "고개를 들어야 별이 보인다."),
        daily(MIND, "mind_diary", "일기 쓰기", NORMAL, "오늘을 적어야 내일이 가벼워진다."),
        daily(MIND, "mind_screen_off", "자기 전 30분 화면 끄기", NORMAL, "밤은 눈을 쉬게 하라고 있는 것이다."),
        weekly(MIND, "mind_walk_alone", "혼자 산책하며 생각 정리하기", EASY, 2, "걸으면 엉킨 실이 풀린다."),
        weekly(MIND, "mind_hobby", "좋아하는 일에 1시간 쓰기", NORMAL, 2, "아무도 시키지 않은 일이 가장 내 것이다."),
        weekly(MIND, "mind_create", "무언가 하나 만들어 보기", NORMAL, 1, "잘 만들 필요는 없다. 만들기만 하면 된다."),
        daily(BOND, "bond_greet", "먼저 인사 건네기", EASY, "인사는 가장 짧은 다리다."),
        daily(BOND, "bond_praise", "누군가를 칭찬하기", EASY, "좋은 말은 돌아서 온다."),
        daily(BOND, "bond_listen", "끝까지 들어 주기", NORMAL, "듣는 귀는 어떤 선물보다 귀하다."),
        weekly(BOND, "bond_family", "가족에게 안부 묻기", EASY, 2, "고향의 등불은 소식을 기다린다."),
        weekly(BOND, "bond_thanks", "고마운 사람에게 마음 전하기", NORMAL, 1, "말하지 않은 고마움은 전해지지 않는다."),
        once(BOND, "bond_meet", "친구와 약속 잡기", NORMAL, "동료 없는 모험은 길게 못 간다."),
        once(BOND, "bond_reconnect", "오래 못 본 사람에게 연락하기", NORMAL, "끊긴 길도 한 걸음이면 다시 이어진다."),
        once(BOND, "bond_gift", "선물이나 편지 준비하기", NORMAL, "마음은 손에 들려 보내는 것이 좋다."),
        main(
            "main_certificate", "자격증 따기", "wisdom", HARD,
            listOf("시험 일정 확인하고 접수하기", "교재 정하기", "이론 한 번 훑기", "기출문제 3회분 풀기", "틀린 문제 정리하기", "시험 보기"),
            "합격증은 긴 여정의 마지막 도장이다.",
        ),
        main(
            "main_5k", "5km 쉬지 않고 달리기", "body", NORMAL,
            listOf("운동화와 코스 준비하기", "1km 쉬지 않고 달리기", "3km 쉬지 않고 달리기", "5km 완주하기"),
            "첫 1km가 가장 멀다.",
        ),
        main(
            "main_book", "책 한 권 끝까지 읽기", "wisdom", EASY,
            listOf("읽을 책 고르기", "3분의 1 읽기", "3분의 2 읽기", "끝까지 읽기", "한 줄 감상 남기기"),
            "마지막 장을 덮는 사람은 생각보다 적다.",
        ),
        main(
            "main_cleanup", "집 대청소", "life", NORMAL,
            listOf("버릴 물건 한 봉지 모으기", "옷장 정리하기", "책상과 서랍 정리하기", "주방 정리하기", "현관과 베란다 정리하기"),
            "한 번에 한 구역씩, 성을 되찾는다.",
        ),
        main(
            "main_savings", "비상금 100만 원 모으기", "life", NORMAL,
            listOf("모을 통장 정하기", "25만 원 모으기", "50만 원 모으기", "75만 원 모으기", "100만 원 달성하기"),
            "든든한 주머니가 다음 모험을 만든다.",
        ),
        main(
            "main_resume", "이력서 새로 쓰기", "focus", HARD,
            listOf("경력과 성과 적어 보기", "초안 쓰기", "다른 사람에게 보여 주기", "최종본 완성하기"),
            "지나온 길을 적어야 다음 길이 열린다.",
        ),
        main(
            "main_trip", "소중한 사람과 여행 다녀오기", "bond", NORMAL,
            listOf("함께 갈 사람과 날짜 정하기", "행선지와 예산 정하기", "교통과 숙소 예약하기", "다녀오기", "사진 정리해서 나누기"),
            "같이 걸은 길은 오래 남는다.",
        ),
        main(
            "main_work", "나만의 작품 하나 완성하기", "mind", HARD,
            listOf("주제와 형식 정하기", "초안 만들기", "절반 완성하기", "끝까지 완성하기", "누군가에게 보여 주기"),
            "끝까지 만든 것만이 작품이 된다.",
        ),
    )

    /** 온보딩 추천 8개의 id(9절의 순서). 앞의 3개가 미리 선택된다. */
    val onboardingIds: List<String> = listOf(
        "body_water", "life_bed", "mind_gratitude", "body_stretch",
        "wisdom_read", "focus_top3", "body_walk", "mind_diary",
    )

    /**
     * 튜토리얼 퀘스트: id "tutorial", "모험 일지 펼치기", ONCE, EASY, seedKey null, flavor "카드를 누르면 완료, 다시 누르면 취소예요." all에는 없다.
     * 온보딩 2단계에서 퀘스트를 0개 골랐을 때만 만든다(20-content 9절).
     * 분류 탭에 나오지 않으므로 category는 화면에 쓰이지 않는다(FOCUS로 둔다).
     */
    val tutorial: QuestTemplate = QuestTemplate(
        id = "tutorial",
        category = FOCUS,
        title = "모험 일지 펼치기",
        type = QuestType.ONCE,
        difficulty = EASY,
        seedKey = null,
        weeklyTarget = null,
        stepTitles = emptyList(),
        flavor = "카드를 누르면 완료, 다시 누르면 취소예요.",
    )

    private val index: Map<String, QuestTemplate> = all.associateBy { it.id }

    /** 그 분류의 템플릿(표의 순서). */
    fun byCategory(category: TemplateCategory): List<QuestTemplate> = all.filter { it.category == category }

    /** id가 같은 템플릿(tutorial은 all에 없으므로 찾지 않는다). 없으면 null. */
    fun byId(id: String): QuestTemplate? = index[id]

    /**
     * 템플릿 → 폼 입력. statId = seedKey가 같은 활성 능력치(sortOrder가 앞선 것, 없으면 null), memo = flavor, dueDate = null,
     * steps = stepTitles를 StepInput(id = null, title)로.
     */
    fun toInput(template: QuestTemplate, stats: List<Stat>): QuestInput = QuestInput(
        title = template.title,
        memo = template.flavor,
        type = template.type,
        difficulty = template.difficulty,
        statId = template.seedKey?.let { activeStatForSeed(it, stats) }?.id,
        weeklyTarget = template.weeklyTarget,
        dueDate = null,
        steps = template.stepTitles.map { StepInput(id = null, title = it) },
    )

    /** "붙어 있음": 보관되지 않고 끝나지 않은 퀘스트 중 제목(trim)이 템플릿 제목과 같은 것이 있는가. */
    fun isPosted(template: QuestTemplate, data: GameData): Boolean = data.quests.any {
        !it.archived && it.title.trim() == template.title && !QuestRules.isFinished(it, data.ledger)
    }

    private fun daily(category: TemplateCategory, id: String, title: String, difficulty: Difficulty, flavor: String) =
        QuestTemplate(id, category, title, QuestType.DAILY, difficulty, category.seedKey, null, emptyList(), flavor)

    private fun weekly(
        category: TemplateCategory,
        id: String,
        title: String,
        difficulty: Difficulty,
        target: Int,
        flavor: String,
    ) = QuestTemplate(id, category, title, QuestType.WEEKLY, difficulty, category.seedKey, target, emptyList(), flavor)

    private fun once(category: TemplateCategory, id: String, title: String, difficulty: Difficulty, flavor: String) =
        QuestTemplate(id, category, title, QuestType.ONCE, difficulty, category.seedKey, null, emptyList(), flavor)

    private fun main(
        id: String,
        title: String,
        seedKey: String,
        difficulty: Difficulty,
        steps: List<String>,
        flavor: String,
    ) = QuestTemplate(id, TemplateCategory.MAIN, title, QuestType.MAIN, difficulty, seedKey, null, steps, flavor)
}
