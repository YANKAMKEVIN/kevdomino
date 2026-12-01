package dev.kevin.kevdomino.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevdomino.domain.model.Card
import dev.kevin.kevdomino.domain.model.Opponent
import dev.kevin.kevdomino.domain.model.Rank
import dev.kevin.kevdomino.domain.model.Rule
import dev.kevin.kevdomino.domain.model.Seat
import dev.kevin.kevdomino.domain.model.Suit
import dev.kevin.kevdomino.game.GameUiState
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.card_label
import dev.kevin.kevdomino.resources.discard_asked
import dev.kevin.kevdomino.resources.discard_label
import dev.kevin.kevdomino.resources.opponent_awa
import dev.kevin.kevdomino.resources.opponent_awa_text
import dev.kevin.kevdomino.resources.opponent_fanta
import dev.kevin.kevdomino.resources.opponent_fanta_text
import dev.kevin.kevdomino.resources.opponent_kofi
import dev.kevin.kevdomino.resources.opponent_kofi_text
import dev.kevin.kevdomino.resources.opponent_moussa
import dev.kevin.kevdomino.resources.opponent_moussa_text
import dev.kevin.kevdomino.resources.pile_label
import dev.kevin.kevdomino.resources.player_name
import dev.kevin.kevdomino.resources.rank_as
import dev.kevin.kevdomino.resources.rank_dame
import dev.kevin.kevdomino.resources.rank_roi
import dev.kevin.kevdomino.resources.rank_valet
import dev.kevin.kevdomino.resources.rule_annonce
import dev.kevin.kevdomino.resources.rule_annonce_text
import dev.kevin.kevdomino.resources.rule_as
import dev.kevin.kevdomino.resources.rule_as_text
import dev.kevin.kevdomino.resources.rule_deux
import dev.kevin.kevdomino.resources.rule_deux_text
import dev.kevin.kevdomino.resources.rule_huit
import dev.kevin.kevdomino.resources.rule_huit_text
import dev.kevin.kevdomino.resources.rule_valet
import dev.kevin.kevdomino.resources.rule_valet_text
import dev.kevin.kevdomino.resources.stage_0
import dev.kevin.kevdomino.resources.stage_1
import dev.kevin.kevdomino.resources.stage_2
import dev.kevin.kevdomino.resources.stage_3
import dev.kevin.kevdomino.resources.stage_4
import dev.kevin.kevdomino.resources.stage_5
import dev.kevin.kevdomino.resources.state_playable
import dev.kevin.kevdomino.resources.state_waiting
import dev.kevin.kevdomino.resources.suit_cauri
import dev.kevin.kevdomino.resources.suit_feuille
import dev.kevin.kevdomino.resources.suit_soleil
import dev.kevin.kevdomino.resources.suit_tambour
import dev.kevin.kevdomino.resources.win_title_0
import dev.kevin.kevdomino.resources.win_title_1
import dev.kevin.kevdomino.resources.win_title_2
import dev.kevin.kevdomino.resources.win_title_3
import dev.kevin.kevdomino.resources.win_title_4
import dev.kevin.kevdomino.resources.win_title_5
import dev.kevin.kevdomino.resources.win_title_6
import dev.kevin.kevdomino.resources.win_title_7
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Nom d'une enseigne (la couleur n'est jamais seule : symbole à l'écran, nom à l'oral). */
val Suit.label: StringResource
    get() =
        when (this) {
            Suit.CAURI -> Res.string.suit_cauri
            Suit.TAMBOUR -> Res.string.suit_tambour
            Suit.FEUILLE -> Res.string.suit_feuille
            Suit.SOLEIL -> Res.string.suit_soleil
        }

/** Nom d'une valeur, tel qu'on le dit : « as », « 7 », « valet ». */
@Composable
fun rankName(rank: Rank): String =
    when (rank) {
        Rank.AS -> stringResource(Res.string.rank_as)
        Rank.VALET -> stringResource(Res.string.rank_valet)
        Rank.DAME -> stringResource(Res.string.rank_dame)
        Rank.ROI -> stringResource(Res.string.rank_roi)
        else -> rank.short
    }

/** « 8 de cauri » pour les lecteurs d'écran et les conseils. */
@Composable
fun cardLabel(card: Card): String = stringResource(Res.string.card_label, rankName(card.rank), stringResource(card.suit.label))

val Opponent.label: StringResource
    get() =
        when (this) {
            Opponent.AWA -> Res.string.opponent_awa
            Opponent.MOUSSA -> Res.string.opponent_moussa
            Opponent.FANTA -> Res.string.opponent_fanta
            Opponent.KOFI -> Res.string.opponent_kofi
        }

/** Sa façon de jouer, en une phrase. */
val Opponent.blurb: StringResource
    get() =
        when (this) {
            Opponent.AWA -> Res.string.opponent_awa_text
            Opponent.MOUSSA -> Res.string.opponent_moussa_text
            Opponent.FANTA -> Res.string.opponent_fanta_text
            Opponent.KOFI -> Res.string.opponent_kofi_text
        }

/** Nom de la personne assise à une place : l'adversaire, ou « Joueur 1 / 2 » à deux. */
@Composable
fun seatName(seat: Seat): String =
    when (seat) {
        is Seat.Bot -> stringResource(seat.opponent.label)
        is Seat.Human -> stringResource(Res.string.player_name, seat.index + 1)
    }

val Rule.label: StringResource
    get() =
        when (this) {
            Rule.HUIT -> Res.string.rule_huit
            Rule.DEUX -> Res.string.rule_deux
            Rule.VALET -> Res.string.rule_valet
            Rule.AS -> Res.string.rule_as
            Rule.ANNONCE -> Res.string.rule_annonce
        }

/** La règle expliquée en une phrase. */
val Rule.text: StringResource
    get() =
        when (this) {
            Rule.HUIT -> Res.string.rule_huit_text
            Rule.DEUX -> Res.string.rule_deux_text
            Rule.VALET -> Res.string.rule_valet_text
            Rule.AS -> Res.string.rule_as_text
            Rule.ANNONCE -> Res.string.rule_annonce_text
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

/** Titres de victoire : ils tournent d'une donne à l'autre. */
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

/** État d'une carte de la main, dit au lecteur d'écran. */
enum class StateText { PLAYABLE, NOT_PLAYABLE }

@Composable
fun stateText(state: StateText): String =
    stringResource(if (state == StateText.PLAYABLE) Res.string.state_playable else Res.string.state_waiting)

@Composable
fun pileLabel(count: Int): String = pluralStringResource(Res.plurals.pile_label, count, count)

/** « Défausse : 7 de feuille », et la couleur demandée quand un 8 l'a changée. */
@Composable
fun discardLabel(state: GameUiState): String {
    val table = state.table
    val top = cardLabel(table.top)
    return if (table.suit != table.top.suit) {
        stringResource(Res.string.discard_asked, top, stringResource(table.suit.label))
    } else {
        stringResource(Res.string.discard_label, top)
    }
}
