package io.github.gemini25.questlog.designsystem.sprite

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import io.github.gemini25.questlog.designsystem.theme.PixelColors

/** 그림 전용 색. 스프라이트 안에서만 쓴다(UI 면·글자에 쓰지 않는다). */
internal object ArtColors {
    val blue = Color(0xFF4FA3F0)
    val blueShade = Color(0xFF3975AD)
    val nightSky = Color(0xFF3C4E8C)
    val nightSkyShade = Color(0xFF2D3A69)
    val silver = Color(0xFFC9CED8)
    val silverShade = Color(0xFF979AA2)
    val bronze = Color(0xFFC47A3D)
    val bronzeShade = Color(0xFF8A4F24)
}

/** 4.2절의 고정 글자표. `1`·`2`·`h`·`H`·`f`·`F`는 [SpritePalette]가 정한다. */
internal val FixedSpriteColors: Map<Char, Color> = mapOf(
    'K' to PixelColors.outline,
    'D' to PixelColors.bg,
    'M' to PixelColors.panel,
    'G' to PixelColors.panelHi,
    'g' to PixelColors.panelLine,
    'w' to PixelColors.textSub,
    'W' to PixelColors.text,
    'P' to PixelColors.paper,
    'q' to PixelColors.paperShade,
    'p' to PixelColors.paperDone,
    'I' to PixelColors.ink,
    'i' to PixelColors.inkSub,
    'N' to PixelColors.wood,
    'n' to PixelColors.woodHi,
    'm' to PixelColors.woodLo,
    'a' to PixelColors.woodNail,
    'Y' to PixelColors.gold,
    'y' to PixelColors.goldShade,
    'u' to PixelColors.goldDeep,
    'O' to PixelColors.ember,
    'o' to PixelColors.emberDeep,
    'R' to PixelColors.red,
    'r' to PixelColors.redDeep,
    'E' to PixelColors.green,
    'e' to PixelColors.greenDeep,
    'B' to ArtColors.blue,
    'b' to ArtColors.blueShade,
    'C' to PixelColors.frost,
    'c' to PixelColors.frostDeep,
    'V' to ArtColors.nightSky,
    'v' to ArtColors.nightSkyShade,
    'S' to ArtColors.silver,
    's' to ArtColors.silverShade,
    'Z' to ArtColors.bronze,
    'z' to ArtColors.bronzeShade,
)

/**
 * 글자 → 색을 정하는 값. 같은 값이면 같은 비트맵 캐시를 쓴다.
 *
 * @property tint `1`/`2`의 색. 없으면 `text`/`textSub`.
 * @property hair `h`/`H`의 색. 없으면 머리색 0번.
 * @property skin `f`/`F`의 색. 없으면 피부색 0번.
 * @property silhouette 있으면 투명이 아닌 모든 도트를 이 색 한 가지로 그린다.
 * @property overrides 고정 글자의 색을 바꾼다(잔불·잠긴 휘장의 팔레트 교체).
 */
@Immutable
internal data class SpritePalette(
    val tint: SpriteTint? = null,
    val hair: SpriteTint? = null,
    val skin: SpriteTint? = null,
    val silhouette: Color? = null,
    val overrides: Map<Char, Color> = emptyMap(),
) {
    /** [c]의 색. 투명이면 null. */
    fun colorOf(c: Char): Color? {
        if (c == '.') return null
        silhouette?.let { return it }
        overrides[c]?.let { return it }
        return when (c) {
            '1' -> tint?.base ?: PixelColors.text
            '2' -> tint?.shade ?: PixelColors.textSub
            'h' -> (hair ?: PixelColors.hair(0)).base
            'H' -> (hair ?: PixelColors.hair(0)).shade
            'f' -> (skin ?: PixelColors.skin(0)).base
            'F' -> (skin ?: PixelColors.skin(0)).shade
            else -> FixedSpriteColors[c] ?: error("스프라이트 글자표에 없는 글자: '$c'")
        }
    }
}

private val bitmapCache = object : LruCache<Pair<PixelSprite, SpritePalette>, ImageBitmap>(512) {
    override fun create(key: Pair<PixelSprite, SpritePalette>): ImageBitmap =
        renderBitmap(key.first, key.second)
}

/** 격자 크기 그대로(1도트 = 1px)의 비트맵. (스프라이트, 팔레트)마다 한 번만 만든다. */
internal fun PixelSprite.toImageBitmap(palette: SpritePalette): ImageBitmap =
    bitmapCache.get(this to palette)

private fun renderBitmap(sprite: PixelSprite, palette: SpritePalette): ImageBitmap {
    val argb = IntArray(sprite.width * sprite.height)
    val resolved = HashMap<Char, Int>()
    for (y in 0 until sprite.height) {
        val row = sprite.rows[y]
        for (x in 0 until sprite.width) {
            val c = row[x]
            argb[y * sprite.width + x] = resolved.getOrPut(c) { palette.colorOf(c)?.toArgb() ?: 0 }
        }
    }
    return Bitmap.createBitmap(argb, sprite.width, sprite.height, Bitmap.Config.ARGB_8888).asImageBitmap()
}
