package dev.kevin.kevdomino.ui.tiles

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import dev.kevin.kevdomino.ui.theme.CLOTHS
import dev.kevin.kevdomino.ui.theme.QuartierColors

/**
 * La nappe de pagne sur laquelle on pose les dominos, dans la boîte [topLeft] / [size] : un fond
 * clair et un motif discret, différent pour chacune des sept nappes (cercles du wax, losanges du
 * bogolan, bandes du kente, pois, vagues, chevrons, carreaux). Bordée de bois quand [rim] est vrai.
 */
fun DrawScope.drawCloth(
    index: Int,
    topLeft: Offset = Offset.Zero,
    size: Size = this.size,
    rim: Boolean = true,
) {
    val cloth = CLOTHS[index.mod(CLOTHS.size)]
    val radius = CornerRadius(size.minDimension * RADIUS)
    var inner = topLeft
    var innerSize = size
    if (rim) {
        drawRoundRect(QuartierColors.Wood, topLeft, size, radius)
        val r = size.minDimension * RIM
        inner = topLeft + Offset(r, r)
        innerSize = Size(size.width - 2 * r, size.height - 2 * r)
    }
    drawRoundRect(cloth.base, inner, innerSize, radius)
    val step = size.minDimension * STEP
    val line = step * LINE
    clipRect(inner.x, inner.y, inner.x + innerSize.width, inner.y + innerSize.height) {
        val cols = (innerSize.width / step).toInt() + 2
        val rows = (innerSize.height / step).toInt() + 2
        for (row in 0 until rows) {
            for (col in 0 until cols) {
                val c = Offset(inner.x + col * step, inner.y + row * step)
                val odd = (row + col) % 2 == 1
                when (index.mod(CLOTHS.size)) {
                    WAX -> if (!odd) drawCircle(cloth.motif, step * 0.32f, c, style = Stroke(line))
                    BOGOLAN -> if (odd) diamond(c, step * 0.3f, cloth.motif, line)
                    KENTE -> if (col == 0) drawRect(cloth.motif, Offset(inner.x, c.y), Size(innerSize.width, step * 0.28f))
                    POIS -> drawCircle(cloth.motif, step * if (odd) 0.08f else 0.14f, c)
                    VAGUES -> if (col == 0) wave(Offset(inner.x, c.y), innerSize.width, step, cloth.motif, line)
                    CHEVRONS -> chevron(c, step * 0.32f, cloth.motif, line)
                    else -> if (odd) drawRect(cloth.motif, c - Offset(step / 2, step / 2), Size(step, step))
                }
            }
        }
    }
}

private fun DrawScope.diamond(
    c: Offset,
    r: Float,
    color: Color,
    line: Float,
) {
    val p = Path()
    p.moveTo(c.x, c.y - r)
    p.lineTo(c.x + r, c.y)
    p.lineTo(c.x, c.y + r)
    p.lineTo(c.x - r, c.y)
    p.close()
    drawPath(p, color, style = Stroke(line))
}

private fun DrawScope.chevron(
    c: Offset,
    r: Float,
    color: Color,
    line: Float,
) {
    drawLine(color, Offset(c.x - r, c.y + r / 2), Offset(c.x, c.y - r / 2), line, StrokeCap.Round)
    drawLine(color, Offset(c.x, c.y - r / 2), Offset(c.x + r, c.y + r / 2), line, StrokeCap.Round)
}

private fun DrawScope.wave(
    start: Offset,
    width: Float,
    step: Float,
    color: Color,
    line: Float,
) {
    val p = Path()
    p.moveTo(start.x, start.y)
    var x = start.x
    var up = true
    while (x < start.x + width) {
        p.quadraticTo(x + step / 4, start.y + if (up) -step / 4 else step / 4, x + step / 2, start.y)
        x += step / 2
        up = !up
    }
    drawPath(p, color, style = Stroke(line, cap = StrokeCap.Round))
}

private const val WAX = 0
private const val BOGOLAN = 1
private const val KENTE = 2
private const val POIS = 3
private const val VAGUES = 4
private const val CHEVRONS = 5
private const val RADIUS = 0.05f
private const val RIM = 0.02f
private const val STEP = 0.12f
private const val LINE = 0.09f
