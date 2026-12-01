package dev.kevin.kevdomino.scene

import dev.kevin.kevdomino.domain.model.Line
import kotlin.math.max
import kotlin.math.min

/** Un endroit de la table d'où un domino part ou où il arrive. */
sealed interface Spot {
    /** Dans la main de [seat], à la position [index]. */
    data class Hand(
        val seat: Int,
        val index: Int,
    ) : Spot

    /** Sa place dans la chaîne. */
    data class Board(
        val tileId: Int,
    ) : Spot

    /** Le tas du milieu, au moment de la distribution. */
    data object Stock : Spot
}

/**
 * Géométrie de la table pour une surface de [width] x [height] pixels, toujours au même endroit :
 * les voisins en rang en haut (dans l'ordre du jeu, de gauche à droite ; à quatre, le partenaire au
 * milieu), la chaîne au centre, la main du joueur [viewer] en bas, dominos debout côte à côte.
 * [minTarget] est la plus petite cible tactile admise (44 dp en pixels).
 */
class TableGeometry(
    val width: Float,
    val height: Float,
    val players: Int,
    val viewer: Int,
    private val minTarget: Float,
) {
    private val margin = width * MARGIN

    /** Écart entre deux dominos de la main. */
    val gap: Float = width * GAP

    /** Largeur d'un domino de la main (debout : deux fois plus haut que large). */
    val handW: Float =
        min((width - 2 * margin - (MAX_HAND - 1) * gap) / MAX_HAND, height * HAND_SHARE).coerceAtLeast(minTarget - gap)
    val handH: Float = handW * 2

    /** Bande des voisins, en haut. */
    val seatsBottom: Float = height * SEATS_SHARE

    /** Diamètre d'un portrait. */
    val avatar: Float = min(seatsBottom * AVATAR_SHARE, width / (max(players - 1, 1) * AVATAR_ROOM))

    /** Haut de la main (les dominos jouables se soulèvent de [lift]). */
    val lift: Float = handH * LIFT
    val handTop: Float = height - margin - handH

    /** La zone où la chaîne se pose. */
    val board: Box = Box(margin, seatsBottom, width - 2 * margin, handTop - lift - seatsBottom - gap)

    /** Côté court d'un domino de la chaîne, avant tout rétrécissement. */
    val unit: Float = min(board.w / ROW_UNITS, board.h / COL_UNITS)

    val center: Pt get() = board.center

    /** Rang (0 = moi, puis dans l'ordre du jeu) d'une place vue depuis [viewer]. */
    fun relative(seat: Int): Int = (seat - viewer).mod(players)

    /** Centre du portrait de la place [seat] (pour moi : au-dessus de ma main). */
    fun seat(seat: Int): Pt {
        val rel = relative(seat)
        if (rel == 0) return Pt(width / 2, handTop - lift)
        val count = players - 1
        val slot = width / count
        return Pt(slot * (rel - 1) + slot / 2, seatsBottom * SEAT_Y)
    }

    /** Emplacement du domino [index] d'une main de [count] dominos, rangés au centre. */
    fun handTile(
        index: Int,
        count: Int,
    ): Box {
        val total = count * handW + (count - 1).coerceAtLeast(0) * gap
        val left = (width - total) / 2
        return Box(left + index * (handW + gap), handTop, handW, handH)
    }

    /** Cible tactile d'un domino de la main : lui et la moitié des écarts voisins, 44 dp au moins. */
    fun handTarget(
        index: Int,
        count: Int,
    ): Box {
        val b = handTile(index, count)
        return Box(b.x - gap / 2, b.y, b.w + gap, b.h).atLeast(minTarget)
    }

    /** La chaîne mise en page dans la zone du milieu. */
    fun drawing(line: Line): LineDrawing = LineLayout.layout(line, board, unit, unit * MIN_SHRINK)

    /** Cible tactile d'un bout de la chaîne : là où irait le prochain domino, 44 dp au moins. */
    fun endTarget(pose: TilePose): Box = pose.box.atLeast(minTarget)

    /** Centre d'un endroit de la table ; [count] est la taille de la main concernée. */
    fun spot(
        spot: Spot,
        count: Int,
        drawing: LineDrawing,
        line: Line,
    ): Pt =
        when (spot) {
            Spot.Stock -> center
            is Spot.Board -> {
                val i = line.tiles.indexOfFirst { it.tile.id == spot.tileId }
                if (i < 0) center else drawing.poses[i].center
            }
            is Spot.Hand ->
                if (relative(spot.seat) == 0) handTile(spot.index.coerceIn(0, max(0, count - 1)), count).center else seat(spot.seat)
        }

    companion object {
        const val MAX_HAND = 7
        private const val MARGIN = 0.03f
        private const val GAP = 0.012f
        private const val HAND_SHARE = 0.075f
        private const val SEATS_SHARE = 0.2f
        private const val AVATAR_SHARE = 0.55f
        private const val AVATAR_ROOM = 1.9f
        private const val SEAT_Y = 0.42f
        private const val LIFT = 0.12f
        private const val ROW_UNITS = 15f
        private const val COL_UNITS = 8f
        private const val MIN_SHRINK = 0.45f

        fun lerp(
            a: Pt,
            b: Pt,
            t: Float,
        ): Pt = Pt(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

        fun easeOut(t: Float): Float = 1f - (1f - t) * (1f - t)
    }
}
