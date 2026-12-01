package dev.kevin.kevdomino.domain.model

import dev.kevin.kevdomino.domain.session.SavedRun

/** Réglages du joueur. Volumes dans 0..1. */
data class GameSettings(
    val music: Double = 0.45,
    val sfx: Double = 0.8,
    val haptics: Boolean = true,
)

/** Le défi du jour : partie en cours et série de jours gagnés d'affilée. */
data class DailyProgress(
    /** Jour (depuis 1970) de la partie en cours, si [run] existe. */
    val runDay: Long = 0,
    val run: SavedRun? = null,
    /** Dernier jour gagné, ou -1. */
    val lastWin: Long = -1,
    val streak: Int = 0,
    val bestStreak: Int = 0,
)

/**
 * Une partie libre telle que le joueur l'a réglée : duel ou table à quatre, adversaires (un en duel,
 * deux à quatre ; aucun à deux en duel), partenaire à quatre quand on joue seul, et score à atteindre.
 */
data class TableSetup(
    val format: Format = Format.DUEL,
    val opponents: List<Opponent> = listOf(Opponent.SEKOU),
    val partner: Opponent = Opponent.ABLAYE,
    /** Deux joueurs humains se passent le téléphone (face à face en duel, partenaires à quatre). */
    val duo: Boolean = false,
    /** Score à atteindre ; 0 : une seule manche. */
    val target: Int = DEFAULT_TARGET,
) {
    /** Nombre d'adversaires voulu à cette table. */
    val seatsForOpponents: Int
        get() =
            when {
                format == Format.TEAMS -> 2
                duo -> 0
                else -> 1
            }

    companion object {
        const val DEFAULT_TARGET = 100
        val TARGETS = listOf(0, 50, 100)
        val DUO = TableSetup(opponents = emptyList(), duo = true)
    }
}

/** Une partie libre en cours : son réglage, sa graine et les gestes joués. */
data class SavedTable(
    val setup: TableSetup,
    val seed: Long,
    val run: SavedRun,
)

/**
 * Progression du joueur. [level] est le prochain défi à jouer (1 au départ), [stars] les étoiles des
 * défis gagnés dans l'ordre, [run] la partie en cours sur [level].
 */
data class Progress(
    val level: Int = 1,
    val stars: List<Int> = emptyList(),
    val run: SavedRun? = null,
    val daily: DailyProgress = DailyProgress(),
    /** Partie libre en cours (seul ou à deux). */
    val table: SavedTable? = null,
    /** Derniers réglages de partie libre, seul et à deux. */
    val solo: TableSetup = TableSetup(),
    val duo: TableSetup = TableSetup.DUO,
    /** Nappe choisie (0 = celle de départ ; les autres s'ouvrent avec les coffres). */
    val cloth: Int = 0,
    /** Parties libres gagnées et jouées (contre des voisins). */
    val tableWins: Int = 0,
    val tablePlayed: Int = 0,
    val settings: GameSettings = GameSettings(),
    /** Nombre d'écritures : sert à vérifier qu'une sauvegarde plus récente n'est pas écrasée. */
    val writes: Long = 0,
) {
    val won: Int get() = level - 1

    val totalStars: Int get() = stars.sum()
}
