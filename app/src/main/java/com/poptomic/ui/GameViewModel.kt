package com.poptomic.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.poptomic.engine.Board
import com.poptomic.engine.Engine
import com.poptomic.engine.GameState
import com.poptomic.engine.Pos
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Screen { Setup, Game }

data class GameConfig(
    val width: Int = 6,
    val height: Int = 9,
    val names: List<String> = listOf("Karamell", "Blaubeere"),
)

/**
 * Hält den Spielzustand für die Oberfläche und spielt Kettenreaktionen Welle für Welle ab.
 * Während einer Kette sind Eingaben gesperrt.
 */
class GameViewModel : ViewModel() {

    var screen by mutableStateOf(Screen.Setup)
        private set

    var config by mutableStateOf(GameConfig())
        private set

    /** Zustand nach dem letzten abgeschlossenen Zug. */
    var state by mutableStateOf(GameState.newGame(config.width, config.height))
        private set

    /** Brett, das gerade angezeigt wird (während einer Kette ein Zwischenstand). */
    var shownBoard by mutableStateOf<Board>(state.board)
        private set

    /** Felder, die in der aktuell gezeigten Welle platzen. */
    var popping by mutableStateOf<Set<Pos>>(emptySet())
        private set

    var lastPlaced by mutableStateOf<Pos?>(null)
        private set

    var animating by mutableStateOf(false)
        private set

    /** Anzahl geplatzter Felder im letzten Zug, für die Anzeige. */
    var lastChain by mutableStateOf(0)
        private set

    private val history = ArrayDeque<GameState>()

    var canUndo by mutableStateOf(false)
        private set

    fun updateConfig(newConfig: GameConfig) {
        config = newConfig.copy(
            width = newConfig.width.coerceIn(Board.MIN_SIZE, Board.MAX_WIDTH),
            height = newConfig.height.coerceIn(Board.MIN_SIZE, Board.MAX_HEIGHT),
        )
    }

    fun startGame() {
        reset()
        screen = Screen.Game
    }

    fun rematch() = reset()

    fun backToSetup() {
        if (animating) return
        screen = Screen.Setup
    }

    fun playerName(player: Int): String =
        config.names.getOrNull(player)?.trim()?.takeIf { it.isNotEmpty() } ?: "Spieler ${player + 1}"

    fun tap(pos: Pos) {
        if (animating || !state.canPlace(pos)) return
        val result = Engine.play(state, pos)
        history.addLast(state)
        canUndo = true
        lastPlaced = pos
        animating = true
        viewModelScope.launch {
            shownBoard = result.afterPlace
            if (result.waves.isNotEmpty()) delay(PLACE_MS)
            result.waves.forEachIndexed { i, wave ->
                popping = wave.popped.toSet()
                delay(HIGHLIGHT_MS)
                shownBoard = wave.board
                popping = emptySet()
                delay((WAVE_MS - i * WAVE_SPEEDUP_MS).coerceAtLeast(MIN_WAVE_MS))
            }
            state = result.state
            shownBoard = result.state.board
            lastChain = result.poppedCount
            animating = false
        }
    }

    fun undo() {
        if (animating || history.isEmpty()) return
        state = history.removeLast()
        shownBoard = state.board
        lastPlaced = null
        lastChain = 0
        canUndo = history.isNotEmpty()
    }

    private fun reset() {
        state = GameState.newGame(config.width, config.height)
        shownBoard = state.board
        history.clear()
        canUndo = false
        popping = emptySet()
        lastPlaced = null
        lastChain = 0
        animating = false
    }

    private companion object {
        const val PLACE_MS = 120L
        const val HIGHLIGHT_MS = 90L
        const val WAVE_MS = 220L
        const val WAVE_SPEEDUP_MS = 15L
        const val MIN_WAVE_MS = 60L
    }
}
