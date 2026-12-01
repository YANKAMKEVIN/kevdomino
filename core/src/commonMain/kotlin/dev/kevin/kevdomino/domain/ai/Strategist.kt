package dev.kevin.kevdomino.domain.ai

import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kevdomino.domain.rules.Scoring

/** Ce que vaut un coup, et pourquoi : le conseiller en tire l'explication de l'indice. */
data class Evaluation(
    val move: Action.Play,
    val total: Double,
    /** Se débarrasser des gros points. */
    val dump: Double = 0.0,
    /** Placer un double tant qu'il trouve sa place. */
    val double: Double = 0.0,
    /** Garder des dominos qui suivent et des numéros variés. */
    val keep: Double = 0.0,
    /** Faire bouder l'adversaire suivant (et laisser jouer le partenaire). */
    val block: Double = 0.0,
    /** Fermer la partie quand son équipe est la plus légère. */
    val close: Double = 0.0,
    /** Le dernier domino : la manche est gagnée. */
    val win: Boolean = false,
    /** Le suivant ne pourra sûrement pas jouer, faute de ce numéro (ou `null`). */
    val starves: Int? = null,
)

/**
 * Jeu réfléchi : Tonton Ablaye (qui garde une main variée) et Mami Adjoa (qui, en plus, compte les
 * dominos sortis et retient qui a boudé sur quoi). C'est aussi Mami Adjoa qui souffle les indices au
 * joueur, et qui vérifie dans les tests que chaque défi se gagne.
 */
object Strategist {
    fun choose(
        view: SeatView,
        counting: Boolean,
    ): Action = best(view, counting)?.move ?: Action.Pass

    fun best(
        view: SeatView,
        counting: Boolean,
    ): Evaluation? = view.moves.map { evaluate(view, it, counting) }.maxByOrNull { it.total }

    fun evaluate(
        view: SeatView,
        move: Action.Play,
        counting: Boolean,
    ): Evaluation {
        val rest = view.hand - move.tile
        if (rest.isEmpty()) return Evaluation(move, WIN, win = true)
        val (a, b) = view.endsAfter(move)
        val dump = move.tile.pips * DUMP
        val double = if (move.tile.isDouble) DOUBLE else 0.0
        val follow = rest.count { it.has(a) || it.has(b) }
        val variety = rest.flatMap { listOf(it.low, it.high) }.distinct().size
        val keep = follow * FOLLOW + variety * VARIETY
        if (!counting) return Evaluation(move, dump + double + keep, dump, double, keep)
        val deadA = view.hiddenWith(a) == 0
        val deadB = view.hiddenWith(b) == 0
        var block = 0.0
        var close = 0.0
        if (deadA && deadB) {
            if (rest.none { it.has(a) || it.has(b) }) {
                close = if (lighter(view, rest)) CLOSE_GAIN else -CLOSE_GAIN
            } else {
                block += STARVE_ALL
            }
        }
        val chance = view.chanceToPlay(view.next, a, b)
        block += (1 - chance) * if (view.handSize(view.next) <= 2) DANGER_CLOSE else DANGER_FAR
        view.partner?.let { block += view.chanceToPlay(it, a, b) * PARTNER }
        val starves = if (chance == 0.0) (if (deadA || view.round.passedOn(view.next, a)) a else b) else null
        return Evaluation(move, dump + double + keep + block + close, dump, double, keep, block, close, starves = starves)
    }

    /**
     * Mon équipe pèse-t-elle moins que l'autre si la partie se ferme maintenant ? Je connais ma main ;
     * pour les autres, j'estime d'après le poids moyen des dominos que je n'ai pas vus.
     */
    private fun lighter(
        view: SeatView,
        rest: List<Tile>,
    ): Boolean {
        val unseen = view.unseen
        val average = if (unseen.isEmpty()) 0.0 else unseen.sumOf { it.pips }.toDouble() / unseen.size
        var mine = Scoring.pips(rest).toDouble()
        var theirs = 0.0
        for (seat in 0 until view.players) {
            if (seat == view.seat) continue
            val guess = view.handSize(seat) * average
            if (view.match.config.team(seat) == view.team) mine += guess else theirs += guess
        }
        return mine < theirs
    }

    /** Le domino le plus lourd, les doubles d'abord à égalité (le jeu de Bintou). */
    fun heaviest(view: SeatView): Action.Play? =
        view.moves.maxWithOrNull(compareBy({ it.tile.pips }, { it.tile.isDouble }, { evaluate(view, it, false).keep }))

    private const val WIN = 1_000.0
    private const val DUMP = 1.0
    private const val DOUBLE = 4.0
    private const val FOLLOW = 2.5
    private const val VARIETY = 1.5
    private const val STARVE_ALL = 25.0
    private const val CLOSE_GAIN = 60.0
    private const val DANGER_CLOSE = 30.0
    private const val DANGER_FAR = 9.0
    private const val PARTNER = 6.0
}
