package dev.kevin.kevdomino.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.theme.QuartierTheme
import dev.kevin.kevdomino.ui.theme.Spacing

/** Les trois rangs de bouton : le geste attendu (une seule fois par écran), le secondaire, le discret. */
enum class ButtonStyle { PRIMARY, SECONDARY, GHOST }

/**
 * Bouton des fenêtres et des écrans secondaires, dans la matière de la table : un domino couché (voir
 * [DominoButton]). Le principal est cerclé de craie jaune et montre cinq points ; le secondaire, deux.
 * Le discret n'est pas une tuile : un mot souligné, à la craie sur la table, au crayon sur l'ivoire.
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.SECONDARY,
    enabled: Boolean = true,
    small: Boolean = false,
) {
    val height = if (small) Dimens.buttonHeightSmall else Dimens.buttonHeight
    when (style) {
        ButtonStyle.PRIMARY ->
            DominoButton(text, onClick, modifier, pips = PRIMARY_PIPS, height = height, highlighted = true, enabled = enabled)
        ButtonStyle.SECONDARY -> DominoButton(text, onClick, modifier, pips = SECONDARY_PIPS, height = height, enabled = enabled)
        ButtonStyle.GHOST -> GhostButton(text, onClick, modifier, enabled, height)
    }
}

@Composable
private fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    height: Dp,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val ivory = LocalOnIvory.current
    val look =
        if (ivory) {
            QuartierTheme.type.pencil.copy(color = QuartierColors.Ink, fontSize = QuartierTheme.type.chalk.fontSize)
        } else {
            QuartierTheme.type.chalk
        }
    Box(
        modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                feedback()
                onClick()
            }.defaultMinSize(minHeight = height)
            .padding(horizontal = Spacing.xl),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = look.copy(textDecoration = TextDecoration.Underline), textAlign = TextAlign.Center, maxLines = 1)
    }
}

private const val PRIMARY_PIPS = 5
private const val SECONDARY_PIPS = 2
private const val DISABLED_ALPHA = 0.45f
