package dev.kevin.kevdomino.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.drawText
import dev.kevin.kevdomino.game.GameUiState
import dev.kevin.kevdomino.scene.BurstKind
import dev.kevin.kevdomino.scene.BurstPose
import dev.kevin.kevdomino.scene.TableGeometry
import dev.kevin.kevdomino.scene.TableScene
import dev.kevin.kevdomino.ui.theme.QuartierColors
import dev.kevin.kevdomino.ui.theme.teamColor
import dev.kevin.kevdomino.ui.tiles.drawTileBack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Les effets des règles, joués par-dessus la table : la bulle « Boudé ! », le « Domino ! » et ses
 * points qui s'envolent, le cadenas de la partie fermée, et le mélange d'une nouvelle manche. Chacun a
 * sa forme et son mot (jamais la couleur seule) et s'efface en moins d'une seconde.
 */
fun DrawScope.drawBursts(
    g: TableGeometry,
    state: GameUiState,
    scene: TableScene,
    t: Long,
    paint: TablePaint,
) {
    val config = state.match.config
    scene.bursts(t).forEach { pose ->
        val b = pose.burst
        val at = if (b.seat < 0) g.center.offset else seatPoint(g, b.seat)
        val fade = 1f - ((pose.progress - FADE_FROM) / (1f - FADE_FROM)).coerceIn(0f, 1f)
        val grow = POP_FROM + (1f - POP_FROM) * TableGeometry.easeOut((pose.progress / POP_SHARE).coerceAtMost(1f))
        val r = g.unit * BURST_R * grow
        when (b.kind) {
            BurstKind.PASS -> bubble(paint.labels.pass, at, fade, QuartierColors.InkSoft, paint)
            BurstKind.DOMINO -> {
                rays(at, g.unit * WIN_R * grow, pose.progress, fade)
                bubble(paint.labels.domino, at, fade, teamColor(config.team(b.seat)), paint)
            }
            BurstKind.POINTS -> {
                val rise = Offset(0f, -g.unit * RISE * pose.progress)
                bubble("+${b.amount}", at + rise + Offset(0f, -g.unit * POINTS_ABOVE), fade, teamColor(config.team(b.seat)), paint)
            }
            BurstKind.BLOCKED -> {
                lock(at, r, fade)
                bubble(paint.labels.blocked, at + Offset(0f, -r * LOCK_ABOVE), fade, QuartierColors.InkSoft, paint)
            }
            BurstKind.SHUFFLE -> shuffle(g, pose)
        }
    }
}

/** Centre d'une place vue d'en bas (le joueur du bas : au-dessus de sa main). */
private fun seatPoint(
    g: TableGeometry,
    seat: Int,
) = if (g.relative(seat) == 0) {
    Offset(g.width / 2, g.handTop)
} else {
    g.seat(seat).offset
}

/** Une bulle de texte au-dessus d'un endroit. */
private fun DrawScope.bubble(
    text: String,
    at: Offset,
    fade: Float,
    color: Color,
    paint: TablePaint,
) {
    val layout = paint.measurer.measure(text, paint.labels.bubbleStyle)
    val w = layout.size.width
    val h = layout.size.height
    val pad = h * BUBBLE_PAD
    val left = Offset(at.x - w / 2 - pad, at.y - h - pad * 2)
    drawRoundRect(color.copy(alpha = fade), left, Size(w + 2 * pad, h + pad), CornerRadius(h.toFloat()))
    val tail = Path()
    tail.moveTo(at.x - pad, left.y + h + pad)
    tail.lineTo(at.x + pad, left.y + h + pad)
    tail.lineTo(at.x, left.y + h + pad * 2)
    tail.close()
    drawPath(tail, color.copy(alpha = fade))
    drawText(layout, topLeft = Offset(left.x + pad, left.y + pad / 2), alpha = fade)
}

/** Le cadenas de la partie fermée : plus personne ne peut jouer. */
private fun DrawScope.lock(
    c: Offset,
    r: Float,
    fade: Float,
) {
    val color = QuartierColors.Ink.copy(alpha = fade)
    drawCircle(QuartierColors.Paper.copy(alpha = fade), r * LOCK_DISC, c)
    drawRoundRect(color, Offset(c.x - r * LOCK_W / 2, c.y - r * LOCK_BODY_UP), Size(r * LOCK_W, r * LOCK_H), CornerRadius(r * LOCK_CORNER))
    drawArc(
        color,
        HALF_TURN,
        HALF_TURN,
        false,
        Offset(c.x - r * SHACKLE, c.y - r * SHACKLE_UP),
        Size(2 * r * SHACKLE, 2 * r * SHACKLE),
        style = Stroke(r * SHACKLE_LINE),
    )
}

/** Le mélange : trois dos qui tournoient au milieu de la table. */
private fun DrawScope.shuffle(
    g: TableGeometry,
    pose: BurstPose,
) {
    val c = g.center.offset
    for (i in 0..2) {
        val angle = (pose.progress * SPIN + i * SHUFFLE_GAP) * if (i % 2 == 0) 1 else -1
        rotate(angle, c) { drawTileBack(c, true, g.unit) }
    }
}

/** Le domino d'un joueur : un soleil de rayons qui s'ouvre. */
private fun DrawScope.rays(
    c: Offset,
    r: Float,
    progress: Float,
    fade: Float,
) {
    for (i in 0 until WIN_RAYS) {
        val a = i * 2 * PI.toFloat() / WIN_RAYS + progress
        val inner = r * RAY_INNER
        drawLine(
            QuartierColors.Sun.copy(alpha = fade),
            Offset(c.x + cos(a) * inner, c.y + sin(a) * inner),
            Offset(c.x + cos(a) * r, c.y + sin(a) * r),
            r * RAY_WIDTH,
        )
    }
}

private const val POP_FROM = 0.5f
private const val POP_SHARE = 0.35f
private const val FADE_FROM = 0.65f
private const val BURST_R = 0.9f
private const val BUBBLE_PAD = 0.4f
private const val RISE = 1.4f
private const val POINTS_ABOVE = 1.2f
private const val LOCK_ABOVE = 1.3f
private const val LOCK_DISC = 1.15f
private const val LOCK_W = 1.1f
private const val LOCK_H = 0.8f
private const val LOCK_BODY_UP = 0.1f
private const val LOCK_CORNER = 0.15f
private const val SHACKLE = 0.36f
private const val SHACKLE_UP = 0.5f
private const val SHACKLE_LINE = 0.16f
private const val HALF_TURN = 180f
private const val SPIN = 180f
private const val SHUFFLE_GAP = 40f
private const val WIN_R = 2.2f
private const val WIN_RAYS = 12
private const val RAY_INNER = 0.55f
private const val RAY_WIDTH = 0.08f
