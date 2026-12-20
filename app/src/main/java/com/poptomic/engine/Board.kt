package com.poptomic.engine

/** Kein Besitzer: das Feld ist leer. */
const val NO_OWNER = -1

/** Position eines Feldes; x = Spalte (0 = links), y = Zeile (0 = oben). */
data class Pos(val x: Int, val y: Int)

/** Ein Feld: wem es gehört und wie viele Punkte darin liegen. */
data class Cell(val owner: Int = NO_OWNER, val count: Int = 0) {
    val isEmpty: Boolean get() = count == 0
}

/**
 * Unveränderliches Spielfeld aus width × height Quadraten.
 *
 * Jedes Feld hat 2 (Ecke), 3 (Rand) oder 4 (innen) Nachbarn.
 * Die Kapazität eines Feldes entspricht der Anzahl seiner Nachbarn.
 */
class Board private constructor(
    val width: Int,
    val height: Int,
    private val cells: List<Cell>,
) {
    init {
        require(width in MIN_SIZE..MAX_WIDTH) { "Breite muss zwischen $MIN_SIZE und $MAX_WIDTH liegen" }
        require(height in MIN_SIZE..MAX_HEIGHT) { "Höhe muss zwischen $MIN_SIZE und $MAX_HEIGHT liegen" }
        require(cells.size == width * height)
    }

    fun contains(x: Int, y: Int): Boolean = x in 0 until width && y in 0 until height

    fun contains(pos: Pos): Boolean = contains(pos.x, pos.y)

    fun cell(x: Int, y: Int): Cell {
        require(contains(x, y)) { "Feld ($x, $y) liegt außerhalb des Spielfelds" }
        return cells[y * width + x]
    }

    fun cell(pos: Pos): Cell = cell(pos.x, pos.y)

    /** Anzahl der Nachbarn = Anzahl Punkte, bei der das Feld platzt. */
    fun capacity(x: Int, y: Int): Int {
        require(contains(x, y))
        var c = 4
        if (x == 0 || x == width - 1) c--
        if (y == 0 || y == height - 1) c--
        return c
    }

    fun capacity(pos: Pos): Int = capacity(pos.x, pos.y)

    fun neighbors(x: Int, y: Int): List<Pos> =
        listOf(Pos(x - 1, y), Pos(x + 1, y), Pos(x, y - 1), Pos(x, y + 1)).filter { contains(it) }

    fun neighbors(pos: Pos): List<Pos> = neighbors(pos.x, pos.y)

    /** Anzahl der Felder, die [player] gehören. */
    fun cellsOf(player: Int): Int = cells.count { it.owner == player && it.count > 0 }

    /** Anzahl der Punkte, die [player] auf dem Brett hat. */
    fun dotsOf(player: Int): Int = cells.filter { it.owner == player }.sumOf { it.count }

    val totalDots: Int get() = cells.sumOf { it.count }

    fun positions(): List<Pos> = (0 until height).flatMap { y -> (0 until width).map { x -> Pos(x, y) } }

    internal fun toArrays(): Pair<IntArray, IntArray> =
        IntArray(cells.size) { cells[it].owner } to IntArray(cells.size) { cells[it].count }

    override fun equals(other: Any?): Boolean =
        other is Board && other.width == width && other.height == height && other.cells == cells

    override fun hashCode(): Int = (width * 31 + height) * 31 + cells.hashCode()

    override fun toString(): String = buildString {
        for (y in 0 until height) {
            for (x in 0 until width) {
                val c = cell(x, y)
                append(if (c.count == 0) " . " else " ${"AB"[c.owner]}${c.count}")
            }
            if (y < height - 1) append('\n')
        }
    }

    companion object {
        const val MIN_SIZE = 3
        const val MAX_WIDTH = 12
        const val MAX_HEIGHT = 16

        fun empty(width: Int, height: Int): Board = Board(width, height, List(width * height) { Cell() })

        internal fun fromArrays(width: Int, height: Int, owners: IntArray, counts: IntArray): Board =
            Board(width, height, List(width * height) { i ->
                if (counts[i] == 0) Cell() else Cell(owners[i], counts[i])
            })

        /**
         * Baut ein Brett aus Text, nützlich für Tests. Zeilen durch '\n', Felder durch Leerzeichen;
         * "." = leer, "A2" = Spieler 0 mit 2 Punkten, "B1" = Spieler 1 mit 1 Punkt.
         */
        fun parse(text: String): Board {
            val rows = text.trim().lines().map { line -> line.trim().split(Regex("\\s+")) }
            val h = rows.size
            val w = rows.first().size
            require(rows.all { it.size == w }) { "Alle Zeilen müssen gleich lang sein" }
            val owners = IntArray(w * h) { NO_OWNER }
            val counts = IntArray(w * h)
            rows.forEachIndexed { y, row ->
                row.forEachIndexed { x, token ->
                    if (token != ".") {
                        owners[y * w + x] = when (token[0]) {
                            'A' -> 0
                            'B' -> 1
                            else -> error("Unbekannter Spieler in '$token'")
                        }
                        counts[y * w + x] = token.substring(1).toInt()
                    }
                }
            }
            return fromArrays(w, h, owners, counts)
        }
    }
}
