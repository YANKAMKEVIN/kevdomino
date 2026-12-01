package dev.kevin.kevdomino.domain

import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.Line
import dev.kevin.kevdomino.domain.model.Opponent
import dev.kevin.kevdomino.domain.model.Outcome
import dev.kevin.kevdomino.domain.model.Refusal
import dev.kevin.kevdomino.domain.model.Status
import dev.kevin.kevdomino.domain.model.TableEvent
import dev.kevin.kevdomino.domain.rules.Deal
import dev.kevin.kevdomino.domain.rules.Rules
import dev.kevin.kevdomino.domain.rules.Scoring
import dev.kevin.kevdomino.done
import dev.kevin.kevdomino.duel
import dev.kevin.kevdomino.play
import dev.kevin.kevdomino.rigged
import dev.kevin.kevdomino.t
import dev.kevin.kevdomino.then
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesTest {
    private fun refused(
        outcome: Outcome,
        reason: Refusal,
    ) = assertEquals(reason, assertIs<Outcome.Refused>(outcome).reason)

    @Test
    fun `on pose le meme numero au bout qui le porte`() {
        val s = rigged(listOf(listOf(t(1, 6), t(2, 2)), listOf(t(0, 4), t(5, 5))), listOf(t(1, 4)))
        assertEquals(listOf(t(1, 6)), Rules.playable(s.round))
        assertEquals(listOf(End.LEFT), Rules.endsFor(s.round, t(1, 6)))
        refused(Rules.apply(s, play(1, 6, End.RIGHT)), Refusal.WRONG_END)
        refused(Rules.apply(s, play(2, 2)), Refusal.NO_MATCH)
        refused(Rules.apply(s, play(5, 5)), Refusal.NOT_IN_HAND)
        refused(Rules.apply(s, Action.Pass), Refusal.MUST_PLAY)
        val done = s.done(play(1, 6))
        assertEquals(listOf(TableEvent.Played(0, t(1, 6), End.LEFT)), done.events)
        assertEquals(listOf(6, 4), done.state.round.line.ends)
        assertEquals(1, done.state.round.turn)
    }

    @Test
    fun `quand rien ne va on boude - et quand tout le monde boude la partie est fermee`() {
        val s = rigged(listOf(listOf(t(1, 1), t(0, 1)), listOf(t(2, 2), t(0, 2))), listOf(t(6, 6)), target = 0)
        assertTrue(Rules.mustPass(s.round))
        assertEquals(listOf<Action>(Action.Pass), Rules.legal(s.round))
        val one = s.done(Action.Pass)
        assertEquals(listOf(TableEvent.Passed(0)), one.events)
        assertTrue(one.state.round.passedOn(0, 6))
        val two = one.state.done(Action.Pass)
        // Fermée : je pèse 3, Sékou 6 ; je marque ses 6 points et la partie en une manche est gagnée.
        assertEquals(TableEvent.Blocked(0, 6), two.events[1])
        assertEquals(TableEvent.MatchWon(0), two.events.last())
        assertEquals(Status.OVER, two.state.status)
        assertTrue(
            two.state.history
                .single()
                .blocked,
        )
    }

    @Test
    fun `une partie fermee a egalite ne rapporte rien`() {
        val s = rigged(listOf(listOf(t(1, 2)), listOf(t(0, 3))), listOf(t(6, 6)), target = 0)
        val end = s.then(Action.Pass).then(Action.Pass)
        val result = end.history.single()
        assertNull(result.team)
        assertEquals(0, result.points)
        assertTrue(end.betweenRounds)
        // À égalité, le plus léger de tous ouvre ensuite (ici la première place).
        assertEquals(0, Scoring.nextStarter(end))
    }

    @Test
    fun `faire domino rapporte les points des mains adverses`() {
        val s = rigged(listOf(listOf(t(1, 4)), listOf(t(6, 6), t(5, 6))), listOf(t(4, 4)), target = 20)
        val done = s.done(play(1, 4))
        assertEquals(TableEvent.Dominoed(0, 23), done.events[1])
        assertEquals(listOf(23, 0), done.state.scores)
        assertEquals(0, done.state.winner)
        refused(Rules.apply(done.state, play(1, 4)), Refusal.GAME_OVER)
    }

    @Test
    fun `la partie continue de manche en manche jusqu'au score vise`() {
        val s = rigged(listOf(listOf(t(1, 4)), listOf(t(0, 1))), listOf(t(4, 4)), target = 100)
        val after = s.then(play(1, 4))
        assertTrue(after.betweenRounds)
        assertEquals(listOf(1, 0), after.scores)
        refused(Rules.apply(after, Action.Pass), Refusal.ROUND_OVER)
        val next = assertIs<Outcome.Done>(Rules.nextRound(after))
        assertEquals(TableEvent.Dealt(1, 0), next.events.single())
        val round = next.state.round
        assertEquals(1, round.round)
        assertEquals(0, round.turn)
        assertTrue(round.line.isEmpty)
        assertNull(round.opener)
        assertEquals(List(2) { 7 }, round.hands.map { it.size })
        assertEquals(14, round.sleeping.size)
        refused(Rules.nextRound(next.state), Refusal.NOT_YOUR_TURN)
    }

    @Test
    fun `la premiere manche s'ouvre avec le plus gros double`() {
        val s = Deal.initial(duel(42))
        val opener = Deal.opener(s.round.hands)
        assertEquals(opener, s.round.opener)
        assertTrue(opener in s.round.handOf(s.round.turn))
        val other = s.round.handOf(s.round.turn).first { it != opener }
        refused(Rules.apply(s, Action.Play(other)), Refusal.MUST_OPEN)
        assertEquals(listOf(opener), Rules.playable(s.round))
        val after = s.then(Action.Play(opener))
        assertNull(after.round.opener)
    }

    @Test
    fun `sans double distribue - le domino le plus lourd ouvre`() {
        assertEquals(t(5, 6), Deal.opener(listOf(listOf(t(0, 1), t(5, 6)), listOf(t(4, 6), t(2, 3)))))
        assertEquals(t(4, 4), Deal.opener(listOf(listOf(t(0, 1), t(5, 6)), listOf(t(4, 4), t(2, 3)))))
    }

    @Test
    fun `quand les deux bouts portent le meme numero - un seul choix du cote le plus court`() {
        val s = rigged(listOf(listOf(t(3, 5), t(0, 0)), listOf(t(6, 6))), listOf(t(3, 3)))
        assertEquals(listOf(End.LEFT, End.RIGHT), Rules.endsFor(s.round, t(3, 5)))
        assertEquals(listOf(End.LEFT), Rules.choices(s.round, t(3, 5)))
        assertEquals(emptyList(), Rules.endsFor(s.round, t(0, 0)))
        val chain = rigged(listOf(listOf(t(3, 5)), listOf(t(6, 6))), listOf(t(1, 3), t(1, 2), t(2, 3)))
        assertEquals(listOf(3, 3), chain.round.line.ends)
        assertEquals(End.LEFT, Rules.shorterSide(chain.round))
        val leftHeavy = Line().add(t(3, 3), End.LEFT, 0).add(t(1, 3), End.LEFT, 1)
        assertEquals(End.RIGHT, Rules.shorterSide(chain.round.copy(line = leftHeavy)))
    }

    @Test
    fun `a quatre - les partenaires comptent ensemble`() {
        val s =
            rigged(
                listOf(listOf(t(3, 4), t(0, 1)), listOf(t(6, 6), t(5, 6)), listOf(t(2, 4)), listOf(t(5, 5), t(0, 5))),
                listOf(t(3, 3)),
                bots = listOf(Opponent.SEKOU, Opponent.ABLAYE, Opponent.BINTOU),
            )
        var state = s.then(play(3, 4))
        state = state.then(Action.Pass)
        val done = state.done(play(2, 4))
        // Le partenaire fait domino : l'équipe marque les mains adverses (23 + 15), pas la mienne.
        assertEquals(TableEvent.Dominoed(2, 38), done.events[1])
        assertEquals(0, done.state.winner)
        assertEquals(listOf(1, 38), Scoring.teamPips(done.state.round))
    }
}
