package dev.kevin.kevdomino.domain.ai

import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.MatchState
import dev.kevin.kevdomino.domain.model.RoundState
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kevdomino.domain.rules.Rules
import dev.kevin.kit.random.Mulberry32
import kotlin.math.pow

/**
 * Ce qu'un joueur assis à la place du tour a le droit de savoir : sa main, la chaîne posée, le nombre
 * de dominos des autres, les numéros sur lesquels chacun a boudé et les scores. Les adversaires ne
 * lisent que cette vue : personne ne regarde dans la main du voisin.
 */
class SeatView(
    val match: MatchState,
) {
    val round: RoundState = match.round
    val seat: Int = round.turn
    val hand: List<Tile> = round.handOf(seat)
    val players: Int = round.players
    val moves: List<Action.Play> = Rules.legal(round).filterIsInstance<Action.Play>()
    val team: Int = match.config.team(seat)

    /** Le joueur suivant (toujours un adversaire). */
    val next: Int = round.next(seat)

    /** Le partenaire à quatre, sinon `null`. */
    val partner: Int? = if (players == 4) (seat + 2) % players else null

    fun handSize(of: Int): Int = round.handOf(of).size

    /** Dominos que ce joueur n'a jamais vus : ni dans sa main, ni sur la table. */
    val unseen: List<Tile> by lazy {
        val known = hand.toSet() + round.line.tiles.map { it.tile }
        Tile.ALL.filterNot { it in known }
    }

    /** Les numéros aux deux bouts après avoir posé [move]. */
    fun endsAfter(move: Action.Play): Pair<Int, Int> {
        val line = round.line.add(move.tile, move.end, seat)
        return requireNotNull(line.end(End.LEFT)) to requireNotNull(line.end(End.RIGHT))
    }

    /** Dominos encore cachés pour moi qui portent [value] : zéro, et ce numéro est « mort » pour les autres. */
    fun hiddenWith(value: Int): Int = unseen.count { it.has(value) }

    /**
     * Chance que [who] puisse poser sur les bouts [a] et [b], d'après les dominos cachés : un numéro
     * sur lequel il a déjà boudé ne compte plus pour lui.
     */
    fun chanceToPlay(
        who: Int,
        a: Int,
        b: Int,
        without: Tile? = null,
    ): Double {
        val pool = unseen.filter { it != without }
        if (pool.isEmpty()) return 0.0
        val open = setOf(a, b).filterNot { round.passedOn(who, it) }
        if (open.isEmpty()) return 0.0
        val matching = pool.count { t -> open.any { t.has(it) } }
        if (matching == 0) return 0.0
        val single = matching.toDouble() / pool.size
        return 1 - (1 - single).pow(handSize(who))
    }

    /** Tirage propre à ce coup et à cette place : la même position donne toujours la même décision. */
    fun random(): Mulberry32 =
        Mulberry32(match.config.seed * SEED_MULT + round.round * ROUND_MULT + round.moves * MOVE_MULT + seat * SEAT_MULT + 1)

    private companion object {
        const val SEED_MULT = 7_919L
        const val ROUND_MULT = 977L
        const val MOVE_MULT = 31L
        const val SEAT_MULT = 7L
    }
}
