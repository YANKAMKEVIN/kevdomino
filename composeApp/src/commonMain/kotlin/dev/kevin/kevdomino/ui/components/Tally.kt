package dev.kevin.kevdomino.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import dev.kevin.kevdomino.ui.theme.Dimens
import dev.kevin.kevdomino.ui.theme.QuartierColors

/**
 * Bâtons de comptage, comme on note les points au bord de la table : quatre bâtons et le cinquième en
 * travers. [done] bâtons tracés sur [total] ; les autres, en pointillé pâle, montrent le chemin qui reste
 * (vers le prochain coffre). À la craie sur la table ou l'ardoise, au crayon sur l'ivoire. Muet pour les
 * lecteurs d'écran : le texte qui l'accompagne dit la même chose.
 */
@Composable
fun Tally(
    done: Int,
    total: Int,
    modifier: Modifier = Modifier,
    height: Dp = Dimens.tally,
) {
    val ivory = LocalOnIvory.current
    val ink = if (ivory) QuartierColors.Ink else QuartierColors.Chalk
    val faint = if (ivory) QuartierColors.InkFaint else QuartierColors.ChalkFaint
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val step = height * STEP
    val groups = (total + GROUP - 1) / GROUP
    val width = step * (GROUP - 1) * groups + height * GAP * (groups - 1).coerceAtLeast(0) + step
    Canvas(modifier.size(width, height).clearAndSetSemantics {}) {
        val s = step.toPx()
        val gap = height.toPx() * GAP
        val stroke = Dimens.tallyStroke.toPx()
        val top = size.height * MARGIN
        val bottom = size.height * (1 - MARGIN)

        fun x(at: Float) = if (rtl) size.width - at else at
        for (i in 0 until total) {
            val group = i / GROUP
            val k = i % GROUP
            val start = s / 2 + group * (s * (GROUP - 1) + gap)
            val color: Color = if (i < done) ink else faint
            if (k < GROUP - 1) {
                val at = start + k * s
                val lean = WOBBLE[i % WOBBLE.size] * s
                drawLine(color, Offset(x(at + lean), top), Offset(x(at - lean), bottom), stroke, StrokeCap.Round)
            } else {
                drawLine(
                    color,
                    Offset(x(start - s * OVERHANG), bottom - size.height * SLASH_LOW),
                    Offset(x(start + s * (GROUP - 2) + s * OVERHANG), top + size.height * SLASH_LOW),
                    stroke,
                    StrokeCap.Round,
                )
            }
        }
    }
}

private const val GROUP = 5
private const val STEP = 0.3f
private const val GAP = 0.55f
private const val MARGIN = 0.08f
private const val OVERHANG = 0.45f
private const val SLASH_LOW = 0.22f

/** Le bâton n'est jamais tout à fait droit : une main l'a tracé. */
private val WOBBLE = floatArrayOf(0.06f, -0.04f, 0.08f, -0.07f, 0.03f, -0.05f, 0.07f)
