package io.github.gemini25.questlog.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.gemini25.questlog.designsystem.component.AchievementBadge
import io.github.gemini25.questlog.designsystem.component.Avatar
import io.github.gemini25.questlog.designsystem.component.AvatarArt
import io.github.gemini25.questlog.designsystem.component.BadgeState
import io.github.gemini25.questlog.designsystem.component.BadgeTier
import io.github.gemini25.questlog.designsystem.component.CampScene
import io.github.gemini25.questlog.designsystem.component.Campfire
import io.github.gemini25.questlog.designsystem.component.CampfireState
import io.github.gemini25.questlog.designsystem.component.OutlinedPixelText
import io.github.gemini25.questlog.designsystem.component.PixelText
import io.github.gemini25.questlog.designsystem.component.campfireKey
import io.github.gemini25.questlog.designsystem.sprite.SpriteImage
import io.github.gemini25.questlog.designsystem.sprite.SpriteLayer
import io.github.gemini25.questlog.designsystem.sprite.SpritePalette
import io.github.gemini25.questlog.designsystem.sprite.SpriteStack
import io.github.gemini25.questlog.designsystem.sprite.Sprites
import io.github.gemini25.questlog.designsystem.theme.LocalPixelSurface
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelSurface
import io.github.gemini25.questlog.designsystem.theme.PixelTheme
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.pixelFrame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class DesignSystemScreenshotTest {

    @Test
    @Config(qualifiers = "w360dp-h800dp-xhdpi")
    fun colors() {
        captureRoboImage("build/outputs/roborazzi/ds_colors.png") {
            Sheet {
                Header("1.1 팔레트")
                FlowRow(maxItemsInEachRow = 2, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ColorTokens.forEach { (name, color) -> Swatch(name, color, Modifier.width(164.dp)) }
                }
                Header("1.3 능력치 색 (base / shade)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(PixelColors.STAT_COLOR_COUNT) { i ->
                        val tint = PixelColors.stat(i)
                        Column {
                            Chip(tint.base)
                            Chip(tint.shade)
                        }
                    }
                }
                Header("1.4 달력 · 휘장 등급")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(4) { Chip(PixelColors.heat(it)) }
                    Spacer(Modifier.width(16.dp))
                    BadgeTier.entries.forEach {
                        Column {
                            Chip(PixelColors.badge(it).base)
                            Chip(PixelColors.badge(it).shade)
                        }
                    }
                }
            }
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h1100dp-xhdpi")
    fun type() {
        captureRoboImage("build/outputs/roborazzi/ds_type.png") {
            Sheet {
                TypeSamples(PixelSurface.NIGHT, PixelColors.panel)
                TypeSamples(PixelSurface.PAPER, PixelColors.paper)
                TypeSamples(PixelSurface.WOOD, PixelColors.wood)
                Row(
                    Modifier.pixelFrame(PixelColors.paperDone).padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CompositionLocalProvider(LocalPixelSurface provides PixelSurface.PAPER_DONE) {
                        PixelText("완료한 퀘스트 제목", color = PixelColors.inkSub, strikethrough = true)
                    }
                    OutlinedPixelText("+20 XP")
                }
            }
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h1040dp-xhdpi")
    fun icons() {
        captureRoboImage("build/outputs/roborazzi/ds_icons.png") {
            Sheet {
                Header("아이콘 38장 · 48dp(밤) / 24dp·12dp(양피지) · 틴트 = 능력치 색 0번")
                FlowRow(maxItemsInEachRow = 4, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconKeys.forEach { IconCell(it) }
                }
                Header("art_empty_board · 192 × 96dp")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.background(PixelColors.bg)) { SpriteImage("art_empty_board", 2.dp) }
                    Box(Modifier.background(PixelColors.paper)) { SpriteImage("art_empty_board", 2.dp) }
                }
                SpriteImage("art_empty_board", 4.dp)
            }
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h1180dp-xhdpi")
    fun avatars() {
        captureRoboImage("build/outputs/roborazzi/ds_avatars.png") {
            Sheet {
                Header("단계 1~8 · 96dp (머리 0 · 피부 0)")
                FlowRow(
                    maxItemsInEachRow = 3,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (stage in 1..8) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Avatar(stage, 0, 0, 4.dp)
                            Label("단계 $stage")
                        }
                    }
                }
                Header("머리색 6 × 피부색 4 · 1단계 48dp")
                for (skin in 0 until PixelColors.SKIN_COLOR_COUNT) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (hair in 0 until PixelColors.HAIR_COLOR_COUNT) Avatar(1, hair, skin, 2.dp)
                    }
                }
                Header("다음 모습 실루엣 (textDim 48dp · 24dp, text 48dp)")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (stage in 1..6) Avatar(stage, 0, 0, 2.dp, silhouette = PixelColors.textDim)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (stage in 7..8) Avatar(stage, 0, 0, 2.dp, silhouette = PixelColors.textDim)
                    for (stage in 1..8) Avatar(stage, 0, 0, 1.dp, silhouette = PixelColors.textDim)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (stage in 3..8) Avatar(stage, 0, 0, 2.dp, silhouette = PixelColors.text)
                }
                Header("숨쉬기 프레임 2 · 48dp (머리 3 · 피부 2)")
                FlowRow(maxItemsInEachRow = 6, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (stage in 1..8) {
                        SpriteStack(
                            listOf(
                                SpriteLayer(
                                    AvatarArt.composite(stage, breathFrame2 = true),
                                    SpritePalette(hair = PixelColors.hair(3), skin = PixelColors.skin(2)),
                                ),
                            ),
                            24, 24, 2.dp,
                        )
                    }
                }
            }
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h1000dp-xhdpi")
    fun campfireAndBadges() {
        captureRoboImage("build/outputs/roborazzi/ds_campfire_badges.png") {
            Sheet {
                Header("모닥불 0~5 · 타오름 a / b / 잔불 · 48dp")
                for (row in 0..2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (stage in 0..5) {
                            when (row) {
                                0 -> Campfire(stage, CampfireState.BURNING, 3.dp)
                                1 -> SpriteImage(campfireKey(stage, CampfireState.BURNING, frameB = true), 3.dp)
                                else -> Campfire(stage, CampfireState.EMBER, 3.dp)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    Campfire(4, CampfireState.OUT, 3.dp)
                    Box(Modifier.background(PixelColors.paper).padding(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (stage in 0..5) Campfire(stage, CampfireState.BURNING, 2.dp)
                        }
                    }
                }
                Header("휘장 4등급 · 해금 / 잠김 + 숨김 · 48dp")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BadgeSamples.forEach { (tier, icon) -> AchievementBadge(tier, icon) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BadgeSamples.forEach { (tier, icon) -> AchievementBadge(tier, icon, state = BadgeState.LOCKED) }
                    AchievementBadge(BadgeTier.GOLD, "ach_crown", state = BadgeState.HIDDEN)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BadgeSamples.forEach { (tier, icon) -> AchievementBadge(tier, icon, dotSize = 2.dp) }
                    AchievementBadge(BadgeTier.STAR, "type_daily", dotSize = 2.dp)
                    AchievementBadge(BadgeTier.SILVER, "stat_book", dotSize = 2.dp)
                }
                Header("CampScene")
                CampScene(
                    avatar = { Avatar(5, 0, 0, 4.dp) },
                    campfire = { Campfire(3, CampfireState.BURNING, 4.dp) },
                    emblem = { SpriteImage("stat_book", 2.dp, tint = PixelColors.stat(1)) },
                )
                CampScene(
                    avatar = { Avatar(8, 4, 3, 4.dp) },
                    campfire = { Campfire(5, CampfireState.EMBER, 4.dp) },
                )
            }
        }
    }
}

private val ColorTokens = listOf(
    "outline" to PixelColors.outline, "bg" to PixelColors.bg,
    "panel" to PixelColors.panel, "panelHi" to PixelColors.panelHi,
    "panelLine" to PixelColors.panelLine, "textDim" to PixelColors.textDim,
    "textSub" to PixelColors.textSub, "text" to PixelColors.text,
    "paper" to PixelColors.paper, "paperShade" to PixelColors.paperShade,
    "paperDone" to PixelColors.paperDone, "ink" to PixelColors.ink,
    "inkSub" to PixelColors.inkSub, "wood" to PixelColors.wood,
    "woodHi" to PixelColors.woodHi, "woodLo" to PixelColors.woodLo,
    "woodNail" to PixelColors.woodNail, "gold" to PixelColors.gold,
    "goldShade" to PixelColors.goldShade, "goldDeep" to PixelColors.goldDeep,
    "ember" to PixelColors.ember, "emberDeep" to PixelColors.emberDeep,
    "green" to PixelColors.green, "greenDeep" to PixelColors.greenDeep,
    "red" to PixelColors.red, "redSoft" to PixelColors.redSoft,
    "redDeep" to PixelColors.redDeep, "frost" to PixelColors.frost,
    "frostDeep" to PixelColors.frostDeep, "scrim" to PixelColors.scrim,
)

private val IconKeys = Sprites.keys.filter { Sprites[it]!!.width == 12 }

private val BadgeSamples = listOf(
    BadgeTier.BRONZE to "ach_stamp",
    BadgeTier.SILVER to "ach_flame",
    BadgeTier.GOLD to "ach_crown",
    BadgeTier.STAR to "stat_gem",
)

@Composable
private fun Sheet(content: @Composable ColumnScope.() -> Unit) {
    PixelTheme(reduceMotion = true) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(PixelColors.bg)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
private fun Header(text: String) {
    PixelText(text, style = PixelType.labelBold, color = PixelColors.gold)
}

@Composable
private fun Label(text: String, color: Color = PixelColors.textSub) {
    PixelText(text, style = PixelType.label, color = color, maxLines = 1)
}

@Composable
private fun Chip(color: Color, size: Dp = 24.dp) {
    Box(Modifier.size(size).pixelFrame(color))
}

@Composable
private fun Swatch(name: String, color: Color, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Chip(color, 28.dp)
        Spacer(Modifier.width(6.dp))
        Column {
            PixelText(name, style = PixelType.label, color = PixelColors.text)
            PixelText(hex(color), style = PixelType.label, color = PixelColors.textDim)
        }
    }
}

private fun hex(color: Color): String {
    val argb = color.toArgb()
    val alpha = (argb ushr 24) and 0xFF
    val rgb = "%06X".format(argb and 0xFFFFFF)
    return if (alpha == 0xFF) "#$rgb" else "#$rgb · ${alpha * 100 / 255}%"
}

@Composable
private fun TypeSamples(surface: PixelSurface, fill: Color) {
    CompositionLocalProvider(LocalPixelSurface provides surface) {
        Column(
            Modifier
                .fillMaxWidth()
                .pixelFrame(fill)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            PixelText("Lv.50", style = PixelType.display, color = surface.accent)
            PixelText("레벨 업!", style = PixelType.headline, color = surface.accent)
            PixelText("퀘스트 게시판 12", style = PixelType.title)
            PixelText("모닥불 7일째 +20 XP", style = PixelType.bodyBold)
            PixelText("아침 스트레칭 10분 ★★☆", style = PixelType.body)
            PixelText("일일 · 체력 · 3/5 ● ○ ■ □ ▲ ▼ ◀ ▶ ×", style = PixelType.labelBold, color = surface.contentSub)
            PixelText("다음 레벨까지 16 XP · 오후 8:00 · D-2 ※ ♪", style = PixelType.label, color = surface.contentSub)
        }
    }
}

@Composable
private fun IconCell(key: String) {
    val tint = PixelColors.stat(0)
    Column(Modifier.width(85.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Box(Modifier.background(PixelColors.panel).padding(2.dp)) { SpriteImage(key, 4.dp, tint = tint) }
            Spacer(Modifier.width(4.dp))
            Column(
                Modifier.background(PixelColors.paper).padding(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SpriteImage(key, 2.dp, tint = tint)
                SpriteImage(key, 1.dp, tint = tint)
            }
        }
        Label(key)
    }
}
