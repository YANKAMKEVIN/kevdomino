package dev.kevin.kevdomino.domain

import dev.kevin.kevdomino.domain.ai.SeatView
import dev.kevin.kevdomino.domain.ai.Strategist
import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.MatchConfig
import dev.kevin.kevdomino.domain.model.Opponent
import dev.kevin.kevdomino.domain.model.Outcome
import dev.kevin.kevdomino.domain.model.Refusal
import dev.kevin.kevdomino.domain.model.Rig
import dev.kevin.kevdomino.domain.model.Seat
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kevdomino.domain.session.ActionCodec
import dev.kevin.kevdomino.domain.session.Match
import dev.kevin.kevdomino.domain.session.SavedRun
import dev.kevin.kevdomino.domain.session.Tip
import dev.kevin.kevdomino.duel
import dev.kevin.kevdomino.t
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MatchTest {
    /** Joue toute la partie comme le conseiller, en passant les manches. */
    private fun playOut(match: Match) {
        var guard = 0
        while (!match.isOver && guard++ < 2_000) {
            when {
                match.betweenRounds -> match.nextRound()
                match.isHumanTurn -> match.human(Strategist.choose(SeatView(match.state), counting = true))
                else -> match.botStep()
            }
        }
    }

    @Test
    fun `chaque geste tient en un entier et se relit`() {
        Tile.ALL.forEach { tile ->
            End.entries.forEach { end ->
                val action = Action.Play(tile, end)
                assertEquals(action, ActionCodec.decode(ActionCodec.encode(action)))
            }
        }
        assertEquals(Action.Pass, ActionCodec.decode(ActionCodec.encode(Action.Pass)))
        assertNull(ActionCodec.decode(ActionCodec.NEXT))
        assertNull(ActionCodec.decode(-1))
        assertTrue(ActionCodec.isValid(ActionCodec.NEXT))
        assertFalse(ActionCodec.isValid(ActionCodec.NEXT + 1))
    }

    @Test
    fun `une partie sauvegardee se rejoue a l'identique - manches comprises`() {
        val config = duel(21, target = 100, bot = Opponent.ABLAYE)
        val match = Match(config)
        playOut(match)
        assertTrue(match.isOver)
        assertTrue(match.state.history.size >= 2)
        assertTrue(ActionCodec.NEXT in match.snapshot().actions)
        val replay = Match(config, match.snapshot())
        assertEquals(match.state, replay.state)
        assertEquals(match.humanMoves, replay.humanMoves)
    }

    @Test
    fun `une sauvegarde abimee s'arrete au premier geste impossible`() {
        val config = duel(4)
        val match = Match(config, SavedRun(listOf(999, 3), hints = 2))
        assertEquals(2, match.hints)
        assertTrue(match.isHumanTurn || match.betweenRounds || match.isOver)
        assertEquals(Match(config).state, match.state)
    }

    @Test
    fun `on ne joue pas a la place du voisin`() {
        val config =
            MatchConfig(
                listOf(Seat.Human(), Seat.Bot(Opponent.SEKOU)),
                0,
                1,
                Rig(listOf(listOf(t(0, 0)), listOf(t(1, 2))), listOf(t(6, 6)), 1),
            )
        val match = Match(config)
        // Sékou boude d'abord (rien sur le 6), puis c'est à moi.
        assertTrue(match.isHumanTurn)
        val refused = match.human(Action.Play(t(0, 0)))
        assertEquals(Refusal.NO_MATCH, assertIs<Outcome.Refused>(refused).reason)
        assertIs<Outcome.Done>(match.human(Action.Pass))
        assertTrue(match.isOver)
        assertEquals(1, match.humanPasses)
        assertEquals(Refusal.GAME_OVER, assertIs<Outcome.Refused>(match.human(Action.Pass)).reason)
        assertEquals(Refusal.GAME_OVER, assertIs<Outcome.Refused>(match.nextRound()).reason)
        match.useHint()
        assertEquals(1, match.snapshot().hints)
    }

    @Test
    fun `apres une defaite - la regle a retenir depend de la derniere manche`() {
        val doubles =
            Match(
                MatchConfig(
                    listOf(Seat.Human(), Seat.Bot(Opponent.SEKOU)),
                    0,
                    1,
                    Rig(listOf(listOf(t(5, 5)), listOf(t(1, 6))), listOf(t(6, 6)), 1),
                ),
            )
        playOut(doubles)
        assertEquals(1, doubles.state.winner)
        assertEquals(Tip.DOUBLES, doubles.tip())
        val heavy =
            Match(
                MatchConfig(
                    listOf(Seat.Human(), Seat.Bot(Opponent.SEKOU)),
                    0,
                    1,
                    Rig(listOf(listOf(t(4, 5)), listOf(t(1, 6))), listOf(t(6, 6)), 1),
                ),
            )
        playOut(heavy)
        assertEquals(Tip.HEAVY, heavy.tip())
        val closed =
            Match(
                MatchConfig(
                    listOf(Seat.Human(), Seat.Bot(Opponent.SEKOU)),
                    0,
                    1,
                    Rig(listOf(listOf(t(4, 5)), listOf(t(1, 2))), listOf(t(6, 6)), 1),
                ),
            )
        playOut(closed)
        assertEquals(1, closed.state.winner)
        assertEquals(Tip.COUNT, closed.tip())
        assertEquals(1, closed.roundsLost)
    }
}
