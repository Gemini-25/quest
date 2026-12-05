package io.github.gemini25.questlog.designsystem.sprite

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** 문자열 격자 한 장. rows.size == height, 모든 row.length == width. '.'은 투명. */
@Immutable
class PixelSprite(val width: Int, val height: Int, val rows: List<String>) {
    /** (x, y) 칸의 글자. */
    operator fun get(x: Int, y: Int): Char = rows[y][x]
}

/** 글자 '1'(기본)과 '2'(그늘)에 들어갈 색. 능력치 색·등급 색·선택 색을 입힐 때 쓴다. */
@Immutable
data class SpriteTint(val base: Color, val shade: Color)

/** 들여쓴 여러 줄 문자열에서 스프라이트를 만든다. 크기는 단위 테스트가 격자와 대조한다. */
internal fun pixelSprite(width: Int, height: Int, art: String): PixelSprite =
    PixelSprite(width, height, art.trimIndent().lines())
