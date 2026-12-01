package dev.kevin.kevdomino.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevdomino.domain.ai.Advice
import dev.kevin.kevdomino.domain.ai.Reason
import dev.kevin.kevdomino.domain.campaign.Lesson
import dev.kevin.kevdomino.domain.model.Refusal
import dev.kevin.kevdomino.domain.model.Seat
import dev.kevin.kevdomino.domain.model.TableState
import dev.kevin.kevdomino.domain.session.Tip
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.hint_announce
import dev.kevin.kevdomino.resources.hint_attack
import dev.kevin.kevdomino.resources.hint_eight_only
import dev.kevin.kevdomino.resources.hint_follow_suit
import dev.kevin.kevdomino.resources.hint_nothing_fits
import dev.kevin.kevdomino.resources.hint_play_drawn
import dev.kevin.kevdomino.resources.hint_reverse
import dev.kevin.kevdomino.resources.hint_stack
import dev.kevin.kevdomino.resources.hint_switch_suit
import dev.kevin.kevdomino.resources.hint_take_penalty
import dev.kevin.kevdomino.resources.lesson_ace
import dev.kevin.kevdomino.resources.lesson_announce
import dev.kevin.kevdomino.resources.lesson_draw
import dev.kevin.kevdomino.resources.lesson_eight
import dev.kevin.kevdomino.resources.lesson_jack
import dev.kevin.kevdomino.resources.lesson_play
import dev.kevin.kevdomino.resources.lesson_two
import dev.kevin.kevdomino.resources.refused_cannot_pass
import dev.kevin.kevdomino.resources.refused_game_over
import dev.kevin.kevdomino.resources.refused_must_stack
import dev.kevin.kevdomino.resources.refused_needs_suit
import dev.kevin.kevdomino.resources.refused_no_match
import dev.kevin.kevdomino.resources.refused_not_in_hand
import dev.kevin.kevdomino.resources.refused_not_your_turn
import dev.kevin.kevdomino.resources.refused_only_drawn
import dev.kevin.kevdomino.resources.tip_announce
import dev.kevin.kevdomino.resources.tip_eight
import dev.kevin.kevdomino.resources.tip_follow
import dev.kevin.kevdomino.resources.tip_stack
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** La consigne d'un tutoriel : un seul geste, une seule règle. */
val Lesson.text: StringResource
    get() =
        when (this) {
            Lesson.PLAY -> Res.string.lesson_play
            Lesson.DRAW -> Res.string.lesson_draw
            Lesson.EIGHT -> Res.string.lesson_eight
            Lesson.TWO -> Res.string.lesson_two
            Lesson.JACK -> Res.string.lesson_jack
            Lesson.ACE -> Res.string.lesson_ace
            Lesson.ANNOUNCE -> Res.string.lesson_announce
        }

/** Pourquoi un coup est refusé, dit simplement (avec la couleur et la valeur à suivre). */
@Composable
fun refusalText(
    reason: Refusal,
    table: TableState,
): String =
    when (reason) {
        Refusal.NO_MATCH -> stringResource(Res.string.refused_no_match, stringResource(table.suit.label), rankName(table.top.rank))
        Refusal.NOT_YOUR_TURN -> stringResource(Res.string.refused_not_your_turn)
        Refusal.MUST_STACK -> stringResource(Res.string.refused_must_stack, table.penalty)
        Refusal.ONLY_DRAWN -> stringResource(Res.string.refused_only_drawn)
        Refusal.NEEDS_SUIT -> stringResource(Res.string.refused_needs_suit)
        Refusal.NOT_IN_HAND -> stringResource(Res.string.refused_not_in_hand)
        Refusal.CANNOT_PASS -> stringResource(Res.string.refused_cannot_pass)
        Refusal.GAME_OVER -> stringResource(Res.string.refused_game_over)
    }

/** L'indice dit le coup ET pourquoi : c'est ce qui apprend à jouer (le joueur fait le geste lui-même). */
@Composable
fun adviceText(
    advice: Advice,
    table: TableState,
): String {
    val card = advice.card?.let { cardLabel(it) } ?: ""
    val suit = advice.suit?.let { stringResource(it.label) } ?: ""
    val target =
        advice.target?.let { seat ->
            table.config.seats
                .getOrNull(seat)
                ?.let { seatName(it) }
        } ?: seatName(Seat.Human(1))
    val main = reasonText(advice.reason, card, suit, target, table.penalty)
    return if (advice.announce) main + " " + stringResource(Res.string.hint_announce) else main
}

@Composable
private fun reasonText(
    reason: Reason,
    card: String,
    suit: String,
    target: String,
    penalty: Int,
): String =
    when (reason) {
        Reason.NOTHING_FITS -> stringResource(Res.string.hint_nothing_fits)
        Reason.TAKE_PENALTY -> stringResource(Res.string.hint_take_penalty, penalty)
        Reason.STACK -> stringResource(Res.string.hint_stack, card)
        Reason.PLAY_DRAWN -> stringResource(Res.string.hint_play_drawn, card)
        Reason.ATTACK -> stringResource(Res.string.hint_attack, card, target)
        Reason.EIGHT_ONLY -> stringResource(Res.string.hint_eight_only, suit)
        Reason.FOLLOW_SUIT -> stringResource(Res.string.hint_follow_suit, card)
        Reason.SWITCH_SUIT -> stringResource(Res.string.hint_switch_suit, card)
        Reason.REVERSE -> stringResource(Res.string.hint_reverse, card)
    }

/** La règle à retenir après une donne perdue. */
val Tip.text: StringResource
    get() =
        when (this) {
            Tip.ANNOUNCE -> Res.string.tip_announce
            Tip.STACK -> Res.string.tip_stack
            Tip.EIGHT -> Res.string.tip_eight
            Tip.FOLLOW -> Res.string.tip_follow
        }
