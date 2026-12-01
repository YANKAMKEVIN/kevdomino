package dev.kevin.kevdomino.ui.game

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import dev.kevin.kevdomino.game.GameUiState
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.bubble_announce
import dev.kevin.kevdomino.resources.bubble_forgot
import dev.kevin.kevdomino.resources.bubble_pass
import dev.kevin.kevdomino.ui.text.seatName
import dev.kevin.kevdomino.ui.theme.TerrasseColors
import dev.kevin.kevdomino.ui.theme.TerrasseTheme
import org.jetbrains.compose.resources.stringResource

/** Les textes de la table, traduits une fois par composition (le dessin n'appelle pas les ressources). */
@Composable
fun tableLabels(state: GameUiState): TableLabels {
    val type = TerrasseTheme.type
    return TableLabels(
        names =
            state.table.config.seats
                .map { seatName(it) },
        announce = stringResource(Res.string.bubble_announce),
        forgot = stringResource(Res.string.bubble_forgot),
        pass = stringResource(Res.string.bubble_pass),
        nameStyle = type.label.copy(color = TerrasseColors.Ink),
        countStyle = type.label.copy(color = TerrasseColors.Ink),
        penaltyStyle = type.number.copy(color = TerrasseColors.White),
        bubbleStyle = type.number.copy(color = TerrasseColors.White, fontSize = BUBBLE_SP.sp),
    )
}

private const val BUBBLE_SP = 18
