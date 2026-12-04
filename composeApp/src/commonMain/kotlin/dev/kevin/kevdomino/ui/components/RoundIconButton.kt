package dev.kevin.kevdomino.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.QuartierColors

/**
 * Bouton à icône (pause, réglages, carnet, outils) : une petite tuile carrée en os ivoire, avec sa
 * tranche, l'icône gravée à l'encre. Cible de 48 dp au moins. [background] change la face (jaune craie
 * pour un outil qui presse).
 */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = Dimens.iconButton,
    background: Color = QuartierColors.Ivory,
    tint: Color = QuartierColors.TileInk,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f)
    Box(
        modifier =
            modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.alpha(if (enabled) 1f else DISABLED_ALPHA)
                .drawBehind {
                    val corner = CornerRadius(Dimens.iconTileCorner.toPx())
                    val lip = Dimens.tileLip.toPx()
                    val face = Size(this.size.width, this.size.height - lip)
                    drawRoundRect(SHADOW, Offset(0f, lip), this.size, corner)
                    drawRoundRect(QuartierColors.IvoryLip, Offset(0f, lip), face, corner)
                    val top = if (background == QuartierColors.Ivory) QuartierColors.Ivory else background
                    val bottom = if (background == QuartierColors.Ivory) QuartierColors.IvoryDeep else background
                    drawRoundRect(Brush.verticalGradient(listOf(top, bottom), endY = face.height), Offset.Zero, face, corner)
                }.clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                }.padding(bottom = Dimens.tileLip),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(Dimens.icon))
    }
}

private val SHADOW = Color(0x40000000)
private const val PRESSED_SCALE = 0.9f
private const val DISABLED_ALPHA = 0.45f
