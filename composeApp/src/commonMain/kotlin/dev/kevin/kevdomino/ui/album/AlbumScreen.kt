package dev.kevin.kevdomino.ui.album

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevdomino.domain.campaign.Campaign
import dev.kevin.kevdomino.domain.model.Suit
import dev.kevin.kevdomino.presentation.album.AlbumUiState
import dev.kevin.kevdomino.presentation.album.AlbumViewModel
import dev.kevin.kevdomino.presentation.album.StageCard
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.album_back
import dev.kevin.kevdomino.resources.album_back_locked
import dev.kevin.kevdomino.resources.album_backs
import dev.kevin.kevdomino.resources.album_backs_text
import dev.kevin.kevdomino.resources.album_best_streak
import dev.kevin.kevdomino.resources.album_beyond
import dev.kevin.kevdomino.resources.album_locked
import dev.kevin.kevdomino.resources.album_progress
import dev.kevin.kevdomino.resources.album_stamp_done
import dev.kevin.kevdomino.resources.album_stamp_todo
import dev.kevin.kevdomino.resources.album_title
import dev.kevin.kevdomino.resources.back
import dev.kevin.kevdomino.resources.setup_score
import dev.kevin.kevdomino.resources.stars
import dev.kevin.kevdomino.ui.cards.BACK_COUNT
import dev.kevin.kevdomino.ui.cards.CARD_RATIO
import dev.kevin.kevdomino.ui.cards.drawCardBack
import dev.kevin.kevdomino.ui.cards.drawSuit
import dev.kevin.kevdomino.ui.components.TerrasseIcons
import dev.kevin.kevdomino.ui.components.MenuScaffold
import dev.kevin.kevdomino.ui.components.Panel
import dev.kevin.kevdomino.ui.components.ProgressPill
import dev.kevin.kevdomino.ui.text.stageName
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.TerrasseColors
import dev.kevin.kevdomino.ui.theme.TerrasseTheme
import dev.kevin.kevdomino.ui.theme.Spacing
import dev.kevin.kevdomino.ui.theme.colors
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AlbumScreen(viewModel: AlbumViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AlbumScreenContent(state, viewModel::onBack, { viewModel.onBackChosen(it) })
}

/**
 * Le carnet : une page par étape, tamponnée quand ses dix défis sont gagnés ; les dos de cartes ouverts
 * par les coffres (on choisit le sien) ; la meilleure série de défis du jour et les parties libres.
 */
@Composable
fun AlbumScreenContent(
    state: AlbumUiState,
    onBack: () -> Unit,
    onChooseBack: (Int) -> Unit = {},
) {
    MenuScaffold(stringResource(Res.string.album_title), stringResource(Res.string.back), onBack, "ecran-carnet") {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                pluralStringResource(Res.plurals.stars, state.stars, state.stars) + " · " +
                    pluralStringResource(Res.plurals.album_best_streak, state.bestStreak, state.bestStreak),
                style = TerrasseTheme.type.bodyStrong,
            )
            state.stages.forEach { Stage(it) }
            if (state.beyond > 0) {
                Text(pluralStringResource(Res.plurals.album_beyond, state.beyond, state.beyond), style = TerrasseTheme.type.body)
            }
            Backs(state, onChooseBack)
            if (state.tablePlayed > 0) {
                Text(stringResource(Res.string.setup_score, state.tableWins, state.tablePlayed), style = TerrasseTheme.type.body)
            }
        }
    }
}

@Composable
private fun Stage(card: StageCard) {
    val reached = card.won > 0 || card.current
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (reached) TerrasseColors.Paper else TerrasseColors.SandDeep)
            .border(Dimens.border, if (card.current) TerrasseColors.Action else TerrasseColors.SandLine, shape)
            .padding(Spacing.m)
            .testTag("etape-${card.index}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Stamp(card)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(stringResource(stageName(card.index)), style = TerrasseTheme.type.heading)
            if (reached) {
                ProgressPill(card.won / Campaign.STAGE.toFloat(), Modifier.fillMaxWidth())
                Text(
                    stringResource(Res.string.album_progress, card.won, Campaign.STAGE) + " · " +
                        pluralStringResource(Res.plurals.stars, card.stars, card.stars),
                    style = TerrasseTheme.type.label,
                )
            } else {
                Text(stringResource(Res.string.album_locked, card.index * Campaign.STAGE + 1), style = TerrasseTheme.type.label)
            }
        }
    }
}

/** Le tampon de l'étape : un symbole d'enseigne à l'encre une fois gagnée, un cadenas sinon. */
@Composable
private fun Stamp(card: StageCard) {
    val suit = Suit.entries[card.index % Suit.entries.size]
    val label = stringResource(if (card.stamped) Res.string.album_stamp_done else Res.string.album_stamp_todo)
    Box(Modifier.size(Dimens.stamp).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        if (card.stamped) {
            Canvas(Modifier.size(Dimens.stamp).rotate(STAMP_TILT).clearAndSetSemantics {}) {
                val r = size.minDimension / 2
                val c = Offset(size.width / 2, size.height / 2)
                drawCircle(suit.colors.dark, r * OUTER, c, style = Stroke(r * RING))
                drawCircle(suit.colors.dark, r * INNER, c, style = Stroke(r * THIN))
                drawSuit(suit, c, r * SYMBOL, suit.colors.dark, TerrasseColors.Paper)
            }
        } else {
            Icon(TerrasseIcons.Lock, contentDescription = null, tint = TerrasseColors.InkFaint, modifier = Modifier.size(Dimens.icon))
        }
    }
}

/** Les dos de cartes : un de départ, un par coffre ouvert ; les autres restent sous cadenas. */
@Composable
private fun Backs(
    state: AlbumUiState,
    onChoose: (Int) -> Unit,
) {
    Panel(Modifier.fillMaxWidth()) {
        Text(stringResource(Res.string.album_backs), style = TerrasseTheme.type.heading)
        Text(stringResource(Res.string.album_backs_text), style = TerrasseTheme.type.label)
        List(BACK_COUNT) { it }.chunked(BACKS_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                row.forEach { i -> BackSwatch(i, open = i < state.backsOpen, chosen = i == state.back) { onChoose(i) } }
            }
        }
    }
}

@Composable
private fun BackSwatch(
    index: Int,
    open: Boolean,
    chosen: Boolean,
    onClick: () -> Unit,
) {
    val label =
        if (open) stringResource(Res.string.album_back, index + 1) else stringResource(Res.string.album_back_locked, index + 1)
    Box(
        Modifier
            .size(Dimens.backSwatch, Dimens.backSwatch * CARD_RATIO)
            .clip(RoundedCornerShape(Dimens.chip / 2))
            .border(if (chosen) Dimens.border * 2 else 0.dp, TerrasseColors.Action, RoundedCornerShape(Dimens.chip / 2))
            .selectable(chosen, enabled = open, role = Role.RadioButton, onClick = onClick)
            .testTag("dos-$index")
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(Dimens.backSwatch, Dimens.backSwatch * CARD_RATIO).clearAndSetSemantics {}) {
            drawCardBack(index, Offset.Zero, size.width)
        }
        if (!open) Icon(TerrasseIcons.Lock, contentDescription = null, tint = TerrasseColors.White, modifier = Modifier.size(Dimens.icon))
        if (chosen) Icon(TerrasseIcons.Check, contentDescription = null, tint = TerrasseColors.White, modifier = Modifier.size(Dimens.icon))
    }
}

private const val STAMP_TILT = -12f
private const val OUTER = 0.9f
private const val INNER = 0.72f
private const val RING = 0.1f
private const val THIN = 0.04f
private const val SYMBOL = 0.42f
private const val BACKS_PER_ROW = 4
