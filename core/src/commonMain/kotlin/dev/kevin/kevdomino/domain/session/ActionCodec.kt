package dev.kevin.kevdomino.domain.session

import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.Tile

/**
 * Un geste du joueur en un entier, pour la sauvegarde : domino (0..27) × 2 + bout (0 gauche, 1 droit),
 * 56 pour bouder, 57 pour distribuer la manche suivante.
 */
object ActionCodec {
    const val PASS = Tile.COUNT * 2
    const val NEXT = PASS + 1

    fun encode(action: Action): Int =
        when (action) {
            Action.Pass -> PASS
            is Action.Play -> action.tile.id * 2 + action.end.ordinal
        }

    /** Décode un coup ; `null` pour [NEXT] ou pour un nombre qui ne veut rien dire (sauvegarde abîmée). */
    fun decode(code: Int): Action? =
        when (code) {
            PASS -> Action.Pass
            in 0 until PASS -> Action.Play(Tile.of(code / 2), End.entries[code % 2])
            else -> null
        }

    /** Le code est-il un geste connu (coup ou manche suivante) ? */
    fun isValid(code: Int): Boolean = code in 0..NEXT
}
