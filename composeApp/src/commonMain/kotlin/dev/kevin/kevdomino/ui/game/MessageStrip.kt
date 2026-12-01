package dev.kevin.kevdomino.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevdomino.domain.campaign.Campaign
import dev.kevin.kevdomino.domain.model.Rule
import dev.kevin.kevdomino.game.GameUiState
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.status_drawn
import dev.kevin.kevdomino.resources.status_penalty
import dev.kevin.kevdomino.resources.status_thinking
import dev.kevin.kevdomino.resources.status_turn
import dev.kevin.kevdomino.resources.status_turn_wild
import dev.kevin.kevdomino.resources.upcoming
import dev.kevin.kevdomino.ui.components.TerrasseIcons
import dev.kevin.kevdomino.ui.text.adviceText
import dev.kevin.kevdomino.ui.text.label
import dev.kevin.kevdomino.ui.text.rankName
import dev.kevin.kevdomino.ui.text.refusalText
import dev.kevin.kevdomino.ui.text.seatName
import dev.kevin.kevdomino.ui.text.text
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.TerrasseColors
import dev.kevin.kevdomino.ui.theme.TerrasseTheme
import dev.kevin.kevdomino.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private enum class Tone(
    val border: Color,
) {
    INFO(TerrasseColors.SandLine),
    ADVICE(TerrasseColors.Sun),
    WARNING(TerrasseColors.Danger),
}

private class Message(
    val text: String,
    val tone: Tone,
    val icon: ImageVector?,
)

/**
 * Bandeau de conseil, de hauteur fixe : une seule phrase à la fois, la plus utile sur le moment
 * (pourquoi le coup est refusé, l'indice demandé, la consigne du tutoriel, ce qu'il faut faire, qui
 * réfléchit, la règle qui arrive). Le ton se lit aussi à l'icône, jamais à la seule couleur du cadre.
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
            Row(
                Modifier
                    .clip(RoundedCornerShape(Dimens.cardRadius))
                    .background(TerrasseColors.Paper)
                    .border(Dimens.border, message.tone.border, RoundedCornerShape(Dimens.cardRadius))
                    .padding(horizontal = Spacing.m, vertical = Spacing.xxs)
                    .testTag("conseil")
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (message.icon != null) {
                    Icon(message.icon, contentDescription = null, tint = TerrasseColors.Ink, modifier = Modifier.size(Dimens.star))
                }
                Text(message.text, style = TerrasseTheme.type.bodyStrong, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun messageFor(state: GameUiState): Message? {
    val table = state.table
    val refused = state.refused
    val hint = state.hint
    val lesson = state.lesson
    val thinking = state.thinking
    val upcoming = state.upcoming
    return when {
        refused != null -> Message(refusalText(refused.reason, table), Tone.WARNING, TerrasseIcons.Lock)
        hint != null -> Message(adviceText(hint, table), Tone.ADVICE, TerrasseIcons.Hint)
        lesson != null -> Message(stringResource(lesson.text), Tone.ADVICE, TerrasseIcons.Hand)
        state.myTurn && table.penalty > 0 ->
            Message(
                stringResource(Res.string.status_penalty, table.penalty),
                Tone.WARNING,
                TerrasseIcons.Cards,
            )
        state.myTurn && table.drawn != null -> Message(stringResource(Res.string.status_drawn), Tone.INFO, TerrasseIcons.Pass)
        thinking != null ->
            Message(stringResource(Res.string.status_thinking, seatName(table.config.seats[thinking])), Tone.INFO, null)
        state.myTurn -> Message(turnText(state), Tone.INFO, TerrasseIcons.Cards)
        upcoming != null ->
            Message(
                stringResource(Res.string.upcoming, stringResource(upcoming.label), Campaign.introducedAt(upcoming)),
                Tone.INFO,
                TerrasseIcons.Lock,
            )
        else -> null
    }
}

/** « À toi : du soleil ou un 7, sinon pioche » (et le 8 quand il est en jeu). */
@Composable
private fun turnText(state: GameUiState): String {
    val table = state.table
    val suit = stringResource(table.suit.label)
    val rank = rankName(table.top.rank)
    return if (Rule.HUIT in table.config.rules) {
        stringResource(Res.string.status_turn_wild, suit, rank)
    } else {
        stringResource(Res.string.status_turn, suit, rank)
    }
}
