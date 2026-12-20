package com.poptomic.engine

/** Anzahl der Spieler. Spieler-IDs sind 0 und 1. */
const val PLAYER_COUNT = 2

/**
 * Unveränderlicher Spielzustand.
 *
 * @param movesMade wie viele Züge jeder Spieler schon gemacht hat
 * @param winner Gewinner oder null, solange das Spiel läuft
 */
data class GameState(
    val board: Board,
    val currentPlayer: Int = 0,
    val movesMade: List<Int> = List(PLAYER_COUNT) { 0 },
    val winner: Int? = null,
) {
    val isOver: Boolean get() = winner != null

    /** Ein Punkt darf in ein leeres oder eigenes Feld gelegt werden, solange das Spiel läuft. */
    fun canPlace(pos: Pos): Boolean {
        if (isOver || !board.contains(pos)) return false
        val cell = board.cell(pos)
        return cell.isEmpty || cell.owner == currentPlayer
    }

    /** Ausscheiden ist erst möglich, wenn beide Spieler mindestens einmal gezogen haben. */
    val everyoneHasMoved: Boolean get() = movesMade.all { it > 0 }

    companion object {
        fun newGame(width: Int, height: Int): GameState = GameState(Board.empty(width, height))
    }
}

/** Eine Welle der Kettenreaktion: diese Felder platzen gleichzeitig, danach sieht das Brett so aus. */
data class Wave(val popped: List<Pos>, val board: Board)

/**
 * Ergebnis eines Zuges.
 *
 * @param afterPlace Brett direkt nach dem Legen des Punktes, vor dem ersten Platzen
 * @param waves alle Wellen der Kettenreaktion, in Reihenfolge (leer, wenn nichts platzt)
 * @param state neuer Spielzustand nach dem Zug
 */
data class MoveResult(
    val placedAt: Pos,
    val player: Int,
    val afterPlace: Board,
    val waves: List<Wave>,
    val state: GameState,
) {
    val poppedCount: Int get() = waves.sumOf { it.popped.size }
}

object Engine {

    /** Sicherheitsnetz gegen Endlosschleifen; im normalen Spiel nie erreicht. */
    const val MAX_WAVES = 10_000

    fun opponentOf(player: Int): Int = (player + 1) % PLAYER_COUNT

    /**
     * Der aktuelle Spieler legt einen Punkt auf [pos].
     *
     * Regeln:
     * 1. Der Punkt kommt in ein leeres oder eigenes Feld.
     * 2. Erreicht ein Feld seine Kapazität (= Anzahl Nachbarn), platzt es:
     *    es gibt so viele Punkte ab, wie es Nachbarn hat, je einen an jeden Nachbarn.
     * 3. Jeder Nachbar, der einen Punkt erhält, gehört danach dem platzenden Spieler.
     * 4. Alle Felder, die gleichzeitig voll sind, platzen in derselben Welle.
     *    Es folgen Wellen, bis kein Feld mehr voll ist.
     * 5. Hat der Gegner danach kein Feld mehr (und haben beide schon gezogen), gewinnt der Spieler.
     *    Die Kette endet sofort, sobald der Gegner ausgelöscht ist.
     *
     * @throws IllegalArgumentException wenn der Zug nicht erlaubt ist
     */
    fun play(state: GameState, pos: Pos): MoveResult {
        require(state.canPlace(pos)) { "Zug auf $pos ist nicht erlaubt" }

        val board = state.board
        val w = board.width
        val h = board.height
        val player = state.currentPlayer
        val opponent = opponentOf(player)
        val (owners, counts) = board.toArrays()
        val capacity = IntArray(w * h) { board.capacity(it % w, it / w) }
        val neighbors = Array(w * h) { i -> board.neighbors(i % w, i / w).map { it.y * w + it.x }.toIntArray() }

        val movesMade = state.movesMade.toMutableList().also { it[player]++ }
        val everyoneHasMoved = movesMade.all { it > 0 }

        fun opponentWiped(): Boolean =
            everyoneHasMoved && counts.indices.none { owners[it] == opponent && counts[it] > 0 }

        // 1. Punkt legen
        val start = pos.y * w + pos.x
        counts[start]++
        owners[start] = player
        val afterPlace = Board.fromArrays(w, h, owners, counts)

        // 2.–4. Kettenreaktion in Wellen
        val waves = mutableListOf<Wave>()
        var full = counts.indices.filter { counts[it] >= capacity[it] }
        while (full.isNotEmpty() && !opponentWiped() && waves.size < MAX_WAVES) {
            // erst alle vollen Felder leeren …
            for (i in full) {
                counts[i] -= capacity[i]
                if (counts[i] == 0) owners[i] = NO_OWNER
            }
            // … dann verteilen, damit die Reihenfolge innerhalb der Welle keine Rolle spielt
            for (i in full) {
                for (n in neighbors[i]) {
                    counts[n]++
                    owners[n] = player
                }
            }
            waves += Wave(full.map { Pos(it % w, it / w) }, Board.fromArrays(w, h, owners, counts))
            full = counts.indices.filter { counts[it] >= capacity[it] }
        }

        val finalBoard = Board.fromArrays(w, h, owners, counts)
        val winner = if (opponentWiped()) player else null
        val newState = GameState(
            board = finalBoard,
            currentPlayer = if (winner == null) opponent else player,
            movesMade = movesMade,
            winner = winner,
        )
        return MoveResult(pos, player, afterPlace, waves, newState)
    }

    /** Alle Felder, auf die der aktuelle Spieler legen darf. */
    fun legalMoves(state: GameState): List<Pos> = state.board.positions().filter { state.canPlace(it) }
}
