package dev.kevin.kevdomino.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevdomino.domain.model.Opponent
import dev.kevin.kevdomino.domain.model.Seat
import dev.kevin.kevdomino.ui.theme.QuartierColors

/** Portrait d'un adversaire (ou de Pinta pour le second joueur à deux, si [opponent] est nul). */
@Composable
fun Portrait(
    opponent: Opponent?,
    modifier: Modifier = Modifier,
    mood: Mood = Mood.HAPPY,
) {
    Canvas(modifier.clearAndSetSemantics {}) {
        drawPortrait(opponent, Offset(size.width / 2, size.height / 2), size.minDimension / 2, mood)
    }
}

/** Portrait de la personne assise à une place : un voisin, ou Pinta pour un joueur humain. */
@Composable
fun Portrait(
    seat: Seat,
    modifier: Modifier = Modifier,
    mood: Mood = Mood.HAPPY,
) = Portrait((seat as? Seat.Bot)?.opponent, modifier, mood)

/** Couleur de fond du médaillon de chaque voisin (jamais seule : le visage et le nom suivent). */
val Opponent.tone: Color
    get() =
        when (this) {
            Opponent.SEKOU -> Color(0xFFFFD873)
            Opponent.BINTOU -> Color(0xFFF6B7A6)
            Opponent.ABLAYE -> Color(0xFFA9D8C0)
            Opponent.ADJOA -> Color(0xFFC9C0EC)
        }

/**
 * Médaillon rond de rayon [r] centré en [c] : Sékou et sa casquette à l'envers, Bintou et ses
 * tresses nouées, Ablaye, son bonnet brodé et sa barbe, Mami Adjoa, son foulard noué et ses lunettes.
 */
@Suppress("LongMethod", "CyclomaticComplexMethod")
fun DrawScope.drawPortrait(
    opponent: Opponent?,
    c: Offset,
    r: Float,
    mood: Mood = Mood.HAPPY,
) {
    drawCircle(QuartierColors.Paper, r, c)
    if (opponent == null) {
        drawCircle(Color(0xFFFFE2B8), r * INNER, c)
        drawMascot(mood, c, 2 * r * INNER * MASCOT_FIT)
        drawCircle(QuartierColors.SandLine, r, c, style = Stroke(r * RING))
        return
    }
    drawCircle(opponent.tone, r * INNER, c)
    val u = r / UNITS

    fun at(
        x: Float,
        y: Float,
    ) = Offset(c.x + x * u, c.y + y * u)
    val skin =
        when (opponent) {
            Opponent.SEKOU -> Color(0xFF7A4A2C)
            Opponent.BINTOU -> Color(0xFF8A5A3B)
            Opponent.ABLAYE -> Color(0xFF5A3420)
            Opponent.ADJOA -> Color(0xFF6B4026)
        }
    // Épaules et habit.
    val cloth =
        when (opponent) {
            Opponent.SEKOU -> Color(0xFF2E7D4F)
            Opponent.BINTOU -> Color(0xFFE0482B)
            Opponent.ABLAYE -> Color(0xFFF4EEE2)
            Opponent.ADJOA -> Color(0xFF6A3FA0)
        }
    drawOval(cloth, at(-56f, 48f), Size(112 * u, 70 * u))
    // Coiffures derrière la tête.
    when (opponent) {
        Opponent.BINTOU -> {
            for (x in listOf(-40f, -28f, 28f, 40f)) {
                drawRoundRect(
                    Color(0xFF2B1C12),
                    at(x - 5f, -30f),
                    Size(10 * u, 52 * u),
                    CornerRadius(5 * u),
                )
            }
        }
        Opponent.ADJOA -> drawOval(Color(0xFFF2A81D), at(-46f, -74f), Size(92 * u, 58 * u))
        else -> Unit
    }
    // Visage.
    drawOval(skin, at(-32f, -42f), Size(64 * u, 80 * u))
    drawCircle(skin, 8 * u, at(-32f, 0f))
    drawCircle(skin, 8 * u, at(32f, 0f))
    when (opponent) {
        Opponent.SEKOU -> {
            drawRoundRect(Color(0xFF243A7A), at(-33f, -52f), Size(66 * u, 26 * u), CornerRadius(12 * u))
            drawRoundRect(Color(0xFF1A2A5C), at(-40f, -36f), Size(30 * u, 8 * u), CornerRadius(4 * u))
        }
        Opponent.BINTOU -> {
            drawOval(Color(0xFF2B1C12), at(-31f, -46f), Size(62 * u, 24 * u))
            drawCircle(Color(0xFFFFC53D), 4 * u, at(-33f, 8f))
            drawCircle(Color(0xFFFFC53D), 4 * u, at(33f, 8f))
        }
        Opponent.ABLAYE -> {
            drawRoundRect(Color(0xFFF4EEE2), at(-28f, -58f), Size(56 * u, 22 * u), CornerRadius(6 * u))
            drawLine(Color(0xFF0F7173), at(-24f, -46f), at(24f, -46f), 3 * u, StrokeCap.Round)
            val beard = Path()
            beard.moveTo(c.x - 24 * u, c.y + 22 * u)
            beard.quadraticTo(c.x, c.y + 56 * u, c.x + 24 * u, c.y + 22 * u)
            beard.close()
            drawPath(beard, Color(0xFF2B1C12))
        }
        Opponent.ADJOA -> {
            drawOval(Color(0xFFF2A81D), at(-36f, -60f), Size(72 * u, 34 * u))
            drawCircle(Color(0xFFB8461B), 5 * u, at(-14f, -46f))
            drawCircle(Color(0xFFB8461B), 5 * u, at(10f, -50f))
            drawCircle(Color(0xFFB8461B), 4 * u, at(26f, -40f))
        }
    }
    // Yeux, sourire.
    val eyeY = -6f
    val sad = mood == Mood.SAD
    for (x in listOf(-12f, 12f)) {
        drawCircle(QuartierColors.Ink, 4.2f * u, at(x, eyeY))
        drawCircle(QuartierColors.White, 1.3f * u, at(x - 1.2f, eyeY - 1.4f))
    }
    if (opponent == Opponent.ADJOA) {
        for (x in listOf(-12f, 12f)) drawCircle(QuartierColors.Ink, 9 * u, at(x, eyeY), style = Stroke(2.2f * u))
        drawLine(QuartierColors.Ink, at(-3f, eyeY), at(3f, eyeY), 2.2f * u)
    }
    val mouth = Path()
    val mouthY = if (opponent == Opponent.ABLAYE) 14f else 18f
    mouth.moveTo(c.x - 10 * u, c.y + mouthY * u)
    mouth.quadraticTo(c.x, c.y + (mouthY + if (sad) -6f else 9f) * u, c.x + 10 * u, c.y + mouthY * u)
    drawPath(mouth, QuartierColors.Ink, style = Stroke(3f * u, cap = StrokeCap.Round))
    drawCircle(QuartierColors.SandLine, r, c, style = Stroke(r * RING))
}

private const val UNITS = 70f
private const val INNER = 0.9f
private const val RING = 0.08f
private const val MASCOT_FIT = 0.9f
