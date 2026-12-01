package dev.kevin.kevdomino.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.tiles.drawTile

/** Humeurs de Pinta, la pintade mascotte. */
enum class Mood { HAPPY, CHEER, SAD, THINK }

/**
 * Pinta, la pintade de la cour : plumage gris-bleu semé de perles blanches, tête bleue coiffée de son
 * casque, barbillons rouges. Elle tient le double-six contre elle et suit l'humeur du moment : ailes
 * ouvertes pour la fête, tête basse quand on perd, œil en coin quand elle réfléchit. Dessinée en code.
 */
@Composable
fun Mascot(
    mood: Mood,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.clearAndSetSemantics {}) { drawMascot(mood) }
}

/** Dessine Pinta dans tout l'espace disponible. */
fun DrawScope.drawMascot(mood: Mood) = drawMascot(mood, center, size.minDimension)

/** Dessine Pinta dans le carré de côté [side] centré en [middle] (sert aussi aux portraits). */
@Suppress("LongMethod")
fun DrawScope.drawMascot(
    mood: Mood,
    middle: Offset,
    side: Float,
) {
    val u = side / UNITS
    val left = middle.x - side / 2
    val top = middle.y - side / 2

    fun at(
        x: Float,
        y: Float,
    ) = Offset(left + x * u, top + y * u)

    fun oval(
        color: Color,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
    ) = drawOval(color, at(x, y), Size(w * u, h * u))

    val bow = if (mood == Mood.SAD) 5f else 0f
    // Ombre et pattes orangées.
    oval(QuartierColors.Shadow, 20f, 90f, 60f, 8f)
    for (x in listOf(40f, 58f)) {
        drawLine(MascotColors.Leg, at(x, 78f), at(x, 92f), 3.5f * u, StrokeCap.Round)
        drawLine(MascotColors.Leg, at(x, 92f), at(x - 5f, 94f), 3f * u, StrokeCap.Round)
        drawLine(MascotColors.Leg, at(x, 92f), at(x + 5f, 94f), 3f * u, StrokeCap.Round)
    }
    // Le corps rond, en goutte, et ses perles.
    oval(MascotColors.BodyDark, 18f, 40f, 66f, 46f)
    oval(MascotColors.Body, 20f, 41.5f, 62f, 42f)
    for ((x, y) in PEARLS) drawCircle(MascotColors.Pearl, 1.7f * u, at(x, y))
    // Les ailes : repliées, ou ouvertes pour la fête.
    if (mood == Mood.CHEER) {
        wing(at(22f, 52f), at(4f, 34f), at(14f, 62f), u)
        wing(at(80f, 52f), at(98f, 34f), at(88f, 62f), u)
    } else {
        oval(MascotColors.BodyDark, 22f, 50f, 20f, 26f)
        oval(MascotColors.BodyDark, 60f, 50f, 20f, 26f)
    }
    // Le double-six tenu contre la poitrine.
    val tilt = if (mood == Mood.CHEER) -4f else 0f
    drawTile(at(51f, 66f + tilt), false, 6, 6, 11f * u)
    // Le cou nu et la tête bleue.
    oval(MascotColors.Neck, 40f, 26f + bow, 22f, 22f)
    oval(MascotColors.HeadDark, 33f, 12f + bow, 36f, 30f)
    oval(MascotColors.Head, 34.5f, 13.5f + bow, 33f, 27f)
    // Le casque, sur le dessus.
    val casque = Path()
    casque.moveTo(left + 44 * u, top + (15 + bow) * u)
    casque.quadraticTo(left + 50 * u, top + (-1 + bow) * u, left + 58 * u, top + (15 + bow) * u)
    casque.close()
    drawPath(casque, MascotColors.Casque)
    // Le bec et les barbillons rouges.
    val beak = Path()
    beak.moveTo(left + 46 * u, top + (31 + bow) * u)
    beak.lineTo(left + 56 * u, top + (31 + bow) * u)
    beak.lineTo(left + 51 * u, top + (38 + bow) * u)
    beak.close()
    drawPath(beak, MascotColors.Beak)
    oval(MascotColors.Wattle, 41f, 34f + bow, 7f, 9f)
    oval(MascotColors.Wattle, 54f, 34f + bow, 7f, 9f)
    eyes(mood, left, top + bow * u, u)
}

/** Une aile ouverte : un éventail de trois plumes de [root] vers [tip], la dernière vers [low]. */
private fun DrawScope.wing(
    root: Offset,
    tip: Offset,
    low: Offset,
    u: Float,
) {
    val p = Path()
    p.moveTo(root.x, root.y)
    p.quadraticTo(tip.x, tip.y + 4 * u, tip.x, tip.y)
    p.quadraticTo((tip.x + low.x) / 2, (tip.y + low.y) / 2 + 6 * u, low.x, low.y)
    p.close()
    drawPath(p, MascotColors.BodyDark)
    drawCircle(MascotColors.Pearl, 1.6f * u, Offset((root.x + tip.x) / 2, (root.y + tip.y) / 2 + 3 * u))
}

private fun DrawScope.eyes(
    mood: Mood,
    left: Float,
    top: Float,
    u: Float,
) {
    for (x in listOf(43f, 59f)) {
        val c = Offset(left + x * u, top + 25 * u)
        drawCircle(QuartierColors.White, 5f * u, c)
        when (mood) {
            Mood.CHEER -> {
                val arc = Path()
                arc.moveTo(c.x - 3.5f * u, c.y + 1 * u)
                arc.quadraticTo(c.x, c.y - 4 * u, c.x + 3.5f * u, c.y + 1 * u)
                drawPath(arc, QuartierColors.Ink, style = Stroke(2.2f * u, cap = StrokeCap.Round))
            }
            Mood.THINK -> drawCircle(QuartierColors.Ink, 2.6f * u, c + Offset(1.6f * u, -1.4f * u))
            Mood.SAD -> {
                drawCircle(QuartierColors.Ink, 2.6f * u, c + Offset(0f, 1.2f * u))
                val inner = if (x < 50f) 1f else -1f
                drawLine(
                    QuartierColors.Ink,
                    c + Offset(-4.5f * u * inner, -6f * u),
                    c + Offset(3.5f * u * inner, -4.5f * u),
                    2f * u,
                    StrokeCap.Round,
                )
            }
            Mood.HAPPY -> {
                drawCircle(QuartierColors.Ink, 2.6f * u, c)
                drawCircle(QuartierColors.White, 0.9f * u, c + Offset(-0.9f * u, -1f * u))
            }
        }
    }
}

private object MascotColors {
    val Body = Color(0xFF5B6478)
    val BodyDark = Color(0xFF3F4658)
    val Pearl = Color(0xFFF4F1EA)
    val Neck = Color(0xFF7FB6E0)
    val Head = Color(0xFF9FCBEB)
    val HeadDark = Color(0xFF5E93C2)
    val Casque = Color(0xFFC98A4B)
    val Beak = Color(0xFFE7B66A)
    val Wattle = Color(0xFFD9412B)
    val Leg = Color(0xFFE08A3A)
}

/** Les perles blanches du plumage, en quinconce. */
private val PEARLS: List<Pair<Float, Float>> =
    listOf(
        30f to 50f,
        38f to 46f,
        64f to 46f,
        72f to 50f,
        26f to 60f,
        34f to 56f,
        68f to 56f,
        76f to 60f,
        30f to 70f,
        38f to 76f,
        64f to 76f,
        72f to 70f,
        44f to 82f,
        58f to 82f,
    )

private const val UNITS = 100f
