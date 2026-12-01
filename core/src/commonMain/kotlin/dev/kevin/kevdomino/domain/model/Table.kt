package dev.kevin.kevdomino.domain.model

/** Les quatre voisins du quartier, du plus tendre au plus redoutable. */
enum class Opponent {
    /** Le petit Sékou joue au feeling : un domino au hasard, de préférence un gros. */
    SEKOU,

    /** Bintou est pressée : elle se débarrasse de ses plus gros dominos d'abord. */
    BINTOU,

    /** Tonton Ablaye garde une main variée pour ne jamais bouder. */
    ABLAYE,

    /** Mami Adjoa compte les dominos sortis : elle sait qui va bouder, et quand fermer le jeu. */
    ADJOA,
}

/** Qui est assis à une place de la table. */
sealed interface Seat {
    /** Un joueur humain ; [index] le distingue à deux sur le même écran (0 ou 1). */
    data class Human(
        val index: Int = 0,
    ) : Seat

    data class Bot(
        val opponent: Opponent,
    ) : Seat
}

/** Le duel (un contre un, quatorze dominos dorment) ou la table à quatre, par équipes de deux. */
enum class Format(
    val players: Int,
) {
    DUEL(2),
    TEAMS(4),
    ;

    companion object {
        fun of(players: Int): Format = if (players == TEAMS.players) TEAMS else DUEL
    }
}

/**
 * Tout ce qui définit une partie : les places (la 0 est en bas de l'écran ; à quatre, 0 et 2 font
 * équipe contre 1 et 3), le score à atteindre et la graine. Même configuration, mêmes coups : même
 * partie, au domino près. [target] = 0 : la partie se joue en une seule manche gagnée.
 */
data class MatchConfig(
    val seats: List<Seat>,
    val target: Int,
    val seed: Long,
    /** Première manche arrangée (tutoriels) : mains, chaîne déjà posée et premier joueur imposés. */
    val rig: Rig? = null,
) {
    val players: Int get() = seats.size

    val format: Format get() = Format.of(players)

    /** Équipe d'une place : 0 (la place du bas et son partenaire) ou 1. */
    fun team(seat: Int): Int = seat % 2

    /** Une partie en une seule manche. */
    val singleRound: Boolean get() = target <= 0

    companion object {
        const val HAND = 7
        const val TEAMS = 2
    }
}

/** Première manche arrangée : dominos imposés, le reste est mélangé avec la graine. */
data class Rig(
    /** Main imposée de chaque place (une main vide est complétée par la donne). */
    val hands: List<List<Tile>>,
    /** Dominos déjà posés, de gauche à droite (le premier de la liste est au centre). */
    val line: List<Tile> = emptyList(),
    /** Place qui joue en premier. */
    val starter: Int = 0,
)

enum class Status { PLAYING, OVER }

/** Comment une manche s'est finie. */
data class RoundResult(
    /** Équipe qui gagne la manche (`null` : partie fermée à égalité, personne ne marque). */
    val team: Int?,
    val points: Int,
    /** Place qui a posé son dernier domino (`null` : la partie s'est fermée, personne ne pouvait jouer). */
    val domino: Int?,
    /** Points restant dans chaque main, place par place. */
    val pips: List<Int>,
    /** Les mains en fin de manche, pour les montrer. */
    val hands: List<List<Tile>>,
) {
    val blocked: Boolean get() = domino == null
}

/**
 * État d'une manche. La place [turn] doit poser un domino à un bout de la chaîne, ou bouder si aucun
 * ne va. [passedOn] retient, pour chaque place, les numéros sur lesquels elle a boudé (un bit par
 * numéro) : c'est ce que les joueurs attentifs comptent.
 */
data class RoundState(
    val config: MatchConfig,
    val round: Int,
    val hands: List<List<Tile>>,
    /** En duel, les dominos qui dorment (personne ne les voit ni ne les pioche). */
    val sleeping: List<Tile>,
    val line: Line,
    val turn: Int,
    /** Domino imposé pour ouvrir la manche (le plus gros double de la première manche). */
    val opener: Tile? = null,
    /** Places qui ont boudé d'affilée : quand tout le monde boude, la partie est fermée. */
    val passes: Int = 0,
    val passedOn: List<Int> = List(config.players) { 0 },
    /** Coups joués dans la manche (poses et bouderies). */
    val moves: Int = 0,
    val status: Status = Status.PLAYING,
    val result: RoundResult? = null,
) {
    val players: Int get() = config.players

    fun handOf(seat: Int): List<Tile> = hands[seat]

    fun next(from: Int = turn): Int = (from + 1) % players

    /** La place a-t-elle déjà boudé sur le numéro [value] ? */
    fun passedOn(
        seat: Int,
        value: Int,
    ): Boolean = passedOn[seat] and (1 shl value) != 0
}

/** Une partie : les manches s'enchaînent jusqu'au score visé. */
data class MatchState(
    val config: MatchConfig,
    val round: RoundState,
    /** Score de chaque équipe (0 : la place du bas et son partenaire). */
    val scores: List<Int> = List(MatchConfig.TEAMS) { 0 },
    /** Les manches finies, dans l'ordre. */
    val history: List<RoundResult> = emptyList(),
    val status: Status = Status.PLAYING,
    val winner: Int? = null,
) {
    /** La manche est finie mais la partie continue : on attend « manche suivante ». */
    val betweenRounds: Boolean get() = status == Status.PLAYING && round.status == Status.OVER
}

/** Ce qu'un joueur peut faire à son tour. */
sealed interface Action {
    /** Poser [tile] au bout [end] (sur une table vide, le bout ne compte pas). */
    data class Play(
        val tile: Tile,
        val end: End = End.LEFT,
    ) : Action

    /** Bouder : aucun domino ne va, on passe son tour. */
    data object Pass : Action
}

/** Ce qui s'est passé pendant un coup, dans l'ordre : l'écran l'anime tel quel. */
sealed interface TableEvent {
    data class Played(
        val seat: Int,
        val tile: Tile,
        val end: End,
    ) : TableEvent

    data class Passed(
        val seat: Int,
    ) : TableEvent

    /** [seat] a posé son dernier domino : son équipe marque [points]. */
    data class Dominoed(
        val seat: Int,
        val points: Int,
    ) : TableEvent

    /** Personne ne peut plus jouer : l'équipe la plus légère marque (personne à égalité). */
    data class Blocked(
        val team: Int?,
        val points: Int,
    ) : TableEvent

    /** Une nouvelle manche est distribuée ; [starter] commence. */
    data class Dealt(
        val round: Int,
        val starter: Int,
    ) : TableEvent

    data class MatchWon(
        val team: Int,
    ) : TableEvent
}

/** Pourquoi un coup est refusé : l'écran l'explique en une phrase. */
enum class Refusal {
    NOT_YOUR_TURN,

    /** Le domino ne va à aucun bout. */
    NO_MATCH,

    /** Le domino va, mais à l'autre bout. */
    WRONG_END,

    /** La manche s'ouvre avec le plus gros double. */
    MUST_OPEN,

    /** On ne boude que si aucun domino ne va. */
    MUST_PLAY,

    NOT_IN_HAND,

    /** La manche est finie : on attend la suivante. */
    ROUND_OVER,

    GAME_OVER,
}

sealed interface Outcome {
    data class Done(
        val state: MatchState,
        val events: List<TableEvent>,
    ) : Outcome

    data class Refused(
        val reason: Refusal,
    ) : Outcome
}
