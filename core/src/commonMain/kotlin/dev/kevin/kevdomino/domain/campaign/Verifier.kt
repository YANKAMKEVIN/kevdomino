package dev.kevin.kevdomino.domain.campaign

import dev.kevin.kevdomino.domain.ai.Brains
import dev.kevin.kevdomino.domain.ai.SeatView
import dev.kevin.kevdomino.domain.ai.Strategist
import dev.kevin.kevdomino.domain.model.MatchConfig
import dev.kevin.kevdomino.domain.model.MatchState
import dev.kevin.kevdomino.domain.model.Opponent
import dev.kevin.kevdomino.domain.model.Outcome
import dev.kevin.kevdomino.domain.model.Seat
import dev.kevin.kevdomino.domain.model.Status
import dev.kevin.kevdomino.domain.rules.Deal
import dev.kevin.kevdomino.domain.rules.Rules

/**
 * Joue une partie jusqu'au bout, les places humaines tenues par un joueur virtuel. Sert à vérifier
 * qu'un défi se gagne (joué comme le conseiller, Mami Adjoa) et à en régler la difficulté (joué
 * comme les autres voisins).
 */
object Verifier {
    /** Équipe gagnante quand les places humaines jouent comme [player] (`null` : le conseiller). */
    fun winner(
        config: MatchConfig,
        player: Opponent? = null,
    ): Int? {
        var state = Deal.initial(config)
        while (state.status == Status.PLAYING) {
            state = step(state, player)
        }
        return state.winner
    }

    /** L'équipe du joueur gagne-t-elle en jouant comme [player] ? */
    fun humanWins(
        config: MatchConfig,
        player: Opponent? = null,
    ): Boolean = winner(config, player) == 0

    private fun step(
        state: MatchState,
        player: Opponent?,
    ): MatchState {
        if (state.betweenRounds) return (Rules.nextRound(state) as Outcome.Done).state
        val action =
            when (val seat = state.config.seats[state.round.turn]) {
                is Seat.Bot -> Brains.decide(state, seat.opponent)
                is Seat.Human -> if (player == null) Strategist.choose(SeatView(state), counting = true) else Brains.decide(state, player)
            }
        return (Rules.apply(state, action) as Outcome.Done).state
    }

    /** Première graine à partir de [from] dont la partie se gagne en jouant bien (au plus [tries] essais). */
    fun firstWinnable(
        from: Long,
        tries: Int = MAX_TRIES,
        build: (Long) -> MatchConfig,
    ): Long {
        for (i in 0 until tries) {
            if (humanWins(build(from + i))) return from + i
        }
        return from
    }

    private const val MAX_TRIES = 64
}
