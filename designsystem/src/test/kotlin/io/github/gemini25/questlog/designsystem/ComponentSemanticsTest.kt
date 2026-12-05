package io.github.gemini25.questlog.designsystem

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.gemini25.questlog.designsystem.celebration.LevelUpOverlay
import io.github.gemini25.questlog.designsystem.celebration.XpFloatText
import io.github.gemini25.questlog.designsystem.chart.ChartAction
import io.github.gemini25.questlog.designsystem.chart.HeatCell
import io.github.gemini25.questlog.designsystem.chart.HeatColumn
import io.github.gemini25.questlog.designsystem.chart.HeatmapGrid
import io.github.gemini25.questlog.designsystem.component.DifficultyStars
import io.github.gemini25.questlog.designsystem.component.PipRow
import io.github.gemini25.questlog.designsystem.component.PixelBanner
import io.github.gemini25.questlog.designsystem.component.PixelButton
import io.github.gemini25.questlog.designsystem.component.PixelChip
import io.github.gemini25.questlog.designsystem.component.PixelListRow
import io.github.gemini25.questlog.designsystem.component.PixelSegmented
import io.github.gemini25.questlog.designsystem.component.PixelSwitch
import io.github.gemini25.questlog.designsystem.component.PixelTab
import io.github.gemini25.questlog.designsystem.component.PixelTabBar
import io.github.gemini25.questlog.designsystem.component.PixelTextField
import io.github.gemini25.questlog.designsystem.component.QuestCard
import io.github.gemini25.questlog.designsystem.component.QuestCardState
import io.github.gemini25.questlog.designsystem.component.SegmentOption
import io.github.gemini25.questlog.designsystem.component.StepNode
import io.github.gemini25.questlog.designsystem.component.StepNodeState
import io.github.gemini25.questlog.designsystem.component.StepPath
import io.github.gemini25.questlog.designsystem.component.XpBar
import io.github.gemini25.questlog.designsystem.component.XpBurst
import io.github.gemini25.questlog.designsystem.theme.PixelTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** 9.3절의 의미 정보 테스트와 입력 규칙. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class ComponentSemanticsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun switchRow_isOneToggleFocus_andRowTapToggles() {
        var on by mutableStateOf(false)
        composeRule.setContent {
            PixelTheme {
                PixelListRow("매일 알림", subtitle = "오후 9:00", trailing = {
                    PixelSwitch(checked = on, onCheckedChange = { on = it }, contentDescription = "매일 알림")
                })
            }
        }
        composeRule.onAllNodes(isToggleable()).assertCountEquals(1)
        val row = composeRule.onNode(isToggleable())
        row.assert(hasText("매일 알림")).assertIsOff()
        row.performClick()
        row.assertIsOn()
        assertTrue(on)
        row.performClick()
        row.assertIsOff()
    }

    @Test
    fun standaloneSwitch_hasOwnToggle() {
        var on by mutableStateOf(true)
        composeRule.setContent {
            PixelTheme { PixelSwitch(checked = on, onCheckedChange = { on = it }, contentDescription = "소리") }
        }
        val node = composeRule.onNodeWithContentDescription("소리")
        node.assertIsOn()
        node.performClick()
        node.assertIsOff()
    }

    @Test
    fun segmentedChipAndTabBar_exposeSelection() {
        var tab by mutableIntStateOf(0)
        composeRule.setContent {
            PixelTheme {
                Column {
                    PixelSegmented(listOf(SegmentOption("일일"), SegmentOption("주간")), selectedIndex = 1, onSelect = {})
                    PixelChip("전체", selected = true, onClick = {})
                    PixelChip("체력", selected = false, onClick = {}, badge = "3")
                    PixelTabBar(
                        listOf(PixelTab("tab_board", "게시판"), PixelTab("tab_records", "기록")),
                        selectedIndex = tab,
                        onSelect = { tab = it },
                    )
                }
            }
        }
        composeRule.onNodeWithText("주간").assertIsSelected()
        composeRule.onNodeWithText("일일").assertIsNotSelected()
        composeRule.onNodeWithText("전체").assertIsSelected()
        composeRule.onNodeWithText("체력", substring = true).assertIsNotSelected()
        composeRule.onNodeWithText("게시판").assertIsSelected()
        composeRule.onNodeWithText("기록").performClick()
        assertEquals(1, tab)
        composeRule.onNodeWithText("기록").assertIsSelected()
    }

    @Test
    fun disabledButton_isNotEnabled() {
        var clicks = 0
        composeRule.setContent {
            PixelTheme {
                Column {
                    PixelButton("삭제", { clicks++ }, enabled = false)
                    PixelButton("완료하기", { clicks++ })
                }
            }
        }
        composeRule.onNodeWithText("삭제").assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
        composeRule.onNodeWithText("완료하기").assertIsEnabled().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun questCard_exposesToggleLabelAndDetailAction() {
        var toggles = 0
        var details = 0
        composeRule.setContent {
            PixelTheme {
                QuestCard(
                    title = "물 2L 마시기",
                    state = QuestCardState.TODO,
                    stars = 2,
                    onToggle = { toggles++ },
                    onOpenDetail = { details++ },
                    contentDescription = "물 2L 마시기, 할 일, 난이도 보통",
                    toggleActionLabel = "완료",
                    detailActionLabel = "상세 보기",
                    statIconKey = "stat_heart",
                    statName = "체력",
                    info = "매일",
                )
            }
        }
        composeRule.onAllNodes(hasClickAction()).assertCountEquals(1)
        val card = composeRule.onNodeWithContentDescription("물 2L 마시기, 할 일, 난이도 보통")
        val config = card.fetchSemanticsNode().config
        assertEquals("완료", config[SemanticsActions.OnClick].label)
        val actions = config[SemanticsActions.CustomActions]
        assertEquals(listOf("상세 보기"), actions.map { it.label })
        assertTrue(actions.single().action())
        assertEquals(1, details)
        // 메타 줄의 글리프는 따로 읽지 않는다.
        composeRule.onAllNodesWithText("★", substring = true).assertCountEquals(0)

        card.performTouchInput { click(Offset(48.dp.toPx(), centerY)) }
        assertEquals(1, toggles)
        card.performTouchInput { click(Offset(width - 24.dp.toPx(), centerY)) }
        assertEquals(2, details)
        assertEquals(1, toggles)
    }

    @Test
    fun questCard_ignoresSecondTapWithin400ms() {
        var toggles = 0
        composeRule.setContent {
            PixelTheme {
                QuestCard(
                    title = "책 20쪽 읽기",
                    state = QuestCardState.TODO,
                    stars = 1,
                    onToggle = { toggles++ },
                    onOpenDetail = {},
                    contentDescription = "책 20쪽 읽기",
                    toggleActionLabel = "완료",
                    detailActionLabel = "상세 보기",
                )
            }
        }
        val card = composeRule.onNodeWithContentDescription("책 20쪽 읽기")
        composeRule.mainClock.autoAdvance = false
        card.performTouchInput { click(Offset(48.dp.toPx(), centerY)) }
        composeRule.mainClock.advanceTimeBy(200)
        card.performTouchInput { click(Offset(48.dp.toPx(), centerY)) }
        assertEquals(1, toggles)
        composeRule.mainClock.advanceTimeBy(400)
        card.performTouchInput { click(Offset(48.dp.toPx(), centerY)) }
        assertEquals(2, toggles)
    }

    @Test
    fun lockedQuestCard_isDisabledWithoutClickAction() {
        composeRule.setContent {
            PixelTheme {
                QuestCard(
                    title = "여권 사진 찍기",
                    state = QuestCardState.LOCKED_DONE,
                    stars = 1,
                    onToggle = {},
                    onOpenDetail = {},
                    contentDescription = "여권 사진 찍기, 완료",
                    toggleActionLabel = null,
                    detailActionLabel = "상세 보기",
                )
            }
        }
        composeRule.onNodeWithContentDescription("여권 사진 찍기, 완료")
            .assertIsNotEnabled()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
    }

    @Test
    fun difficultyStarsPipRowAndXpBar_replaceGlyphsWithDescription() {
        composeRule.setContent {
            PixelTheme {
                Column {
                    DifficultyStars(2, contentDescription = "난이도 보통")
                    PipRow(2, 3, contentDescription = "오늘의 목표 3개 중 2개")
                    XpBar(0.5f, contentDescription = "다음 레벨까지 16 XP")
                }
            }
        }
        composeRule.onNodeWithContentDescription("난이도 보통").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
        composeRule.onNodeWithContentDescription("오늘의 목표 3개 중 2개").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
        composeRule.onNodeWithContentDescription("다음 레벨까지 16 XP").assertExists()
        composeRule.onAllNodesWithText("★", substring = true, useUnmergedTree = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("●", substring = true, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun stepPath_lockedRowIsDisabled_andTodoRowClicks() {
        var clicked = -1
        composeRule.setContent {
            PixelTheme {
                StepPath(
                    steps = listOf(
                        StepNode("자료 모으기", StepNodeState.LOCKED, "11/30"),
                        StepNode("목차 짜기", StepNodeState.DONE_TODAY, "오늘"),
                        StepNode("1장 초고 쓰기", StepNodeState.TODO),
                    ),
                    onStepClick = { clicked = it },
                )
            }
        }
        composeRule.onNodeWithContentDescription("자료 모으기", substring = true).assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("1장 초고 쓰기", substring = true).performClick()
        assertEquals(2, clicked)
        composeRule.onNodeWithContentDescription("목차 짜기", substring = true).performClick()
        assertEquals(1, clicked)
    }

    @Test
    fun stepPath_exposesDoneStateAsCheckbox() {
        composeRule.setContent {
            PixelTheme {
                StepPath(
                    steps = listOf(
                        StepNode("자료 모으기", StepNodeState.LOCKED, "11/30"),
                        StepNode("목차 짜기", StepNodeState.DONE_TODAY, "오늘"),
                        StepNode("1장 초고 쓰기", StepNodeState.TODO),
                    ),
                    onStepClick = {},
                )
            }
        }
        val checkbox = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)
        composeRule.onAllNodes(isToggleable()).assertCountEquals(3)
        composeRule.onNodeWithContentDescription("자료 모으기, 11/30").assert(checkbox).assertIsOn().assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("목차 짜기, 오늘").assert(checkbox).assertIsOn().assertIsEnabled()
        composeRule.onNodeWithContentDescription("1장 초고 쓰기").assert(checkbox).assertIsOff().assertIsEnabled()
    }

    @Test
    fun xpFloatText_playsSameBurstOnlyOnce_acrossRecreation() {
        var shown by mutableStateOf(true)
        var finished = 0
        val burst = XpBurst(id = 7L, lines = listOf("+20 XP"))
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            PixelTheme {
                // 목록 밖으로 나갔다 돌아오기·탭 전환과 같은 저장 상태 경로.
                val holder = rememberSaveableStateHolder()
                if (shown) holder.SaveableStateProvider("card") { XpFloatText(burst, onFinished = { finished++ }) }
            }
        }
        val line = composeRule.onAllNodesWithText("+20 XP", useUnmergedTree = true)
        composeRule.mainClock.advanceTimeBy(3 * TICK + 32)
        line.assertCountEquals(1)
        composeRule.mainClock.advanceTimeBy(10 * TICK)
        line.assertCountEquals(0)
        assertEquals(1, finished)

        // 테스트 스레드의 쓰기를 곧바로 재구성 대상으로 알리려고 스냅샷을 적용한다.
        Snapshot.withMutableSnapshot { shown = false }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onAllNodesWithText("+20 XP", useUnmergedTree = true).assertCountEquals(0)
        Snapshot.withMutableSnapshot { shown = true }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(3 * TICK + 32)
        line.assertCountEquals(0)
        // 다시 그리지 않고 끝났다는 것만 알린다(부르는 쪽이 burst를 비울 기회).
        assertEquals(2, finished)
    }

    @Test
    fun questCard_reportsXpBurstFinished() {
        var finished = 0
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            PixelTheme {
                QuestCard(
                    title = "물 2L 마시기",
                    state = QuestCardState.DONE_TODAY,
                    stars = 2,
                    onToggle = {},
                    onOpenDetail = {},
                    contentDescription = "물 2L 마시기, 완료",
                    toggleActionLabel = "완료 취소",
                    detailActionLabel = "상세 보기",
                    xpBurst = XpBurst(id = 3L, lines = listOf("+20 XP", "체력 +20")),
                    onXpBurstFinished = { finished++ },
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(6 * TICK)
        composeRule.onAllNodesWithText("체력 +20", useUnmergedTree = true).assertCountEquals(1)
        assertEquals(0, finished)
        // 두 줄: 2 + 2 + 9 = 13틱.
        composeRule.mainClock.advanceTimeBy(8 * TICK)
        assertEquals(1, finished)
        composeRule.onAllNodesWithText("체력 +20", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun pixelBanner_exitsThenLeavesTreeWhenHidden() {
        var visible by mutableStateOf(true)
        var clicks = 0
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            PixelTheme { PixelBanner("업적 달성!", subtitle = "첫 걸음", onClick = { clicks++ }, visible = visible) }
        }
        composeRule.mainClock.advanceTimeBy(4 * TICK)
        composeRule.onNodeWithText("업적 달성!").assertExists().performClick()
        assertEquals(1, clicks)

        Snapshot.withMutableSnapshot { visible = false }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(2 * TICK)
        // 올라가는 중에는 아직 읽힌다.
        composeRule.onNodeWithText("업적 달성!").assertExists()
        composeRule.mainClock.advanceTimeBy(3 * TICK)
        composeRule.onNodeWithText("업적 달성!").assertDoesNotExist()
        composeRule.onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test
    fun heatmap_isOneFocusWithCustomActions() {
        var moved = ""
        composeRule.setContent {
            PixelTheme {
                HeatmapGrid(
                    columns = listOf(HeatColumn("12월", List(7) { HeatCell(level = it % 4, isToday = it == 3) })),
                    weekdayLabels = listOf("월", "", "수", "", "금", "", "일"),
                    contentDescription = "12월 4일, 2개 완료",
                    actions = listOf(ChartAction("이전 날") { moved = "prev" }, ChartAction("다음 날") { moved = "next" }),
                )
            }
        }
        val node = composeRule.onNodeWithContentDescription("12월 4일, 2개 완료")
        composeRule.onAllNodesWithText("월").assertCountEquals(0)
        val actions = node.fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf("이전 날", "다음 날"), actions.map { it.label })
        assertTrue(actions[1].action())
        assertEquals("next", moved)
    }

    @Test
    fun textField_dropsInputBeyondMaxLength_andExposesError() {
        var text by mutableStateOf("")
        composeRule.setContent {
            PixelTheme {
                PixelTextField(
                    text,
                    { text = it },
                    maxLength = 6,
                    error = if (text.length >= 6) "6자까지 쓸 수 있어요." else null,
                )
            }
        }
        composeRule.onNode(hasSetTextAction()).performTextInput("솜씨와재력용기")
        assertEquals("솜씨와재력용", text)
        composeRule.onNode(hasSetTextAction()).assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "6자까지 쓸 수 있어요."))
    }

    @Test
    fun levelUpOverlay_skipsToEndOnTap_thenButtonDismisses() {
        var dismissed = 0
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            PixelTheme {
                LevelUpOverlay(
                    title = "레벨 업!",
                    levelLine = "Lv.6 → Lv.7",
                    messageLines = listOf("꾸준함은 배신하지 않는다."),
                    buttonLabel = "계속하기",
                    stageBefore = 2,
                    stageAfter = 2,
                    hairIndex = 0,
                    skinIndex = 0,
                    onDismiss = { dismissed++ },
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText("계속하기").assertDoesNotExist()
        composeRule.onNodeWithText("레벨 업!").performClick()
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(0, dismissed)
        composeRule.onNodeWithText("Lv.6 → Lv.7").assertExists()
        composeRule.onNodeWithText("계속하기").assertIsEnabled().performClick()
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(1, dismissed)
    }

    @Test
    fun levelUpOverlay_playsTimelineToButton() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            PixelTheme {
                LevelUpOverlay(
                    title = "레벨 업!",
                    levelLine = "Lv.6 → Lv.7",
                    messageLines = listOf("모습이 달라졌다: 「떠돌이 기사」", "새 칭호: 「길잡이」"),
                    buttonLabel = "계속하기",
                    stageBefore = 2,
                    stageAfter = 3,
                    hairIndex = 0,
                    skinIndex = 0,
                    onDismiss = {},
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText("Lv.6 → Lv.7").assertDoesNotExist()
        composeRule.mainClock.advanceTimeBy(8 * 80L)
        composeRule.onNodeWithText("Lv.6 → Lv.7").assertExists()
        composeRule.onNodeWithText("새 칭호: 「길잡이」").assertDoesNotExist()
        composeRule.mainClock.advanceTimeBy(4 * 80L)
        composeRule.onNodeWithText("새 칭호: 「길잡이」").assertExists()
        composeRule.onNodeWithText("계속하기").assertDoesNotExist()
        composeRule.mainClock.advanceTimeBy(6 * 80L)
        composeRule.onNodeWithText("계속하기").assertIsEnabled()
    }

    private companion object {
        const val TICK = 80L
    }
}
