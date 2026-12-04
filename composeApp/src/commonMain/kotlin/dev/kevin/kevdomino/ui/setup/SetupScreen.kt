package dev.kevin.kevdomino.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevdomino.domain.model.Format
import dev.kevin.kevdomino.domain.model.Opponent
import dev.kevin.kevdomino.domain.model.TableSetup
import dev.kevin.kevdomino.presentation.setup.SetupEvent
import dev.kevin.kevdomino.presentation.setup.SetupUiState
import dev.kevin.kevdomino.presentation.setup.SetupViewModel
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.back
import dev.kevin.kevdomino.resources.game_duo
import dev.kevin.kevdomino.resources.game_free
import dev.kevin.kevdomino.resources.setup_duel
import dev.kevin.kevdomino.resources.setup_duel_text
import dev.kevin.kevdomino.resources.setup_duo_text
import dev.kevin.kevdomino.resources.setup_format
import dev.kevin.kevdomino.resources.setup_opponent
import dev.kevin.kevdomino.resources.setup_opponents
import dev.kevin.kevdomino.resources.setup_partner
import dev.kevin.kevdomino.resources.setup_play
import dev.kevin.kevdomino.resources.setup_resume
import dev.kevin.kevdomino.resources.setup_score
import dev.kevin.kevdomino.resources.setup_target
import dev.kevin.kevdomino.resources.setup_target_points
import dev.kevin.kevdomino.resources.setup_target_single
import dev.kevin.kevdomino.resources.setup_teams
import dev.kevin.kevdomino.resources.setup_teams_text
import dev.kevin.kevdomino.ui.components.AppButton
import dev.kevin.kevdomino.ui.components.ButtonStyle
import dev.kevin.kevdomino.ui.components.MenuScaffold
import dev.kevin.kevdomino.ui.components.Panel
import dev.kevin.kevdomino.ui.components.Portrait
import dev.kevin.kevdomino.ui.components.QuartierIcons
import dev.kevin.kevdomino.ui.text.blurb
import dev.kevin.kevdomino.ui.text.label
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.theme.QuartierTheme
import dev.kevin.kevdomino.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun SetupScreen(
    duo: Boolean,
    viewModel: SetupViewModel = koinViewModel { parametersOf(duo) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SetupScreenContent(state, viewModel::onEvent)
}

/**
 * La partie libre : le duel ou la table à quatre, les voisins assis (du plus tendre à la plus
 * redoutable), le partenaire d'en face, le score visé. « Jouer » distribue une nouvelle partie.
 */
@Composable
fun SetupScreenContent(
    state: SetupUiState,
    onEvent: (SetupEvent) -> Unit,
) {
    val setup = state.setup
    val title = stringResource(if (setup.duo) Res.string.game_duo else Res.string.game_free)
    MenuScaffold(title, stringResource(Res.string.back), { onEvent(SetupEvent.BackClicked) }, "ecran-table") {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            if (setup.duo) Text(stringResource(Res.string.setup_duo_text), style = QuartierTheme.type.onTable)
            Panel(Modifier.fillMaxWidth()) {
                Heading(stringResource(Res.string.setup_format))
                Choice(
                    stringResource(Res.string.setup_duel),
                    stringResource(Res.string.setup_duel_text),
                    setup.format == Format.DUEL,
                    "duel",
                ) {
                    onEvent(SetupEvent.FormatChosen(Format.DUEL))
                }
                Choice(
                    stringResource(Res.string.setup_teams),
                    stringResource(Res.string.setup_teams_text),
                    setup.format == Format.TEAMS,
                    "a-quatre",
                ) {
                    onEvent(SetupEvent.FormatChosen(Format.TEAMS))
                }
            }
            Opponents(setup, onEvent)
            Panel(Modifier.fillMaxWidth()) {
                Heading(stringResource(Res.string.setup_target))
                TableSetup.TARGETS.forEach { target ->
                    val text =
                        if (target ==
                            0
                        ) {
                            stringResource(Res.string.setup_target_single)
                        } else {
                            stringResource(Res.string.setup_target_points, target)
                        }
                    Choice(text, null, setup.target == target, "vise-$target") { onEvent(SetupEvent.TargetChosen(target)) }
                }
            }
            if (!setup.duo && state.played > 0) {
                Text(
                    stringResource(Res.string.setup_score, state.wins, state.played),
                    style = QuartierTheme.type.onTable,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            AppButton(
                stringResource(Res.string.setup_play),
                { onEvent(SetupEvent.PlayClicked) },
                Modifier.fillMaxWidth().testTag("distribuer"),
                ButtonStyle.PRIMARY,
            )
            if (state.canResume) {
                AppButton(
                    stringResource(Res.string.setup_resume),
                    { onEvent(SetupEvent.ResumeClicked) },
                    Modifier.fillMaxWidth().testTag("reprendre-table"),
                    small = true,
                )
            }
        }
    }
}

/**
 * Les voisins : en duel, celui qu'on affronte ; à quatre, les deux adversaires (cochés) et, seul, le
 * partenaire d'en face. À deux en duel, personne d'autre ne s'assoit.
 */
@Composable
private fun Opponents(
    setup: TableSetup,
    onEvent: (SetupEvent) -> Unit,
) {
    if (setup.seatsForOpponents == 0) return
    val teams = setup.format == Format.TEAMS
    Panel(Modifier.fillMaxWidth()) {
        Heading(stringResource(if (teams) Res.string.setup_opponents else Res.string.setup_opponent))
        Opponent.entries.forEach { opponent ->
            if (teams && !setup.duo && opponent == setup.partner) return@forEach
            OpponentRow(opponent, opponent in setup.opponents, "adversaire", checkbox = teams) {
                onEvent(SetupEvent.OpponentToggled(opponent))
            }
        }
    }
    if (teams && !setup.duo) {
        Panel(Modifier.fillMaxWidth()) {
            Heading(stringResource(Res.string.setup_partner))
            Opponent.entries.forEach { opponent ->
                OpponentRow(opponent, opponent == setup.partner, "partenaire", checkbox = false) {
                    onEvent(SetupEvent.PartnerChosen(opponent))
                }
            }
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, style = QuartierTheme.type.heading, modifier = Modifier.semantics { heading() })
}

/** Un choix parmi d'autres (bouton radio) : son nom, une phrase, et la coche quand il est pris. */
@Composable
private fun Choice(
    title: String,
    text: String?,
    chosen: Boolean,
    tag: String,
    onChoose: () -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.iconButton)
            .clip(shape)
            .background(if (chosen) QuartierColors.SandDeep else QuartierColors.Paper)
            .border(Dimens.border, if (chosen) QuartierColors.Action else QuartierColors.SandLine, shape)
            .selectable(chosen, role = Role.RadioButton, onClick = onChoose)
            .padding(Spacing.s)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = QuartierTheme.type.bodyStrong)
            if (text != null) Text(text, style = QuartierTheme.type.label)
        }
        if (chosen) {
            Icon(
                QuartierIcons.Check,
                contentDescription = null,
                tint = QuartierColors.Action,
                modifier = Modifier.size(Dimens.icon),
            )
        }
    }
}

/** Un voisin : portrait, nom, façon de jouer ; pris ou non (coche, pas seulement couleur). */
@Composable
private fun OpponentRow(
    opponent: Opponent,
    chosen: Boolean,
    tag: String,
    checkbox: Boolean,
    onToggle: () -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.cardRadius)
    val pick =
        if (checkbox) {
            Modifier.toggleable(chosen, role = Role.Checkbox) { onToggle() }
        } else {
            Modifier.selectable(chosen, role = Role.RadioButton, onClick = onToggle)
        }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (chosen) QuartierColors.SandDeep else QuartierColors.Paper)
            .border(Dimens.border, if (chosen) QuartierColors.Action else QuartierColors.SandLine, shape)
            .then(pick)
            .padding(Spacing.s)
            .testTag("$tag-${opponent.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Portrait(opponent, Modifier.size(Dimens.portraitSmall))
        Column(Modifier.weight(1f)) {
            Text(stringResource(opponent.label), style = QuartierTheme.type.bodyStrong)
            Text(stringResource(opponent.blurb), style = QuartierTheme.type.label)
        }
        if (chosen) {
            Icon(
                QuartierIcons.Check,
                contentDescription = null,
                tint = QuartierColors.Action,
                modifier = Modifier.size(Dimens.icon),
            )
        }
    }
}
