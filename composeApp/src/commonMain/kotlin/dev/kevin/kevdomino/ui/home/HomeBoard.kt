package dev.kevin.kevdomino.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevdomino.domain.campaign.Campaign
import dev.kevin.kevdomino.presentation.home.HomeEvent
import dev.kevin.kevdomino.presentation.home.HomeUiState
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.album_title
import dev.kevin.kevdomino.resources.chest_in
import dev.kevin.kevdomino.resources.game_beyond
import dev.kevin.kevdomino.resources.settings_title
import dev.kevin.kevdomino.resources.stars
import dev.kevin.kevdomino.resources.upcoming
import dev.kevin.kevdomino.ui.components.QuartierIcons
import dev.kevin.kevdomino.ui.components.RoundIconButton
import dev.kevin.kevdomino.ui.components.Slate
import dev.kevin.kevdomino.ui.components.Tally
import dev.kevin.kevdomino.ui.text.label
import dev.kevin.kevdomino.ui.text.stageName
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.theme.QuartierTheme
import dev.kevin.kevdomino.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Le haut de l'accueil : l'ardoise du maquis (les étoiles, l'étape en cours, le chemin vers le prochain
 * coffre en bâtons de comptage, la nouveauté qui vient) et, à côté, les tuiles du carnet et des réglages.
 */
@Composable
fun HomeBoard(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = Spacing.m).padding(top = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalAlignment = Alignment.Top,
    ) {
        Slate(Modifier.weight(1f)) { SlateLines(state) }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            RoundIconButton(
                QuartierIcons.Album,
                stringResource(Res.string.album_title),
                { onEvent(HomeEvent.AlbumClicked) },
                Modifier.testTag("carnet"),
            )
            RoundIconButton(
                QuartierIcons.Settings,
                stringResource(Res.string.settings_title),
                { onEvent(HomeEvent.SettingsClicked) },
                Modifier.testTag("reglages"),
            )
        }
    }
}

/** Ce qui est écrit à la craie sur l'ardoise. */
@Composable
private fun SlateLines(state: HomeUiState) {
    val chalk = QuartierTheme.type.chalk
    val small = QuartierTheme.type.chalkSmall
    val beyond = state.level > Campaign.LEVELS
    val starsLabel = pluralStringResource(Res.plurals.stars, state.stars, state.stars)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Row(
            Modifier.clearAndSetSemantics { contentDescription = starsLabel },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
        ) {
            Icon(
                QuartierIcons.Star,
                contentDescription = null,
                tint = QuartierColors.ChalkYellow,
                modifier = Modifier.size(Dimens.chalkIcon),
            )
            Text("${state.stars}", style = QuartierTheme.type.number.copy(color = QuartierColors.ChalkYellow))
        }
        Text(
            stringResource(if (beyond) Res.string.game_beyond else stageName(state.stage)),
            style = chalk,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
    if (!beyond) {
        val chest = pluralStringResource(Res.plurals.chest_in, state.toChest, state.toChest)
        Row(
            Modifier.semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            Tally(Campaign.STAGE - state.toChest, Campaign.STAGE)
            Icon(
                QuartierIcons.Chest,
                contentDescription = null,
                tint = QuartierColors.ChalkYellow,
                modifier = Modifier.size(Dimens.chalkIcon),
            )
            Text(chest, style = small, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
    }
    state.nextFeature?.let {
        Text(
            stringResource(Res.string.upcoming, stringResource(it.label), Campaign.introducedAt(it)),
            style = small.copy(color = QuartierColors.ChalkYellow),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
