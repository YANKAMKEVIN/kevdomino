package dev.kevin.kevdomino.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevdomino.game.GameEvent
import dev.kevin.kevdomino.game.GameUiState
import dev.kevin.kevdomino.game.Overlay
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.handover_go
import dev.kevin.kevdomino.resources.handover_text
import dev.kevin.kevdomino.resources.handover_title
import dev.kevin.kevdomino.resources.lost_replay
import dev.kevin.kevdomino.resources.lost_score
import dev.kevin.kevdomino.resources.lost_title
import dev.kevin.kevdomino.resources.pause_home
import dev.kevin.kevdomino.resources.pause_restart
import dev.kevin.kevdomino.resources.pause_resume
import dev.kevin.kevdomino.resources.pause_rules
import dev.kevin.kevdomino.resources.pause_saved
import dev.kevin.kevdomino.resources.pause_title
import dev.kevin.kevdomino.resources.rule_boude
import dev.kevin.kevdomino.resources.rule_match
import dev.kevin.kevdomino.resources.rule_partner
import dev.kevin.kevdomino.resources.rule_points
import dev.kevin.kevdomino.resources.rule_single
import dev.kevin.kevdomino.resources.rule_target
import dev.kevin.kevdomino.resources.seed_line
import dev.kevin.kevdomino.ui.components.AppButton
import dev.kevin.kevdomino.ui.components.ButtonStyle
import dev.kevin.kevdomino.ui.components.Mascot
import dev.kevin.kevdomino.ui.components.Mood
import dev.kevin.kevdomino.ui.components.Panel
import dev.kevin.kevdomino.ui.components.Portrait
import dev.kevin.kevdomino.ui.text.seatName
import dev.kevin.kevdomino.ui.text.text
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.theme.QuartierTheme
import dev.kevin.kevdomino.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Voile sombre qui arrête les touchers : la table reste visible dessous, à sa place. */
@Composable
fun Scrim(
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxSize()
            .background(QuartierColors.Scrim)
            .pointerInput(onDismiss) { detectTapGestures { onDismiss?.invoke() } },
        content = content,
    )
}

/** Fenêtre centrée sur le voile, de largeur bornée. */
@Composable
private fun CenterPanel(
    tag: String,
    onDismiss: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scrim(Modifier.testTag(tag), onDismiss = onDismiss) {
        Panel(
            Modifier
                .align(Alignment.Center)
                .padding(Spacing.xl)
                .widthIn(max = Dimens.menuMaxWidth)
                .fillMaxWidth(),
        ) { content() }
    }
}

@Composable
private fun Title(text: String) {
    Text(text, style = QuartierTheme.type.title, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().semantics { heading() })
}

@Composable
private fun Body(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text, style = QuartierTheme.type.body, textAlign = TextAlign.Center, modifier = modifier.fillMaxWidth())
}

/** Pause : reprendre est le geste évident (toucher à côté reprend aussi) ; les règles de la table sont rappelées. */
@Composable
fun PauseSheet(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    CenterPanel("pause-fenetre", onDismiss = { onEvent(GameEvent.ResumeClicked) }) {
        Title(stringResource(Res.string.pause_title))
        Body(stringResource(Res.string.pause_saved))
        Text(stringResource(Res.string.pause_rules), style = QuartierTheme.type.bodyStrong)
        val config = state.match.config
        val rules =
            listOfNotNull(
                stringResource(Res.string.rule_match),
                stringResource(Res.string.rule_boude),
                stringResource(Res.string.rule_points),
                if (config.players > 2) stringResource(Res.string.rule_partner) else null,
                if (config.singleRound) stringResource(Res.string.rule_single) else stringResource(Res.string.rule_target, config.target),
            )
        rules.forEach { Text("• $it", style = QuartierTheme.type.label) }
        AppButton(
            stringResource(Res.string.pause_resume),
            { onEvent(GameEvent.ResumeClicked) },
            Modifier.fillMaxWidth().testTag("reprendre"),
            ButtonStyle.PRIMARY,
        )
        AppButton(stringResource(Res.string.pause_restart), { onEvent(GameEvent.RestartClicked) }, Modifier.fillMaxWidth(), small = true)
        AppButton(
            stringResource(Res.string.pause_home),
            { onEvent(GameEvent.HomeClicked) },
            Modifier.fillMaxWidth().testTag("accueil"),
            small = true,
        )
    }
}

/** À deux : le voile cache la main tant que l'autre joueur n'a pas pris le téléphone. */
@Composable
fun HandoverSheet(
    overlay: Overlay.Handover,
    onEvent: (GameEvent) -> Unit,
) {
    CenterPanel("passage") {
        Mascot(Mood.THINK, Modifier.size(Dimens.mascotSmall).align(Alignment.CenterHorizontally))
        Title(stringResource(Res.string.handover_title, overlay.human + 1))
        Body(stringResource(Res.string.handover_text), Modifier.padding(bottom = Spacing.s))
        AppButton(
            stringResource(Res.string.handover_go),
            { onEvent(GameEvent.HandoverConfirmed) },
            Modifier.fillMaxWidth().testTag("je-joue"),
            ButtonStyle.PRIMARY,
        )
    }
}

/**
 * Échec : court, expliqué, sans punition. Qui a gagné, le score, la règle à retenir, et la même partie se rejoue
 * en un toucher (la graine est affichée : on peut aussi la noter).
 */
@Composable
fun LostOverlay(
    overlay: Overlay.Lost,
    onEvent: (GameEvent) -> Unit,
) {
    Scrim(Modifier.testTag("echec")) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(Spacing.l)
                .padding(bottom = Spacing.xxl)
                .widthIn(max = Dimens.contentMaxWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Portrait(overlay.winner, Modifier.size(Dimens.portrait))
            Panel(Modifier.fillMaxWidth()) {
                Title(stringResource(Res.string.lost_title, seatName(overlay.winner)))
                ScoreLine(overlay.scores)
                Body(stringResource(overlay.tip.text), Modifier.padding(bottom = Spacing.s))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    AppButton(
                        stringResource(Res.string.lost_replay),
                        { onEvent(GameEvent.RestartClicked) },
                        Modifier.fillMaxWidth().testTag("rejouer"),
                        ButtonStyle.PRIMARY,
                    )
                    AppButton(
                        stringResource(Res.string.pause_home),
                        { onEvent(GameEvent.HomeClicked) },
                        Modifier.fillMaxWidth().testTag("echec-accueil"),
                        ButtonStyle.GHOST,
                        small = true,
                    )
                }
                SeedLine(overlay.seed, overlay.fingerprint)
            }
        }
    }
}

/** Le score final, quand la partie se jouait en plusieurs manches. */
@Composable
private fun ScoreLine(scores: List<Int>) {
    if (scores.all { it == 0 }) return
    Text(
        stringResource(Res.string.lost_score, scores.getOrElse(0) { 0 }, scores.getOrElse(1) { 0 }),
        style = QuartierTheme.type.bodyStrong,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** La graine et l'empreinte de la partie : de quoi la rejouer et vérifier qu'elle n'a pas été arrangée. */
@Composable
fun SeedLine(
    seed: Long,
    fingerprint: String,
) {
    Text(
        stringResource(Res.string.seed_line, seed.toString(), fingerprint),
        style = QuartierTheme.type.caption,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().testTag("graine"),
    )
}
