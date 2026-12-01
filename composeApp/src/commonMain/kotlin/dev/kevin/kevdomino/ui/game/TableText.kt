package dev.kevin.kevdomino.ui.game

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import dev.kevin.kevdomino.game.GameUiState
import dev.kevin.kevdomino.resources.Res
import dev.kevin.kevdomino.resources.bubble_blocked
import dev.kevin.kevdomino.resources.bubble_domino
import dev.kevin.kevdomino.resources.bubble_pass
import dev.kevin.kevdomino.ui.text.seatName
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.theme.QuartierTheme
import org.jetbrains.compose.resources.stringResource

/** Les textes que la table écrit elle-même (noms, bulles), déjà traduits, et leurs styles. */
class TableLabels(
    private val names: List<String>,
    val pass: String,
    val domino: String,
    val blocked: String,
    val nameStyle: TextStyle,
    val countStyle: TextStyle,
    val bubbleStyle: TextStyle,
) {
    fun name(seat: Int): String = names.getOrElse(seat) { "" }
}

/** Les textes de la table, traduits une fois par composition (le dessin n'appelle pas les ressources). */
@Composable
fun tableLabels(state: GameUiState): TableLabels {
    val type = QuartierTheme.type
    return TableLabels(
        names =
            state.match.config.seats
                .map { seatName(it) },
        pass = stringResource(Res.string.bubble_pass),
        domino = stringResource(Res.string.bubble_domino),
        blocked = stringResource(Res.string.bubble_blocked),
        nameStyle = type.label.copy(color = QuartierColors.Ink),
        countStyle = type.number.copy(color = QuartierColors.Ink),
        bubbleStyle = type.number.copy(color = QuartierColors.White, fontSize = BUBBLE_SP.sp),
    )
}

private const val BUBBLE_SP = 18
