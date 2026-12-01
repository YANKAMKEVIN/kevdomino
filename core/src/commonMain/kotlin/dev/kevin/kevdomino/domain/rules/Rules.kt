package dev.kevin.kevdomino.domain.rules

import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.MatchState
import dev.kevin.kevdomino.domain.model.Outcome
import dev.kevin.kevdomino.domain.model.Refusal
import dev.kevin.kevdomino.domain.model.RoundState
import dev.kevin.kevdomino.domain.model.Status
import dev.kevin.kevdomino.domain.model.TableEvent
import dev.kevin.kevdomino.domain.model.Tile

/**
 * Les règles des dominos du quartier, en Kotlin pur et sans état : à son tour, on pose un domino à un
 * des deux bouts de la chaîne, le numéro touchant le même numéro ; si aucun ne va, on boude (on passe).
 * La manche finit quand quelqu'un pose son dernier domino, ou quand plus personne ne peut jouer.
 */
object Rules {
    /** Le domino peut-il être posé par le joueur du tour, à un bout ou à l'autre ? */
    fun canPlay(
        round: RoundState,
        tile: Tile,
    ): Boolean = refusal(round, tile, null) == null

    /**
     * Pourquoi [tile] ne peut pas être posé au bout [end] par le joueur du tour (`null` s'il le peut ;
     * [end] nul : à n'importe quel bout).
     */
    fun refusal(
        round: RoundState,
        tile: Tile,
        end: End?,
    ): Refusal? {
        val line = round.line
        return when {
            round.status == Status.OVER -> Refusal.ROUND_OVER
            tile !in round.handOf(round.turn) -> Refusal.NOT_IN_HAND
            line.isEmpty -> if (round.opener != null && tile != round.opener) Refusal.MUST_OPEN else null
            end != null && line.fits(tile, end) -> null
            line.fitsAnywhere(tile) -> if (end == null) null else Refusal.WRONG_END
            else -> Refusal.NO_MATCH
        }
    }

    /** Les dominos jouables du joueur du tour. */
    fun playable(round: RoundState): List<Tile> = round.handOf(round.turn).filter { canPlay(round, it) }

    /** Le joueur du tour est boudé : aucun domino ne va. */
    fun mustPass(round: RoundState): Boolean = round.status == Status.PLAYING && playable(round).isEmpty()

    /** Les bouts où [tile] peut aller (un seul sur une table vide). */
    fun endsFor(
        round: RoundState,
        tile: Tile,
    ): List<End> =
        when {
            !canPlay(round, tile) -> emptyList()
            round.line.isEmpty -> listOf(End.LEFT)
            else -> End.entries.filter { round.line.fits(tile, it) }
        }

    /**
     * Les bouts qui donnent des coups différents pour [tile] : quand les deux bouts portent le même
     * numéro, un seul compte, celui du côté le plus court de la chaîne (elle reste équilibrée à l'écran).
     */
    fun choices(
        round: RoundState,
        tile: Tile,
    ): List<End> {
        val ends = endsFor(round, tile)
        if (ends.size < 2 || round.line.end(End.LEFT) != round.line.end(End.RIGHT)) return ends
        return listOf(shorterSide(round))
    }

    /** Le bout dont le bras de chaîne est le plus court. */
    fun shorterSide(round: RoundState): End {
        val line = round.line
        return if (line.origin <= line.size - 1 - line.origin) End.LEFT else End.RIGHT
    }

    /** Tous les coups permis au joueur du tour (bouder seulement si rien ne va). */
    fun legal(round: RoundState): List<Action> {
        if (round.status == Status.OVER) return emptyList()
        val plays = playable(round).flatMap { tile -> choices(round, tile).map { Action.Play(tile, it) } }
        return plays.ifEmpty { listOf(Action.Pass) }
    }

    fun apply(
        state: MatchState,
        action: Action,
    ): Outcome {
        if (state.status == Status.OVER) return Outcome.Refused(Refusal.GAME_OVER)
        val round = state.round
        if (round.status == Status.OVER) return Outcome.Refused(Refusal.ROUND_OVER)
        return when (action) {
            is Action.Play -> play(state, action)
            Action.Pass -> pass(state)
        }
    }

    private fun play(
        state: MatchState,
        action: Action.Play,
    ): Outcome {
        val round = state.round
        val end = if (round.line.isEmpty) End.LEFT else action.end
        refusal(round, action.tile, end)?.let { return Outcome.Refused(it) }
        val seat = round.turn
        val hand = round.handOf(seat) - action.tile
        val next =
            round.copy(
                hands = round.hands.replace(seat, hand),
                line = round.line.add(action.tile, end, seat),
                opener = null,
                passes = 0,
                moves = round.moves + 1,
            )
        val events = mutableListOf<TableEvent>(TableEvent.Played(seat, action.tile, end))
        if (hand.isEmpty()) return Outcome.Done(Scoring.finish(state, next, seat, events), events)
        return Outcome.Done(state.copy(round = next.copy(turn = next.next(seat))), events)
    }

    private fun pass(state: MatchState): Outcome {
        val round = state.round
        if (!mustPass(round)) return Outcome.Refused(Refusal.MUST_PLAY)
        val seat = round.turn
        val bits = round.line.ends.fold(round.passedOn[seat]) { m, v -> m or (1 shl v) }
        val next = round.copy(passes = round.passes + 1, passedOn = round.passedOn.replace(seat, bits), moves = round.moves + 1)
        val events = mutableListOf<TableEvent>(TableEvent.Passed(seat))
        if (next.passes >= round.players) return Outcome.Done(Scoring.finish(state, next, null, events), events)
        return Outcome.Done(state.copy(round = next.copy(turn = next.next(seat))), events)
    }

    /** Distribue la manche suivante, ouverte par le gagnant de la précédente. */
    fun nextRound(state: MatchState): Outcome {
        if (state.status == Status.OVER) return Outcome.Refused(Refusal.GAME_OVER)
        if (!state.betweenRounds) return Outcome.Refused(Refusal.NOT_YOUR_TURN)
        val starter = Scoring.nextStarter(state)
        val round = Deal.round(state.config, state.round.round + 1, starter)
        val events = listOf<TableEvent>(TableEvent.Dealt(round.round, starter))
        return Outcome.Done(state.copy(round = round), events)
    }

    internal fun <T> List<T>.replace(
        index: Int,
        value: T,
    ): List<T> = toMutableList().also { it[index] = value }
}
