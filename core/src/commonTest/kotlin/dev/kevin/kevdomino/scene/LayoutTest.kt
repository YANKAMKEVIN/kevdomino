package dev.kevin.kevdomino.scene

import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.Line
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kevdomino.t
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LayoutTest {
    /** Une longue chaîne : chaque domino du jeu qui va quelque part, en alternant les bouts. */
    private fun longLine(
        first: Tile,
        max: Int = Tile.COUNT,
    ): Line {
        var line = Line().add(first, End.RIGHT, 0)
        var end = End.RIGHT
        var progress = true
        while (progress && line.size < max) {
            progress = false
            for (tile in Tile.ALL) {
                if (line.size >= max) break
                if (line.contains(tile)) continue
                val side = if (line.fits(tile, end)) end else End.entries.firstOrNull { line.fits(tile, it) } ?: continue
                line = line.add(tile, side, 0)
                end = if (end == End.LEFT) End.RIGHT else End.LEFT
                progress = true
            }
        }
        return line
    }

    private val phone = TableGeometry(1080f, 2280f, 2, 0, 121f)

    @Test
    fun uneTableVideAttendSonPremierDominoAuCentre() {
        val d = phone.drawing(Line())
        assertTrue(d.poses.isEmpty())
        assertEquals(phone.center, d.next(End.LEFT).center)
        assertEquals(d.left, d.right)
    }

    @Test
    fun lesNumerosSeSuiventDeDominoEnDomino() {
        val line = Line().add(t(3, 5), End.RIGHT, 0).add(t(5, 6), End.RIGHT, 1).add(t(1, 3), End.LEFT, 0)
        val d = phone.drawing(line)
        assertEquals(3, d.poses.size)
        // Sur la ligne du centre, de gauche à droite : 1-3, 3-5, 5-6.
        assertEquals(listOf(1, 3, 3, 5, 5, 6), d.poses.flatMap { listOf(it.first, it.second) })
        assertTrue(d.poses.zipWithNext().all { (a, b) -> a.center.x < b.center.x })
    }

    @Test
    fun lesDoublesSePosentEnTravers() {
        val line = Line().add(t(4, 4), End.RIGHT, 0).add(t(4, 2), End.RIGHT, 1)
        val d = phone.drawing(line)
        assertFalse(d.poses[0].horizontal)
        assertTrue(d.poses[1].horizontal)
        assertFalse(LineLayout.overlapping(d.poses))
    }

    @Test
    fun unePartieEntiereTientSansChevauchement() {
        for (first in listOf(t(6, 6), t(0, 1), t(3, 3), t(2, 5))) {
            for (geometry in listOf(phone, TableGeometry(720f, 1280f, 4, 0, 88f), TableGeometry(1200f, 1600f, 2, 1, 60f))) {
                val line = longLine(first)
                val d = geometry.drawing(line)
                val all = d.poses + d.left + d.right
                assertFalse(LineLayout.overlapping(d.poses), "chevauchement en partant de $first")
                assertFalse(d.poses.any { it.box.overlaps(d.left.box) || it.box.overlaps(d.right.box) }, "bout caché, $first")
                val b = LineLayout.bounds(all)
                val area = geometry.board
                assertTrue(b.x >= area.x - 1 && b.right <= area.right + 1, "déborde en largeur : $b dans $area")
                assertTrue(b.y >= area.y - 1 && b.bottom <= area.bottom + 1, "déborde en hauteur : $b dans $area")
            }
        }
    }

    @Test
    fun laChaineRetrecitQuandElleSAllonge() {
        val short = phone.drawing(longLine(t(6, 6), 4))
        val long = phone.drawing(longLine(t(6, 6)))
        assertEquals(phone.unit, short.unit)
        assertTrue(long.unit <= short.unit)
    }

    @Test
    fun lesBoitesSeComparentEtSAgrandissent() {
        val a = Box(0f, 0f, 10f, 10f)
        assertTrue(a.overlaps(Box(5f, 5f, 10f, 10f)))
        assertFalse(a.overlaps(Box(10f, 0f, 10f, 10f)))
        val big = a.atLeast(30f)
        assertEquals(a.center, big.center)
        assertEquals(30f, big.w)
        assertEquals(a, a.atLeast(4f))
        assertEquals(Pt(2f, 4f), (Pt(1f, 1f) + Pt(1f, 3f)) * 1f)
        assertEquals(Pt(0f, -2f), Pt(1f, 1f) - Pt(1f, 3f))
    }
}
