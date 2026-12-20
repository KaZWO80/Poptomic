package com.poptomic.ui

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.poptomic.engine.Engine
import com.poptomic.engine.GameState
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

/** Vorschaubilder des Spielbildschirms (./gradlew recordPaparazziDebug). */
class GameScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private fun playRandom(moves: Int, seed: Int): Pair<GameState, List<Int>> {
        val rnd = Random(seed)
        var s = GameState.newGame(6, 9)
        val pops = mutableListOf(0, 0)
        repeat(moves) {
            if (s.isOver) return s to pops
            val legal = Engine.legalMoves(s)
            val r = Engine.play(s, legal[rnd.nextInt(legal.size)])
            pops[r.player] += r.poppedCount
            s = r.state
        }
        return s to pops
    }

    @Test
    fun gameInProgress() {
        val (state, pops) = playRandom(moves = 40, seed = 4)
        paparazzi.snapshot {
            PoptomicTheme {
                GameContent(
                    state = state,
                    board = state.board,
                    names = listOf("Karamell", "Blaubeere"),
                    popsByPlayer = pops,
                    popping = emptySet(),
                    lastPlaced = null,
                    animating = false,
                    lastChain = 0,
                    canUndo = true,
                    gameId = 1,
                    popEvents = NoPopEvents,
                    onTap = {},
                    onUndo = {},
                    onMenu = {},
                    onRematch = {},
                    prefillKernels = 140,
                )
            }
        }
    }

    @Test
    fun gameOver() {
        val (state, pops) = playRandom(moves = 10_000, seed = 9)
        paparazzi.snapshot {
            PoptomicTheme {
                GameContent(
                    state = state,
                    board = state.board,
                    names = listOf("Karamell", "Blaubeere"),
                    popsByPlayer = pops,
                    popping = emptySet(),
                    lastPlaced = null,
                    animating = false,
                    lastChain = 0,
                    canUndo = true,
                    gameId = 1,
                    popEvents = NoPopEvents,
                    onTap = {},
                    onUndo = {},
                    onMenu = {},
                    onRematch = {},
                    prefillKernels = 200,
                    animateEnd = false,
                )
            }
        }
    }
}
