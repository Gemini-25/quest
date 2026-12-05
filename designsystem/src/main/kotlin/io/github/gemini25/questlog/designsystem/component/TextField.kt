package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.pixelFrame

/**
 * 한 줄(또는 여러 줄) 입력 칸(7.3절). 최소 높이 48dp이고 여러 줄이거나 글자가 크면 늘어난다.
 * `outline` 1d + 안쪽 선 1d(평소 `textDim`, 포커스 `gold`, 오류 `redSoft`) + 면 `bg`, 글자 `body` `text`.
 *
 * @param maxLength 코드 포인트 수. 넘는 입력은 받지 않는다(붙여 넣은 글은 앞에서부터 잘라 받는다).
 * @param error 있으면 칸 아래 4dp에 `label` `redSoft`로 보이고 안쪽 선이 `redSoft`가 된다.
 * @param showCounter 칸 오른쪽 아래 밖에 `{길이}/{maxLength}`(`label` `textDim`).
 */
@Composable
fun PixelTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    maxLength: Int = Int.MAX_VALUE,
    singleLine: Boolean = true,
    minLines: Int = 1,
    error: String? = null,
    showCounter: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val line = when {
        error != null -> PixelColors.redSoft
        focused -> PixelColors.gold
        else -> PixelColors.textDim
    }
    val textStyle = PixelType.body.merge(TextStyle(color = PixelColors.text))
    Column(modifier) {
        // 스펙의 문자열 값 + KeyboardActions API에 그대로 맞는 오버로드라 이것을 쓴다.
        @Suppress("DEPRECATION")
        BasicTextField(
            value = value,
            onValueChange = { next ->
                val accepted = clampCodePoints(next, maxLength)
                if (accepted != value) onValueChange(accepted)
            },
            modifier = Modifier
                .fillMaxWidth()
                .semantics { if (error != null) error(error) },
            textStyle = textStyle,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines,
            maxLines = if (singleLine) 1 else Int.MAX_VALUE,
            interactionSource = interaction,
            cursorBrush = SolidColor(PixelColors.gold),
            decorationBox = { inner ->
                Box(
                    Modifier
                        .pixelFrame(fill = PixelColors.bg, innerLine = line)
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        PixelText(placeholder, style = PixelType.body, color = PixelColors.textDim, maxLines = 1)
                    }
                    inner()
                }
            },
        )
        if (error != null || showCounter) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                PixelText(
                    error.orEmpty(),
                    modifier = Modifier.weight(1f),
                    style = PixelType.label,
                    color = PixelColors.redSoft,
                )
                if (showCounter) {
                    Spacer(Modifier.width(8.dp))
                    PixelText(
                        "${value.codePointCount(0, value.length)}/$maxLength",
                        style = PixelType.label,
                        color = PixelColors.textDim,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** [text]를 앞에서부터 [max]개 코드 포인트까지만 남긴다. */
internal fun clampCodePoints(text: String, max: Int): String {
    if (max == Int.MAX_VALUE || text.codePointCount(0, text.length) <= max) return text
    return text.substring(0, text.offsetByCodePoints(0, max))
}
