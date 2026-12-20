package com.poptomic.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import com.poptomic.engine.Board
import com.poptomic.engine.NO_OWNER
import com.poptomic.engine.Pos
import kotlin.math.min

/**
 * Zeichnet das Spielfeld. Jedes Feld zeigt seine Kapazität als blasse Mulden;
 * gefüllte Mulden sind die Punkte (Maiskörner) in der Farbe des Besitzers.
 */
@Composable
fun BoardView(
    board: Board,
    popping: Set<Pos>,
    lastPlaced: Pos?,
    currentPlayer: Int,
    enabled: Boolean,
    onTap: (Pos) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val currentEnabled by rememberUpdatedState(enabled)

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val cellPx = with(density) { min(maxWidth.toPx() / board.width, maxHeight.toPx() / board.height) }
        val boardWidth = with(density) { (cellPx * board.width).toDp() }
        val boardHeight = with(density) { (cellPx * board.height).toDp() }

        Box(
            Modifier
                .size(boardWidth, boardHeight)
                .pointerInput(board.width, board.height, cellPx) {
                    detectTapGestures { offset ->
                        if (!currentEnabled) return@detectTapGestures
                        val x = (offset.x / cellPx).toInt()
                        val y = (offset.y / cellPx).toInt()
                        if (board.contains(x, y)) currentOnTap(Pos(x, y))
                    }
                },
        ) {
            Canvas(Modifier.size(boardWidth, boardHeight)) {
                for (pos in board.positions()) {
                    drawCell(board, pos, cellPx, pos in popping, pos == lastPlaced)
                }
                // dezenter Rahmen in der Farbe des Spielers am Zug
                drawRoundRect(
                    color = PopColors.player(currentPlayer).copy(alpha = 0.6f),
                    size = size,
                    cornerRadius = CornerRadius(cellPx * 0.18f),
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
        }
    }
}

private fun DrawScope.drawCell(board: Board, pos: Pos, cellPx: Float, isPopping: Boolean, isLast: Boolean) {
    val cell = board.cell(pos)
    val capacity = board.capacity(pos)
    val gap = cellPx * 0.06f
    val topLeft = Offset(pos.x * cellPx + gap, pos.y * cellPx + gap)
    val tileSize = Size(cellPx - 2 * gap, cellPx - 2 * gap)
    val radius = CornerRadius(cellPx * 0.16f)
    val ownerColor = if (cell.owner == NO_OWNER) null else PopColors.player(cell.owner)

    val fill = when {
        isPopping -> Color(0xFFFFF3B0)
        ownerColor != null -> ownerColor.copy(alpha = 0.16f).compositeOver(PopColors.Pan)
        else -> PopColors.Pan
    }
    drawRoundRect(fill, topLeft, tileSize, radius)
    drawRoundRect(
        color = if (isPopping) Color(0xFFFFC107) else PopColors.PanBorder,
        topLeft = topLeft,
        size = tileSize,
        cornerRadius = radius,
        style = Stroke(width = if (isPopping || isLast) cellPx * 0.06f else cellPx * 0.025f),
    )

    val slots = SLOT_LAYOUTS[capacity] ?: SLOT_LAYOUTS.getValue(4)
    val dotRadius = cellPx * 0.12f
    slots.forEachIndexed { i, (fx, fy) ->
        val center = Offset(topLeft.x + fx * tileSize.width, topLeft.y + fy * tileSize.height)
        if (i < cell.count && ownerColor != null) {
            drawCircle(ownerColor, dotRadius, center)
            drawCircle(Color.White.copy(alpha = 0.35f), dotRadius * 0.4f, center + Offset(-dotRadius * 0.3f, -dotRadius * 0.3f))
        } else {
            drawCircle(PopColors.PanBorder.copy(alpha = 0.55f), dotRadius * 0.55f, center)
        }
    }
}

/** Lage der Mulden im Feld, als Anteil der Feldgröße, je nach Kapazität. */
private val SLOT_LAYOUTS: Map<Int, List<Pair<Float, Float>>> = mapOf(
    2 to listOf(0.32f to 0.32f, 0.68f to 0.68f),
    3 to listOf(0.5f to 0.28f, 0.28f to 0.7f, 0.72f to 0.7f),
    4 to listOf(0.3f to 0.3f, 0.7f to 0.3f, 0.3f to 0.7f, 0.7f to 0.7f),
)
