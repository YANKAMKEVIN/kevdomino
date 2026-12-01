package dev.kevin.kevdomino.ui.tiles

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.kevin.kevdomino.ui.theme.QuartierColors

/**
 * Un domino en os ivoire, dessiné en code : coins arrondis, tranche, trait du milieu avec son clou de
 * laiton, et les points de chaque moitié disposés comme sur un dé. Couché ([horizontal]), [first] est
 * à gauche et [second] à droite ; debout, [first] est en haut. [unit] est le côté court.
 */
fun DrawScope.drawTile(
    center: Offset,
    horizontal: Boolean,
    first: Int,
    second: Int,
    unit: Float,
    alpha: Float = 1f,
) {
    val w = if (horizontal) 2 * unit else unit
    val h = if (horizontal) unit else 2 * unit
    val topLeft = Offset(center.x - w / 2, center.y - h / 2)
    val corner = CornerRadius(unit * CORNER)
    val shadow = QuartierColors.Shadow.copy(alpha = QuartierColors.Shadow.alpha * alpha)
    drawRoundRect(shadow, topLeft + Offset(0f, unit * DROP), Size(w, h), corner)
    drawRoundRect(QuartierColors.TileEdge.copy(alpha = alpha), topLeft, Size(w, h), corner)
    val rim = unit * RIM
    drawRoundRect(
        QuartierColors.TileFace.copy(alpha = alpha),
        topLeft + Offset(rim, rim),
        Size(w - 2 * rim, h - 2 * rim - rim),
        CornerRadius(unit * CORNER - rim),
    )
    val pip = QuartierColors.Pip.copy(alpha = alpha)
    // Le trait du milieu, et son clou.
    val line = unit * LINE
    val mid = pip.copy(alpha = alpha * LINE_ALPHA)
    if (horizontal) {
        drawLine(mid, Offset(center.x, topLeft.y + unit * INSET), Offset(center.x, topLeft.y + h - unit * INSET), line)
    } else {
        drawLine(mid, Offset(topLeft.x + unit * INSET, center.y), Offset(topLeft.x + w - unit * INSET, center.y), line)
    }
    drawCircle(QuartierColors.SunDeep.copy(alpha = alpha), unit * NAIL, center)
    val half = unit / 2
    val a = if (horizontal) Offset(center.x - half, center.y) else Offset(center.x, center.y - half)
    val b = if (horizontal) Offset(center.x + half, center.y) else Offset(center.x, center.y + half)
    drawPips(first, a, unit, pip)
    drawPips(second, b, unit, pip)
}

/** Les points d'une moitié de domino (0 à 6), dans le carré de côté [unit] centré en [c]. */
fun DrawScope.drawPips(
    value: Int,
    c: Offset,
    unit: Float,
    color: Color = QuartierColors.Pip,
) {
    val r = unit * PIP
    val s = unit * SPREAD
    PIP_SPOTS[value.coerceIn(0, PIP_SPOTS.size - 1)].forEach { (x, y) ->
        drawCircle(color, r, Offset(c.x + x * s, c.y + y * s))
    }
}

/** Le dos d'un domino : de l'ébène, avec un filet clair qui fait le tour. */
fun DrawScope.drawTileBack(
    center: Offset,
    horizontal: Boolean,
    unit: Float,
) {
    val w = if (horizontal) 2 * unit else unit
    val h = if (horizontal) unit else 2 * unit
    val topLeft = Offset(center.x - w / 2, center.y - h / 2)
    drawRoundRect(QuartierColors.TileBack, topLeft, Size(w, h), CornerRadius(unit * CORNER))
    val inset = unit * BACK_INSET
    drawRoundRect(
        QuartierColors.TileBackLine,
        topLeft + Offset(inset, inset),
        Size(w - 2 * inset, h - 2 * inset),
        CornerRadius(unit * CORNER - inset),
        style = Stroke(unit * BACK_LINE),
    )
    drawLine(
        QuartierColors.TileBackLine,
        Offset(center.x - unit * BACK_MARK, center.y),
        Offset(center.x + unit * BACK_MARK, center.y),
        unit * BACK_LINE,
        StrokeCap.Round,
    )
}

/** Positions des points sur une grille 3 x 3 (−1, 0, 1), comme sur un dé ; le 6 en deux colonnes. */
private val PIP_SPOTS: List<List<Pair<Int, Int>>> =
    listOf(
        emptyList(),
        listOf(0 to 0),
        listOf(-1 to -1, 1 to 1),
        listOf(-1 to -1, 0 to 0, 1 to 1),
        listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1),
        listOf(-1 to -1, 1 to -1, 0 to 0, -1 to 1, 1 to 1),
        listOf(-1 to -1, 1 to -1, -1 to 0, 1 to 0, -1 to 1, 1 to 1),
    )

private const val CORNER = 0.16f
private const val DROP = 0.05f
private const val RIM = 0.035f
private const val LINE = 0.04f
private const val LINE_ALPHA = 0.55f
private const val INSET = 0.14f
private const val NAIL = 0.07f
private const val PIP = 0.085f
private const val SPREAD = 0.26f
private const val BACK_INSET = 0.12f
private const val BACK_LINE = 0.05f
private const val BACK_MARK = 0.2f
