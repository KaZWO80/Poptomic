package com.poptomic.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.random.Random

class EngineTest {

    private fun state(board: String, current: Int = 0, moves: List<Int> = listOf(1, 1)) =
        GameState(Board.parse(board), current, moves)

    @Test
    fun capacityMatchesNumberOfNeighbors() {
        val b = Board.empty(5, 5)
        assertEquals(2, b.capacity(0, 0))
        assertEquals(2, b.capacity(4, 4))
        assertEquals(3, b.capacity(2, 0))
        assertEquals(3, b.capacity(0, 2))
        assertEquals(4, b.capacity(2, 2))
        for (p in b.positions()) assertEquals(b.neighbors(p).size, b.capacity(p))
    }

    @Test
    fun boardSizeLimits() {
        Board.empty(3, 3)
        Board.empty(12, 16)
        for ((w, h) in listOf(2 to 5, 5 to 2, 13 to 5, 5 to 17)) {
            try {
                Board.empty(w, h)
                fail("$w x $h sollte abgelehnt werden")
            } catch (_: IllegalArgumentException) {
            }
        }
    }

    @Test
    fun placingOnEmptyCellTakesIt() {
        val r = Engine.play(GameState.newGame(3, 3), Pos(1, 1))
        assertEquals(Cell(0, 1), r.state.board.cell(1, 1))
        assertEquals(1, r.state.currentPlayer)
        assertTrue(r.waves.isEmpty())
    }

    @Test
    fun opponentCellIsBlockedOwnCellIsAllowed() {
        val s = state(
            """
            A1 . .
            . B1 .
            . . .
            """,
        )
        assertFalse(s.canPlace(Pos(1, 1)))
        assertTrue(s.canPlace(Pos(0, 0)))
        assertTrue(s.canPlace(Pos(2, 2)))
        assertFalse(s.canPlace(Pos(3, 0)))
    }

    @Test
    fun cornerPopsAtTwo() {
        val s = state(
            """
            A1 . .
            . . B1
            . . .
            """,
        )
        val r = Engine.play(s, Pos(0, 0))
        assertEquals(1, r.waves.size)
        assertEquals(listOf(Pos(0, 0)), r.waves[0].popped)
        val b = r.state.board
        assertEquals(Cell(), b.cell(0, 0))
        assertEquals(Cell(0, 1), b.cell(1, 0))
        assertEquals(Cell(0, 1), b.cell(0, 1))
        assertEquals(Cell(1, 1), b.cell(2, 1))
    }

    @Test
    fun poppingCapturesOpponentCellWithAllItsDots() {
        val s = state(
            """
            A1 B2 .
            . . .
            . . B1
            """,
        )
        val r = Engine.play(s, Pos(0, 0))
        // Welle 1: Ecke platzt, Randfeld (1,0) wechselt mit seinen 2 Punkten zu A und hat nun 3
        assertEquals(Cell(0, 3), r.waves[0].board.cell(1, 0))
        // Welle 2: 3 = Kapazität des Randfelds -> es platzt ebenfalls
        assertEquals(2, r.waves.size)
        assertEquals(listOf(Pos(1, 0)), r.waves[1].popped)
        val b = r.state.board
        assertEquals(Cell(), b.cell(1, 0))
        assertEquals(Cell(0, 1), b.cell(0, 0))
        assertEquals(Cell(0, 1), b.cell(2, 0))
        assertEquals(Cell(0, 1), b.cell(1, 1))
        assertEquals(Cell(0, 1), b.cell(0, 1))
        assertEquals(Cell(1, 1), b.cell(2, 2))
        assertNull(r.state.winner)
    }

    @Test
    fun captureWithoutPopKeepsDotsAndSwitchesOwner() {
        val s = state(
            """
            A1 B1 .
            . . .
            . . B1
            """,
        )
        val r = Engine.play(s, Pos(0, 0))
        assertEquals(1, r.waves.size)
        assertEquals(Cell(0, 2), r.state.board.cell(1, 0))
        assertNull(r.state.winner)
        assertEquals(1, r.state.currentPlayer)
    }

    @Test
    fun chainReactionRunsOverSeveralWaves() {
        val s = state(
            """
            A1 A2 A2 A2 A1
            .  .  .  .  .
            .  .  .  .  B1
            """,
        )
        val r = Engine.play(s, Pos(0, 0))
        assertTrue("Kette sollte mehrere Wellen haben, war ${r.waves.size}", r.waves.size >= 4)
        assertEquals(listOf(Pos(0, 0)), r.waves[0].popped)
        assertEquals(listOf(Pos(1, 0)), r.waves[1].popped)
        assertEquals(s.board.totalDots + 1, r.state.board.totalDots)
    }

    @Test
    fun simultaneousPopsAreOrderIndependent() {
        val s = state(
            """
            A1 A2 A1
            .  .  .
            .  B1 .
            """,
        )
        // Welle 1: Randfeld (1,0) platzt und füllt beide Ecken. Welle 2: beide Ecken platzen gleichzeitig
        // und schicken je einen Punkt zurück in das gerade geleerte Feld (1,0).
        val r = Engine.play(s, Pos(1, 0))
        assertEquals(2, r.waves.size)
        assertEquals(listOf(Pos(0, 0), Pos(2, 0)), r.waves[1].popped)
        val b = r.state.board
        assertEquals(Cell(0, 2), b.cell(1, 0))
        assertEquals(Cell(), b.cell(0, 0))
        assertEquals(Cell(), b.cell(2, 0))
        assertEquals(Cell(0, 1), b.cell(0, 1))
        assertEquals(Cell(0, 1), b.cell(1, 1))
        assertEquals(Cell(0, 1), b.cell(2, 1))
    }

    @Test
    fun noEliminationBeforeBothPlayersMoved() {
        val r = Engine.play(GameState.newGame(3, 3), Pos(0, 0))
        assertNull(r.state.winner)
        assertEquals(1, r.state.currentPlayer)
    }

    @Test
    fun wipingOutOpponentWinsAndStopsChain() {
        val s = state(
            """
            A1 B1 .
            .  .  .
            .  .  .
            """,
        )
        val r = Engine.play(s, Pos(0, 0))
        assertEquals(0, r.state.winner)
        assertTrue(r.state.isOver)
        assertFalse(r.state.canPlace(Pos(2, 2)))
        try {
            Engine.play(r.state, Pos(2, 2))
            fail("Nach Spielende darf nicht mehr gezogen werden")
        } catch (_: IllegalArgumentException) {
        }
    }

    @Test
    fun fullBoardChainTerminates() {
        // Fast jedes Feld ist kurz vor dem Platzen: die Kette darf nicht endlos laufen
        val rows = (0 until 4).joinToString("\n") { y ->
            (0 until 4).joinToString(" ") { x ->
                val cap = Board.empty(4, 4).capacity(x, y)
                if (x == 3 && y == 3) "B1" else "A${cap - 1}"
            }
        }
        val r = Engine.play(state(rows), Pos(0, 0))
        assertEquals(0, r.state.winner)
        assertTrue(r.waves.size < Engine.MAX_WAVES)
    }

    @Test
    fun randomGamesKeepDotsAndAlwaysEnd() {
        val rnd = Random(42)
        repeat(300) { game ->
            val w = rnd.nextInt(3, 9)
            val h = rnd.nextInt(3, 11)
            var s = GameState.newGame(w, h)
            var moves = 0
            while (!s.isOver) {
                val legal = Engine.legalMoves(s)
                assertTrue("Spiel $game: keine Züge möglich", legal.isNotEmpty())
                val r = Engine.play(s, legal[rnd.nextInt(legal.size)])
                moves++
                // Platzen verteilt genau so viele Punkte, wie es abgibt
                assertEquals(moves, r.state.board.totalDots)
                for (wave in r.waves) assertEquals(moves, wave.board.totalDots)
                s = r.state
                assertTrue("Spiel $game dauert zu lange", moves < 5_000)
            }
            val winner = s.winner!!
            assertEquals(0, s.board.cellsOf(Engine.opponentOf(winner)))
            assertEquals(moves, s.board.dotsOf(winner))
        }
    }

    @Test
    fun parseAndToStringRoundTrip() {
        val text = " A1  .  B3\n .  A2  . \n .   .  . "
        val b = Board.parse(text)
        assertEquals(b, Board.parse(b.toString()))
    }
}
