package dev.kevin.kevdomino.domain.model

/**
 * Un domino du jeu double-six : deux moitiés de 0 à 6 points, rangées du plus petit au plus grand
 * ([low] ≤ [high]). Le jeu en compte 28 ; l'[id] (0..27) sert à la sauvegarde et à l'empreinte.
 */
data class Tile(
    val low: Int,
    val high: Int,
) {
    init {
        require(low in 0..MAX && high in low..MAX) { "Domino impossible : $low-$high" }
    }

    /** Points du domino (ce qu'il pèse dans une main en fin de manche). */
    val pips: Int get() = low + high

    val isDouble: Boolean get() = low == high

    val id: Int get() = IDS[low][high]

    /** Le domino porte-t-il ce numéro sur une de ses moitiés ? */
    fun has(value: Int): Boolean = low == value || high == value

    /** L'autre moitié, quand on pose le domino par le côté [value]. */
    fun other(value: Int): Int = if (low == value) high else low

    override fun toString(): String = "$low-$high"

    companion object {
        const val MAX = 6
        const val COUNT = 28
        const val VALUES = MAX + 1

        /** Le jeu complet, dans l'ordre : 0-0, 0-1 … 0-6, 1-1 … 6-6. */
        val ALL: List<Tile> = (0..MAX).flatMap { a -> (a..MAX).map { b -> Tile(a, b) } }

        private val IDS: Array<IntArray> =
            Array(VALUES) { a -> IntArray(VALUES) { b -> if (b < a) -1 else a * VALUES - a * (a - 1) / 2 + (b - a) } }

        fun of(id: Int): Tile = ALL[id]

        /** Le domino a-b, dans n'importe quel ordre. */
        fun of(
            a: Int,
            b: Int,
        ): Tile = Tile(minOf(a, b), maxOf(a, b))
    }
}

/** Les deux bouts de la chaîne posée sur la table. */
enum class End { LEFT, RIGHT }

/** Un domino posé : ses moitiés lues de gauche à droite le long de la chaîne, et qui l'a posé (-1 : la donne). */
data class Placed(
    val tile: Tile,
    val left: Int,
    val right: Int,
    val seat: Int,
)

/**
 * La chaîne de dominos sur la table, de son bout gauche à son bout droit. [origin] est l'indice du
 * premier domino posé : l'écran le garde au centre et fait pousser la chaîne de part et d'autre.
 */
data class Line(
    val tiles: List<Placed> = emptyList(),
    val origin: Int = 0,
) {
    val isEmpty: Boolean get() = tiles.isEmpty()

    val size: Int get() = tiles.size

    /** Numéro ouvert au bout [end] (`null` : la table est vide). */
    fun end(end: End): Int? = if (end == End.LEFT) tiles.firstOrNull()?.left else tiles.lastOrNull()?.right

    /** Les numéros ouverts aux deux bouts (vide si la table est vide). */
    val ends: List<Int> get() = listOfNotNull(end(End.LEFT), end(End.RIGHT))

    /** [tile] peut-il se poser au bout [end] ? Sur une table vide, tout domino se pose. */
    fun fits(
        tile: Tile,
        end: End,
    ): Boolean = end(end)?.let { tile.has(it) } ?: true

    fun fitsAnywhere(tile: Tile): Boolean = isEmpty || End.entries.any { fits(tile, it) }

    /** La chaîne avec [tile] posé au bout [end] par [seat] (le domino doit y aller). */
    fun add(
        tile: Tile,
        end: End,
        seat: Int,
    ): Line {
        if (isEmpty) return Line(listOf(Placed(tile, tile.low, tile.high, seat)), 0)
        val value = requireNotNull(end(end))
        require(tile.has(value)) { "$tile ne va pas sur $value" }
        return if (end == End.LEFT) {
            Line(listOf(Placed(tile, tile.other(value), value, seat)) + tiles, origin + 1)
        } else {
            Line(tiles + Placed(tile, value, tile.other(value), seat), origin)
        }
    }

    /** Combien de dominos posés portent le numéro [value]. */
    fun count(value: Int): Int = tiles.count { it.tile.has(value) }

    fun contains(tile: Tile): Boolean = tiles.any { it.tile == tile }
}
