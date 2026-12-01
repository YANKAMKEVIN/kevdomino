package dev.kevin.kevdomino.domain.campaign

import dev.kevin.kevdomino.domain.model.Action
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.Opponent
import dev.kevin.kevdomino.domain.model.Rig
import dev.kevin.kevdomino.domain.model.Tile

/** Ce que le premier passage d'un défi apprend au joueur : une règle à la fois, en jouant. */
enum class Lesson {
    /** Poser un domino : le même numéro touche le même numéro. */
    PLAY,

    /** La chaîne a deux bouts : on pose à l'un ou à l'autre. */
    TWO_ENDS,

    /** Rien ne va : on boude. */
    BOUDE,

    /** Faire domino rapporte les points restant chez l'adversaire. */
    POINTS,

    /** Plus personne ne peut jouer : la partie est fermée, la main la plus légère gagne. */
    CLOSED,

    /** À quatre, le partenaire d'en face joue avec toi. */
    PARTNER,

    /** Compter les numéros sortis pour faire bouder l'adversaire. */
    COUNT,
}

/** Une manche arrangée qui apprend une règle : les dominos, le score visé et les gestes que la main fantôme montre. */
data class Tutorial(
    val lesson: Lesson,
    /** Les voisins, dans l'ordre des places 1, 2 (le partenaire à quatre) et 3. */
    val opponents: List<Opponent>,
    val rig: Rig,
    val target: Int,
    val script: List<Action>,
)

/** Les sept manches arrangées de la campagne (défis 1, 2, 11, 21, 31, 41 et 51). */
object Tutorials {
    private fun t(
        a: Int,
        b: Int,
    ) = Tile.of(a, b)

    private fun play(
        a: Int,
        b: Int,
        end: End = End.LEFT,
    ) = Action.Play(t(a, b), end)

    private val S = Opponent.SEKOU
    private val B = Opponent.BINTOU
    private val A = Opponent.ABLAYE
    private val D = Opponent.ADJOA

    val BY_NUMBER: Map<Int, Tutorial> =
        mapOf(
            // Un geste : le 3-5 va sur le double 3, la main est vide, domino !
            1 to
                Tutorial(
                    Lesson.PLAY,
                    listOf(S),
                    Rig(listOf(listOf(t(3, 5)), listOf(t(6, 6), t(5, 6), t(4, 6), t(1, 2))), listOf(t(3, 3))),
                    0,
                    listOf(play(3, 5)),
                ),
            // Le 1-6 ne va que du côté du 1 ; Sékou pose au bout du 4, puis le double 6 termine.
            2 to
                Tutorial(
                    Lesson.TWO_ENDS,
                    listOf(S),
                    Rig(listOf(listOf(t(1, 6), t(6, 6)), listOf(t(0, 4), t(2, 2), t(3, 5), t(2, 3))), listOf(t(1, 4))),
                    0,
                    listOf(play(1, 6), play(6, 6)),
                ),
            // Rien ne va sur le double 5 : on boude ; Sékou ouvre le 3, et nos deux dominos passent.
            11 to
                Tutorial(
                    Lesson.BOUDE,
                    listOf(S),
                    Rig(listOf(listOf(t(2, 3), t(0, 2)), listOf(t(3, 5), t(6, 6), t(1, 1))), listOf(t(5, 5))),
                    0,
                    listOf(Action.Pass, play(2, 3), play(0, 2)),
                ),
            // Domino d'un coup : les 33 points de Bintou passent la barre des 25.
            21 to
                Tutorial(
                    Lesson.POINTS,
                    listOf(B),
                    Rig(listOf(listOf(t(1, 4)), listOf(t(6, 6), t(5, 6), t(5, 5))), listOf(t(4, 4))),
                    POINTS_TARGET,
                    listOf(play(1, 4)),
                ),
            // Le 5-6 au bout du 5 : tous les 6 sont sortis, personne ne peut plus jouer. Partie fermée, et la main la plus légère gagne.
            31 to
                Tutorial(
                    Lesson.CLOSED,
                    listOf(B),
                    Rig(
                        listOf(listOf(t(5, 6), t(0, 0)), listOf(t(5, 5), t(4, 4), t(3, 5))),
                        listOf(t(2, 6), t(1, 2), t(1, 6), t(3, 6), t(0, 3), t(0, 6), t(6, 6), t(4, 6), t(4, 5)),
                    ),
                    CLOSED_TARGET,
                    listOf(play(5, 6, End.RIGHT), Action.Pass),
                ),
            // À quatre : Sékou boude sur le 4, et Tonton Ablaye, ton partenaire, fait domino.
            41 to
                Tutorial(
                    Lesson.PARTNER,
                    listOf(S, A, B),
                    Rig(
                        listOf(
                            listOf(t(3, 4), t(0, 1)),
                            listOf(t(6, 6), t(5, 6), t(1, 1)),
                            listOf(t(2, 4)),
                            listOf(t(5, 5), t(2, 2), t(0, 5)),
                        ),
                        listOf(t(3, 3)),
                    ),
                    0,
                    listOf(play(3, 4)),
                ),
            // Les 4 sont presque tous sortis : le 3-4 fait bouder Mami Adjoa, ton partenaire termine.
            51 to
                Tutorial(
                    Lesson.COUNT,
                    listOf(D, A, B),
                    Rig(
                        listOf(
                            listOf(t(3, 4), t(3, 6)),
                            listOf(t(5, 6), t(0, 2), t(6, 6)),
                            listOf(t(2, 4)),
                            listOf(t(5, 5), t(0, 0), t(2, 3)),
                        ),
                        listOf(t(1, 4), t(4, 4), t(4, 5), t(3, 5)),
                    ),
                    0,
                    listOf(play(3, 4, End.RIGHT)),
                ),
        )

    private const val POINTS_TARGET = 25
    private const val CLOSED_TARGET = 10
}
