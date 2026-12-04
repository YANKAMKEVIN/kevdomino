package dev.kevin.kevdomino.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevdomino.domain.campaign.Campaign
import dev.kevin.kevdomino.game.GameEvent
import dev.kevin.kevdomino.game.GameMode
import dev.kevin.kevdomino.game.GameUiState
import dev.kevin.kevdomino.game.Overlay
import dev.kevin.kevdomino.game.Pointer
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.game_beyond
import dev.kevin.kevdomino.resources.game_challenge
import dev.kevin.kevdomino.resources.game_daily
import dev.kevin.kevdomino.resources.game_duo
import dev.kevin.kevdomino.resources.game_free
import dev.kevin.kevdomino.resources.game_hard
import dev.kevin.kevdomino.resources.game_pause
import dev.kevin.kevdomino.resources.game_score
import dev.kevin.kevdomino.resources.game_single_round
import dev.kevin.kevdomino.resources.tool_hint
import dev.kevin.kevdomino.resources.tool_pass
import dev.kevin.kevdomino.resources.tool_restart
import dev.kevin.kevdomino.ui.components.GhostHand
import dev.kevin.kevdomino.ui.components.QuartierIcons
import dev.kevin.kevdomino.ui.components.RoundIconButton
import dev.kevin.kevdomino.ui.components.Slate
import dev.kevin.kevdomino.ui.components.pulse
import dev.kevin.kevdomino.ui.text.stageName
import dev.kevin.kevdomino.ui.text.teamName
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.theme.QuartierTheme
import dev.kevin.kevdomino.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Barre du haut : la tuile de pause, l'ardoise de la partie (son nom à la craie, le score dessous à la
 * craie jaune), la tuile pour recommencer.
 */
@Composable
fun GameTopBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = Dimens.topBar).padding(horizontal = Spacing.m, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        RoundIconButton(
            QuartierIcons.Pause,
            stringResource(Res.string.game_pause),
            { onEvent(GameEvent.PauseClicked) },
            Modifier.testTag("pause"),
        )
        Slate(Modifier.weight(1f), compact = true) {
            val (title, subtitle) = titles(state)
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    title,
                    style = QuartierTheme.type.chalk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    subtitle,
                    style = QuartierTheme.type.onTable.copy(color = QuartierColors.ChalkYellow),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        RoundIconButton(
            QuartierIcons.Restart,
            stringResource(Res.string.tool_restart),
            { onEvent(GameEvent.RestartClicked) },
            Modifier.testTag("recommencer"),
            enabled = state.overlay == Overlay.None,
        )
    }
}

/** Titre de la partie selon le mode, et en dessous le score (ou l'étape, pour une partie en une manche). */
@Composable
private fun titles(state: GameUiState): Pair<String, String> {
    val config = state.match.config
    val scores = state.match.scores
    val score =
        if (config.singleRound) {
            stringResource(Res.string.game_single_round)
        } else {
            stringResource(
                Res.string.game_score,
                teamName(0, config),
                scores[0],
                scores[1],
                teamName(1, config),
                config.target,
            )
        }
    return when (val mode = state.mode) {
        is GameMode.Challenge -> {
            val n = mode.number
            val title = stringResource(Res.string.game_challenge, n)
            title to
                when {
                    !config.singleRound -> score
                    n > Campaign.LEVELS -> stringResource(Res.string.game_beyond)
                    Campaign.isHard(n) -> stringResource(Res.string.game_hard)
                    else -> stringResource(stageName(Campaign.stage(n)))
                }
        }
        is GameMode.Daily -> stringResource(Res.string.game_daily) to score
        is GameMode.Table -> stringResource(if (mode.setup.duo) Res.string.game_duo else Res.string.game_free) to score
    }
}

/**
 * Les outils sous le pouce, sur l'ardoise du bas : « Je boude » (seulement quand rien ne va : la règle
 * l'impose, l'outil le dit) et l'indice (gratuit, sans limite, il explique sans jouer).
 */
@Composable
fun GameToolBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val free = state.overlay == Overlay.None
    Box(Modifier.fillMaxWidth().height(Dimens.toolBar).padding(horizontal = Spacing.m, vertical = Spacing.xs)) {
        Slate(Modifier.fillMaxSize(), compact = true) {
            Row(
                Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val pointed = state.pointer == Pointer.AtPass && free
                Box(contentAlignment = Alignment.Center) {
                    Tool(
                        QuartierIcons.Pass,
                        stringResource(Res.string.tool_pass),
                        "bouder",
                        enabled = free && state.myTurn && state.mustPass,
                        urgent = free && state.myTurn && state.mustPass,
                    ) { onEvent(GameEvent.PassClicked) }
                    if (pointed) GhostHand(Modifier.offset(x = Spacing.l, y = Spacing.l))
                }
                Tool(QuartierIcons.Hint, stringResource(Res.string.tool_hint), "indice", enabled = free && state.myTurn) {
                    onEvent(GameEvent.HintClicked)
                }
            }
        }
    }
}

/** Un outil : une tuile à icône et son nom à la craie à côté. [urgent] la fait battre, en jaune craie. */
@Composable
private fun Tool(
    icon: ImageVector,
    label: String,
    tag: String,
    enabled: Boolean,
    selected: Boolean = false,
    urgent: Boolean = false,
    onClick: () -> Unit,
) {
    val beat by pulse(urgent)
    Row(
        Modifier.widthIn(min = Dimens.toolWidth),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        RoundIconButton(
            icon = icon,
            contentDescription = label,
            onClick = onClick,
            enabled = enabled,
            size = Dimens.toolButton,
            background = if (selected || urgent) QuartierColors.ChalkYellow else QuartierColors.Ivory,
            modifier =
                Modifier
                    .testTag(tag)
                    .semantics { this.selected = selected }
                    .graphicsLayer {
                        scaleX = 1f + beat * URGENT_GROW
                        scaleY = 1f + beat * URGENT_GROW
                    },
        )
        Text(
            label,
            style = QuartierTheme.type.chalk.copy(color = if (enabled) QuartierColors.Chalk else QuartierColors.ChalkFaint),
            maxLines = 2,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

private const val URGENT_GROW = 0.12f
