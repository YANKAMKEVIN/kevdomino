package dev.kevin.kevdomino.scene

import dev.kevin.kevdomino.domain.model.MatchState
import dev.kevin.kevdomino.domain.model.TableEvent
import dev.kevin.kevdomino.domain.model.Tile

/** Durées des animations, en millisecondes. Tout à zéro en mode rapide (parcours automatisés). */
data class Timing(
    val playMs: Long = 280,
    val dealMs: Long = 240,
    val dealGapMs: Long = 60,
    val burstMs: Long = 900,
    /** Temps de réflexion affiché d'un voisin avant son coup. */
    val thinkMs: Long = 600,
    val shakeMs: Long = 320,
) {
    companion object {
        val INSTANT = Timing(0, 0, 0, 0, 0, 0)
    }
}

/** Un domino en vol d'un endroit à un autre. */
data class Flight(
    val tile: Tile,
    val from: Spot,
    val to: Spot,
    val start: Long,
    val duration: Long,
    /** Face visible pour celui qui tient le téléphone. */
    val faceUp: Boolean,
)

data class FlightPose(
    val flight: Flight,
    val progress: Float,
)

/** Petits effets de table : bulle au-dessus d'une place, ou éclat au milieu. */
enum class BurstKind { PASS, DOMINO, BLOCKED, POINTS, SHUFFLE }

data class Burst(
    val kind: BurstKind,
    /** Place concernée (-1 : le milieu de la table). */
    val seat: Int,
    val start: Long,
    val duration: Long,
    val amount: Int = 0,
)

data class BurstPose(
    val burst: Burst,
    val progress: Float,
)

enum class CueKind { PLAY, DOUBLE, PASS, DOMINO, BLOCKED, DEAL }

/** Un son à jouer à l'instant [at]. */
data class Cue(
    val at: Long,
    val kind: CueKind,
)

/**
 * La scène animée de la table, en Kotlin pur : elle transforme les événements des règles en une
 * chronologie (dominos qui glissent de la main à leur place dans la chaîne, bulles « Boudé ! »,
 * éclat du domino, cadenas de la partie fermée, distribution d'une manche) que l'écran lit à chaque
 * image. Les coups s'enchaînent sans se chevaucher : chacun commence quand le précédent a fini.
 */
class TableScene(
    private val timing: Timing = Timing(),
) {
    private val flights = ArrayList<Flight>()
    private val bursts = ArrayList<Burst>()
    private var cursor = PAST
    private var shakeAt = PAST
    private var shakeTile: Tile? = null

    /** Instant où toutes les animations lancées seront finies. */
    var settleAt: Long = PAST
        private set

    /** Oublie les animations (reprise, nouvelle partie, passage du téléphone). */
    fun reset() {
        flights.clear()
        bursts.clear()
        cursor = PAST
        settleAt = PAST
        shakeTile = null
    }

    /**
     * Programme les animations d'un coup qui mène de [before] à [after], à l'instant [now] ; le joueur
     * [viewer] voit ses propres dominos face visible. Renvoie les sons, dans l'ordre.
     */
    fun apply(
        before: MatchState,
        after: MatchState,
        events: List<TableEvent>,
        now: Long,
        viewer: Int,
    ): List<Cue> {
        prune(now)
        var t = maxOf(now, cursor)
        val cues = ArrayList<Cue>()
        for (event in events) {
            when (event) {
                is TableEvent.Played -> {
                    val hand = before.round.handOf(event.seat)
                    val mine = event.seat == viewer
                    val index = (if (mine) HandOrder.of(hand) else hand).indexOf(event.tile).coerceAtLeast(0)
                    flights += Flight(event.tile, Spot.Hand(event.seat, index), Spot.Board(event.tile.id), t, timing.playMs, true)
                    cues += Cue(t, if (event.tile.isDouble) CueKind.DOUBLE else CueKind.PLAY)
                    t += timing.playMs
                }
                is TableEvent.Passed -> {
                    bursts += Burst(BurstKind.PASS, event.seat, t, timing.burstMs)
                    cues += Cue(t, CueKind.PASS)
                }
                is TableEvent.Dominoed -> {
                    bursts += Burst(BurstKind.DOMINO, event.seat, t, timing.burstMs)
                    bursts += Burst(BurstKind.POINTS, event.seat, t, timing.burstMs, event.points)
                    cues += Cue(t, CueKind.DOMINO)
                }
                is TableEvent.Blocked -> {
                    bursts += Burst(BurstKind.BLOCKED, -1, t, timing.burstMs, event.points)
                    cues += Cue(t, CueKind.BLOCKED)
                }
                is TableEvent.Dealt -> t = deal(after, viewer, t, cues)
                is TableEvent.MatchWon -> Unit
            }
        }
        cursor = t
        settle(t)
        bursts.forEach { settle(it.start + it.duration) }
        return cues
    }

    /** La distribution : un éclat au milieu, puis ma main arrive domino par domino. */
    private fun deal(
        after: MatchState,
        viewer: Int,
        start: Long,
        cues: MutableList<Cue>,
    ): Long {
        bursts += Burst(BurstKind.SHUFFLE, -1, start, timing.burstMs)
        cues += Cue(start, CueKind.DEAL)
        val hand = HandOrder.of(after.round.handOf(viewer))
        hand.forEachIndexed { i, tile ->
            flights += Flight(tile, Spot.Stock, Spot.Hand(viewer, i), start + i * timing.dealGapMs, timing.dealMs, true)
        }
        return start + (hand.size - 1).coerceAtLeast(0) * timing.dealGapMs + timing.dealMs
    }

    /** Le domino [tile] refusé tremble à l'instant [now]. */
    fun shake(
        tile: Tile?,
        now: Long,
    ) {
        shakeTile = tile
        shakeAt = now
        settle(now + timing.shakeMs)
    }

    /** Tremblement de [tile] (0..1, ou -1 s'il ne tremble pas). */
    fun shaking(
        tile: Tile,
        now: Long,
    ): Float = if (tile == shakeTile && now < shakeAt + timing.shakeMs) ratio(now, shakeAt, timing.shakeMs) else -1f

    private fun settle(at: Long) {
        if (at > settleAt) settleAt = at
    }

    /** Oublie ce qui est fini (la liste reste courte pendant toute la partie). */
    private fun prune(now: Long) {
        flights.removeAll { it.start + it.duration < now }
        bursts.removeAll { it.start + it.duration < now }
    }

    fun animating(now: Long): Boolean = now < settleAt

    /** Instant où le dernier coup programmé aura fini de s'animer. */
    val busyUntil: Long get() = cursor

    fun flying(now: Long): List<FlightPose> =
        flights.filter { now < it.start + it.duration }.map { FlightPose(it, ratio(now, it.start, it.duration)) }

    /** Dominos pas encore arrivés : on ne les dessine pas à leur destination. */
    fun inFlight(now: Long): Set<Tile> = flights.filter { now < it.start + it.duration }.mapTo(HashSet()) { it.tile }

    fun bursts(now: Long): List<BurstPose> =
        bursts.filter { now >= it.start && now < it.start + it.duration }.map { BurstPose(it, ratio(now, it.start, it.duration)) }

    private fun ratio(
        now: Long,
        start: Long,
        duration: Long,
    ): Float = if (duration <= 0) 1f else ((now - start).toFloat() / duration).coerceIn(0f, 1f)

    private companion object {
        const val PAST = Long.MIN_VALUE / 4
    }
}

/** Ordre d'affichage de la main du joueur : par plus petit numéro, puis par plus grand. */
object HandOrder {
    fun of(hand: List<Tile>): List<Tile> = hand.sortedWith(compareBy({ it.low }, { it.high }))
}
