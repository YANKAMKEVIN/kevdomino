package dev.kevin.kevdomino.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevdomino.domain.campaign.Campaign
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.game.GameUiState
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.status_choose_end
import dev.kevin.kevdomino.resources.status_must_pass
import dev.kevin.kevdomino.resources.status_open
import dev.kevin.kevdomino.resources.status_open_any
import dev.kevin.kevdomino.resources.status_thinking
import dev.kevin.kevdomino.resources.status_turn
import dev.kevin.kevdomino.resources.status_turn_same
import dev.kevin.kevdomino.resources.upcoming
import dev.kevin.kevdomino.ui.components.QuartierIcons
import dev.kevin.kevdomino.ui.components.Slate
import dev.kevin.kevdomino.ui.text.adviceText
import dev.kevin.kevdomino.ui.text.label
import dev.kevin.kevdomino.ui.text.refusalText
import dev.kevin.kevdomino.ui.text.seatName
import dev.kevin.kevdomino.ui.text.text
import dev.kevin.kevdomino.ui.text.tileLabel
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.theme.QuartierTheme
import dev.kevin.kevdomino.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private enum class Tone(
    val frame: Color,
    val ink: Color,
) {
    INFO(QuartierColors.SlateFrame, QuartierColors.Chalk),
    ADVICE(QuartierColors.ChalkYellow, QuartierColors.ChalkYellow),
    WARNING(QuartierColors.BackRed, QuartierColors.ChalkRed),
}

private class Message(
    val text: String,
    val tone: Tone,
    val icon: ImageVector?,
)

/**
 * Bandeau de conseil, une petite ardoise de hauteur fixe : une seule phrase à la craie à la fois, la plus utile sur le moment
 * (pourquoi le coup est refusé, l'indice demandé, la consigne du tutoriel, les bouts ouverts, qui
 * réfléchit, la nouveauté qui arrive). Le cadre de bois se peint en jaune pour un conseil, en rouge pour
 * une alerte ; le ton se lit aussi à l'icône, jamais à la seule couleur du cadre.
 */
@Composable
fun MessageStrip(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    val message = messageFor(state)
    Box(
        modifier.fillMaxWidth().height(Dimens.messageStrip).padding(horizontal = Spacing.m, vertical = Spacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        if (message != null) {
            Slate(
                Modifier
                    .testTag("conseil")
                    .semantics { liveRegion = LiveRegionMode.Polite },
                frame = message.tone.frame,
                compact = true,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                    if (message.icon != null) {
                        Icon(message.icon, contentDescription = null, tint = message.tone.ink, modifier = Modifier.size(Dimens.chalkIcon))
                    }
                    Text(message.text, style = QuartierTheme.type.onTable, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun messageFor(state: GameUiState): Message? {
    val match = state.match
    val refused = state.refused
    val hint = state.hint
    val lesson = state.lesson
    val thinking = state.thinking
    val upcoming = state.upcoming
    return when {
        refused != null -> Message(refusalText(refused.reason, match), Tone.WARNING, QuartierIcons.Lock)
        hint != null -> Message(adviceText(hint, match), Tone.ADVICE, QuartierIcons.Hint)
        lesson != null -> Message(stringResource(lesson.text), Tone.ADVICE, QuartierIcons.Hand)
        state.selected != null -> Message(stringResource(Res.string.status_choose_end), Tone.ADVICE, QuartierIcons.Domino)
        state.myTurn && state.mustPass -> Message(mustPassText(state), Tone.WARNING, QuartierIcons.Pass)
        thinking != null ->
            Message(stringResource(Res.string.status_thinking, seatName(match.config.seats[thinking])), Tone.INFO, null)
        state.myTurn -> Message(turnText(state), Tone.INFO, QuartierIcons.Domino)
        upcoming != null ->
            Message(
                stringResource(Res.string.upcoming, stringResource(upcoming.label), Campaign.introducedAt(upcoming)),
                Tone.INFO,
                QuartierIcons.Lock,
            )
        else -> null
    }
}

/** Le rappel des bouts ouverts : « À toi : un 4 ou un 6 » (ou le domino qui ouvre la manche). */
@Composable
private fun turnText(state: GameUiState): String {
    val round = state.match.round
    val left = round.line.end(End.LEFT)
    val right = round.line.end(End.RIGHT)
    val opener = round.opener
    return when {
        left == null || right == null ->
            if (opener != null) {
                stringResource(Res.string.status_open, tileLabel(opener))
            } else {
                stringResource(Res.string.status_open_any)
            }
        left == right -> stringResource(Res.string.status_turn_same, left)
        else -> stringResource(Res.string.status_turn, left, right)
    }
}

@Composable
private fun mustPassText(state: GameUiState): String {
    val line = state.match.round.line
    return stringResource(Res.string.status_must_pass, line.end(End.LEFT) ?: 0, line.end(End.RIGHT) ?: 0)
}
