package dev.kevin.kevdomino.domain.ai

import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.MatchState
import dev.kevin.kevdomino.domain.model.Status
import dev.kevin.kevdomino.domain.model.Tile

/** Pourquoi l'indice conseille ce coup : c'est le raisonnement qui apprend à jouer. */
enum class Reason {
    /** Aucun domino ne va sur les deux bouts : il faut bouder. */
    MUST_PASS,

    /** La première manche s'ouvre avec le plus gros double. */
    OPEN,

    /** Un seul coup possible. */
    ONLY,

    /** C'est le dernier domino : domino ! */
    LAST,

    /** Le suivant n'a plus ce numéro (il a boudé dessus, ou tous sont sortis) : il va bouder. */
    STARVE,

    /** Plus personne ne pourra jouer, et ton équipe pèse moins : ferme la partie. */
    CLOSE,

    /** Un double se case mal : pose-le tant qu'il trouve sa place. */
    DOUBLE,

    /** Débarrasse-toi des gros points avant la fin de la manche. */
    HEAVY,

    /** Garde des dominos qui suivent sur les deux bouts. */
    KEEP,
}

/** Un indice : le coup conseillé (que le joueur fait lui-même) et sa raison. */
data class Advice(
    val action: Action,
    val reason: Reason,
    val tile: Tile? = null,
    val end: End? = null,
    /** Le numéro qui manque au suivant (raison [Reason.STARVE]). */
    val value: Int? = null,
    /** La place qui va bouder. */
    val target: Int? = null,
)

/** Le conseiller : Mami Adjoa souffle le coup et dit pourquoi. */
object Advisor {
    fun advise(state: MatchState): Advice? {
        if (state.status == Status.OVER || state.round.status == Status.OVER) return null
        val view = SeatView(state)
        val best = Strategist.best(view, counting = true) ?: return Advice(Action.Pass, Reason.MUST_PASS)
        val move = best.move
        val reason =
            when {
                state.round.opener != null -> Reason.OPEN
                best.win -> Reason.LAST
                view.moves.size == 1 -> Reason.ONLY
                best.close > 0 -> Reason.CLOSE
                best.starves != null -> Reason.STARVE
                best.double > 0 && best.double >= best.dump / 2 -> Reason.DOUBLE
                best.dump >= best.keep / 2 -> Reason.HEAVY
                else -> Reason.KEEP
            }
        return Advice(
            action = move,
            reason = reason,
            tile = move.tile,
            end = move.end.takeIf { !state.round.line.isEmpty },
            value = best.starves.takeIf { reason == Reason.STARVE },
            target = view.next.takeIf { reason == Reason.STARVE },
        )
    }
}
