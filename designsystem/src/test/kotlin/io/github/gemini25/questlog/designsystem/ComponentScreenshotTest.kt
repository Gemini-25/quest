package io.github.gemini25.questlog.designsystem

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.github.gemini25.questlog.designsystem.celebration.LevelUpOverlay
import io.github.gemini25.questlog.designsystem.celebration.MainClearOverlay
import io.github.gemini25.questlog.designsystem.component.PixelButton
import io.github.gemini25.questlog.designsystem.component.PixelButtonKind
import io.github.gemini25.questlog.designsystem.component.PixelDialog
import io.github.gemini25.questlog.designsystem.component.PixelText
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelTheme
import io.github.gemini25.questlog.designsystem.theme.PixelType
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 7절 컴포넌트의 스크린샷(9.3절). 모두 `PixelTheme(reduceMotion = true)` + `mainClock.autoAdvance = false`.
 * 시트가 화면보다 길어 테스트마다 화면 높이만 늘려 찍는다(너비 360dp·xhdpi는 그대로).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class ComponentScreenshotTest {

    @get:Rule(order = 0)
    val fontScale = FontScaleRule()

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun freezeClock() {
        composeRule.mainClock.autoAdvance = false
    }

    private fun captureSheet(
        name: String,
        prepare: () -> Unit = {},
        boardWidth: Boolean = false,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        composeRule.setContent { ScreenSheet(horizontalPadding = if (boardWidth) 0.dp else 16.dp, content = content) }
        prepare()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag(SHEET_TAG).captureRoboImage("$OUT/$name.png")
    }

    private fun focusField() {
        composeRule.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag(FOCUSED_FIELD_TAG))).requestFocus()
    }

    @Test
    @Config(qualifiers = "w360dp-h1400dp-xhdpi")
    fun buttons() = captureSheet("ds_buttons", ::focusField) { ButtonsSample() }

    @Test
    @Config(qualifiers = "w360dp-h1800dp-xhdpi")
    @FontScale(1.3f)
    fun buttonsFont130() = captureSheet("ds_buttons_font130", ::focusField) { ButtonsSample() }

    @Test
    @Config(qualifiers = "w360dp-h3000dp-xhdpi")
    @FontScale(2f)
    fun buttonsFont200() = captureSheet("ds_buttons_font200", ::focusField) { ButtonsSample() }

    @Test
    @Config(qualifiers = "w360dp-h1400dp-xhdpi")
    fun questCards() = captureSheet("ds_quest_cards", boardWidth = true) { QuestCardsSample() }

    @Test
    @Config(qualifiers = "w360dp-h1800dp-xhdpi")
    @FontScale(1.3f)
    fun questCardsFont130() = captureSheet("ds_quest_cards_font130", boardWidth = true) { QuestCardsSample() }

    @Test
    @Config(qualifiers = "w360dp-h3200dp-xhdpi")
    @FontScale(2f)
    fun questCardsFont200() = captureSheet("ds_quest_cards_font200", boardWidth = true) { QuestCardsSample() }

    @Test
    @Config(qualifiers = "w360dp-h1600dp-xhdpi")
    fun surfaces() = captureSheet("ds_surfaces") { SurfacesSample() }

    @Test
    @Config(qualifiers = "w360dp-h1000dp-xhdpi")
    fun navigation() = captureSheet("ds_navigation") { NavigationSample() }

    @Test
    @Config(qualifiers = "w360dp-h1100dp-xhdpi")
    fun charts() = captureSheet("ds_charts") { ChartsSample() }

    @Test
    fun chartsLegend() = captureSheet("ds_charts_legend") { ChartsLegendSample() }

    @Test
    @Config(qualifiers = "w360dp-h900dp-xhdpi")
    @FontScale(2f)
    fun chartsLegendFont200() = captureSheet("ds_charts_legend_font200") { ChartsLegendSample() }

    @Test
    fun scaffold() {
        composeRule.setContent { ScaffoldSample() }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onRoot().captureRoboImage("$OUT/ds_scaffold.png")
    }

    private fun captureScreen(name: String, content: @Composable () -> Unit) {
        composeRule.setContent {
            Box(Modifier.fillMaxSize().background(PixelColors.bg)) {
                ScreenSheet { BackdropSample() }
            }
            PixelTheme(reduceMotion = true, content = content)
        }
        composeRule.mainClock.advanceTimeByFrame()
        captureScreenRoboImage("$OUT/$name.png")
    }

    @Test
    fun surfacesDialog() = captureScreen("ds_surfaces_dialog") {
        PixelDialog(
            onDismissRequest = {},
            title = "퀘스트를 보관할까요?",
            buttons = {
                PixelButton("보관", {}, Modifier.fillMaxWidth())
                PixelButton("취소", {}, Modifier.fillMaxWidth(), kind = PixelButtonKind.SECONDARY)
            },
        ) {
            PixelText("보관한 퀘스트는 기록에 남고 게시판에서 사라져요.", style = PixelType.body)
        }
    }

    @Test
    fun overlays() = captureScreen("ds_overlays") {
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

    @Test
    fun overlaysMainClear() = captureScreen("ds_overlays_main_clear") {
        MainClearOverlay(
            title = "메인 퀘스트 완수!",
            questTitle = "「소설 원고 완성하기」",
            journeyLine = "11월 2일 ~ 12월 5일 · 34일의 여정 · 전 5단계",
            xpLine = "단계 XP 150 + 완수 보너스 100",
            storyLine = "긴 길도 한 단계씩 걸으면 끝이 난다.",
            buttonLabel = "확인",
            onDismiss = {},
        )
    }

    private companion object {
        const val OUT = "build/outputs/roborazzi"
    }
}
