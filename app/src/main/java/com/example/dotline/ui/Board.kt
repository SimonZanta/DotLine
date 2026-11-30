package com.example.dotline.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.dotline.game.Progress

@Composable
fun Board(
    progress: Progress,
    pathColor: Color,
    onPress: (Int) -> Unit,
    onDrag: (Int) -> Unit,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
) {
    val level = progress.level
    val n = level.size
    val textMeasurer = rememberTextMeasurer()
    val currentOnPress by rememberUpdatedState(onPress)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val shape = RoundedCornerShape(if (interactive) 28.dp else 12.dp)
    val canvasModifier = if (!interactive) {
        Modifier.fillMaxSize()
    } else {
        Modifier
            .fillMaxSize()
            .testTag("board")
            .semantics { contentDescription = "$n×$n board" }
            .pointerInput(level) {
                fun cellAt(offset: Offset): Int? {
                    val cellSize = size.width.toFloat() / n
                    val col = (offset.x / cellSize).toInt()
                    val row = (offset.y / cellSize).toInt()
                    if (offset.x < 0 || offset.y < 0 || col >= n || row >= n) return null
                    return row * n + col
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    cellAt(down.position)?.let { currentOnPress(it) }
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        cellAt(change.position)?.let { currentOnDrag(it) }
                        change.consume()
                    }
                }
            }
    }

    Box(
        modifier
            .aspectRatio(1f)
            .shadow(if (interactive) 18.dp else 0.dp, shape, ambientColor = Palette.Shadow, spotColor = Palette.Shadow)
            .clip(shape)
            .background(Palette.Surface)
            .padding(if (interactive) 10.dp else 4.dp)
    ) {
        Canvas(canvasModifier) {
            val cell = size.width / n
            fun center(index: Int) = Offset((index % n + 0.5f) * cell, (index / n + 0.5f) * cell)

            val inset = cell * 0.06f
            for (index in progress.path) {
                drawRoundRect(
                    color = pathColor.copy(alpha = 0.2f),
                    topLeft = Offset((index % n) * cell + inset, (index / n) * cell + inset),
                    size = Size(cell - 2 * inset, cell - 2 * inset),
                    cornerRadius = CornerRadius(cell * 0.22f),
                )
            }

            for (i in 1 until n) {
                drawLine(Palette.GridLine, Offset(i * cell, cell * 0.12f), Offset(i * cell, size.height - cell * 0.12f), 1.5.dp.toPx())
                drawLine(Palette.GridLine, Offset(cell * 0.12f, i * cell), Offset(size.width - cell * 0.12f, i * cell), 1.5.dp.toPx())
            }

            for ((a, b) in level.walls) {
                if (b - a == 1) {
                    val x = (a % n + 1) * cell
                    val y = (a / n) * cell
                    drawLine(Palette.Ink, Offset(x, y), Offset(x, y + cell), cell * 0.1f, StrokeCap.Round)
                } else {
                    val x = (a % n) * cell
                    val y = (a / n + 1) * cell
                    drawLine(Palette.Ink, Offset(x, y), Offset(x + cell, y), cell * 0.1f, StrokeCap.Round)
                }
            }

            if (progress.path.isNotEmpty()) {
                val line = Path()
                val first = center(progress.path.first())
                line.moveTo(first.x, first.y)
                for (index in progress.path.drop(1)) {
                    val point = center(index)
                    line.lineTo(point.x, point.y)
                }
                drawPath(line, pathColor, style = Stroke(cell * 0.36f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(pathColor, cell * 0.24f, center(progress.path.last()))
            }

            for ((index, number) in level.numbers) {
                val point = center(index)
                drawCircle(Palette.Ink, cell * 0.3f, point)
                val text = textMeasurer.measure(
                    number.toString(),
                    TextStyle(color = Color.White, fontSize = (cell * 0.28f).toSp(), fontWeight = FontWeight.Bold),
                )
                drawText(text, topLeft = Offset(point.x - text.size.width / 2f, point.y - text.size.height / 2f))
            }
        }
    }
}
