package dev.kevin.kevdomino.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import dev.kevin.kevdomino.domain.campaign.Campaign
import dev.kevin.kevdomino.game.GameEvent
import dev.kevin.kevdomino.game.GameMode
import dev.kevin.kevdomino.game.GameUiState
import dev.kevin.kevdomino.game.Overlay
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.chest_in
import dev.kevin.kevdomino.resources.game_challenge
import dev.kevin.kevdomino.resources.pause_home
import dev.kevin.kevdomino.resources.stars
import dev.kevin.kevdomino.resources.streak
import dev.kevin.kevdomino.resources.win_chest_open
import dev.kevin.kevdomino.resources.win_continue
import dev.kevin.kevdomino.resources.win_duo
import dev.kevin.kevdomino.resources.win_new_deal
import dev.kevin.kevdomino.resources.win_praise_3
import dev.kevin.kevdomino.resources.win_praise_hints
import dev.kevin.kevdomino.resources.win_praise_lost
import dev.kevin.kevdomino.resources.win_praise_single
import dev.kevin.kevdomino.resources.win_unlock
import dev.kevin.kevdomino.ui.components.AppButton
import dev.kevin.kevdomino.ui.components.ButtonStyle
import dev.kevin.kevdomino.ui.components.LocalAnimated
import dev.kevin.kevdomino.ui.components.MAX_STARS
import dev.kevin.kevdomino.ui.components.Mascot
import dev.kevin.kevdomino.ui.components.Mood
import dev.kevin.kevdomino.ui.components.OutlinedText
import dev.kevin.kevdomino.ui.components.Panel
import dev.kevin.kevdomino.ui.components.QuartierIcons
import dev.kevin.kevdomino.ui.components.Tally
import dev.kevin.kevdomino.ui.text.label
import dev.kevin.kevdomino.ui.text.stageName
import dev.kevin.kevdomino.ui.text.victoryTitle
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.theme.QuartierTheme
import dev.kevin.kevdomino.ui.theme.Spacing
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Victoire. Le bouton « défi suivant » est là tout de suite, sous le pouce : la fête (titre, Pinta qui
 * ouvre les ailes, étoiles qui tombent une à une toutes les 300 ms, confettis) se joue autour sans faire attendre.
 */
@Composable
fun WinOverlay(
    overlay: Overlay.Won,
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
    onStar: (Int) -> Unit,
    onChest: () -> Unit,
) {
    val mode = state.mode
    val duo = mode is GameMode.Table && mode.setup.duo
    val animated = LocalAnimated.current
    var shown by remember { mutableIntStateOf(if (animated) 0 else overlay.stars) }
    LaunchedEffect(Unit) {
        if (animated) {
            repeat(overlay.stars) { i ->
                delay(STAGGER_MS)
                shown = i + 1
                onStar(i)
            }
            delay(STAGGER_MS)
        }
        if (overlay.chest >= 0) onChest()
    }
    Scrim(Modifier.testTag("victoire")) {
        if (animated) Confetti(Modifier.fillMaxSize())
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val screen = maxHeight
            val buttonTop = screen * BUTTON_AT
            Column(
                Modifier
                    .fillMaxWidth()
                    .height(buttonTop)
                    .padding(horizontal = Spacing.l)
                    .padding(top = Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
            ) {
                OutlinedText(
                    stringResource(victoryTitle(overlay.title)),
                    QuartierTheme.type.display,
                    QuartierColors.Ink,
                    Modifier.semantics { heading() },
                    fill = Brush.verticalGradient(listOf(QuartierColors.White, QuartierColors.Sun)),
                    outlineWidth = Dimens.titleOutline,
                )
                Mascot(Mood.CHEER, Modifier.size(min(Dimens.mascot, screen * MASCOT_SHARE)))
                if (!duo) Stars(overlay.stars, shown)
                Panel(Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth()) {
                    if (duo) {
                        Text(
                            stringResource(
                                Res.string.win_duo,
                                overlay.human + 1,
                                overlay.scores.getOrElse(overlay.human) { 0 },
                                overlay.scores.getOrElse(1 - overlay.human) { 0 },
                            ),
                            style = QuartierTheme.type.bodyStrong,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Rewards(overlay)
                    }
                    SeedLine(overlay.seed, overlay.fingerprint)
                }
            }
            WinButtons(mode, onEvent, Modifier.align(Alignment.TopCenter).offset(y = buttonTop))
        }
    }
}

/** Sous le pouce : la suite (défi suivant, nouvelle partie ou retour du défi du jour), et l'accueil. */
@Composable
private fun WinButtons(
    mode: GameMode,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        AppButton(
            when (mode) {
                is GameMode.Challenge -> stringResource(Res.string.game_challenge, mode.number + 1)
                is GameMode.Daily -> stringResource(Res.string.win_continue)
                is GameMode.Table -> stringResource(Res.string.win_new_deal)
            },
            { onEvent(GameEvent.NextClicked) },
            Modifier.widthIn(min = Dimens.buttonMinWidth).testTag("suivant"),
            ButtonStyle.PRIMARY,
        )
        if (mode !is GameMode.Daily) {
            AppButton(
                stringResource(Res.string.pause_home),
                { onEvent(GameEvent.HomeClicked) },
                Modifier.testTag("victoire-accueil"),
                ButtonStyle.GHOST,
                small = true,
            )
        }
    }
}

/** Les étoiles gagnées tombent une à une, avec un rebond ; les autres restent creuses. */
@Composable
private fun Stars(
    earned: Int,
    shown: Int,
) {
    val label = pluralStringResource(Res.plurals.stars, earned, earned)
    Row(Modifier.semantics { contentDescription = label }, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        repeat(MAX_STARS) { i ->
            val lit = i < shown
            val scale = remember { Animatable(1f) }
            LaunchedEffect(lit) {
                if (lit) {
                    scale.snapTo(POP_FROM)
                    scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                }
            }
            Icon(
                QuartierIcons.Star,
                contentDescription = null,
                tint = if (lit) QuartierColors.Sun else QuartierColors.White.copy(alpha = EMPTY_STAR),
                modifier =
                    Modifier.size(starSize(i)).graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    },
            )
        }
    }
}

private fun starSize(index: Int): Dp = if (index == 1) Dimens.starBig else Dimens.starBig * SIDE_STAR

/** Ce que la victoire rapporte : la phrase sur la performance, puis la prochaine récompense, toujours visible. */
@Composable
private fun Rewards(overlay: Overlay.Won) {
    val us = overlay.scores.getOrElse(0) { 0 }
    val them = overlay.scores.getOrElse(1) { 0 }
    Text(
        when {
            overlay.rounds <= 1 && overlay.stars == MAX_STARS -> stringResource(Res.string.win_praise_single)
            overlay.stars == MAX_STARS -> stringResource(Res.string.win_praise_3, us, them)
            overlay.hints > 0 -> stringResource(Res.string.win_praise_hints, us, them)
            else -> pluralStringResource(Res.plurals.win_praise_lost, overlay.roundsLost, us, them, overlay.roundsLost)
        },
        style = QuartierTheme.type.bodyStrong,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    when {
        overlay.chest >= 0 ->
            Text(
                stringResource(Res.string.win_chest_open, stringResource(stageName(overlay.chest))),
                style = QuartierTheme.type.body,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().testTag("coffre"),
            )
        overlay.toChest > 0 -> {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Tally(Campaign.STAGE - overlay.toChest, Campaign.STAGE) }
            Text(
                pluralStringResource(Res.plurals.chest_in, overlay.toChest, overlay.toChest),
                style = QuartierTheme.type.label,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    overlay.unlocks?.let {
        Text(
            stringResource(Res.string.win_unlock, stringResource(it.label)),
            style = QuartierTheme.type.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (overlay.streak > 0) {
        Text(
            pluralStringResource(Res.plurals.streak, overlay.streak, overlay.streak),
            style = QuartierTheme.type.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private const val STAGGER_MS = 300L
private const val BUTTON_AT = 0.72f
private const val MASCOT_SHARE = 0.2f
private const val POP_FROM = 0.2f
private const val EMPTY_STAR = 0.35f
private const val SIDE_STAR = 0.8f
