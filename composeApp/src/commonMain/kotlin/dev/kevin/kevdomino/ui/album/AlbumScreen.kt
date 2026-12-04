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
import androidx.compose.runtime.CompositionLocalProvider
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
import dev.kevin.kevdomino.presentation.album.AlbumUiState
import dev.kevin.kevdomino.presentation.album.AlbumViewModel
import dev.kevin.kevdomino.presentation.album.StageCard
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.album_best_streak
import dev.kevin.kevdomino.resources.album_beyond
import dev.kevin.kevdomino.resources.album_cloth
import dev.kevin.kevdomino.resources.album_cloth_locked
import dev.kevin.kevdomino.resources.album_cloths
import dev.kevin.kevdomino.resources.album_cloths_text
import dev.kevin.kevdomino.resources.album_locked
import dev.kevin.kevdomino.resources.album_progress
import dev.kevin.kevdomino.resources.album_stamp_done
import dev.kevin.kevdomino.resources.album_stamp_todo
import dev.kevin.kevdomino.resources.album_title
import dev.kevin.kevdomino.resources.back
import dev.kevin.kevdomino.resources.setup_score
import dev.kevin.kevdomino.resources.stars
import dev.kevin.kevdomino.ui.components.LocalOnIvory
import dev.kevin.kevdomino.ui.components.MenuScaffold
import dev.kevin.kevdomino.ui.components.Panel
import dev.kevin.kevdomino.ui.components.QuartierIcons
import dev.kevin.kevdomino.ui.components.Tally
import dev.kevin.kevdomino.ui.text.stageName
import dev.kevin.kevdomino.ui.theme.CLOTHS
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.theme.QuartierTheme
import dev.kevin.kevdomino.ui.theme.Spacing
import dev.kevin.kevdomino.ui.tiles.drawCloth
import dev.kevin.kevdomino.ui.tiles.drawTile
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AlbumScreen(viewModel: AlbumViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AlbumScreenContent(state, viewModel::onBack, { viewModel.onClothChosen(it) })
}

/**
 * Le carnet : une page par étape, tamponnée quand ses dix défis sont gagnés ; les nappes ouvertes par
 * les coffres (on choisit la sienne) ; la meilleure série de défis du jour et les parties libres.
 */
@Composable
fun AlbumScreenContent(
    state: AlbumUiState,
    onBack: () -> Unit,
    onChooseCloth: (Int) -> Unit = {},
) {
    MenuScaffold(stringResource(Res.string.album_title), stringResource(Res.string.back), onBack, "ecran-carnet") {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                pluralStringResource(Res.plurals.stars, state.stars, state.stars) + " · " +
                    pluralStringResource(Res.plurals.album_best_streak, state.bestStreak, state.bestStreak),
                style = QuartierTheme.type.onTable.copy(color = QuartierColors.ChalkYellow),
            )
            CompositionLocalProvider(LocalOnIvory provides true) { state.stages.forEach { Stage(it) } }
            if (state.beyond > 0) {
                Text(pluralStringResource(Res.plurals.album_beyond, state.beyond, state.beyond), style = QuartierTheme.type.onTable)
            }
            Cloths(state, onChooseCloth)
            if (state.tablePlayed > 0) {
                Text(stringResource(Res.string.setup_score, state.tableWins, state.tablePlayed), style = QuartierTheme.type.onTable)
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
            .background(if (reached) QuartierColors.Paper else QuartierColors.SandDeep)
            .border(Dimens.border, if (card.current) QuartierColors.Action else QuartierColors.SandLine, shape)
            .padding(Spacing.m)
            .testTag("etape-${card.index}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Stamp(card)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(stringResource(stageName(card.index)), style = QuartierTheme.type.heading)
            if (reached) {
                Tally(card.won, Campaign.STAGE)
                Text(
                    stringResource(Res.string.album_progress, card.won, Campaign.STAGE) + " · " +
                        pluralStringResource(Res.plurals.stars, card.stars, card.stars),
                    style = QuartierTheme.type.label,
                )
            } else {
                Text(stringResource(Res.string.album_locked, card.index * Campaign.STAGE + 1), style = QuartierTheme.type.label)
            }
        }
    }
}

/** Le tampon de l'étape : un double à l'encre (le double de l'étape) une fois gagnée, un cadenas sinon. */
@Composable
private fun Stamp(card: StageCard) {
    val label = stringResource(if (card.stamped) Res.string.album_stamp_done else Res.string.album_stamp_todo)
    Box(Modifier.size(Dimens.stamp).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        if (card.stamped) {
            Canvas(Modifier.size(Dimens.stamp).rotate(STAMP_TILT).clearAndSetSemantics {}) {
                val r = size.minDimension / 2
                val c = Offset(size.width / 2, size.height / 2)
                drawCircle(QuartierColors.Us, r * OUTER, c, style = Stroke(r * RING))
                drawCircle(QuartierColors.Us, r * INNER, c, style = Stroke(r * THIN))
                drawTile(c, true, card.index + 1, card.index + 1, r * SYMBOL)
            }
        } else {
            Icon(QuartierIcons.Lock, contentDescription = null, tint = QuartierColors.InkFaint, modifier = Modifier.size(Dimens.icon))
        }
    }
}

/** Les nappes : une de départ, une par coffre ouvert ; les autres restent sous cadenas. */
@Composable
private fun Cloths(
    state: AlbumUiState,
    onChoose: (Int) -> Unit,
) {
    Panel(Modifier.fillMaxWidth()) {
        Text(stringResource(Res.string.album_cloths), style = QuartierTheme.type.heading)
        Text(stringResource(Res.string.album_cloths_text), style = QuartierTheme.type.label)
        List(CLOTHS.size) { it }.chunked(CLOTHS_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                row.forEach { i -> ClothSwatch(i, open = i < state.clothsOpen, chosen = i == state.cloth) { onChoose(i) } }
            }
        }
    }
}

@Composable
private fun ClothSwatch(
    index: Int,
    open: Boolean,
    chosen: Boolean,
    onClick: () -> Unit,
) {
    val label =
        if (open) stringResource(Res.string.album_cloth, index + 1) else stringResource(Res.string.album_cloth_locked, index + 1)
    Box(
        Modifier
            .size(Dimens.backSwatch)
            .clip(RoundedCornerShape(Dimens.chip / 2))
            .border(if (chosen) Dimens.border * 2 else 0.dp, QuartierColors.Action, RoundedCornerShape(Dimens.chip / 2))
            .selectable(chosen, enabled = open, role = Role.RadioButton, onClick = onClick)
            .testTag("nappe-$index")
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(Dimens.backSwatch).clearAndSetSemantics {}) {
            drawCloth(index, rim = false)
            if (!open) drawRect(QuartierColors.Ink.copy(alpha = LOCKED_VEIL))
        }
        if (!open) Icon(QuartierIcons.Lock, contentDescription = null, tint = QuartierColors.White, modifier = Modifier.size(Dimens.icon))
        if (chosen) Icon(QuartierIcons.Check, contentDescription = null, tint = QuartierColors.Ink, modifier = Modifier.size(Dimens.icon))
    }
}

private const val STAMP_TILT = -12f
private const val OUTER = 0.9f
private const val INNER = 0.72f
private const val RING = 0.1f
private const val THIN = 0.04f
private const val SYMBOL = 0.3f
private const val CLOTHS_PER_ROW = 4
private const val LOCKED_VEIL = 0.45f
