package dev.kevin.kevdomino.domain

import dev.kevin.kevdomino.domain.ai.Advisor
import dev.kevin.kevdomino.domain.ai.Brains
import dev.kevin.kevdomino.domain.ai.Reason
import dev.kevin.kevdomino.domain.ai.SeatView
import dev.kevin.kevdomino.domain.ai.Strategist
import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.MatchConfig
import dev.kevin.kevdomino.domain.model.Opponent
import dev.kevin.kevdomino.domain.model.Outcome
import dev.kevin.kevdomino.domain.model.Seat
import dev.kevin.kevdomino.domain.model.Status
import dev.kevin.kevdomino.domain.rules.Deal
import dev.kevin.kevdomino.domain.rules.Rules
import dev.kevin.kevdomino.duel
import dev.kevin.kevdomino.play
import dev.kevin.kevdomino.rigged
import dev.kevin.kevdomino.t
import dev.kevin.kevdomino.then
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AiTest {
    /** Une partie entière entre deux voisins ; renvoie l'équipe gagnante. */
    private fun bout(
        a: Opponent,
        b: Opponent,
        seed: Long,
        target: Int = 100,
    ): Int {
        var s = Deal.initial(MatchConfig(listOf(Seat.Bot(a), Seat.Bot(b)), target, seed))
        while (s.status == Status.PLAYING) {
            s =
                if (s.betweenRounds) {
                    (Rules.nextRound(s) as Outcome.Done).state
                } else {
                    val seat = s.config.seats[s.round.turn] as Seat.Bot
                    val action = Brains.decide(s, seat.opponent)
                    assertTrue(action in Rules.legal(s.round), "$action n'est pas permis")
                    (Rules.apply(s, action) as Outcome.Done).state
                }
        }
        return assertNotNull(s.winner)
    }

    @Test
    fun `les voisins ne jouent que des coups permis et la force suit l'ordre`() {
        val games = 60
        val adjoa = (0 until games).count { bout(Opponent.ADJOA, Opponent.SEKOU, it.toLong()) == 0 }
        val sekou = (0 until games).count { bout(Opponent.SEKOU, Opponent.ADJOA, it.toLong() + 1000) == 0 }
        assertTrue(adjoa > games / 2, "Mami Adjoa gagne $adjoa parties sur $games contre Sékou")
        assertTrue(adjoa > sekou, "Mami Adjoa $adjoa, Sékou $sekou")
    }

    @Test
    fun `la meme position donne toujours la meme decision`() {
        val s = Deal.initial(duel(11)).let { it.then(Action.Play(requireNotNull(it.round.opener))) }
        Opponent.entries.forEach { assertEquals(Brains.decide(s, it), Brains.decide(s, it)) }
    }

    @Test
    fun `Bintou pose son plus gros domino`() {
        val s = rigged(listOf(listOf(t(0, 0)), listOf(t(1, 2), t(1, 6), t(4, 4))), listOf(t(1, 4)), starter = 1)
        assertEquals(play(4, 4, End.RIGHT), Brains.decide(s, Opponent.BINTOU))
    }

    @Test
    fun `sans rien qui va - tout le monde boude`() {
        val s = rigged(listOf(listOf(t(0, 0)), listOf(t(1, 2))), listOf(t(6, 6)), starter = 1)
        Opponent.entries.forEach { assertEquals(Action.Pass, Brains.decide(s, it)) }
        assertEquals(Reason.MUST_PASS, Advisor.advise(s.copy(round = s.round.copy(turn = 0)))?.reason)
    }

    @Test
    fun `le conseiller dit pourquoi`() {
        val last = rigged(listOf(listOf(t(1, 4)), listOf(t(6, 6))), listOf(t(4, 4)), target = 50)
        assertEquals(Reason.LAST, Advisor.advise(last)?.reason)
        val open = Deal.initial(duel(5))
        val seat0 = open.copy(round = open.round.copy(turn = open.round.turn))
        assertEquals(Reason.OPEN, Advisor.advise(seat0)?.reason)
        val only = rigged(listOf(listOf(t(1, 4), t(0, 0)), listOf(t(6, 6))), listOf(t(4, 4)))
        assertEquals(Reason.ONLY, Advisor.advise(only)?.reason)
        // À quatre, le conseiller compte aussi : son conseil est toujours un coup permis, avec sa raison.
        val count =
            rigged(
                listOf(listOf(t(3, 4), t(3, 6)), listOf(t(5, 6), t(0, 2), t(6, 6)), listOf(t(2, 4)), listOf(t(5, 5), t(0, 0), t(2, 3))),
                listOf(t(1, 4), t(4, 4), t(4, 5), t(3, 5)),
                bots = listOf(Opponent.ADJOA, Opponent.ABLAYE, Opponent.BINTOU),
            )
        val advice = assertNotNull(Advisor.advise(count))
        assertTrue(advice.tile in count.round.hands[0])
        assertTrue(Rules.legal(count.round).contains(advice.action))
        val over = last.then(play(1, 4))
        assertNull(Advisor.advise(over))
    }

    @Test
    fun `fermer la partie seulement quand on est plus leger`() {
        val closing =
            rigged(
                listOf(listOf(t(5, 6), t(0, 0)), listOf(t(5, 5), t(4, 4), t(3, 5))),
                listOf(t(2, 6), t(1, 2), t(1, 6), t(3, 6), t(0, 3), t(0, 6), t(6, 6), t(4, 6), t(4, 5)),
                bots = listOf(Opponent.BINTOU),
            )
        val view = SeatView(closing)
        val best = assertNotNull(Strategist.best(view, counting = true))
        assertEquals(play(5, 6, End.RIGHT), best.move)
        assertTrue(best.close > 0)
        assertEquals(Reason.CLOSE, Advisor.advise(closing)?.reason)
        assertTrue(view.chanceToPlay(1, 6, 6) == 0.0)
    }

    @Test
    fun `le tirage d'un voisin depend de la position`() {
        val s = Deal.initial(duel(9))
        assertEquals(SeatView(s).random().next(), SeatView(s).random().next())
    }
}
