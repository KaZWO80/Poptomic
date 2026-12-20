package com.poptomic.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.poptomic.engine.Board
import com.poptomic.engine.Engine
import com.poptomic.engine.GameState
import com.poptomic.engine.Pos
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class Screen { Setup, Game }

/** Diese Felder von [player] platzen gerade: für jedes erscheint ein Popcorn. */
data class PopEvent(val player: Int, val cells: List<Pos>)

data class GameConfig(
    val width: Int = 6,
    val height: Int = 9,
    val names: List<String> = listOf("Karamell", "Blaubeere"),
)

/**
 * Hält den Spielzustand für die Oberfläche und spielt Kettenreaktionen Welle für Welle ab.
 * Während einer Kette sind Eingaben gesperrt.
 */
class GameViewModel(app: Application) : AndroidViewModel(app) {

    val popPlayer = PopPlayer(app)

    var soundOn by mutableStateOf(true)
        private set

    fun toggleSound() {
        soundOn = !soundOn
        popPlayer.enabled = soundOn
    }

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

    /** Wie viele Felder jeder Spieler in dieser Partie zum Platzen gebracht hat (= Popcorn in seiner Tüte). */
    var popsByPlayer by mutableStateOf(listOf(0, 0))
        private set

    /** Zählt hoch bei jeder neuen Partie, damit der Popcorn-Haufen neu beginnt. */
    var gameId by mutableStateOf(0)
        private set

    private val _popEvents = MutableSharedFlow<PopEvent>(extraBufferCapacity = 64)
    val popEvents: SharedFlow<PopEvent> = _popEvents

    private data class Snapshot(val state: GameState, val pops: List<Int>)

    private val history = ArrayDeque<Snapshot>()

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
        history.addLast(Snapshot(state, popsByPlayer))
        canUndo = true
        lastPlaced = pos
        animating = true
        viewModelScope.launch {
            shownBoard = result.afterPlace
            if (result.waves.isNotEmpty()) delay(PLACE_MS)
            result.waves.forEachIndexed { i, wave ->
                popping = wave.popped.toSet()
                playPops(wave.popped, result.afterPlace.width, waveIndex = i)
                _popEvents.tryEmit(PopEvent(result.player, wave.popped))
                popsByPlayer = popsByPlayer.toMutableList().also { it[result.player] += wave.popped.size }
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

    /** Ein Pop pro platzendem Feld, über 0–50 ms gestreut, damit es prasselt statt knallt. */
    private fun playPops(popped: List<Pos>, width: Int, waveIndex: Int) {
        val pitch = (1f + waveIndex * 0.03f).coerceAtMost(1.4f)
        val chosen = if (popped.size <= MAX_POPS_PER_WAVE) popped else popped.shuffled().take(MAX_POPS_PER_WAVE)
        viewModelScope.launch {
            val offsets = chosen.map { Random.nextLong(0, 50) }.sorted()
            var elapsed = 0L
            chosen.forEachIndexed { k, pos ->
                delay(offsets[k] - elapsed)
                elapsed = offsets[k]
                val pan = if (width > 1) pos.x / (width - 1f) * 2f - 1f else 0f
                popPlayer.pop(pan, pitch)
            }
        }
    }

    override fun onCleared() {
        popPlayer.release()
    }

    fun undo() {
        if (animating || history.isEmpty()) return
        val snapshot = history.removeLast()
        state = snapshot.state
        popsByPlayer = snapshot.pops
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
        popsByPlayer = listOf(0, 0)
        gameId++
    }

    private companion object {
        const val PLACE_MS = 120L
        const val HIGHLIGHT_MS = 90L
        const val WAVE_MS = 220L
        const val WAVE_SPEEDUP_MS = 15L
        const val MIN_WAVE_MS = 60L
        const val MAX_POPS_PER_WAVE = 8
    }
}
