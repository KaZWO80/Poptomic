package com.poptomic.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poptomic.engine.Board
import com.poptomic.engine.GameState
import com.poptomic.engine.PLAYER_COUNT
import com.poptomic.engine.Pos
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlin.math.roundToInt
import kotlin.random.Random

/** Verbindet den Spielbildschirm mit dem ViewModel. */
@Composable
fun GameScreen(vm: GameViewModel, modifier: Modifier = Modifier, contentPadding: PaddingValues = PaddingValues(0.dp)) {
    BackHandler { vm.backToSetup() }
    GameContent(
        state = vm.state,
        board = vm.shownBoard,
        names = List(PLAYER_COUNT) { vm.playerName(it) },
        popsByPlayer = vm.popsByPlayer,
        popping = vm.popping,
        lastPlaced = vm.lastPlaced,
        animating = vm.animating,
        lastChain = vm.lastChain,
        canUndo = vm.canUndo,
        gameId = vm.gameId,
        popEvents = vm.popEvents,
        onTap = vm::tap,
        onUndo = vm::undo,
        onMenu = vm::backToSetup,
        onRematch = vm::rematch,
        modifier = modifier,
        contentPadding = contentPadding,
    )
}

/**
 * Spielbildschirm im Kino-Stil. Für jedes platzende Feld poppt an dessen Stelle ein Popcorn
 * mit Rand in der Spielerfarbe auf, fällt herunter und sammelt sich hinter dem Spielfeld.
 */
@Composable
fun GameContent(
    state: GameState,
    board: Board,
    names: List<String>,
    popsByPlayer: List<Int>,
    popping: Set<Pos>,
    lastPlaced: Pos?,
    animating: Boolean,
    lastChain: Int,
    canUndo: Boolean,
    gameId: Int,
    popEvents: Flow<PopEvent>,
    onTap: (Pos) -> Unit,
    onUndo: () -> Unit,
    onMenu: () -> Unit,
    onRematch: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    prefillKernels: Int = 0,
    animateEnd: Boolean = true,
) {
    val field = remember(gameId) { PopcornField(if (prefillKernels > 0) Random(5) else Random.Default) }
    val prefillDone = remember(gameId) { BooleanArray(1) }
    // [0], [1] = linke obere Ecke des Bretts relativ zu diesem Bildschirm, [2] = Feldgröße in px
    val geometry = remember { FloatArray(3) }
    val rootOrigin = remember { FloatArray(2) }
    var time by remember { mutableFloatStateOf(0f) }
    var frame by remember { mutableIntStateOf(0) }

    LaunchedEffect(field) {
        var last = -1L
        while (true) {
            withFrameNanos { now ->
                if (last >= 0) {
                    val dt = (now - last) / 1_000_000_000f
                    time += dt
                    field.step(dt)
                }
                last = now
                frame++
            }
        }
    }

    LaunchedEffect(field, popEvents) {
        popEvents.collect { event ->
            val cellPx = geometry[2]
            if (cellPx <= 0f) return@collect
            val color = PopColors.player(event.player)
            val cells = if (event.cells.size > MAX_KERNELS_PER_WAVE) {
                event.cells.shuffled().take(MAX_KERNELS_PER_WAVE)
            } else {
                event.cells
            }
            for (c in cells) {
                field.spawn(
                    Offset(geometry[0] + (c.x + 0.5f) * cellPx, geometry[1] + (c.y + 0.5f) * cellPx),
                    outline = color,
                )
            }
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .onGloballyPositioned {
                val p = it.positionInRoot()
                rootOrigin[0] = p.x
                rootOrigin[1] = p.y
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (frame < 0) return@Canvas // liest den Frame-Zähler, damit jedes Bild neu gezeichnet wird
            field.resize(size.width, size.height, density)
            if (prefillKernels > 0 && !prefillDone[0]) {
                field.prefill(prefillKernels, List(PLAYER_COUNT) { PopColors.player(it) })
                prefillDone[0] = true
            }
            drawCurtain()
            drawGoldenSwirls(time)
            with(field) { drawField() }
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (player in 0 until PLAYER_COUNT) {
                    PlayerBadge(
                        name = names[player],
                        color = PopColors.player(player),
                        cells = board.cellsOf(player),
                        pops = popsByPlayer[player],
                        active = !state.isOver && state.currentPlayer == player,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            val status = when {
                animating -> "Popp, popp, popp …"
                state.isOver -> "${names[state.winner!!]} hat gewonnen!"
                lastChain > 1 -> "Kettenreaktion: $lastChain Felder geplatzt! ${names[state.currentPlayer]} ist dran."
                else -> "${names[state.currentPlayer]} ist dran."
            }
            Surface(
                color = Color.Black.copy(alpha = 0.35f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, CinemaColors.Gold.copy(alpha = 0.5f)),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(
                    status,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }

            BoardView(
                board = board,
                popping = popping,
                lastPlaced = lastPlaced,
                currentPlayer = state.currentPlayer,
                enabled = !animating && !state.isOver,
                onTap = onTap,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                onPlaced = { topLeft, cellPx ->
                    geometry[0] = topLeft.x - rootOrigin[0]
                    geometry[1] = topLeft.y - rootOrigin[1]
                    geometry[2] = cellPx
                },
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                CinemaButton("Rückgängig", onUndo, enabled = canUndo && !animating, modifier = Modifier.weight(1f))
                CinemaButton("Menü", onMenu, enabled = !animating, modifier = Modifier.weight(1f))
            }
        }

        val winner = state.winner
        if (winner != null && !animating) {
            GameOverOverlay(
                names = names,
                pops = popsByPlayer,
                winner = winner,
                onRematch = onRematch,
                onMenu = onMenu,
                animate = animateEnd,
                contentPadding = contentPadding,
            )
        }
    }
}

private const val MAX_KERNELS_PER_WAVE = 24

@Composable
private fun CinemaButton(text: String, onClick: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(50),
        border = BorderStroke(2.dp, if (enabled) CinemaColors.Gold else CinemaColors.Gold.copy(alpha = 0.3f)),
        colors = ButtonDefaults.buttonColors(
            containerColor = CinemaColors.CurtainDark.copy(alpha = 0.85f),
            contentColor = CinemaColors.GoldLight,
            disabledContainerColor = Color.Black.copy(alpha = 0.25f),
            disabledContentColor = CinemaColors.GoldLight.copy(alpha = 0.35f),
        ),
    ) { Text(text, fontWeight = FontWeight.SemiBold) }
}

/** Kleines Popcorn mit Rand in Spielerfarbe, als Symbol. */
@Composable
private fun KernelIcon(color: Color, modifier: Modifier = Modifier) {
    val shape = remember { KernelShape(11) }
    Canvas(modifier.size(26.dp)) {
        drawKernel(center, size.minDimension * 0.42f, shape, rotation = 20f, outline = color)
    }
}

@Composable
private fun PlayerBadge(name: String, color: Color, cells: Int, pops: Int, active: Boolean, modifier: Modifier = Modifier) {
    Surface(
        color = PopColors.Cream.copy(alpha = if (active) 0.95f else 0.75f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (active) 3.dp else 1.dp, if (active) color else CinemaColors.Gold.copy(alpha = 0.6f)),
        shadowElevation = if (active) 8.dp else 0.dp,
        modifier = modifier,
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            KernelIcon(color)
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    color = color,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "$cells Felder · $pops Popcorn",
                    style = MaterialTheme.typography.bodySmall,
                    color = PopColors.Ink.copy(alpha = 0.75f),
                    maxLines = 1,
                )
            }
        }
    }
}

/** Spielende: Für jeden Spieler eine Tüte mit der Anzahl seiner Popcorn. */
@Composable
private fun GameOverOverlay(
    names: List<String>,
    pops: List<Int>,
    winner: Int,
    onRematch: () -> Unit,
    onMenu: () -> Unit,
    animate: Boolean,
    contentPadding: PaddingValues,
) {
    val progress = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animate) progress.animateTo(1f, tween(1400, easing = FastOutSlowInEasing))
    }
    val p = progress.value
    val density = LocalDensity.current

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f * (0.3f + 0.7f * p)))
            .pointerBlocker()
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(20.dp),
        ) {
            val outline = with(density) { 7.dp.toPx() }
            val titleStyle = TextStyle(fontFamily = FontFamily.Cursive, fontWeight = FontWeight.Bold, fontSize = 48.sp)
            Box(contentAlignment = Alignment.Center) {
                Text(
                    names[winner],
                    style = titleStyle.copy(
                        drawStyle = Stroke(width = outline, join = StrokeJoin.Round),
                        shadow = Shadow(Color.Black.copy(alpha = 0.5f), Offset(0f, outline * 0.6f), outline),
                    ),
                    color = PopColors.player(winner),
                    maxLines = 1,
                )
                Text(names[winner], style = titleStyle, color = Color.White, maxLines = 1)
            }
            Text("gewinnt!", color = CinemaColors.GoldLight, fontSize = 26.sp, fontWeight = FontWeight.Bold)

            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.offset(y = 320.dp * (1f - p)),
            ) {
                for (player in 0 until PLAYER_COUNT) {
                    BucketWithCount(
                        name = names[player],
                        color = PopColors.player(player),
                        count = (pops[player] * p).roundToInt(),
                        seed = 30 + player,
                        isWinner = player == winner,
                    )
                }
            }

            Button(
                onClick = onRematch,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(50),
                border = BorderStroke(3.dp, CinemaColors.Gold),
                colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.StripeRed, contentColor = Color.White),
            ) { Text("Revanche!", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            CinemaButton("Zum Menü", onMenu, enabled = true, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun BucketWithCount(name: String, color: Color, count: Int, seed: Int, isWinner: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.scale(if (isWinner) 1.08f else 0.92f),
    ) {
        Box(Modifier.width(140.dp).height(190.dp), contentAlignment = Alignment.BottomCenter) {
            Canvas(Modifier.fillMaxSize()) {
                if (isWinner) {
                    drawCircle(
                        Brush.radialGradient(
                            listOf(CinemaColors.Glow.copy(alpha = 0.45f), Color.Transparent),
                            center = Offset(size.width / 2f, size.height * 0.45f),
                            radius = size.width * 0.75f,
                        ),
                        size.width * 0.75f,
                        Offset(size.width / 2f, size.height * 0.45f),
                    )
                }
                drawBucket(
                    bottom = Offset(size.width / 2f, size.height),
                    width = size.width * 0.8f,
                    height = size.height * 0.62f,
                    tilt = 0f,
                    seed = seed,
                    outline = color,
                    kernels = 18,
                )
            }
            // Anzahl auf der Tüte
            Surface(
                shape = CircleShape,
                color = PopColors.Cream,
                border = BorderStroke(3.dp, color),
                shadowElevation = 6.dp,
                modifier = Modifier.padding(bottom = 30.dp).size(72.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Text("$count", fontSize = 26.sp, fontWeight = FontWeight.Black, color = color, maxLines = 1)
                    Text("Popcorn", fontSize = 10.sp, color = PopColors.Ink.copy(alpha = 0.7f))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            name,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .background(color, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 4.dp),
        )
    }
}

/** Fängt alle Tipps ab, damit das Spielfeld unter dem Spielende-Bild nicht reagiert. */
private fun Modifier.pointerBlocker(): Modifier = pointerInput(Unit) { detectTapGestures { } }

/** Für Vorschaubilder ohne ViewModel. */
internal val NoPopEvents: Flow<PopEvent> = emptyFlow()
