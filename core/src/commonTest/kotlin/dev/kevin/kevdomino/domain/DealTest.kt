package dev.kevin.kevdomino.domain

import dev.kevin.kevdomino.domain.model.MatchConfig
import dev.kevin.kevdomino.domain.model.Opponent
import dev.kevin.kevdomino.domain.model.Seat
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kevdomino.domain.rules.Deal
import dev.kevin.kevdomino.duel
import dev.kevin.kevdomino.t
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class DealTest {
    @Test
    fun `meme graine - meme distribution et meme empreinte`() {
        val a = Deal.initial(duel(7))
        val b = Deal.initial(duel(7))
        assertEquals(a, b)
        assertEquals(Deal.fingerprint(duel(7)), Deal.fingerprint(duel(7)))
        assertNotEquals(Deal.fingerprint(duel(7)), Deal.fingerprint(duel(8)))
        assertEquals(8, Deal.fingerprint(duel(7)).length)
    }

    @Test
    fun `en duel sept dominos chacun - quatorze dorment - a quatre - tout est distribue`() {
        val duel = Deal.initial(duel(3)).round
        assertEquals(listOf(7, 7), duel.hands.map { it.size })
        assertEquals(14, duel.sleeping.size)
        assertEquals(Tile.ALL.toSet(), (duel.hands.flatten() + duel.sleeping).toSet())
        val four = Deal.initial(MatchConfig(listOf(Seat.Human()) + List(3) { Seat.Bot(Opponent.ADJOA) }, 100, 3)).round
        assertEquals(List(4) { 7 }, four.hands.map { it.size })
        assertTrue(four.sleeping.isEmpty())
        // À quatre, le double six est toujours distribué : il ouvre.
        assertEquals(t(6, 6), four.opener)
    }

    @Test
    fun `chaque manche a sa graine`() {
        assertEquals(5L, Deal.roundSeed(5, 0))
        assertNotEquals(Deal.deck(duel(5), 1), Deal.deck(duel(5), 2))
        assertEquals(Deal.deck(duel(5), 1), Deal.deck(duel(5), 1))
    }

    @Test
    fun `une chaine arrangee se tourne pour toucher le domino suivant`() {
        val line = Deal.chain(listOf(t(2, 6), t(1, 2), t(1, 6)))
        assertEquals(listOf(6, 6), line.ends)
        assertTrue(Deal.chain(emptyList()).isEmpty)
        assertEquals(listOf(3, 3), Deal.chain(listOf(t(3, 3))).ends)
    }

    @Test
    fun `trois joueurs - ce n'est pas une table de dominos`() {
        assertFailsWith<IllegalArgumentException> {
            Deal.initial(MatchConfig(listOf(Seat.Human(), Seat.Bot(Opponent.SEKOU), Seat.Bot(Opponent.BINTOU)), 0, 1))
        }
    }
}
