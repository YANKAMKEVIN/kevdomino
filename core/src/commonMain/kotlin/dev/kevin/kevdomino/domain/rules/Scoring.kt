package dev.kevin.kevdomino.domain.rules

import dev.kevin.kevdomino.domain.model.MatchConfig
import dev.kevin.kevdomino.domain.model.MatchState
import dev.kevin.kevdomino.domain.model.RoundResult
import dev.kevin.kevdomino.domain.model.RoundState
import dev.kevin.kevdomino.domain.model.Status
import dev.kevin.kevdomino.domain.model.TableEvent
import dev.kevin.kevdomino.domain.model.Tile

/**
 * Le comptage de fin de manche. Qui pose son dernier domino fait marquer à son équipe les points
 * restant dans les mains adverses. Si la partie se ferme (plus personne ne peut jouer), l'équipe dont
 * les mains pèsent le moins marque les points de l'autre ; à égalité, personne ne marque. La partie
 * se gagne au premier score qui atteint la cible (ou à la première manche gagnée, en une manche).
 */
object Scoring {
    /** Au-delà, la partie s'arrête au meilleur score (n'arrive pas en jeu normal). */
    const val MAX_ROUNDS = 40

    fun pips(hand: List<Tile>): Int = hand.sumOf { it.pips }

    /** Points restant dans les mains de chaque équipe. */
    fun teamPips(round: RoundState): List<Int> =
        List(MatchConfig.TEAMS) { team ->
            round.hands.indices
                .filter { round.config.team(it) == team }
                .sumOf { pips(round.handOf(it)) }
        }

    /** Résultat d'une manche finie par [domino] (ou fermée si `null`). */
    fun result(
        round: RoundState,
        domino: Int?,
    ): RoundResult {
        val config = round.config
        val team = teamPips(round)
        val pips = round.hands.map { pips(it) }
        if (domino != null) {
            val winner = config.team(domino)
            return RoundResult(winner, team[1 - winner], domino, pips, round.hands)
        }
        val winner =
            when {
                team[0] < team[1] -> 0
                team[1] < team[0] -> 1
                else -> null
            }
        return RoundResult(winner, winner?.let { team[1 - it] } ?: 0, null, pips, round.hands)
    }

    /** Ferme la manche [round] et met la partie à jour (score, fin de partie). */
    fun finish(
        state: MatchState,
        round: RoundState,
        domino: Int?,
        events: MutableList<TableEvent>,
    ): MatchState {
        val result = result(round, domino)
        events += if (domino != null) TableEvent.Dominoed(domino, result.points) else TableEvent.Blocked(result.team, result.points)
        val scores = state.scores.toMutableList()
        result.team?.let { scores[it] += result.points }
        val history = state.history + result
        val done = round.copy(status = Status.OVER, result = result)
        val config = state.config
        val winner =
            when {
                result.team != null && (config.singleRound || scores[result.team] >= config.target) -> result.team
                history.size >= MAX_ROUNDS -> if (scores[1] > scores[0]) 1 else 0
                else -> null
            }
        if (winner == null) return state.copy(round = done, scores = scores, history = history)
        events += TableEvent.MatchWon(winner)
        return state.copy(round = done, scores = scores, history = history, status = Status.OVER, winner = winner)
    }

    /**
     * Qui ouvre la manche suivante : celui qui a fait domino ; après une partie fermée, le plus léger
     * de l'équipe gagnante (le plus léger de tous à égalité).
     */
    fun nextStarter(state: MatchState): Int {
        val result = requireNotNull(state.round.result)
        result.domino?.let { return it }
        val seats = result.pips.indices.filter { result.team == null || state.config.team(it) == result.team }
        return seats.minWith(compareBy({ result.pips[it] }, { it }))
    }
}
