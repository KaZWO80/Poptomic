package com.poptomic.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.poptomic.engine.Board
import com.poptomic.engine.NO_OWNER
import com.poptomic.engine.Pos
import kotlin.math.min

/**
 * Zeichnet das Spielfeld halbtransparent über dem Vorhang, damit der Popcorn-Haufen durchscheint.
 * Jedes Feld zeigt seine Kapazität als Mulden; gefüllte Mulden sind die Körner des Besitzers.
 *
 * @param onPlaced meldet die linke obere Ecke des Bretts (im Fenster) und die Feldgröße in Pixeln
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
    onPlaced: (topLeftInRoot: Offset, cellPx: Float) -> Unit = { _, _ -> },
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnPlaced by rememberUpdatedState(onPlaced)

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val cellPx = with(density) { min(maxWidth.toPx() / board.width, maxHeight.toPx() / board.height) }
        val boardWidth = with(density) { (cellPx * board.width).toDp() }
        val boardHeight = with(density) { (cellPx * board.height).toDp() }

        Box(
            Modifier
                .size(boardWidth, boardHeight)
                .onGloballyPositioned { currentOnPlaced(it.positionInRoot(), cellPx) }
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
                val frameRadius = CornerRadius(cellPx * 0.22f)
                // leicht abgedunkelte, durchscheinende Unterlage
                drawRoundRect(Color.Black.copy(alpha = 0.18f), cornerRadius = frameRadius)
                for (pos in board.positions()) {
                    drawCell(board, pos, cellPx, pos in popping, pos == lastPlaced)
                }
                // goldener Rahmen mit Schein in der Farbe des Spielers am Zug
                val glow = PopColors.player(currentPlayer)
                drawRoundRect(glow.copy(alpha = 0.35f), cornerRadius = frameRadius, style = Stroke(9.dp.toPx()))
                drawRoundRect(CinemaColors.Gold, cornerRadius = frameRadius, style = Stroke(2.5.dp.toPx()))
            }
        }
    }
}

private fun DrawScope.drawCell(board: Board, pos: Pos, cellPx: Float, isPopping: Boolean, isLast: Boolean) {
    val cell = board.cell(pos)
    val capacity = board.capacity(pos)
    val gap = cellPx * 0.07f
    val topLeft = Offset(pos.x * cellPx + gap, pos.y * cellPx + gap)
    val tileSize = Size(cellPx - 2 * gap, cellPx - 2 * gap)
    val radius = CornerRadius(cellPx * 0.18f)
    val ownerColor = if (cell.owner == NO_OWNER) null else PopColors.player(cell.owner)

    // halbtransparente Kachel
    val fill = when {
        isPopping -> CinemaColors.GoldLight.copy(alpha = 0.85f)
        ownerColor != null -> ownerColor.copy(alpha = 0.30f)
        else -> PopColors.Cream.copy(alpha = 0.16f)
    }
    drawRoundRect(fill, topLeft, tileSize, radius)
    // Glanz oben
    drawRoundRect(
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
            startY = topLeft.y,
            endY = topLeft.y + tileSize.height * 0.55f,
        ),
        topLeft,
        tileSize,
        radius,
    )
    val borderColor = when {
        isPopping -> CinemaColors.Glow
        isLast && ownerColor != null -> ownerColor
        ownerColor != null -> ownerColor.copy(alpha = 0.7f)
        else -> CinemaColors.GoldLight.copy(alpha = 0.45f)
    }
    drawRoundRect(
        color = borderColor,
        topLeft = topLeft,
        size = tileSize,
        cornerRadius = radius,
        style = Stroke(width = if (isPopping || isLast) cellPx * 0.06f else cellPx * 0.025f),
    )

    val slots = SLOT_LAYOUTS[capacity] ?: SLOT_LAYOUTS.getValue(4)
    val dotRadius = cellPx * 0.12f
    val almostFull = cell.count == capacity - 1 && ownerColor != null
    slots.forEachIndexed { i, (fx, fy) ->
        val center = Offset(topLeft.x + fx * tileSize.width, topLeft.y + fy * tileSize.height)
        if (i < cell.count && ownerColor != null) {
            // glänzendes Korn in Spielerfarbe
            if (almostFull) drawCircle(CinemaColors.Glow.copy(alpha = 0.35f), dotRadius * 1.5f, center)
            drawCircle(Color.Black.copy(alpha = 0.25f), dotRadius * 1.08f, center + Offset(0f, dotRadius * 0.15f))
            drawCircle(ownerColor, dotRadius, center)
            drawCircle(Color.White, dotRadius, center, style = Stroke(dotRadius * 0.18f))
            drawCircle(Color.White.copy(alpha = 0.55f), dotRadius * 0.38f, center + Offset(-dotRadius * 0.32f, -dotRadius * 0.32f))
        } else {
            drawCircle(Color.White.copy(alpha = 0.28f), dotRadius * 0.5f, center)
        }
    }
}

/** Lage der Mulden im Feld, als Anteil der Feldgröße, je nach Kapazität. */
private val SLOT_LAYOUTS: Map<Int, List<Pair<Float, Float>>> = mapOf(
    2 to listOf(0.32f to 0.32f, 0.68f to 0.68f),
    3 to listOf(0.5f to 0.28f, 0.28f to 0.7f, 0.72f to 0.7f),
    4 to listOf(0.3f to 0.3f, 0.7f to 0.3f, 0.3f to 0.7f, 0.7f to 0.7f),
)
