package dev.kevin.kevdomino.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import dev.kevin.kevdomino.presentation.home.HomeEvent
import dev.kevin.kevdomino.presentation.home.HomeUiState
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.game_challenge
import dev.kevin.kevdomino.resources.game_daily
import dev.kevin.kevdomino.resources.game_duo
import dev.kevin.kevdomino.resources.game_free
import dev.kevin.kevdomino.resources.home_daily_done
import dev.kevin.kevdomino.resources.home_daily_flips
import dev.kevin.kevdomino.resources.home_play
import dev.kevin.kevdomino.resources.home_resume
import dev.kevin.kevdomino.resources.streak
import dev.kevin.kevdomino.ui.components.DominoButton
import dev.kevin.kevdomino.ui.components.TileBackButton
import dev.kevin.kevdomino.ui.components.pulse
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.QuartierTheme
import dev.kevin.kevdomino.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Le bas de l'accueil, sous le pouce : le domino « Poser » (le prochain défi, ou la reprise), puis le défi
 * du jour (tuile retournée tant qu'il est fermé ou déjà joué) et les deux tuiles de mode.
 */
@Composable
fun HomeTiles(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        val beat by pulse(active = state.level == 1 && !state.inProgress)
        DominoButton(
            stringResource(Res.string.home_play),
            { onEvent(HomeEvent.PlayClicked) },
            Modifier
                .fillMaxWidth()
                .testTag("jouer")
                .graphicsLayer {
                    scaleX = 1f + beat * PLAY_GROW
                    scaleY = 1f + beat * PLAY_GROW
                },
            pips = (state.level - 1) % PIP_FACES + 1,
            note = stringResource(if (state.inProgress) Res.string.home_resume else Res.string.game_challenge, state.level),
            height = Dimens.tileButton,
            highlighted = true,
            labelStyle = QuartierTheme.type.button.copy(fontSize = QuartierTheme.type.title.fontSize),
        )
        Daily(state, onEvent)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            DominoButton(
                stringResource(Res.string.game_free),
                { onEvent(HomeEvent.FreeClicked) },
                Modifier.weight(1f).testTag("libre"),
                pips = FREE_PIPS,
                height = Dimens.tileButtonMode,
                labelStyle = QuartierTheme.type.heading,
                labelLines = 2,
            )
            DominoButton(
                stringResource(Res.string.game_duo),
                { onEvent(HomeEvent.DuoClicked) },
                Modifier.weight(1f).testTag("deux"),
                pips = DUO_PIPS,
                height = Dimens.tileButtonMode,
                labelStyle = QuartierTheme.type.heading,
                labelLines = 2,
            )
        }
    }
}

/** Le défi du jour : retourné (fermé, ou gagné aujourd'hui), ou à l'endroit quand il attend le joueur. */
@Composable
private fun Daily(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    val title = stringResource(Res.string.game_daily)
    val modifier = Modifier.fillMaxWidth().testTag("jour")
    when {
        !state.dailyOpen ->
            TileBackButton(
                title,
                { onEvent(HomeEvent.DailyClicked) },
                modifier,
                note = pluralStringResource(Res.plurals.home_daily_flips, state.toDaily, state.toDaily),
                enabled = false,
            )
        state.dailyDone ->
            TileBackButton(
                title,
                { onEvent(HomeEvent.DailyClicked) },
                modifier,
                note = stringResource(Res.string.home_daily_done),
                enabled = false,
            )
        else ->
            DominoButton(
                title,
                { onEvent(HomeEvent.DailyClicked) },
                modifier,
                pips = DAILY_PIPS,
                note = if (state.streak > 0) pluralStringResource(Res.plurals.streak, state.streak, state.streak) else null,
                height = Dimens.tileButtonMode,
                labelStyle = QuartierTheme.type.heading,
            )
    }
}

private const val PLAY_GROW = 0.04f
private const val PIP_FACES = 6
private const val FREE_PIPS = 2
private const val DUO_PIPS = 3
private const val DAILY_PIPS = 4
