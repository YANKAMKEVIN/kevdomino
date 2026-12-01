package dev.kevin.kevdomino.domain.ai

import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.MatchState
import dev.kevin.kevdomino.domain.model.Opponent

/**
 * Les quatre voisins. Chacun décide à partir de la seule [SeatView] de sa place, et d'un tirage propre
 * au coup : une même position donne toujours la même décision (parties rejouables).
 */
object Brains {
    fun decide(
        state: MatchState,
        opponent: Opponent,
    ): Action {
        val view = SeatView(state)
        if (view.moves.isEmpty()) return Action.Pass
        return when (opponent) {
            Opponent.SEKOU -> sekou(view)
            Opponent.BINTOU -> Strategist.heaviest(view) ?: Action.Pass
            Opponent.ABLAYE -> Strategist.choose(view, counting = false)
            Opponent.ADJOA -> Strategist.choose(view, counting = true)
        }
    }

    /** Au feeling : un coup au hasard, les gros dominos un peu plus souvent. */
    private fun sekou(view: SeatView): Action {
        val random = view.random()
        val weights = view.moves.map { it.tile.pips + SEKOU_BASE }
        var pick = random.next() * weights.sum()
        for (i in weights.indices) {
            pick -= weights[i]
            if (pick < 0) return view.moves[i]
        }
        return view.moves.last()
    }

    private const val SEKOU_BASE = 3.0
}
