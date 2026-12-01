package dev.kevin.kevdomino.domain

import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.Line
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kevdomino.t
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TileTest {
    @Test
    fun `le jeu double-six compte 28 dominos - chacun avec son numero`() {
        assertEquals(Tile.COUNT, Tile.ALL.size)
        assertEquals(Tile.ALL.size, Tile.ALL.toSet().size)
        Tile.ALL.forEachIndexed { i, tile -> assertEquals(i, tile.id) }
        Tile.ALL.forEach { assertEquals(it, Tile.of(it.id)) }
        assertEquals(7, Tile.ALL.count { it.isDouble })
        assertEquals(168, Tile.ALL.sumOf { it.pips })
    }

    @Test
    fun `un domino se lit dans les deux sens`() {
        val tile = Tile.of(5, 2)
        assertEquals(2, tile.low)
        assertEquals(5, tile.high)
        assertEquals(7, tile.pips)
        assertEquals(5, tile.other(2))
        assertEquals(2, tile.other(5))
        assertTrue(tile.has(5))
        assertFalse(tile.has(3))
        assertEquals("2-5", tile.toString())
        assertFailsWith<IllegalArgumentException> { Tile(4, 2) }
        assertFailsWith<IllegalArgumentException> { Tile(0, 7) }
    }

    @Test
    fun `la chaine pousse aux deux bouts`() {
        var line = Line()
        assertTrue(line.isEmpty)
        assertNull(line.end(End.LEFT))
        assertTrue(line.fits(t(1, 2), End.RIGHT))
        line = line.add(t(3, 5), End.LEFT, 0)
        assertEquals(listOf(3, 5), line.ends)
        line = line.add(t(5, 6), End.RIGHT, 1)
        assertEquals(6, line.end(End.RIGHT))
        line = line.add(t(1, 3), End.LEFT, 0)
        assertEquals(1, line.end(End.LEFT))
        assertEquals(1, line.origin)
        assertEquals(3, line.size)
        assertEquals(2, line.count(5))
        assertTrue(line.contains(t(5, 6)))
        assertTrue(line.fitsAnywhere(t(6, 6)))
        assertFalse(line.fitsAnywhere(t(2, 4)))
        assertFailsWith<IllegalArgumentException> { line.add(t(2, 4), End.LEFT, 0) }
    }
}
