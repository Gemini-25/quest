package io.github.gemini25.questlog.designsystem

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.gemini25.questlog.designsystem.chart.BarSegment
import io.github.gemini25.questlog.designsystem.chart.HeatCell
import io.github.gemini25.questlog.designsystem.chart.HeatColumn
import io.github.gemini25.questlog.designsystem.chart.HeatmapGrid
import io.github.gemini25.questlog.designsystem.chart.RadarAxis
import io.github.gemini25.questlog.designsystem.chart.RadarChart
import io.github.gemini25.questlog.designsystem.chart.WeekBar
import io.github.gemini25.questlog.designsystem.chart.WeekBars
import io.github.gemini25.questlog.designsystem.component.AchievementBadge
import io.github.gemini25.questlog.designsystem.component.Avatar
import io.github.gemini25.questlog.designsystem.component.BadgeState
import io.github.gemini25.questlog.designsystem.component.BadgeTier
import io.github.gemini25.questlog.designsystem.component.CampScene
import io.github.gemini25.questlog.designsystem.component.Campfire
import io.github.gemini25.questlog.designsystem.component.CampfireState
import io.github.gemini25.questlog.designsystem.component.DifficultyStars
import io.github.gemini25.questlog.designsystem.component.ParchmentSurface
import io.github.gemini25.questlog.designsystem.component.PipRow
import io.github.gemini25.questlog.designsystem.component.PixelButton
import io.github.gemini25.questlog.designsystem.component.PixelButtonKind
import io.github.gemini25.questlog.designsystem.component.PixelChip
import io.github.gemini25.questlog.designsystem.component.PixelDivider
import io.github.gemini25.questlog.designsystem.component.PixelFab
import io.github.gemini25.questlog.designsystem.component.PixelIconButton
import io.github.gemini25.questlog.designsystem.component.PixelPanel
import io.github.gemini25.questlog.designsystem.component.PixelSwitch
import io.github.gemini25.questlog.designsystem.component.StampBox
import io.github.gemini25.questlog.designsystem.component.StampState
import io.github.gemini25.questlog.designsystem.component.StepNode
import io.github.gemini25.questlog.designsystem.component.StepNodeState
import io.github.gemini25.questlog.designsystem.component.StepPath
import io.github.gemini25.questlog.designsystem.component.WoodBoard
import io.github.gemini25.questlog.designsystem.component.WoodSign
import io.github.gemini25.questlog.designsystem.component.XpBar
import io.github.gemini25.questlog.designsystem.sprite.FixedSpriteColors
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 도트 격자 탐침(2.3절 "모든 좌표는 도트의 정수배"). 소수 밀도에서 도트 격자를 벗어난 그리기는 경계에
 * 팔레트에 없는 섞인 색을 남기므로, 글자 없는 컴포넌트를 모아 그린 화면에 팔레트 밖 색이 한 픽셀도 없어야 한다.
 * 글리프는 글꼴 렌더러가 안티앨리어싱하므로 글자는 모두 빈 문자열로 둔다.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h2000dp-420dpi")
class PixelGridProbeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun noOffPaletteColorAt420dpi() = probe("ds_grid_probe_420dpi")

    @Test
    @Config(qualifiers = "w360dp-h2000dp-440dpi")
    fun noOffPaletteColorAt440dpi() = probe()

    @Test
    @Config(qualifiers = "w360dp-h2000dp-xhdpi")
    fun noOffPaletteColorAtXhdpi() = probe()

    @Test
    @Config(qualifiers = "w360dp-h2000dp-xxhdpi")
    fun noOffPaletteColorAtXxhdpi() = probe()

    /** 탐침이 섞인 색을 실제로 잡아내는지: 반 픽셀 어긋난 사각형 하나면 실패해야 한다. */
    @Test
    fun probeFlagsHalfPixelEdge() {
        val offenders = offPaletteColors {
            Spacer(
                Modifier
                    .width(40.dp)
                    .height(40.dp)
                    .drawBehind { drawRect(PixelColors.gold, Offset(0.5f, 0.5f), Size(20f, 20f)) },
            )
        }
        assertTrue(offenders.isNotEmpty())
    }

    private fun probe(screenshot: String? = null) {
        val offenders = offPaletteColors(screenshot) { ProbeSheet() }
        val report = offenders.entries.sortedByDescending { it.value.first }.take(12).joinToString("\n") { (argb, v) ->
            "  #%08X × %d, 처음 %s".format(argb, v.first, v.second)
        }
        assertTrue("팔레트 밖 색 ${offenders.size}가지:\n$report", offenders.isEmpty())
    }

    /** 팔레트 밖 색 → (픽셀 수, 처음 본 좌표). */
    private fun offPaletteColors(screenshot: String? = null, content: @Composable () -> Unit): Map<Int, Pair<Int, String>> {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            PixelTheme(reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(PixelColors.bg)) { content() }
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        if (screenshot != null) composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/$screenshot.png")
        val pixels = composeRule.onRoot().captureToImage().toPixelMap()
        val palette = paletteArgb()
        val offenders = HashMap<Int, Pair<Int, String>>()
        for (y in 0 until pixels.height) {
            for (x in 0 until pixels.width) {
                val argb = pixels[x, y].toArgb()
                if (argb !in palette) {
                    val seen = offenders[argb]
                    offenders[argb] = (seen?.first ?: 0) + 1 to (seen?.second ?: "($x, $y)")
                }
            }
        }
        return offenders
    }

    private fun paletteArgb(): Set<Int> {
        val colors = mutableSetOf<Color>()
        // 토큰은 속성 이름이 곧 디자인 토큰이므로 게터를 모두 모은다(Color는 long으로 컴파일된다).
        PixelColors::class.java.methods
            .filter { it.parameterCount == 0 && it.returnType == Long::class.javaPrimitiveType && it.name.startsWith("get") }
            .forEach { colors += Color((it.invoke(PixelColors) as Long).toULong()) }
        repeat(PixelColors.STAT_COLOR_COUNT) { colors += PixelColors.stat(it).base; colors += PixelColors.stat(it).shade }
        repeat(PixelColors.HAIR_COLOR_COUNT) { colors += PixelColors.hair(it).base; colors += PixelColors.hair(it).shade }
        repeat(PixelColors.SKIN_COLOR_COUNT) { colors += PixelColors.skin(it).base; colors += PixelColors.skin(it).shade }
        repeat(4) { colors += PixelColors.heat(it) }
        BadgeTier.entries.forEach { colors += PixelColors.badge(it).base; colors += PixelColors.badge(it).shade }
        colors += FixedSpriteColors.values
        return colors.filter { it.alpha == 1f }.map { it.toArgb() }.toSet()
    }
}

@Composable
private fun ProbeSheet() {
    Column(
        Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PixelSwitch(checked = true, onCheckedChange = {}, contentDescription = "켬")
            PixelSwitch(checked = false, onCheckedChange = {}, contentDescription = "끔")
            PixelSwitch(checked = true, onCheckedChange = {}, contentDescription = "비활성", enabled = false)
            PixelIconButton(onClick = {}, contentDescription = "추가", iconKey = "ui_plus")
            PixelFab(iconKey = "ui_pencil", onClick = {}, contentDescription = "새 퀘스트")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PixelButton("", {}, Modifier.width(96.dp))
            PixelButton("", {}, Modifier.width(96.dp), kind = PixelButtonKind.SECONDARY)
            PixelChip("", selected = true, onClick = {}, iconKey = "stat_boot")
            PixelChip("", selected = false, onClick = {}, iconKey = "stat_book")
        }
        WoodBoard(Modifier.fillMaxWidth().height(150.dp)) {
            WoodSign("")
            Spacer(Modifier.height(8.dp))
            WoodSign("", onClick = {}, stateDescription = "펼침")
        }
        ParchmentSurface(Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StampBox(StampState.EMPTY)
                StampBox(StampState.STAMPED)
                StampBox(StampState.LOCKED)
                DifficultyStars(3)
                PipRow(2, 3)
            }
            Spacer(Modifier.height(8.dp))
            PixelDivider(dotted = true)
            Spacer(Modifier.height(8.dp))
            StepPath(
                steps = listOf(
                    StepNode("", StepNodeState.LOCKED),
                    StepNode("", StepNodeState.DONE_TODAY),
                    StepNode("", StepNodeState.TODO),
                    StepNode("", StepNodeState.TODO),
                ),
                onStepClick = {},
                markerIndex = 2,
                marker = { Avatar(stage = 4, hairIndex = 2, skinIndex = 1, dotSize = 1.dp) },
            )
        }
        PixelPanel(Modifier.fillMaxWidth()) {
            XpBar(0.37f)
            Spacer(Modifier.height(8.dp))
            PixelDivider()
            Spacer(Modifier.height(8.dp))
            HeatmapGrid(
                columns = List(16) { c ->
                    HeatColumn(null, List(7) { r -> HeatCell(level = (c * 3 + r) % 4, isToday = c == 15 && r == 3) })
                },
                weekdayLabels = List(7) { "" },
                selected = 12 to 2,
            )
            WeekBars(
                bars = List(8) { i ->
                    WeekBar(
                        segments = listOf(
                            BarSegment(PixelColors.stat(0).base, 10 + i * 7),
                            BarSegment(PixelColors.stat(1).base, i * 5),
                            BarSegment(PixelColors.panelLine, 15 - i),
                        ),
                        label = "",
                        isCurrent = i == 7,
                    )
                },
                selectedIndex = 3,
            )
        }
        PixelPanel(Modifier.fillMaxWidth()) {
            RadarChart(
                axes = List(6) { i ->
                    RadarAxis("", "stat_heart", PixelColors.stat(i), value = 0.2f + 0.13f * i, previous = 0.5f)
                },
                rings = 4,
            )
        }
        CampScene(
            avatar = { Avatar(stage = 8, hairIndex = 0, skinIndex = 0, dotSize = 4.dp) },
            campfire = { Campfire(stage = 3, state = CampfireState.BURNING, dotSize = 4.dp) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..8).forEach { Avatar(stage = it, hairIndex = it % 6, skinIndex = it % 4, dotSize = 1.dp) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AchievementBadge(BadgeTier.GOLD, "stat_star")
            AchievementBadge(BadgeTier.STAR, "stat_gem", dotSize = 2.dp)
            AchievementBadge(BadgeTier.BRONZE, "stat_sword", state = BadgeState.LOCKED, dotSize = 2.dp)
            Campfire(stage = 2, state = CampfireState.EMBER, dotSize = 2.dp)
        }
    }
}
