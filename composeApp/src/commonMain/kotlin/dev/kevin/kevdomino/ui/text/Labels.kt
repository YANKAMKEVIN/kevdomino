package dev.kevin.kevdomino.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevdomino.domain.campaign.Feature
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.MatchConfig
import dev.kevin.kevdomino.domain.model.Opponent
import dev.kevin.kevdomino.domain.model.Seat
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.end_left
import dev.kevin.kevdomino.resources.end_right
import dev.kevin.kevdomino.resources.end_target
import dev.kevin.kevdomino.resources.feature_boude
import dev.kevin.kevdomino.resources.feature_boude_text
import dev.kevin.kevdomino.resources.feature_hundred
import dev.kevin.kevdomino.resources.feature_hundred_text
import dev.kevin.kevdomino.resources.feature_points
import dev.kevin.kevdomino.resources.feature_points_text
import dev.kevin.kevdomino.resources.feature_teams
import dev.kevin.kevdomino.resources.feature_teams_text
import dev.kevin.kevdomino.resources.feature_tournament
import dev.kevin.kevdomino.resources.feature_tournament_text
import dev.kevin.kevdomino.resources.line_empty
import dev.kevin.kevdomino.resources.line_label
import dev.kevin.kevdomino.resources.opponent_ablaye
import dev.kevin.kevdomino.resources.opponent_ablaye_text
import dev.kevin.kevdomino.resources.opponent_adjoa
import dev.kevin.kevdomino.resources.opponent_adjoa_text
import dev.kevin.kevdomino.resources.opponent_bintou
import dev.kevin.kevdomino.resources.opponent_bintou_text
import dev.kevin.kevdomino.resources.opponent_sekou
import dev.kevin.kevdomino.resources.opponent_sekou_text
import dev.kevin.kevdomino.resources.player_name
import dev.kevin.kevdomino.resources.stage_0
import dev.kevin.kevdomino.resources.stage_1
import dev.kevin.kevdomino.resources.stage_2
import dev.kevin.kevdomino.resources.stage_3
import dev.kevin.kevdomino.resources.stage_4
import dev.kevin.kevdomino.resources.stage_5
import dev.kevin.kevdomino.resources.state_playable
import dev.kevin.kevdomino.resources.state_waiting
import dev.kevin.kevdomino.resources.team_them
import dev.kevin.kevdomino.resources.team_us
import dev.kevin.kevdomino.resources.tile_double
import dev.kevin.kevdomino.resources.tile_label
import dev.kevin.kevdomino.resources.win_title_0
import dev.kevin.kevdomino.resources.win_title_1
import dev.kevin.kevdomino.resources.win_title_2
import dev.kevin.kevdomino.resources.win_title_3
import dev.kevin.kevdomino.resources.win_title_4
import dev.kevin.kevdomino.resources.win_title_5
import dev.kevin.kevdomino.resources.win_title_6
import dev.kevin.kevdomino.resources.win_title_7
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** « le 3-5 » ou « le double 4 », pour les lecteurs d'écran et les conseils. */
@Composable
fun tileLabel(tile: Tile): String =
    if (tile.isDouble) {
        stringResource(Res.string.tile_double, tile.low)
    } else {
        stringResource(Res.string.tile_label, tile.low, tile.high)
    }

/** « à gauche » ou « à droite ». */
@Composable
fun endName(end: End): String = stringResource(if (end == End.LEFT) Res.string.end_left else Res.string.end_right)

/** Cible tactile d'un bout : « Poser à gauche, sur le 4 ». */
@Composable
fun endLabel(
    end: End,
    value: Int?,
): String = stringResource(Res.string.end_target, endName(end), value ?: 0)

/** La chaîne dite au lecteur d'écran : ses deux bouts ouverts et sa longueur. */
@Composable
fun lineLabel(
    left: Int?,
    right: Int?,
    count: Int,
): String =
    if (left == null || right == null) {
        stringResource(Res.string.line_empty)
    } else {
        stringResource(Res.string.line_label, left, right, count)
    }

val Opponent.label: StringResource
    get() =
        when (this) {
            Opponent.SEKOU -> Res.string.opponent_sekou
            Opponent.BINTOU -> Res.string.opponent_bintou
            Opponent.ABLAYE -> Res.string.opponent_ablaye
            Opponent.ADJOA -> Res.string.opponent_adjoa
        }

/** Sa façon de jouer, en une phrase. */
val Opponent.blurb: StringResource
    get() =
        when (this) {
            Opponent.SEKOU -> Res.string.opponent_sekou_text
            Opponent.BINTOU -> Res.string.opponent_bintou_text
            Opponent.ABLAYE -> Res.string.opponent_ablaye_text
            Opponent.ADJOA -> Res.string.opponent_adjoa_text
        }

/** Nom de la personne assise à une place : le voisin, ou « Joueur 1 / 2 » à deux. */
@Composable
fun seatName(seat: Seat): String =
    when (seat) {
        is Seat.Bot -> stringResource(seat.opponent.label)
        is Seat.Human -> stringResource(Res.string.player_name, seat.index + 1)
    }

/**
 * Nom d'une équipe : « Nous » et « Eux » quand on joue contre les voisins ; à deux sur le même écran,
 * le nom de chaque joueur.
 */
@Composable
fun teamName(
    team: Int,
    config: MatchConfig,
): String {
    val humans = config.seats.count { it is Seat.Human }
    if (humans > 1 && config.players == 2) return seatName(config.seats[team])
    return stringResource(if (team == 0) Res.string.team_us else Res.string.team_them)
}

val Feature.label: StringResource
    get() =
        when (this) {
            Feature.BOUDE -> Res.string.feature_boude
            Feature.POINTS -> Res.string.feature_points
            Feature.HUNDRED -> Res.string.feature_hundred
            Feature.TEAMS -> Res.string.feature_teams
            Feature.TOURNAMENT -> Res.string.feature_tournament
        }

/** La nouveauté expliquée en une phrase. */
val Feature.text: StringResource
    get() =
        when (this) {
            Feature.BOUDE -> Res.string.feature_boude_text
            Feature.POINTS -> Res.string.feature_points_text
            Feature.HUNDRED -> Res.string.feature_hundred_text
            Feature.TEAMS -> Res.string.feature_teams_text
            Feature.TOURNAMENT -> Res.string.feature_tournament_text
        }

/** Nom d'une étape de la campagne. */
fun stageName(stage: Int): StringResource =
    when (stage) {
        0 -> Res.string.stage_0
        1 -> Res.string.stage_1
        2 -> Res.string.stage_2
        3 -> Res.string.stage_3
        4 -> Res.string.stage_4
        else -> Res.string.stage_5
    }

/** Titres de victoire : ils tournent d'une partie à l'autre. */
fun victoryTitle(index: Int): StringResource =
    when (index) {
        0 -> Res.string.win_title_0
        1 -> Res.string.win_title_1
        2 -> Res.string.win_title_2
        3 -> Res.string.win_title_3
        4 -> Res.string.win_title_4
        5 -> Res.string.win_title_5
        6 -> Res.string.win_title_6
        else -> Res.string.win_title_7
    }

/** État d'un domino de la main, dit au lecteur d'écran. */
enum class StateText { PLAYABLE, NOT_PLAYABLE }

@Composable
fun stateText(state: StateText): String =
    stringResource(if (state == StateText.PLAYABLE) Res.string.state_playable else Res.string.state_waiting)
