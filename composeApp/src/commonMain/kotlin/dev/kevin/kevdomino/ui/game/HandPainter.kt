package dev.kevin.kevdomino.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kevdomino.game.GameUiState
import dev.kevin.kevdomino.game.Overlay
import dev.kevin.kevdomino.game.Pointer
import dev.kevin.kevdomino.scene.HandOrder
import dev.kevin.kevdomino.scene.LineDrawing
import dev.kevin.kevdomino.scene.Spot
import dev.kevin.kevdomino.scene.TableGeometry
import dev.kevin.kevdomino.scene.TableScene
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.tiles.drawTile
import dev.kevin.kevdomino.ui.tiles.drawTileBack
import kotlin.math.PI
import kotlin.math.sin

/**
 * La main du joueur du bas, debout et triée : les dominos qui vont se soulèvent (c'est l'aide), les
 * autres pâlissent quand c'est son tour ; le domino conseillé brille, le domino choisi s'entoure de la
 * couleur d'action. Pendant le passage du téléphone, la main est retournée.
 */
fun DrawScope.drawHand(
    g: TableGeometry,
    state: GameUiState,
    scene: TableScene,
    flying: Set<Tile>,
    t: Long,
    paint: TablePaint,
) {
    val hand = HandOrder.of(state.match.round.handOf(state.viewer))
    val hidden = state.overlay is Overlay.Handover
    val marked = (state.pointer as? Pointer.AtTile)?.tile ?: state.hint?.tile
    val glow = if (paint.animated) (sin(t / GLOW_PERIOD * 2 * PI).toFloat() + 1f) / 2f else 1f
    hand.forEachIndexed { i, tile ->
        if (tile in flying) return@forEachIndexed
        val box = g.handTile(i, hand.size)
        val shake = scene.shaking(tile, t)
        val dx = if (shake >= 0f) sin(shake * SHAKES * PI).toFloat() * g.handW * SHAKE else 0f
        val c = Offset(box.center.x + dx, box.center.y - liftOf(state, tile, g))
        if (hidden) {
            drawTileBack(c, false, g.handW)
            return@forEachIndexed
        }
        val left = Offset(c.x - g.handW / 2, c.y - g.handH / 2)
        if (tile == marked) {
            val pad = g.handW * GLOW_PAD
            drawRoundRect(
                QuartierColors.Sun.copy(alpha = GLOW_MIN + (1f - GLOW_MIN) * glow),
                Offset(left.x - pad, left.y - pad),
                Size(g.handW + 2 * pad, g.handH + 2 * pad),
                CornerRadius(g.handW * CORNER + pad),
            )
        }
        drawTile(c, false, tile.low, tile.high, g.handW)
        if (tile == state.selected) {
            val pad = g.handW * SELECT_PAD
            drawRoundRect(
                QuartierColors.Action,
                Offset(left.x - pad, left.y - pad),
                Size(g.handW + 2 * pad, g.handH + 2 * pad),
                CornerRadius(g.handW * CORNER + pad),
                style = Stroke(g.handW * SELECT_LINE),
            )
        }
        if (state.myTurn && tile !in state.playable) {
            drawRoundRect(QuartierColors.Ink.copy(alpha = DIM), left, Size(g.handW, g.handH), CornerRadius(g.handW * CORNER))
        }
    }
}

/** Hauteur dont un domino jouable se soulève (un peu plus quand il est choisi). */
fun liftOf(
    state: GameUiState,
    tile: Tile,
    g: TableGeometry,
): Float =
    when {
        state.overlay is Overlay.Handover || !state.myTurn -> 0f
        tile == state.selected -> g.lift * SELECTED_LIFT
        tile in state.playable -> g.lift
        else -> 0f
    }

/**
 * Les dominos en vol : de la main à leur place dans la chaîne (ils se couchent à mi-chemin s'il le
 * faut), ou du tas à la main pendant la distribution. Ils grandissent ou rapetissent en route.
 */
fun DrawScope.drawFlights(
    g: TableGeometry,
    state: GameUiState,
    scene: TableScene,
    t: Long,
    drawing: LineDrawing,
) {
    val line = state.match.round.line
    val count =
        state.match.round
            .handOf(state.viewer)
            .size
    scene.flying(t).forEach { pose ->
        val f = pose.flight
        val p = TableGeometry.easeOut(pose.progress)
        val from = g.spot(f.from, count, drawing, line)
        val to = g.spot(f.to, count, drawing, line)
        val at = TableGeometry.lerp(from, to, p).offset
        val u0 = unitAt(g, f.from, drawing)
        val u1 = unitAt(g, f.to, drawing)
        val unit = u0 + (u1 - u0) * p
        val target = (f.to as? Spot.Board)?.let { spot -> line.tiles.indexOfFirst { it.tile.id == spot.tileId } }
        val landing = target?.let { drawing.poses.getOrNull(it) }
        when {
            !f.faceUp -> drawTileBack(at, false, unit)
            landing != null && p >= HALFWAY -> drawTile(at, landing.horizontal, landing.first, landing.second, unit)
            else -> drawTile(at, false, f.tile.low, f.tile.high, unit)
        }
    }
}

/** Taille d'un domino à un endroit : celle de la main, de la chaîne, ou réduite chez un voisin. */
private fun unitAt(
    g: TableGeometry,
    spot: Spot,
    drawing: LineDrawing,
): Float =
    when (spot) {
        is Spot.Hand -> if (g.relative(spot.seat) == 0) g.handW else drawing.unit * NEIGHBOUR
        else -> drawing.unit
    }

private const val GLOW_PERIOD = 900.0
private const val GLOW_PAD = 0.1f
private const val GLOW_MIN = 0.35f
private const val SELECT_PAD = 0.08f
private const val SELECT_LINE = 0.09f
private const val SELECTED_LIFT = 1.3f
private const val CORNER = 0.16f
private const val SHAKES = 6
private const val SHAKE = 0.08f
private const val DIM = 0.3f
private const val HALFWAY = 0.5f
private const val NEIGHBOUR = 0.6f
