package dev.kevin.kevdomino.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.Seat
import dev.kevin.kevdomino.domain.model.Status
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kevdomino.game.GameUiState
import dev.kevin.kevdomino.game.Pointer
import dev.kevin.kevdomino.scene.LineDrawing
import dev.kevin.kevdomino.scene.Pt
import dev.kevin.kevdomino.scene.TableGeometry
import dev.kevin.kevdomino.scene.TableScene
import dev.kevin.kevdomino.scene.TilePose
import dev.kevin.kevdomino.ui.components.drawPortrait
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.theme.teamColor
import dev.kevin.kevdomino.ui.tiles.drawCloth
import dev.kevin.kevdomino.ui.tiles.drawPips
import dev.kevin.kevdomino.ui.tiles.drawTile
import dev.kevin.kevdomino.ui.tiles.drawTileBack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Ce que le dessin d'une image de la table doit savoir en plus de l'état et de la scène. */
class TablePaint(
    val measurer: TextMeasurer,
    val labels: TableLabels,
    /** Nappe choisie par le joueur. */
    val cloth: Int,
    /** Animations en cours d'image (faux pendant les parcours automatisés). */
    val animated: Boolean,
)

/**
 * Toute la table à l'instant [t] : la nappe, les voisins en haut, la chaîne au milieu avec ses deux
 * bouts ouverts, la main en bas, les dominos en vol et les effets.
 */
fun DrawScope.drawTable(
    g: TableGeometry,
    state: GameUiState,
    scene: TableScene,
    t: Long,
    paint: TablePaint,
    drawing: LineDrawing,
) {
    drawCloth(paint.cloth)
    val flying = scene.inFlight(t)
    drawSeats(g, state, flying, t, paint)
    drawChain(state, drawing, flying)
    drawEnds(state, drawing, t, paint)
    drawHand(g, state, scene, flying, t, paint)
    drawFlights(g, state, scene, t, drawing)
    drawBursts(g, state, scene, t, paint)
}

/** Les voisins en haut : portrait, marque d'équipe, nom, dominos en main, et les numéros qui leur manquent. */
private fun DrawScope.drawSeats(
    g: TableGeometry,
    state: GameUiState,
    flying: Set<Tile>,
    t: Long,
    paint: TablePaint,
) {
    val round = state.match.round
    val config = state.match.config
    val r = g.avatar / 2
    config.seats.forEachIndexed { seat, who ->
        if (g.relative(seat) == 0) return@forEachIndexed
        val c = g.seat(seat).offset
        if (round.turn == seat && round.status == Status.PLAYING) {
            drawCircle(QuartierColors.Sun, r * TURN_RING, c, style = Stroke(r * TURN_WIDTH))
        }
        drawPortrait((who as? Seat.Bot)?.opponent, c, r)
        drawTeamMark(config.team(seat), Offset(c.x - r * MARK_X, c.y - r * MARK_Y), r * MARK_R)
        // Une rangée de dos à droite du portrait, et leur nombre.
        val tiles = round.handOf(seat).count { it !in flying }
        val u = r * BACK_UNIT
        repeat(min(tiles, BACKS_SHOWN)) { i ->
            drawTileBack(Offset(c.x + r * BACK_X + i * u * BACK_STEP, c.y), false, u)
        }
        val count = paint.measurer.measure("$tiles", paint.labels.countStyle)
        val bc = Offset(c.x + r * BACK_X + BACKS_SHOWN * u * BACK_STEP + u * COUNT_GAP, c.y - count.size.height / 2f)
        drawText(count, topLeft = bc)
        val name = paint.measurer.measure(paint.labels.name(seat), paint.labels.nameStyle)
        val nameTop = c.y + r * NAME_Y
        drawText(name, topLeft = Offset(c.x - name.size.width / 2f, nameTop))
        drawMissing(round.passedOn[seat], Offset(c.x, nameTop + name.size.height + r * MISSING_GAP), r * MISSING_R)
        if (state.thinking == seat) drawThinking(Offset(c.x - r * DOTS_X, c.y - r * DOTS_Y), r, t, paint.animated)
    }
}

/**
 * Les numéros sur lesquels un voisin a déjà boudé : de petites faces barrées sous son nom. C'est ce que
 * les bons joueurs comptent ; la table le rappelle à tout le monde.
 */
private fun DrawScope.drawMissing(
    bits: Int,
    center: Offset,
    r: Float,
) {
    val values = (0..Tile.MAX).filter { bits and (1 shl it) != 0 }
    if (values.isEmpty()) return
    val step = r * 2 * MISSING_STEP
    var x = center.x - (values.size - 1) * step / 2
    values.forEach { v ->
        val c = Offset(x, center.y + r)
        drawRoundRect(QuartierColors.TileFace, c - Offset(r, r), Size(2 * r, 2 * r), CornerRadius(r * CHIP_CORNER))
        drawPips(v, c, 2 * r, QuartierColors.Pip)
        drawLine(QuartierColors.Danger, c - Offset(r, -r), c + Offset(r, -r), r * CROSS_WIDTH, StrokeCap.Round)
        x += step
    }
}

/** La marque d'une équipe : un disque à sa couleur et son symbole, le soleil (nous) ou la lune (eux). */
fun DrawScope.drawTeamMark(
    team: Int,
    c: Offset,
    r: Float,
) {
    drawCircle(QuartierColors.Paper, r * MARK_RIM, c)
    drawCircle(teamColor(team), r, c)
    if (team == 0) {
        drawCircle(QuartierColors.White, r * SUN_R, c)
        for (i in 0 until SUN_RAYS) {
            val a = i * 2 * PI.toFloat() / SUN_RAYS
            val dir = Offset(cos(a), sin(a))
            drawLine(QuartierColors.White, c + dir * (r * RAY_FROM), c + dir * (r * RAY_TO), r * RAY_W, StrokeCap.Round)
        }
    } else {
        drawCircle(QuartierColors.White, r * MOON_R, c)
        drawCircle(teamColor(team), r * MOON_R, c + Offset(r * MOON_SHIFT, -r * MOON_SHIFT))
    }
}

/** Trois points qui sautillent : le voisin réfléchit. */
private fun DrawScope.drawThinking(
    at: Offset,
    r: Float,
    t: Long,
    animated: Boolean,
) {
    drawRoundRect(QuartierColors.Paper, Offset(at.x - r * DOTS_W / 2, at.y - r * DOTS_H / 2), Size(r * DOTS_W, r * DOTS_H), CornerRadius(r))
    for (i in 0..2) {
        val hop = if (animated) sin((t / DOT_PERIOD - i * DOT_PHASE) * 2 * PI).toFloat().coerceAtLeast(0f) else 0f
        drawCircle(QuartierColors.Ink, r * DOT_R, Offset(at.x + (i - 1) * r * DOT_GAP, at.y - hop * r * DOT_HOP))
    }
}

/** La chaîne posée (sauf les dominos encore en vol vers leur place). */
private fun DrawScope.drawChain(
    state: GameUiState,
    drawing: LineDrawing,
    flying: Set<Tile>,
) {
    val line = state.match.round.line
    line.tiles.forEachIndexed { i, placed ->
        if (placed.tile in flying) return@forEachIndexed
        val pose = drawing.poses.getOrNull(i) ?: return@forEachIndexed
        drawTile(pose.center.offset, pose.horizontal, pose.first, pose.second, pose.unit)
    }
}

/**
 * Les deux bouts ouverts : une place en pointillés au bout de la chaîne, avec le numéro à suivre. Quand
 * un domino choisi peut aller aux deux bouts, les places s'allument et montrent le domino en transparence.
 */
private fun DrawScope.drawEnds(
    state: GameUiState,
    drawing: LineDrawing,
    t: Long,
    paint: TablePaint,
) {
    val round = state.match.round
    if (round.status != Status.PLAYING) return
    val line = round.line
    val pointed = (state.pointer as? Pointer.AtEnd)?.end
    val glow = if (paint.animated) (sin(t / GLOW_PERIOD * 2 * PI).toFloat() + 1f) / 2f else 1f
    if (line.isEmpty) {
        if (state.myTurn) slot(drawing.left, QuartierColors.InkFaint, null)
        return
    }
    End.entries.forEach { end ->
        val pose = drawing.next(end)
        val value = line.end(end) ?: return@forEach
        val chosen = end in state.choices
        val lit = QuartierColors.Action.copy(alpha = GLOW_MIN + (1f - GLOW_MIN) * glow)
        val color = if (chosen || end == pointed) lit else QuartierColors.InkFaint
        slot(pose, color, if (chosen) null else value)
        val tile = state.selected
        if (chosen && tile != null) {
            val neighbour = if (end == End.LEFT) drawing.poses.first() else drawing.poses.last()
            val towardChain = (neighbour.center.x - pose.center.x) + (neighbour.center.y - pose.center.y) > 0f
            val inner = value
            val outer = tile.other(value)
            val first = if (towardChain) outer else inner
            val second = if (towardChain) inner else outer
            drawTile(pose.center.offset, pose.horizontal, first, second, pose.unit, GHOST_ALPHA)
        }
    }
}

/** Une place en pointillés (et le numéro à suivre, en points pâles, dans la moitié qui touche la chaîne). */
private fun DrawScope.slot(
    pose: TilePose,
    color: Color,
    value: Int?,
) {
    val box = pose.box
    val dash = PathEffect.dashPathEffect(floatArrayOf(pose.unit * DASH, pose.unit * DASH))
    drawRoundRect(
        color,
        Offset(box.x, box.y),
        Size(box.w, box.h),
        CornerRadius(pose.unit * SLOT_CORNER),
        style = Stroke(pose.unit * SLOT_LINE, pathEffect = dash),
    )
    if (value != null) drawPips(value, pose.center.offset, pose.unit, QuartierColors.InkFaint)
}

val Pt.offset: Offset get() = Offset(x, y)

private const val TURN_RING = 1.14f
private const val TURN_WIDTH = 0.12f
private const val MARK_X = 0.78f
private const val MARK_Y = 0.78f
private const val MARK_R = 0.3f
private const val MARK_RIM = 1.18f
private const val SUN_R = 0.32f
private const val SUN_RAYS = 8
private const val RAY_FROM = 0.48f
private const val RAY_TO = 0.72f
private const val RAY_W = 0.12f
private const val MOON_R = 0.55f
private const val MOON_SHIFT = 0.3f
private const val BACK_UNIT = 0.3f
private const val BACKS_SHOWN = 4
private const val BACK_STEP = 0.55f
private const val BACK_X = 1.3f
private const val COUNT_GAP = 0.6f
private const val NAME_Y = 1.1f
private const val MISSING_GAP = 0.05f
private const val MISSING_R = 0.17f
private const val MISSING_STEP = 1.25f
private const val CHIP_CORNER = 0.35f
private const val CROSS_WIDTH = 0.22f
private const val DOTS_X = 0.9f
private const val DOTS_Y = 0.95f
private const val DOTS_W = 1.4f
private const val DOTS_H = 0.6f
private const val DOT_R = 0.1f
private const val DOT_GAP = 0.34f
private const val DOT_HOP = 0.14f
private const val DOT_PERIOD = 700.0
private const val DOT_PHASE = 0.2
private const val GLOW_PERIOD = 900.0
private const val GLOW_MIN = 0.45f
private const val GHOST_ALPHA = 0.5f
private const val DASH = 0.14f
private const val SLOT_CORNER = 0.16f
private const val SLOT_LINE = 0.07f
