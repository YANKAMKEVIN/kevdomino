package dev.kevin.kevdomino.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevdomino.presentation.home.HomeEvent
import dev.kevin.kevdomino.presentation.home.HomeUiState
import dev.kevin.kevdomino.presentation.home.HomeViewModel
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.app_title
import dev.kevin.kevdomino.ui.components.ScreenBackground
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(viewModel: HomeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreenContent(state, viewModel::onEvent)
}

/**
 * L'accueil, la table du maquis : en haut l'ardoise (étoiles, étape, bâtons vers le coffre) ; au milieu le
 * titre épelé en tuiles, et Pinta posée sur la table ; sous le pouce, le domino « Poser » qui lance le
 * prochain défi, puis le défi du jour et les deux tuiles de mode. Le domino principal est toujours au même
 * endroit (son haut à 72 % de la hauteur), quelle que soit la langue.
 */
@Composable
fun HomeScreenContent(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    ScreenBackground(Modifier.testTag("ecran-accueil")) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val screen = maxHeight
            val buttonTop = screen * BUTTON_AT
            Column(Modifier.fillMaxWidth().height(buttonTop), horizontalAlignment = Alignment.CenterHorizontally) {
                HomeBoard(state, onEvent)
                Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.l)) {
                    Column(
                        Modifier.fillMaxSize().padding(bottom = Spacing.l),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.l, Alignment.CenterVertically),
                    ) {
                        TileTitle(stringResource(Res.string.app_title), Modifier.widthIn(max = Dimens.contentMaxWidth))
                        PintaAtTable(Modifier.height(min(Dimens.mascotHome, screen * MASCOT_SHARE)))
                    }
                }
            }
            HomeTiles(
                state,
                onEvent,
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = buttonTop)
                    .padding(horizontal = Spacing.l)
                    .widthIn(max = Dimens.menuMaxWidth)
                    .fillMaxWidth(),
            )
        }
    }
}

private const val BUTTON_AT = 0.72f
private const val MASCOT_SHARE = 0.17f
