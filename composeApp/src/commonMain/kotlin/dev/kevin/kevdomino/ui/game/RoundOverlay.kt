package dev.kevin.kevdomino.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kevin.kevdomino.domain.model.MatchConfig
import dev.kevin.kevdomino.domain.model.RoundResult
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kevdomino.game.GameEvent
import dev.kevin.kevdomino.game.GameUiState
import dev.kevin.kevdomino.game.Overlay
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.round_blocked
import dev.kevin.kevdomino.resources.round_blocked_tie
import dev.kevin.kevdomino.resources.round_domino
import dev.kevin.kevdomino.resources.round_hand
import dev.kevin.kevdomino.resources.round_next
import dev.kevin.kevdomino.resources.round_score
import dev.kevin.kevdomino.resources.round_title
import dev.kevin.kevdomino.ui.components.AppButton
import dev.kevin.kevdomino.ui.components.ButtonStyle
import dev.kevin.kevdomino.ui.components.LocalAnimated
import dev.kevin.kevdomino.ui.components.Panel
import dev.kevin.kevdomino.ui.text.seatName
import dev.kevin.kevdomino.ui.text.teamName
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.theme.QuartierTheme
import dev.kevin.kevdomino.ui.theme.Spacing
import dev.kevin.kevdomino.ui.theme.teamColor
import dev.kevin.kevdomino.ui.tiles.drawTile
import org.jetbrains.compose.resources.stringResource

/**
 * Fin de manche : le comptage. Ce qui s'est passé (domino, ou partie fermée), les dominos restés dans
 * chaque main avec leurs points, puis le gain qui monte se poser sur le compteur de l'équipe, qui défile
 * jusqu'au nouveau score. « Manche suivante » attend sous le pouce, à la même hauteur que partout.
 */
@Composable
fun RoundOverlay(
    overlay: Overlay.RoundOver,
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val config = state.match.config
    Scrim(Modifier.testTag("comptage")) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val buttonTop = maxHeight * BUTTON_AT
            Column(
                Modifier
                    .fillMaxWidth()
                    .height(buttonTop)
                    .padding(horizontal = Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
            ) {
                Panel(Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth()) {
                    Text(
                        stringResource(Res.string.round_title, overlay.round),
                        style = QuartierTheme.type.title,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().semantics { heading() },
                    )
                    Text(
                        outcomeText(overlay.result, config),
                        style = QuartierTheme.type.bodyStrong,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().testTag("comptage-issue"),
                    )
                    overlay.result.hands.forEachIndexed { seat, hand ->
                        HandRow(seatName(config.seats[seat]), hand, overlay.result.pips.getOrElse(seat) { 0 })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        repeat(MatchConfig.TEAMS) { team ->
                            ScoreCounter(team, config, overlay)
                        }
                    }
                }
            }
            AppButton(
                stringResource(Res.string.round_next),
                { onEvent(GameEvent.NextRoundClicked) },
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = buttonTop)
                    .widthIn(min = Dimens.buttonMinWidth)
                    .testTag("manche-suivante"),
                ButtonStyle.PRIMARY,
            )
        }
    }
}

@Composable
private fun outcomeText(
    result: RoundResult,
    config: MatchConfig,
): String {
    val team = result.team
    val domino = result.domino
    return when {
        domino != null -> stringResource(Res.string.round_domino, seatName(config.seats[domino]), result.points)
        team != null -> stringResource(Res.string.round_blocked, teamName(team, config), result.points)
        else -> stringResource(Res.string.round_blocked_tie)
    }
}

/** Les dominos restés dans une main, et leurs points. */
@Composable
private fun HandRow(
    name: String,
    hand: List<Tile>,
    pips: Int,
) {
    val label = stringResource(Res.string.round_hand, name, pips)
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Text(name, style = QuartierTheme.type.label, modifier = Modifier.widthIn(min = NAME_WIDTH.dp))
        Canvas(Modifier.weight(1f).height(MINI_TILE.dp * 2)) {
            val u = size.height / 2
            hand.forEachIndexed { i, tile ->
                drawTile(Offset(u / 2 + i * u * MINI_STEP, size.height / 2), false, tile.low, tile.high, u)
            }
        }
        Text("$pips", style = QuartierTheme.type.number)
    }
}

/**
 * Le compteur d'une équipe : le gain part d'en dessous et monte se poser, puis les chiffres défilent de
 * l'ancien score au nouveau. Sans animation (parcours automatisés, animations réduites), tout est déjà là.
 */
@Composable
private fun ScoreCounter(
    team: Int,
    config: MatchConfig,
    overlay: Overlay.RoundOver,
) {
    val animated = LocalAnimated.current
    val before = overlay.before.getOrElse(team) { 0 }
    val after = overlay.after.getOrElse(team) { 0 }
    val gain = after - before
    val count = remember { Animatable(if (animated) before.toFloat() else after.toFloat()) }
    val flight = remember { Animatable(if (animated && gain > 0) 0f else 1f) }
    LaunchedEffect(overlay) {
        if (animated && gain > 0) {
            flight.animateTo(1f, tween(FLY_MS, delayMillis = FLY_DELAY_MS))
            count.animateTo(after.toFloat(), tween(COUNT_MS))
        }
    }
    val name = teamName(team, config)
    val label = stringResource(Res.string.round_score, name, after, overlay.target)
    Column(
        Modifier.semantics(mergeDescendants = true) { contentDescription = label }.testTag("score-$team"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(MARK.dp)) {
            Canvas(Modifier.fillMaxSize()) { drawTeamMark(team, center, size.minDimension / 2 * MARK_FIT) }
        }
        Text(name, style = QuartierTheme.type.label)
        Box(contentAlignment = Alignment.Center) {
            Text(
                "${count.value.toInt()}",
                style = QuartierTheme.type.title.copy(color = teamColor(team)),
            )
            if (gain > 0 && flight.value < 1f) {
                Text(
                    "+$gain",
                    style = QuartierTheme.type.number.copy(color = teamColor(team)),
                    modifier =
                        Modifier.graphicsLayer {
                            translationY = (1f - flight.value) * FLY_FROM.dp.toPx()
                            alpha = 1f - flight.value * flight.value
                        },
                )
            }
        }
        if (overlay.target > 0) Text("/ ${overlay.target}", style = QuartierTheme.type.caption)
    }
}

private const val BUTTON_AT = 0.74f
private const val NAME_WIDTH = 64
private const val MINI_TILE = 14
private const val MINI_STEP = 1.2f
private const val MARK = 28
private const val MARK_FIT = 0.85f
private const val FLY_FROM = 48
private const val FLY_MS = 450
private const val FLY_DELAY_MS = 300
private const val COUNT_MS = 700
