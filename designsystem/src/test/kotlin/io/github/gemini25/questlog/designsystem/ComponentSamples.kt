package io.github.gemini25.questlog.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.chart.BarSegment
import io.github.gemini25.questlog.designsystem.chart.ChartLegend
import io.github.gemini25.questlog.designsystem.chart.HeatCell
import io.github.gemini25.questlog.designsystem.chart.HeatColumn
import io.github.gemini25.questlog.designsystem.chart.HeatmapGrid
import io.github.gemini25.questlog.designsystem.chart.LegendItem
import io.github.gemini25.questlog.designsystem.chart.LegendSwatch
import io.github.gemini25.questlog.designsystem.chart.RadarAxis
import io.github.gemini25.questlog.designsystem.chart.RadarChart
import io.github.gemini25.questlog.designsystem.chart.WeekBar
import io.github.gemini25.questlog.designsystem.chart.WeekBars
import io.github.gemini25.questlog.designsystem.chart.heatmapColumnsFor
import io.github.gemini25.questlog.designsystem.component.AchievementBadge
import io.github.gemini25.questlog.designsystem.component.Avatar
import io.github.gemini25.questlog.designsystem.component.BadgeTier
import io.github.gemini25.questlog.designsystem.component.Campfire
import io.github.gemini25.questlog.designsystem.component.CampfireState
import io.github.gemini25.questlog.designsystem.component.DifficultyStars
import io.github.gemini25.questlog.designsystem.component.EmptyState
import io.github.gemini25.questlog.designsystem.component.PanelAccent
import io.github.gemini25.questlog.designsystem.component.ParchmentSurface
import io.github.gemini25.questlog.designsystem.component.PipRow
import io.github.gemini25.questlog.designsystem.component.PixelBanner
import io.github.gemini25.questlog.designsystem.component.PixelButton
import io.github.gemini25.questlog.designsystem.component.PixelButtonKind
import io.github.gemini25.questlog.designsystem.component.PixelButtonSize
import io.github.gemini25.questlog.designsystem.component.PixelChip
import io.github.gemini25.questlog.designsystem.component.PixelDialogPanel
import io.github.gemini25.questlog.designsystem.component.PixelDivider
import io.github.gemini25.questlog.designsystem.component.PixelFab
import io.github.gemini25.questlog.designsystem.component.PixelIconButton
import io.github.gemini25.questlog.designsystem.component.PixelListRow
import io.github.gemini25.questlog.designsystem.component.PixelPanel
import io.github.gemini25.questlog.designsystem.component.PixelScaffold
import io.github.gemini25.questlog.designsystem.component.PixelSegmented
import io.github.gemini25.questlog.designsystem.component.PixelSnackbar
import io.github.gemini25.questlog.designsystem.component.PixelStepper
import io.github.gemini25.questlog.designsystem.component.PixelSwatch
import io.github.gemini25.questlog.designsystem.component.PixelSwitch
import io.github.gemini25.questlog.designsystem.component.PixelTab
import io.github.gemini25.questlog.designsystem.component.PixelTabBar
import io.github.gemini25.questlog.designsystem.component.PixelTag
import io.github.gemini25.questlog.designsystem.component.PixelTagKind
import io.github.gemini25.questlog.designsystem.component.PixelText
import io.github.gemini25.questlog.designsystem.component.PixelTextButton
import io.github.gemini25.questlog.designsystem.component.PixelTextField
import io.github.gemini25.questlog.designsystem.component.PixelTopBar
import io.github.gemini25.questlog.designsystem.component.QuestCard
import io.github.gemini25.questlog.designsystem.component.QuestCardState
import io.github.gemini25.questlog.designsystem.component.QuestCardTag
import io.github.gemini25.questlog.designsystem.component.SegmentOption
import io.github.gemini25.questlog.designsystem.component.StampBox
import io.github.gemini25.questlog.designsystem.component.StampState
import io.github.gemini25.questlog.designsystem.component.StepNode
import io.github.gemini25.questlog.designsystem.component.StepNodeState
import io.github.gemini25.questlog.designsystem.component.StepPath
import io.github.gemini25.questlog.designsystem.component.StepperArrows
import io.github.gemini25.questlog.designsystem.component.WoodBoard
import io.github.gemini25.questlog.designsystem.component.WoodSign
import io.github.gemini25.questlog.designsystem.component.XpBar
import io.github.gemini25.questlog.designsystem.sprite.SpriteImage
import io.github.gemini25.questlog.designsystem.sprite.SpriteTint
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelTheme
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.pixelFrame

/** 스크린샷에서 잘라 낼 시트의 태그. */
const val SHEET_TAG = "sheet"

/** 포커스를 줄 입력 칸의 태그(`ds_buttons`). */
const val FOCUSED_FIELD_TAG = "focusedField"

/** 연출 줄이기를 켠 밤 바탕 시트. [horizontalPadding]이 0이면 내용이 화면 폭 전체를 쓴다(게시판 나무판). */
@Composable
fun ScreenSheet(horizontalPadding: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    PixelTheme(reduceMotion = true) {
        Column(
            Modifier
                .testTag(SHEET_TAG)
                .fillMaxWidth()
                .background(PixelColors.bg)
                .padding(horizontal = horizontalPadding, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
private fun Section(text: String) {
    PixelText(text, style = PixelType.labelBold, color = PixelColors.gold)
}

@Composable
fun ButtonsSample() {
    Section("PixelButton 보통 / 비활성")
    listOf(
        PixelButtonKind.PRIMARY to "완료하기",
        PixelButtonKind.SECONDARY to "나중에",
        PixelButtonKind.DANGER to "삭제",
    ).forEach { (kind, label) ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PixelButton(label, {}, Modifier.weight(1f), kind = kind)
            PixelButton(label, {}, Modifier.weight(1f), kind = kind, enabled = false)
        }
    }
    PixelButton(
        "마지막 단계 완료하기 +30 XP",
        {},
        Modifier.fillMaxWidth(),
        size = PixelButtonSize.LARGE,
        caption = "완수 보너스 +100 XP",
    )
    Section("글자 · 아이콘 · 추가 버튼")
    FlowRow(itemVerticalAlignment = Alignment.CenterVertically) {
        PixelTextButton("취소", {})
        PixelTextButton("보관", {}, enabled = false)
        PixelIconButton({}, "설정", iconKey = "ui_gear")
        PixelIconButton({}, "뒤로", glyph = "◀")
        PixelIconButton({}, "삭제", iconKey = "ui_trash", enabled = false)
        PixelFab("ui_plus", {}, "퀘스트 추가")
    }
    Section("PixelChip · PixelTag")
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.Bottom,
    ) {
        PixelChip("전체", selected = true, onClick = {})
        PixelChip("일일", selected = false, onClick = {}, iconKey = "type_daily")
        PixelChip("체력", selected = false, onClick = {}, iconKey = "stat_heart", iconTint = PixelColors.stat(0), badge = "3")
        PixelChip("잠김", selected = false, onClick = {}, enabled = false)
        PixelChip("운동", selected = true, onClick = {}, iconKey = "stat_boot", badge = "추천")
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PixelTag("여기서 시작", PixelTagKind.GOLD)
        PixelTag("이번 주 달성", PixelTagKind.GREEN)
        PixelTag("D-2", PixelTagKind.NEUTRAL)
        PixelTag("기한 지남", PixelTagKind.SEPIA)
    }
    Section("PixelSegmented")
    PixelSegmented(
        listOf(SegmentOption("일일"), SegmentOption("주간"), SegmentOption("일회성"), SegmentOption("메인")),
        selectedIndex = 1,
        onSelect = {},
    )
    PixelSegmented(
        listOf(SegmentOption("쉬움", "★"), SegmentOption("보통", "★★"), SegmentOption("어려움", "★★★", enabled = false)),
        selectedIndex = 0,
        onSelect = {},
    )
    PixelSegmented(listOf(SegmentOption("켜기"), SegmentOption("끄기")), selectedIndex = 0, onSelect = {}, enabled = false)
    Section("PixelStepper")
    PixelStepper("주 3회", {}, {}, decrementDescription = "줄이기", incrementDescription = "늘리기")
    PixelStepper(
        "12월 5일",
        {},
        {},
        incrementEnabled = false,
        onDecrementFar = {},
        onIncrementFar = {},
        decrementDescription = "하루 전",
        incrementDescription = "하루 뒤",
    )
    PixelStepper("2단계", {}, {}, arrows = StepperArrows.VERTICAL, decrementDescription = "아래로", incrementDescription = "위로")
    Section("PixelSwitch · PixelSwatch")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        PixelSwitch(checked = true, onCheckedChange = {}, contentDescription = "알림")
        PixelSwitch(checked = false, onCheckedChange = {}, contentDescription = "소리")
        PixelSwitch(checked = true, onCheckedChange = {}, contentDescription = "진동", enabled = false)
        PixelSwatch(selected = true, onClick = {}, contentDescription = "하트") {
            SpriteImage("stat_heart", 2.dp, tint = PixelColors.stat(0))
        }
        PixelSwatch(selected = false, onClick = {}, contentDescription = "책") {
            SpriteImage("stat_book", 2.dp, tint = PixelColors.stat(1))
        }
        PixelSwatch(selected = false, onClick = {}, contentDescription = "색 3") {
            Spacer(Modifier.size(24.dp).pixelFrame(fill = PixelColors.stat(2).base))
        }
    }
    Section("PixelTextField 빈 칸 · 포커스 · 오류")
    PixelTextField("", {}, placeholder = "무엇을 해낼까요?")
    PixelTextField("스트레칭 10분", {}, Modifier.testTag(FOCUSED_FIELD_TAG), maxLength = 30, showCounter = true)
    PixelTextField("솜씨와 재력", {}, maxLength = 6, error = "6자까지 쓸 수 있어요.", showCounter = true)
}

/**
 * 게시판 카드 견본: 3상태 × (꼬리표 없음·있음), 2줄 제목, 메인 카드의 보조 줄, 주간 `■■■■■□ 5/6`.
 * 나무판이 화면 폭 전체이고 카드가 좌우 16dp 안쪽(328dp)인 게시판 배치 그대로다. `ScreenSheet(horizontalPadding = 0.dp)`에 넣는다.
 */
@Composable
fun QuestCardsSample() {
    val heart = PixelColors.stat(0)
    val book = PixelColors.stat(1)
    WoodBoard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            WoodSign("할 일 4")
            SampleCard("물 2L 마시기", QuestCardState.TODO, 1, "stat_heart", heart, "체력", info = "매일")
            SampleCard(
                "아침에 일어나서 스트레칭 10분 하고 물 한 잔 마시기",
                QuestCardState.TODO,
                2,
                "stat_heart",
                heart,
                "체력",
                info = "매일",
                tag = QuestCardTag("여기서 시작", PixelTagKind.GOLD),
            )
            SampleCard(
                "소설 원고 완성하기",
                QuestCardState.TODO,
                3,
                "stat_book",
                book,
                "지식",
                info = "메인 2/5",
                subline = "다음: 2장 초고 쓰기",
                tag = QuestCardTag("D-3", PixelTagKind.NEUTRAL),
            )
            SampleCard(
                "세금 신고서 내기",
                QuestCardState.TODO,
                2,
                null,
                null,
                null,
                info = "일회성",
                tag = QuestCardTag("기한 지남", PixelTagKind.SEPIA),
            )
            WoodSign("오늘 완료 2")
            SampleCard("책 20쪽 읽기", QuestCardState.DONE_TODAY, 2, "stat_book", book, "지식", info = "5/6", pips = 5 to 6)
            SampleCard(
                "달리기 30분",
                QuestCardState.DONE_TODAY,
                3,
                "stat_heart",
                heart,
                "체력",
                info = "6/6",
                pips = 6 to 6,
                tag = QuestCardTag("이번 주 달성", PixelTagKind.GREEN),
            )
            SampleCard("영어 단어 30개 외우기", QuestCardState.LOCKED_DONE, 2, "stat_book", book, "지식", info = "일회성")
            SampleCard(
                "여권 사진 찍기",
                QuestCardState.LOCKED_DONE,
                1,
                null,
                null,
                null,
                info = "일회성",
                tag = QuestCardTag("완수!", PixelTagKind.GOLD),
            )
        }
    }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StepPathSample()
    }
}

@Composable
private fun StepPathSample() {
    Section("StepPath 3상태")
    ParchmentSurface(Modifier.fillMaxWidth()) {
        StepPath(
            steps = listOf(
                StepNode("자료 모으기", StepNodeState.LOCKED, "11/30"),
                StepNode("목차 짜기", StepNodeState.DONE_TODAY, "오늘"),
                StepNode("1장 초고 쓰기", StepNodeState.TODO),
                StepNode("2장과 3장 초고를 이어서 쓰고 처음부터 다시 읽기", StepNodeState.TODO),
            ),
            onStepClick = {},
            markerIndex = 2,
            marker = { Avatar(stage = 2, hairIndex = 0, skinIndex = 0, dotSize = 1.dp) },
        )
    }
}

/** 창 스크린샷의 뒤 화면: 화면 한 장에 들어가는 게시판 일부. */
@Composable
fun BackdropSample() {
    PixelText("게시판", style = PixelType.title)
    WoodBoard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            WoodSign("할 일 2")
            SampleCard("물 2L 마시기", QuestCardState.TODO, 1, "stat_heart", PixelColors.stat(0), "체력", info = "매일")
            SampleCard("책 20쪽 읽기", QuestCardState.TODO, 2, "stat_book", PixelColors.stat(1), "지식", info = "3/6", pips = 3 to 6)
            WoodSign("오늘 완료 1")
            SampleCard("달리기 30분", QuestCardState.DONE_TODAY, 3, "stat_heart", PixelColors.stat(0), "체력", info = "매일")
        }
    }
}

@Composable
private fun SampleCard(
    title: String,
    state: QuestCardState,
    stars: Int,
    statIconKey: String?,
    statTint: SpriteTint?,
    statName: String?,
    info: String? = null,
    pips: Pair<Int, Int>? = null,
    subline: String? = null,
    tag: QuestCardTag? = null,
) {
    QuestCard(
        title = title,
        state = state,
        stars = stars,
        onToggle = {},
        onOpenDetail = {},
        contentDescription = title,
        toggleActionLabel = when (state) {
            QuestCardState.TODO -> "완료"
            QuestCardState.DONE_TODAY -> "완료 취소"
            QuestCardState.LOCKED_DONE -> null
        },
        detailActionLabel = "상세 보기",
        statIconKey = statIconKey,
        statTint = statTint,
        statName = statName,
        info = info,
        infoPips = pips,
        subline = subline,
        tag = tag,
    )
}

/** 시트의 좌우 여백을 무시하고 화면 폭 전체를 쓴다. 게시판은 실제 화면에서도 화면 폭 전체다. */
private fun Modifier.bleed(horizontal: Dp = 16.dp): Modifier = layout { measurable, constraints ->
    val extra = horizontal.roundToPx() * 2
    val width = constraints.maxWidth + extra
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
}

@Composable
fun SurfacesSample() {
    Section("PixelPanel 보통 · 금 테")
    PixelPanel(Modifier.fillMaxWidth()) {
        PixelText("오늘의 목표", style = PixelType.bodyBold)
        PixelText("퀘스트 3개 중 2개를 해냈어요.", style = PixelType.body, color = PixelColors.textSub)
    }
    PixelPanel(Modifier.fillMaxWidth(), accent = PanelAccent.GOLD) {
        PixelText("이번 주 리포트", style = PixelType.bodyBold, color = PixelColors.gold)
        PixelText("지난주보다 4개 더 해냈어요.", style = PixelType.body, color = PixelColors.textSub)
    }
    Section("WoodBoard + WoodSign")
    WoodBoard(Modifier.bleed()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            WoodSign("할 일 3")
            WoodSign("묵은 퀘스트 2", trailingGlyph = "▼", onClick = {}, stateDescription = "접힘")
            PixelText("나무판 위 글자는 woodText", style = PixelType.body)
        }
    }
    Section("ParchmentSurface 보통 · 바램")
    ParchmentSurface(Modifier.fillMaxWidth(), onClick = {}) {
        PixelText("「소설 원고 완성하기」", style = PixelType.bodyBold)
        PixelText("메인 퀘스트 · 2/5단계", style = PixelType.label)
    }
    ParchmentSurface(Modifier.fillMaxWidth(), done = true) {
        PixelText("「여권 사진 찍기」", style = PixelType.bodyBold)
        PixelText("12월 3일 완료", style = PixelType.label)
    }
    Section("스낵바 · 배너")
    PixelSnackbar("완료를 취소했어요.")
    PixelSnackbar("「물 2L 마시기」 완료! +20 XP", actionLabel = "취소", onAction = {})
    PixelBanner(
        "업적 달성! 첫 도장",
        subtitle = "첫 퀘스트를 완료했어요.",
        onClick = {},
        leading = { AchievementBadge(BadgeTier.BRONZE, "ach_stamp", dotSize = 2.dp) },
    )
    PixelBanner(
        "최고 기록 경신! 12일",
        subtitle = "지난 기록 11일을 넘어섰어요.",
        leading = { Campfire(stage = 4, state = CampfireState.BURNING, dotSize = 2.dp) },
    )
    PixelBanner("알림 없이 한 줄만")
    Section("대화상자")
    PixelDialogPanel(
        title = "퀘스트를 보관할까요?",
        buttons = {
            PixelButton("보관", {}, Modifier.fillMaxWidth())
            PixelButton("취소", {}, Modifier.fillMaxWidth(), kind = PixelButtonKind.SECONDARY)
        },
    ) {
        PixelText("보관한 퀘스트는 기록에 남고 게시판에서 사라져요.", style = PixelType.body)
    }
}

@Composable
fun NavigationSample() {
    Section("PixelTopBar · PixelTabBar")
    PixelTopBar("퀘스트 상세", onBack = {}, backDescription = "뒤로") {
        PixelIconButton({}, "편집", iconKey = "ui_pencil")
        PixelIconButton({}, "삭제", iconKey = "ui_trash")
    }
    PixelTopBar("모험 일지")
    PixelTabBar(
        tabs = listOf(
            PixelTab("tab_board", "게시판"),
            PixelTab("tab_quests", "퀘스트"),
            PixelTab("tab_character", "캐릭터"),
            PixelTab("tab_records", "기록"),
        ),
        selectedIndex = 0,
        onSelect = {},
    )
    Section("PixelListRow · PixelDivider")
    PixelPanel(Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        PixelListRow("매일 알림", subtitle = "오후 9:00", trailing = {
            PixelSwitch(checked = true, onCheckedChange = {}, contentDescription = "매일 알림")
        })
        PixelDivider()
        PixelListRow("연출 줄이기", trailing = {
            PixelSwitch(checked = false, onCheckedChange = {}, contentDescription = "연출 줄이기")
        })
        PixelDivider()
        PixelListRow("닉네임", onClick = {}, trailing = {
            PixelText("모험가", style = PixelType.body, color = PixelColors.textSub)
            PixelText("▶", style = PixelType.body, color = PixelColors.textSub)
        })
        PixelDivider(dotted = true)
        PixelListRow("능력치 편집", subtitle = "6개", onClick = {}, leading = {
            SpriteImage("stat_star", 2.dp, tint = PixelColors.stat(3))
        })
    }
    Section("StampBox · DifficultyStars · PipRow")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        StampBox(StampState.EMPTY)
        StampBox(StampState.STAMPED)
        StampBox(StampState.LOCKED)
        DifficultyStars(2, contentDescription = "난이도 보통")
        PipRow(filled = 2, total = 3)
        PipRow(filled = 5, total = 6, square = true)
    }
    Section("EmptyState")
    EmptyState(
        "게시판이 비어 있어요",
        description = "첫 퀘스트를 붙여 볼까요?",
        artKey = "art_empty_board",
    ) {
        PixelButton("퀘스트 추가", {}, Modifier.fillMaxWidth())
    }
}

/** 화면 뼈대 견본: 상단 바, 배너, 내용, 스낵바, 추가 버튼, 하단 탭. */
@Composable
fun ScaffoldSample() {
    PixelTheme(reduceMotion = true) {
        PixelScaffold(
            topBar = { PixelTopBar("모험 일지") { PixelIconButton({}, "설정", iconKey = "ui_gear") } },
            bottomBar = {
                PixelTabBar(
                    tabs = listOf(
                        PixelTab("tab_board", "게시판"),
                        PixelTab("tab_quests", "퀘스트"),
                        PixelTab("tab_character", "캐릭터"),
                        PixelTab("tab_records", "기록"),
                    ),
                    selectedIndex = 0,
                    onSelect = {},
                )
            },
            snackbar = { PixelSnackbar("「물 2L 마시기」 완료! +20 XP", actionLabel = "취소", onAction = {}) },
            banner = {
                PixelBanner(
                    "업적 달성! 첫 도장",
                    subtitle = "첫 퀘스트를 완료했어요.",
                    leading = { AchievementBadge(BadgeTier.BRONZE, "ach_stamp", dotSize = 2.dp) },
                )
            },
            floatingButton = { PixelFab("ui_plus", {}, "퀘스트 추가") },
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(6) { i ->
                    SampleCard("퀘스트 ${i + 1}", QuestCardState.TODO, 1 + i % 3, "stat_heart", PixelColors.stat(0), "체력", info = "매일")
                }
            }
        }
    }
}

private val heatLevels = listOf(0, 1, 2, 3, 1, 0, 2, 3, 3, 1, 0, 0, 2, 1, 3, 2, 1)

/** 2026-12-05(토)에 끝나는 16주 견본. */
private fun sampleHeatColumns(): List<HeatColumn> = List(16) { c ->
    val month = when (c) {
        2 -> "9월"
        6 -> "10월"
        11 -> "11월"
        15 -> "12월"
        else -> null
    }
    HeatColumn(
        monthLabel = month,
        cells = List(7) { r ->
            when {
                c == 15 && r > 5 -> null
                else -> HeatCell(
                    level = heatLevels[(c * 7 + r * 3) % heatLevels.size],
                    isToday = c == 15 && r == 5,
                )
            }
        },
    )
}

private fun sampleWeekBars(): List<WeekBar> {
    val labels = listOf("5/7", "6/7", "0/7", "2/7", "7/7", "7/7", "4/7", "이번 주")
    val values = listOf(
        listOf(40, 20, 0),
        listOf(60, 40, 20),
        listOf(0, 0, 0),
        listOf(20, 0, 10),
        listOf(80, 60, 40),
        listOf(100, 40, 30),
        listOf(30, 30, 30),
        listOf(50, 10, 20),
    )
    return values.mapIndexed { i, v ->
        WeekBar(
            segments = listOf(
                BarSegment(PixelColors.stat(0).base, v[0]),
                BarSegment(PixelColors.stat(1).base, v[1]),
                BarSegment(PixelColors.panelLine, v[2]),
            ),
            label = labels[i],
            sublabel = if (i == labels.lastIndex) "4/7" else null,
            isCurrent = i == labels.lastIndex,
            contentDescription = "${8 - i}주 전, ${v.sum()} XP",
        )
    }
}

@Composable
fun ChartsSample() {
    Section("HeatmapGrid 16주 (가용 폭 328dp)")
    // 기록 화면처럼 화면 여백 안 전체 폭을 받고, 열 수는 heatmapColumnsFor로 정한다.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = sampleHeatColumns().takeLast(heatmapColumnsFor(maxWidth))
        HeatmapGrid(
            columns = columns,
            weekdayLabels = listOf("월", "", "수", "", "금", "", "일"),
            selected = columns.size - 4 to 3,
            contentDescription = "모험 달력",
        )
    }
    Section("WeekBars 8주")
    PixelPanel(Modifier.fillMaxWidth()) {
        WeekBars(sampleWeekBars(), selectedIndex = 4)
    }
    Section("RadarChart 6축 + 4주 전")
    PixelPanel(Modifier.fillMaxWidth()) {
        RadarChart(
            axes = listOf(
                RadarAxis("체력", "stat_heart", PixelColors.stat(0), 0.8f, 0.6f),
                RadarAxis("지식", "stat_book", PixelColors.stat(1), 0.6f, 0.6f),
                RadarAxis("집중", "stat_target", PixelColors.stat(2), 0.4f, 0.2f),
                RadarAxis("생활", "stat_house", PixelColors.stat(3), 0.2f, 0.2f),
                RadarAxis("휴식", "stat_moon", PixelColors.stat(4), 0f, 0f),
                RadarAxis("관계", "stat_letter", PixelColors.stat(5), 1f, 0.4f),
            ),
            rings = 5,
            contentDescription = "능력치 레이더",
        )
    }
    Section("XpBar 0 · 1 · 50 · 100%")
    listOf(0f, 0.01f, 0.5f, 1f).forEach { XpBar(it) }
    XpBar(0.7f, tint = PixelColors.stat(2))
}

@Composable
fun ChartsLegendSample() {
    Section("WeekBars 조각 구분선 + ChartLegend")
    PixelPanel(Modifier.fillMaxWidth()) {
        WeekBars(sampleWeekBars().takeLast(4))
        Spacer(Modifier.size(8.dp))
        ChartLegend(
            listOf(
                LegendItem(LegendSwatch.Icon("stat_heart", PixelColors.stat(0)), "체력"),
                LegendItem(LegendSwatch.Icon("stat_book", PixelColors.stat(1)), "지식"),
                LegendItem(LegendSwatch.Box(PixelColors.panelLine), "능력치 없음"),
            ),
        )
        Spacer(Modifier.size(8.dp))
        ChartLegend(
            listOf(
                LegendItem(LegendSwatch.Line(PixelColors.gold, dotted = false), "지금"),
                LegendItem(LegendSwatch.Line(PixelColors.textSub, dotted = true), "4주 전"),
            ),
        )
    }
}
