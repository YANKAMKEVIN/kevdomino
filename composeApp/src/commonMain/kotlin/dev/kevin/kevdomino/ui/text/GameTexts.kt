package dev.kevin.kevdomino.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevdomino.domain.ai.Advice
import dev.kevin.kevdomino.domain.ai.Reason
import dev.kevin.kevdomino.domain.campaign.Lesson
import dev.kevin.kevdomino.domain.model.MatchState
import dev.kevin.kevdomino.domain.model.Refusal
import dev.kevin.kevdomino.domain.session.Tip
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.hint_close
import dev.kevin.kevdomino.resources.hint_double
import dev.kevin.kevdomino.resources.hint_heavy
import dev.kevin.kevdomino.resources.hint_keep
import dev.kevin.kevdomino.resources.hint_last
import dev.kevin.kevdomino.resources.hint_must_pass
import dev.kevin.kevdomino.resources.hint_only
import dev.kevin.kevdomino.resources.hint_open
import dev.kevin.kevdomino.resources.hint_starve
import dev.kevin.kevdomino.resources.lesson_boude
import dev.kevin.kevdomino.resources.lesson_closed
import dev.kevin.kevdomino.resources.lesson_count
import dev.kevin.kevdomino.resources.lesson_partner
import dev.kevin.kevdomino.resources.lesson_play
import dev.kevin.kevdomino.resources.lesson_points
import dev.kevin.kevdomino.resources.lesson_two_ends
import dev.kevin.kevdomino.resources.refused_game_over
import dev.kevin.kevdomino.resources.refused_must_open
import dev.kevin.kevdomino.resources.refused_must_play
import dev.kevin.kevdomino.resources.refused_no_match
import dev.kevin.kevdomino.resources.refused_not_in_hand
import dev.kevin.kevdomino.resources.refused_not_your_turn
import dev.kevin.kevdomino.resources.refused_round_over
import dev.kevin.kevdomino.resources.refused_wrong_end
import dev.kevin.kevdomino.resources.tip_count
import dev.kevin.kevdomino.resources.tip_doubles
import dev.kevin.kevdomino.resources.tip_heavy
import dev.kevin.kevdomino.resources.tip_variety
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** La consigne d'un tutoriel : un seul geste, une seule règle. */
val Lesson.text: StringResource
    get() =
        when (this) {
            Lesson.PLAY -> Res.string.lesson_play
            Lesson.TWO_ENDS -> Res.string.lesson_two_ends
            Lesson.BOUDE -> Res.string.lesson_boude
            Lesson.POINTS -> Res.string.lesson_points
            Lesson.CLOSED -> Res.string.lesson_closed
            Lesson.PARTNER -> Res.string.lesson_partner
            Lesson.COUNT -> Res.string.lesson_count
        }

/** Pourquoi un coup est refusé, dit simplement (avec les bouts ouverts à suivre). */
@Composable
fun refusalText(
    reason: Refusal,
    match: MatchState,
): String {
    val round = match.round
    val ends = round.line.ends
    val left = ends.firstOrNull() ?: 0
    val right = ends.lastOrNull() ?: 0
    return when (reason) {
        Refusal.NO_MATCH -> stringResource(Res.string.refused_no_match, left, right)
        Refusal.NOT_YOUR_TURN -> stringResource(Res.string.refused_not_your_turn)
        Refusal.WRONG_END -> stringResource(Res.string.refused_wrong_end)
        Refusal.MUST_OPEN -> stringResource(Res.string.refused_must_open, round.opener?.let { tileLabel(it) } ?: "")
        Refusal.MUST_PLAY -> stringResource(Res.string.refused_must_play)
        Refusal.NOT_IN_HAND -> stringResource(Res.string.refused_not_in_hand)
        Refusal.ROUND_OVER -> stringResource(Res.string.refused_round_over)
        Refusal.GAME_OVER -> stringResource(Res.string.refused_game_over)
    }
}

/** L'indice dit le coup ET pourquoi : c'est ce qui apprend à jouer (le joueur fait le geste lui-même). */
@Composable
fun adviceText(
    advice: Advice,
    match: MatchState,
): String {
    val tile = advice.tile?.let { tileLabel(it) } ?: ""
    val end = advice.end?.let { endName(it) } ?: ""
    val target =
        advice.target
            ?.let { match.config.seats.getOrNull(it) }
            ?.let { seatName(it) } ?: ""
    return reasonText(advice.reason, tile, end, target, advice.value ?: 0)
}

@Composable
private fun reasonText(
    reason: Reason,
    tile: String,
    end: String,
    target: String,
    value: Int,
): String =
    when (reason) {
        Reason.MUST_PASS -> stringResource(Res.string.hint_must_pass)
        Reason.OPEN -> stringResource(Res.string.hint_open, tile)
        Reason.ONLY -> stringResource(Res.string.hint_only, tile, end)
        Reason.LAST -> stringResource(Res.string.hint_last, tile)
        Reason.STARVE -> stringResource(Res.string.hint_starve, tile, end, target, value)
        Reason.CLOSE -> stringResource(Res.string.hint_close, tile)
        Reason.DOUBLE -> stringResource(Res.string.hint_double, tile, end)
        Reason.HEAVY -> stringResource(Res.string.hint_heavy, tile, end)
        Reason.KEEP -> stringResource(Res.string.hint_keep, tile, end)
    }

/** La règle à retenir après une partie perdue. */
val Tip.text: StringResource
    get() =
        when (this) {
            Tip.DOUBLES -> Res.string.tip_doubles
            Tip.VARIETY -> Res.string.tip_variety
            Tip.COUNT -> Res.string.tip_count
            Tip.HEAVY -> Res.string.tip_heavy
        }
