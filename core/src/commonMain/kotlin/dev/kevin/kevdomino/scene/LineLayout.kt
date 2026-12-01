package dev.kevin.kevdomino.scene

import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.Line
import dev.kevin.kevdomino.domain.model.Placed
import kotlin.math.max

data class Pt(
    val x: Float,
    val y: Float,
) {
    operator fun plus(o: Pt) = Pt(x + o.x, y + o.y)

    operator fun minus(o: Pt) = Pt(x - o.x, y - o.y)

    operator fun times(k: Float) = Pt(x * k, y * k)
}

/** Rectangle à l'écran : coin haut-gauche et taille. */
data class Box(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
) {
    val center: Pt get() = Pt(x + w / 2, y + h / 2)
    val right: Float get() = x + w
    val bottom: Float get() = y + h

    fun overlaps(
        o: Box,
        slack: Float = 0.5f,
    ): Boolean = x + slack < o.right && o.x + slack < right && y + slack < o.bottom && o.y + slack < bottom

    /** La même boîte, agrandie autour de son centre jusqu'à [min] dans chaque dimension. */
    fun atLeast(min: Float): Box {
        val nw = max(w, min)
        val nh = max(h, min)
        return Box(x - (nw - w) / 2, y - (nh - h) / 2, nw, nh)
    }
}

/**
 * Un domino posé à l'écran : son centre, son sens (couché ou debout) et les numéros de ses deux
 * moitiés, [first] à gauche (ou en haut) et [second] à droite (ou en bas).
 */
data class TilePose(
    val center: Pt,
    val horizontal: Boolean,
    val first: Int,
    val second: Int,
    /** Côté court du domino, en pixels. */
    val unit: Float,
) {
    val box: Box
        get() {
            val w = if (horizontal) 2 * unit else unit
            val h = if (horizontal) unit else 2 * unit
            return Box(center.x - w / 2, center.y - h / 2, w, h)
        }
}

/** La chaîne dessinée : chaque domino à sa place, et où irait le prochain à chaque bout. */
data class LineDrawing(
    val poses: List<TilePose>,
    val unit: Float,
    val left: TilePose,
    val right: TilePose,
) {
    fun next(end: End): TilePose = if (end == End.LEFT) left else right
}

/**
 * Mise en page de la chaîne, en serpentin : le premier domino posé reste au centre de la table, le bras
 * droit file vers la droite puis tourne vers le bas et repart à gauche, le bras gauche fait de même
 * vers le haut. Les doubles se posent en travers. Si la chaîne déborde, tout rétrécit (jamais en
 * dessous de [minUnit]) : la table ne bouge pas, les dominos se serrent.
 */
object LineLayout {
    private val RIGHT = Pt(1f, 0f)
    private val LEFT = Pt(-1f, 0f)
    private val DOWN = Pt(0f, 1f)
    private val UP = Pt(0f, -1f)

    fun layout(
        line: Line,
        area: Box,
        unit: Float,
        minUnit: Float,
    ): LineDrawing {
        var u = unit
        while (true) {
            val drawing = tryLayout(line, area, u)
            val fits = (drawing.poses + drawing.left + drawing.right).all { inside(it.box, area) }
            if (fits || u * SHRINK < minUnit) return drawing
            u *= SHRINK
        }
    }

    private fun inside(
        b: Box,
        area: Box,
    ): Boolean = b.x >= area.x - EPS && b.y >= area.y - EPS && b.right <= area.right + EPS && b.bottom <= area.bottom + EPS

    /** La chaîne mise en page avec un domino de côté court [u]. */
    fun tryLayout(
        line: Line,
        area: Box,
        u: Float,
    ): LineDrawing {
        val c = area.center
        val margin = u * MARGIN
        val minX = area.x + margin
        val maxX = area.right - margin
        if (line.isEmpty) {
            val first = TilePose(c, true, 0, 0, u)
            return LineDrawing(emptyList(), u, first, first)
        }
        val origin = line.tiles[line.origin]
        val originPose = TilePose(c, !origin.tile.isDouble, origin.left, origin.right, u)
        val half = if (origin.tile.isDouble) u / 2 else u
        val acrossOrigin = if (origin.tile.isDouble) 2 * u else u
        val right = Arm(c + RIGHT * half, RIGHT, DOWN, acrossOrigin, u, minX, maxX)
        val left = Arm(c + LEFT * half, LEFT, UP, acrossOrigin, u, minX, maxX)
        val rightPoses = line.tiles.drop(line.origin + 1).map { right.place(it, true) }
        val leftPoses =
            line.tiles
                .take(line.origin)
                .reversed()
                .map { left.place(it, false) }
        return LineDrawing(leftPoses.reversed() + originPose + rightPoses, u, left.peek(), right.peek())
    }

    /** Un bras de la chaîne qui pousse depuis le centre : il avance, tourne au bord, repart. */
    private class Arm(
        var cursor: Pt,
        var dir: Pt,
        val turn: Pt,
        var across: Float,
        val u: Float,
        val minX: Float,
        val maxX: Float,
    ) {
        private var travel = 0f
        private var lastHorizontal = dir

        /** Pose [placed] au bout du bras ; [rightArm] dit dans quel sens se lisent ses numéros. */
        fun place(
            placed: Placed,
            rightArm: Boolean,
        ): TilePose {
            val inner = if (rightArm) placed.left else placed.right
            val outer = if (rightArm) placed.right else placed.left
            val double = placed.tile.isDouble
            val along = if (double) u else 2 * u
            maybeTurn(along)
            val center = cursor + dir * (along / 2)
            cursor += dir * along
            travel += along
            across = if (double) 2 * u else u
            val horizontal = (dir.y == 0f) != double
            val forward = dir.x > 0 || dir.y > 0
            return TilePose(center, horizontal, if (forward) inner else outer, if (forward) outer else inner, u)
        }

        /** Où irait le prochain domino (un domino simple). */
        fun peek(): TilePose {
            val save = State(cursor, dir, across, travel, lastHorizontal)
            maybeTurn(2 * u)
            val pose = TilePose(cursor + dir * u, dir.y == 0f, 0, 0, u)
            cursor = save.cursor
            dir = save.dir
            across = save.across
            travel = save.travel
            lastHorizontal = save.lastHorizontal
            return pose
        }

        private fun maybeTurn(along: Float) {
            val horizontal = dir.y == 0f
            val tip = cursor.x + dir.x * along
            val turnNow =
                if (horizontal) tip > maxX || tip < minX else travel >= 2 * u
            if (!turnNow) return
            val next = if (horizontal) turn else Pt(-lastHorizontal.x, 0f)
            cursor = cursor - dir * (u / 2) + next * (across / 2)
            if (horizontal) lastHorizontal = dir
            dir = next
            travel = 0f
        }

        private class State(
            val cursor: Pt,
            val dir: Pt,
            val across: Float,
            val travel: Float,
            val lastHorizontal: Pt,
        )
    }

    /** Les dominos d'une mise en page se chevauchent-ils ? (Contrôle des tests.) */
    fun overlapping(poses: List<TilePose>): Boolean {
        for (i in poses.indices) {
            for (j in i + 1 until poses.size) {
                if (poses[i].box.overlaps(poses[j].box)) return true
            }
        }
        return false
    }

    /** La plus petite boîte qui contient toute la chaîne. */
    fun bounds(poses: List<TilePose>): Box {
        val boxes = poses.map { it.box }
        val x = boxes.minOf { it.x }
        val y = boxes.minOf { it.y }
        return Box(x, y, boxes.maxOf { it.right } - x, boxes.maxOf { it.bottom } - y)
    }

    private const val SHRINK = 0.9f
    private const val MARGIN = 0.25f
    private const val EPS = 0.5f
}
