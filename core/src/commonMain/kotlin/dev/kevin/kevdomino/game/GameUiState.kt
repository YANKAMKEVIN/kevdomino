package dev.kevin.kevdomino.game

import dev.kevin.kevdomino.domain.ai.Advice
import dev.kevin.kevdomino.domain.campaign.Feature
import dev.kevin.kevdomino.domain.campaign.Lesson
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.MatchState
import dev.kevin.kevdomino.domain.model.Refusal
import dev.kevin.kevdomino.domain.model.RoundResult
import dev.kevin.kevdomino.domain.model.Seat
import dev.kevin.kevdomino.domain.model.TableSetup
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kevdomino.domain.session.Tip
import dev.kevin.kevdomino.scene.CueKind

/** Ce qu'on joue : un défi de la campagne, le défi du jour, ou une partie libre (seul ou à deux). */
sealed interface GameMode {
    data class Challenge(
        val number: Int,
    ) : GameMode

    data class Daily(
        val day: Long,
    ) : GameMode

    data class Table(
        val setup: TableSetup,
        val seed: Long,
    ) : GameMode
}

/** Fenêtre affichée par-dessus la table (la table ne bouge jamais). */
sealed interface Overlay {
    data object None : Overlay

    data object Pause : Overlay

    /** À deux sur le même écran : passer le téléphone sans montrer sa main. */
    data class Handover(
        /** Joueur humain (0 ou 1) qui doit prendre le téléphone. */
        val human: Int,
    ) : Overlay

    /** Fin de manche : le comptage, les scores, puis « manche suivante ». */
    data class RoundOver(
        val result: RoundResult,
        /** Scores avant la manche, et après. */
        val before: List<Int>,
        val after: List<Int>,
        val target: Int,
        /** Numéro de la manche finie (1, 2…). */
        val round: Int,
    ) : Overlay

    data class Won(
        val stars: Int,
        /** Numéro du titre de victoire (ils changent à chaque fois). */
        val title: Int,
        /** Défis restants avant le prochain coffre (campagne seulement). */
        val toChest: Int,
        /** Étape dont le coffre vient de s'ouvrir (avec une nouvelle nappe), ou -1. */
        val chest: Int,
        /** Nouveauté qui arrive au défi suivant. */
        val unlocks: Feature?,
        /** Série de jours après ce défi du jour, ou 0. */
        val streak: Int,
        /** À deux en duel : le joueur humain (0 ou 1) qui gagne ; sinon 0. */
        val human: Int,
        /** Manches jouées et perdues. */
        val rounds: Int,
        val roundsLost: Int,
        val scores: List<Int>,
        val hints: Int,
        val seed: Long,
        val fingerprint: String,
    ) : Overlay

    data class Lost(
        /** Qui a gagné (le voisin de la place 1). */
        val winner: Seat,
        /** La règle à retenir. */
        val tip: Tip,
        val scores: List<Int>,
        val seed: Long,
        val fingerprint: String,
    ) : Overlay
}

/** Ce que la main fantôme montre pendant un tutoriel. */
sealed interface Pointer {
    data class AtTile(
        val tile: Tile,
    ) : Pointer

    data class AtEnd(
        val end: End,
    ) : Pointer

    data object AtPass : Pointer
}

/** Un coup refusé : l'écran dit pourquoi, le domino tremble. */
data class Refused(
    val reason: Refusal,
    val tile: Tile?,
    /** Change à chaque refus, pour rejouer l'effet. */
    val stamp: Int,
)

data class GameUiState(
    val mode: GameMode,
    val match: MatchState,
    /** Place dont la main est montrée en bas (à deux, celle du joueur qui tient le téléphone). */
    val viewer: Int = 0,
    /** Dominos du joueur du bas qu'il peut poser maintenant (aide : ils se soulèvent). */
    val playable: Set<Tile> = emptySet(),
    /** C'est au joueur du bas de jouer. */
    val myTurn: Boolean = false,
    /** Le joueur du bas n'a rien qui va : il doit bouder. */
    val mustPass: Boolean = false,
    /** Place du voisin qui réfléchit, ou `null`. */
    val thinking: Int? = null,
    /** Domino choisi qui peut aller aux deux bouts : on attend le bout. */
    val selected: Tile? = null,
    val choices: List<End> = emptyList(),
    val hint: Advice? = null,
    val refused: Refused? = null,
    val lesson: Lesson? = null,
    val pointer: Pointer? = null,
    val overlay: Overlay = Overlay.None,
    /** Prochaine nouveauté de la campagne, annoncée sous la table. */
    val upcoming: Feature? = null,
    val seed: Long = 0,
    val fingerprint: String = "",
)

sealed interface GameEvent {
    data class TileTapped(
        val tile: Tile,
    ) : GameEvent

    data class EndTapped(
        val end: End,
    ) : GameEvent

    data object PassClicked : GameEvent

    data object NextRoundClicked : GameEvent

    data object HintClicked : GameEvent

    data object RestartClicked : GameEvent

    data object PauseClicked : GameEvent

    data object ResumeClicked : GameEvent

    data object HandoverConfirmed : GameEvent

    /** Gérés par l'écran (navigation) : défi suivant ou nouvelle partie, et retour à l'accueil. */
    data object NextClicked : GameEvent

    data object HomeClicked : GameEvent
}

/** Sons et vibrations de la table (fournis par l'appli, muets en test). */
interface TableFeedback {
    fun cue(kind: CueKind)

    fun refused()

    fun hint()

    fun turn()

    fun win()

    fun lose()

    object Silent : TableFeedback {
        override fun cue(kind: CueKind) = Unit

        override fun refused() = Unit

        override fun hint() = Unit

        override fun turn() = Unit

        override fun win() = Unit

        override fun lose() = Unit
    }
}
