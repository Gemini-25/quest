package io.github.gemini25.questlog.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.gemini25.questlog.designsystem.theme.PixelColors
import io.github.gemini25.questlog.designsystem.theme.PixelType
import io.github.gemini25.questlog.designsystem.theme.uiDotPx

/** 여정 길 한 단계의 상태. */
enum class StepNodeState {
    /** 미완료: 빈 도장 칸, 누르면 완료. */
    TODO,

    /** 오늘 완료: 초록 도장 + 취소선, 누르면 취소. */
    DONE_TODAY,

    /** 이전 날 완료: 잠긴 도장, 누를 수 없다. */
    LOCKED,
}

/**
 * 여정 길의 단계 하나.
 *
 * @property note 줄 오른쪽 끝의 짧은 글(`오늘`, `11/30`).
 */
@Immutable
data class StepNode(val title: String, val state: StepNodeState, val note: String? = null)

private val RowMinHeight = 48.dp
private val StampSize = 28.dp
private val Gap = 8.dp

/**
 * 메인 퀘스트의 여정 길(7.4절). 줄마다 도장 칸 28dp + 8dp + 제목(`body`) + 오른쪽 끝 [StepNode.note](`label` `inkSub`)이고
 * 줄 최소 높이는 48dp다. 도장 칸의 세로 중심을 세로 점선(2dp `inkSub`, 4dp 긋고 4dp 비움)이 잇는다.
 *
 * 줄마다 접근성 포커스 하나이고 완료 여부를 체크 상태로 알린다(`toggleable(role = Role.Checkbox)`, 색만으로
 * 상태를 전하지 않는다). [StepNodeState.TODO]·[StepNodeState.DONE_TODAY] 줄은 전체가 터치 영역이고,
 * [StepNodeState.LOCKED] 줄은 체크된 채 비활성이다.
 *
 * @param markerIndex 이 줄의 오른쪽 끝(note 앞)에 [marker](아바타 24dp)를 세운다. 값이 바뀌면 세로 거리를
 *   4등분해 1틱에 한 계단씩 옮겨 간다(8.6절).
 */
@Composable
fun StepPath(
    steps: List<StepNode>,
    onStepClick: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    markerIndex: Int? = null,
    marker: @Composable () -> Unit = {},
) {
    val move = rememberOneShotFrame(
        key = markerIndex,
        lastTick = MARKER_STEPS,
        shouldPlay = { previous, current -> previous != null && current != null },
    )
    val moveFrom = move.previousKey as? Int

    val rows: @Composable () -> Unit = {
        steps.forEachIndexed { index, step ->
            Box(
                Modifier
                    .semantics { contentDescription = listOfNotNull(step.title, step.note).joinToString(", ") }
                    .toggleable(
                        value = step.state != StepNodeState.TODO,
                        enabled = step.state != StepNodeState.LOCKED,
                        role = Role.Checkbox,
                        interactionSource = null,
                        indication = null,
                        onValueChange = { onStepClick(index) },
                    ),
            )
        }
    }
    // 점선은 첫 줄과 마지막 줄의 도장 중심 사이에 놓이는 자식이 자기 안에 그린다.
    val spine: @Composable () -> Unit = {
        Spacer(
            Modifier.drawBehind {
                val dot = uiDotPx().toFloat()
                var y = 0f
                while (y < size.height) {
                    drawRect(PixelColors.inkSub, Offset(0f, y), Size(dot, minOf(2 * dot, size.height - y)))
                    y += 4 * dot
                }
            },
        )
    }
    val stamps: @Composable () -> Unit = {
        steps.forEach { step ->
            StampBox(
                when (step.state) {
                    StepNodeState.TODO -> StampState.EMPTY
                    StepNodeState.DONE_TODAY -> StampState.STAMPED
                    StepNodeState.LOCKED -> StampState.LOCKED
                },
            )
        }
    }
    val titles: @Composable () -> Unit = {
        steps.forEach { step ->
            PixelText(
                step.title,
                modifier = Modifier.clearAndSetSemantics {},
                style = PixelType.body,
                color = if (step.state == StepNodeState.TODO) PixelColors.ink else PixelColors.inkSub,
                strikethrough = step.state == StepNodeState.DONE_TODAY,
            )
        }
    }
    val notes: @Composable () -> Unit = {
        steps.forEach { step ->
            PixelText(
                step.note.orEmpty(),
                modifier = Modifier.clearAndSetSemantics {},
                style = PixelType.label,
                color = PixelColors.inkSub,
                maxLines = 1,
            )
        }
    }
    val markerSlot: @Composable () -> Unit = { if (markerIndex != null) marker() }

    Layout(
        contents = listOf(rows, spine, stamps, titles, notes, markerSlot),
        modifier = modifier,
    ) { measurables, constraints ->
        val (rowMs, spineMs, stampMs, titleMs, noteMs) = measurables
        val markerMs = measurables[5]
        val width = constraints.maxWidth
        val dot = uiDotPx()
        val gap = Gap.roundToPx()
        val stampPx = StampSize.roundToPx()
        val notePlaceables = noteMs.map { it.measure(Constraints()) }
        val noteWidth = notePlaceables.maxOfOrNull { it.width } ?: 0
        val markerPlaceable = markerMs.firstOrNull()?.measure(Constraints())
        val markerWidth = markerPlaceable?.width ?: 0
        // 제목은 그 줄에 있는 것(날짜, 표식)의 자리만 비운다. 날짜 열은 줄 사이에 맞춰 가장 넓은 날짜 폭이고,
        // 표식은 그 열 앞에 서므로 표식 줄은 날짜가 없어도 날짜 열까지 비운다.
        val noteColumn = if (noteWidth > 0) noteWidth + gap else 0
        val titlePlaceables = titleMs.mapIndexed { i, m ->
            val reserve = when {
                markerPlaceable != null && i == markerIndex -> noteColumn + markerWidth + gap
                notePlaceables[i].width > 0 -> noteColumn
                else -> 0
            }
            m.measure(Constraints(maxWidth = (width - stampPx - gap - reserve).coerceAtLeast(0)))
        }
        val stampPlaceables = stampMs.map { it.measure(Constraints()) }
        val minRow = RowMinHeight.roundToPx()
        val heights = IntArray(steps.size) { i ->
            maxOf(minRow, titlePlaceables[i].height, notePlaceables[i].height)
        }
        val tops = IntArray(steps.size)
        var y = 0
        for (i in steps.indices) {
            tops[i] = y
            y += heights[i]
        }
        val rowPlaceables = rowMs.mapIndexed { i, m -> m.measure(Constraints.fixed(width, heights[i])) }
        val centers = IntArray(steps.size) { tops[it] + heights[it] / 2 }
        val spineTop = centers.firstOrNull() ?: 0
        val spineHeight = ((centers.lastOrNull() ?: 0) - spineTop).coerceAtLeast(0)
        val spinePlaceable = spineMs.first().measure(Constraints.fixed(dot, spineHeight))
        layout(width, y) {
            for (i in steps.indices) rowPlaceables[i].place(0, tops[i])
            // 도장 칸 가운데의 도트 열(2dp 격자).
            spinePlaceable.place(stampPx / 2 / dot * dot, spineTop)
            for (i in steps.indices) {
                val top = tops[i]
                val h = heights[i]
                stampPlaceables[i].place(0, top + (h - stampPlaceables[i].height) / 2)
                titlePlaceables[i].place(stampPx + gap, top + (h - titlePlaceables[i].height) / 2)
                val note = notePlaceables[i]
                note.place(width - note.width, top + (h - note.height) / 2)
            }
            if (markerPlaceable != null && markerIndex != null && markerIndex in steps.indices) {
                val targetY = centers[markerIndex]
                val startY = if (moveFrom != null && moveFrom in steps.indices) centers[moveFrom] else targetY
                val step = move.tick.coerceIn(0, MARKER_STEPS)
                val centerY = startY + ((targetY - startY) * step / MARKER_STEPS) / dot * dot
                val x = width - noteColumn - markerWidth
                markerPlaceable.place(x, centerY - markerPlaceable.height / 2)
            }
        }
    }
}

private const val MARKER_STEPS = 4
