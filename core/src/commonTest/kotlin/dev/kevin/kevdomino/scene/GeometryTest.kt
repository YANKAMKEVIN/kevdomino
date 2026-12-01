package dev.kevin.kevdomino.scene

import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.Line
import dev.kevin.kevdomino.t
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GeometryTest {
    private val g = TableGeometry(1080f, 2280f, 4, 0, 121f)

    @Test
    fun laMainTientEnLargeurEtSesCiblesFont44dp() {
        for (count in 1..TableGeometry.MAX_HAND) {
            val first = g.handTile(0, count)
            val last = g.handTile(count - 1, count)
            assertTrue(first.x >= 0f && last.right <= g.width, "main de $count")
            repeat(count) { i ->
                val target = g.handTarget(i, count)
                assertTrue(target.w >= 121f - 0.01f && target.h >= 121f - 0.01f)
            }
        }
        assertEquals(g.handW * 2, g.handH)
    }

    @Test
    fun lesVoisinsSontEnHautEtMoiEnBas() {
        assertEquals(0, g.relative(0))
        assertEquals(1, g.relative(1))
        val me = g.seat(0)
        val partner = g.seat(2)
        assertTrue(me.y > g.board.bottom)
        assertTrue(partner.y < g.board.y)
        // Le partenaire est au milieu du rang des voisins.
        assertEquals(g.width / 2, partner.x, 0.5f)
        assertTrue(g.seat(1).x < partner.x && partner.x < g.seat(3).x)
        val other = TableGeometry(1080f, 2280f, 4, 2, 121f)
        assertEquals(2, other.relative(0))
        assertTrue(g.avatar > 0f)
    }

    @Test
    fun lesEndroitsDeLaTable() {
        val line = Line().add(t(2, 3), End.RIGHT, 0)
        val d = g.drawing(line)
        assertEquals(g.center, g.spot(Spot.Stock, 7, d, line))
        assertEquals(d.poses[0].center, g.spot(Spot.Board(t(2, 3).id), 7, d, line))
        assertEquals(g.center, g.spot(Spot.Board(t(6, 6).id), 7, d, line))
        assertEquals(g.handTile(2, 7).center, g.spot(Spot.Hand(0, 2), 7, d, line))
        assertEquals(g.seat(1), g.spot(Spot.Hand(1, 0), 7, d, line))
        assertTrue(g.endTarget(d.right).w >= 121f - 0.01f)
    }

    @Test
    fun interpolation() {
        assertEquals(Pt(5f, 10f), TableGeometry.lerp(Pt(0f, 0f), Pt(10f, 20f), 0.5f))
        assertEquals(0f, TableGeometry.easeOut(0f))
        assertEquals(1f, TableGeometry.easeOut(1f))
        assertTrue(TableGeometry.easeOut(0.5f) > 0.5f)
    }
}
