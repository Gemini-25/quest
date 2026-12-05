package io.github.gemini25.questlog.designsystem.sprite

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpritesTest {
    // 40-design-system.md 6.1절의 키 70개를 그대로 옮긴다.
    private val expectedKeys = listOf(
        "tab_board", "tab_quests", "tab_character", "tab_records",
        "type_daily", "type_weekly", "type_once", "type_main",
        "stat_heart", "stat_book", "stat_target", "stat_house", "stat_moon", "stat_letter", "stat_sword", "stat_shield",
        "stat_star", "stat_note", "stat_brush", "stat_coin", "stat_leaf", "stat_potion", "stat_boot", "stat_gem",
        "ach_stamp", "ach_flame", "ach_calendar", "ach_crown", "ach_sun",
        "ui_check", "ui_plus", "ui_close", "ui_pencil", "ui_trash", "ui_gear", "ui_lock", "ui_question", "ui_pin",
        "campfire_0", "campfire_1_a", "campfire_1_b", "campfire_2_a", "campfire_2_b", "campfire_3_a", "campfire_3_b",
        "campfire_4_a", "campfire_4_b", "campfire_5_a", "campfire_5_b",
        "badge_frame", "badge_shine", "badge_sparkle",
        "avatar_body",
        "avatar_s1_front", "avatar_s2_front", "avatar_s3_front", "avatar_s4_front",
        "avatar_s5_front", "avatar_s6_front", "avatar_s7_front", "avatar_s8_front",
        "avatar_s2_back", "avatar_s4_back", "avatar_s5_back", "avatar_s6_back", "avatar_s7_back", "avatar_s8_back",
        "avatar_s8_fx_a", "avatar_s8_fx_b",
        "art_empty_board",
    )

    // 4.2절의 고정 글자표('.' 포함).
    private val allowedChars = (
        ".KDMGgwWPqpIiNnmaYyuOoRrEeBbCcVvSsZz12hHfF"
        ).toSet()

    @Test
    fun keyListHasSeventyEntries() {
        assertEquals(70, expectedKeys.size)
        assertEquals(70, expectedKeys.toSet().size)
    }

    @Test
    fun registryHasExactlyTheSpecKeys() {
        val missing = expectedKeys - Sprites.keys
        val extra = Sprites.keys - expectedKeys.toSet()
        assertTrue("빠진 키: $missing", missing.isEmpty())
        assertTrue("목록에 없는 키: $extra", extra.isEmpty())
    }

    @Test
    fun rowsMatchDeclaredSize() {
        for (key in Sprites.keys) {
            val sprite = Sprites[key]!!
            assertEquals("$key 행 수", sprite.height, sprite.rows.size)
            sprite.rows.forEachIndexed { i, row ->
                assertEquals("$key ${i}행 길이", sprite.width, row.length)
            }
        }
    }

    @Test
    fun onlyPaletteCharactersAreUsed() {
        for (key in Sprites.keys) {
            Sprites[key]!!.rows.forEachIndexed { i, row ->
                val bad = row.filterNot { it in allowedChars }
                assertTrue("$key ${i}행에 글자표에 없는 글자 '$bad'", bad.isEmpty())
            }
        }
    }

    @Test
    fun gridSizePerGroup() {
        for (key in Sprites.keys) {
            val sprite = Sprites[key]!!
            val expected = when {
                key.startsWith("tab_") || key.startsWith("type_") || key.startsWith("stat_") ||
                    key.startsWith("ach_") || key.startsWith("ui_") -> 12 to 12
                key.startsWith("campfire_") || key.startsWith("badge_") -> 16 to 16
                key.startsWith("avatar_") -> 24 to 24
                key.startsWith("art_") -> 48 to 24
                else -> error("묶음을 알 수 없는 키: $key")
            }
            assertEquals("$key 격자 크기", expected, sprite.width to sprite.height)
        }
    }

    @Test
    fun iconCornersAreTransparent() {
        val icons = Sprites.keys.filter { Sprites[it]!!.width == 12 }
        assertEquals(38, icons.size)
        for (key in icons) {
            val s = Sprites[key]!!
            for ((x, y) in listOf(0 to 0, 11 to 0, 0 to 11, 11 to 11)) {
                assertEquals("$key ($x, $y)", '.', s[x, y])
            }
        }
    }

    @Test
    fun referenceGridsAreKeptVerbatim() {
        assertEquals(
            listOf(
                "............",
                "..KK....KK..",
                ".K11K..K11K.",
                "K1W111K1111K",
                "K1W11111111K",
                "K1111111112K",
                ".K11111112K.",
                "..K111112K..",
                "...K1112K...",
                "....K12K....",
                ".....KK.....",
                "............",
            ),
            Sprites["stat_heart"]!!.rows,
        )
        assertEquals("..gKKOYYYOKKg...", Sprites["campfire_3_a"]!!.rows[11])
        assertEquals("........KKKffKKK........", Sprites["avatar_body"]!!.rows[12])
        assertEquals(".......KPRRRRRrPK.......", Sprites["avatar_s1_front"]!!.rows[13])
    }

    // 4.5절의 기준 격자는 그대로 쓰므로 작화 규칙 검사에서 뺀다(stat_heart는 가운데 홈이 열려 있다).
    private val referenceIcons = setOf("stat_heart", "ui_check", "ui_lock", "type_main")

    private val icons get() = Sprites.keys.filter { Sprites[it]!!.width == 12 }

    @Test
    fun iconOutlinesAreClosed() {
        // 4.4-1: 색이 칠해진 도트는 투명 도트나 격자 끝과 맞닿지 않는다(맞닿는 쪽은 K 외곽선이어야 한다).
        for (key in icons - referenceIcons) {
            val s = Sprites[key]!!
            for (y in 0 until s.height) for (x in 0 until s.width) {
                val c = s[x, y]
                if (c == '.' || c == 'K') continue
                for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                    val nx = x + dx
                    val ny = y + dy
                    val open = nx !in 0 until s.width || ny !in 0 until s.height || s[nx, ny] == '.'
                    assertFalse("$key ($x, $y)의 '$c' 옆이 열려 있다", open)
                }
            }
        }
    }

    @Test
    fun iconsUseAtMostFourColorsBesideOutline() {
        // 4.4-3.
        for (key in icons) {
            val colors = Sprites[key]!!.rows.joinToString("").toSet() - setOf('.', 'K')
            assertTrue("$key 색 ${colors.sorted()}", colors.size <= 4)
        }
    }

    /** 뒤 → 몸 → 앞(→ 효과) 순서로 겹친 아바타 격자. */
    private fun composite(stage: Int, vararg extra: String): List<CharArray> {
        val flat = List(24) { CharArray(24) { '.' } }
        val keys = listOfNotNull("avatar_s${stage}_back".takeIf { Sprites[it] != null }, "avatar_body", "avatar_s${stage}_front") + extra
        for (key in keys) {
            val layer = Sprites[key]!!
            for (y in 0 until 24) for (x in 0 until 24) if (layer[x, y] != '.') flat[y][x] = layer[x, y]
        }
        return flat
    }

    @Test
    fun everyStageWearsTheScarfWithHangingEnd() {
        // 5.1: 목도리(12~13행 + 14~15행의 늘어진 끝)는 모든 단계의 앞 레이어에 들어간다.
        // 끝은 목 가운데(10~11열)에서 늘어진다. 3·4단계는 조끼가 10열을 덮어 한 줄만 보인다.
        for (stage in 1..8) {
            val front = Sprites["avatar_s${stage}_front"]!!
            for (y in 12..13) {
                assertTrue("${stage}단계 ${y}행 목도리", (9..14).all { front[it, y] == 'R' || front[it, y] == 'r' })
            }
            for (y in 14..15) {
                val end = (10..11).map { front[it, y] }
                assertTrue("${stage}단계 ${y}행 목도리 끝 $end", end.any { it == 'R' || it == 'r' })
            }
        }
    }

    @Test
    fun starShardsStayInTopRowsOffTheHead() {
        // 5.3 8단계: 효과 레이어는 0~2행이고, 프레임 b는 가운데 조각만 1도트 위로 옮긴다.
        val body = composite(8)
        for (key in listOf("avatar_s8_fx_a", "avatar_s8_fx_b")) {
            val fx = Sprites[key]!!
            for (y in 0 until 24) for (x in 0 until 24) {
                if (fx[x, y] == '.') continue
                assertTrue("$key ($x, $y)는 0~2행 밖", y <= 2)
                assertEquals("$key ($x, $y)가 아바타를 덮는다", '.', body[y][x])
            }
        }
        val a = Sprites["avatar_s8_fx_a"]!!
        val b = Sprites["avatar_s8_fx_b"]!!
        val center = 9..14
        for (y in 0..1) {
            assertEquals(a.rows[y + 1].substring(center), b.rows[y].substring(center))
        }
        for (y in 0..2) {
            assertEquals(a.rows[y].removeRange(center), b.rows[y].removeRange(center))
        }
    }

    @Test
    fun starryCapeShowsFiveOrSixDotsAfterLayering() {
        // 5.3 8단계: 별무늬 망토의 W·Y 점 5~6개가 몸·검·방패에 가리지 않고 보인다.
        val back = Sprites["avatar_s8_back"]!!
        val dots = (0 until 24).flatMap { y -> (0 until 24).map { x -> x to y } }
            .filter { (x, y) -> back[x, y] == 'W' || back[x, y] == 'Y' }
        assertTrue("망토 점 ${dots.size}개", dots.size in 5..6)
        val shown = composite(8)
        dots.forEach { (x, y) -> assertEquals("망토 점 ($x, $y)가 가려진다", back[x, y], shown[y][x]) }
    }

    @Test
    fun stageGearStaysInsideSpecBoxes() {
        // 5.3: 4단계 등불(y 틀 + Y/W 불빛)은 15~19행 18~21열, 5단계 어깨 보호대(S)는 12~13행 6~8열.
        val lantern = Sprites["avatar_s4_front"]!!
        for (y in 0 until 24) for (x in 16 until 24) {
            if (lantern[x, y] in "yYW") assertTrue("4단계 등불 ($x, $y)", y in 15..19 && x in 18..21)
        }
        val guard = Sprites["avatar_s5_front"]!!
        for (y in 0 until 24) for (x in 0 until 9) {
            if (guard[x, y] in "Ss") assertTrue("5단계 어깨 보호대 ($x, $y)", y in 12..13 && x in 6..8)
        }
    }

    @Test
    fun unknownKeyIsNull() {
        assertEquals(null, Sprites["nope"])
    }
}
