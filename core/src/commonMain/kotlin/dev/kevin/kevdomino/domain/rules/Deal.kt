package dev.kevin.kevdomino.domain.rules

import dev.kevin.kevdomino.domain.model.End
import dev.kevin.kevdomino.domain.model.Line
import dev.kevin.kevdomino.domain.model.MatchConfig
import dev.kevin.kevdomino.domain.model.MatchState
import dev.kevin.kevdomino.domain.model.Placed
import dev.kevin.kevdomino.domain.model.RoundState
import dev.kevin.kevdomino.domain.model.Tile
import dev.kevin.kit.random.Mulberry32
import dev.kevin.kit.save.fnv1a

/**
 * La distribution, reproductible et vérifiable : les 28 dominos sont mélangés par Fisher-Yates avec
 * Mulberry32 ; chaque manche a sa propre graine, dérivée de celle de la partie. L'empreinte (FNV-1a de
 * l'ordre des dominos de la première manche) permet de vérifier après coup que rien n'a été arrangé.
 */
object Deal {
    fun shuffled(
        tiles: List<Tile>,
        seed: Long,
    ): List<Tile> {
        val random = Mulberry32(seed)
        val out = tiles.toMutableList()
        for (i in out.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = out[i]
            out[i] = out[j]
            out[j] = tmp
        }
        return out
    }

    /** Graine de la manche [round] (0, 1, 2…) d'une partie de graine [seed]. */
    fun roundSeed(
        seed: Long,
        round: Int,
    ): Long = if (round == 0) seed else seed * ROUND_MULT + round

    /** Ordre des dominos de la manche [round] avant la distribution (sans les dominos imposés d'une manche arrangée). */
    fun deck(
        config: MatchConfig,
        round: Int,
    ): List<Tile> {
        val rig = config.rig.takeIf { round == 0 }
        val fixed = rig?.let { (it.hands.flatten() + it.line).toSet() } ?: emptySet()
        return shuffled(Tile.ALL.filterNot { it in fixed }, roundSeed(config.seed, round))
    }

    /** Empreinte de la partie : huit chiffres hexadécimaux, les mêmes pour la même graine. */
    fun fingerprint(config: MatchConfig): String = fnv1a(deck(config, 0).joinToString(",") { it.id.toString() }).uppercase()

    /** La partie au début : première manche distribuée, scores à zéro. */
    fun initial(config: MatchConfig): MatchState {
        require(config.players == 2 || config.players == 4) { "Deux joueurs, ou quatre par équipes" }
        return MatchState(config, round(config, 0, null))
    }

    /**
     * Distribue la manche [round] : sept dominos à chacun, un à la fois en tournant ; en duel, les
     * quatorze autres dorment. La première manche s'ouvre avec le plus gros double (sinon le domino le
     * plus lourd) ; les suivantes, c'est [starter] (le gagnant de la manche d'avant) qui ouvre comme il veut.
     */
    fun round(
        config: MatchConfig,
        round: Int,
        starter: Int?,
    ): RoundState {
        val deck = ArrayDeque(deck(config, round))
        val rig = config.rig.takeIf { round == 0 }
        val hands = List(config.players) { seat -> rig?.hands?.getOrNull(seat)?.toMutableList() ?: mutableListOf() }
        val rigged = List(config.players) { seat -> rig?.hands?.getOrNull(seat)?.isNotEmpty() == true }
        repeat(MatchConfig.HAND) {
            for (seat in 0 until config.players) {
                if (!rigged[seat] && deck.isNotEmpty()) hands[seat] += deck.removeFirst()
            }
        }
        if (rig != null) {
            return RoundState(config, round, hands, deck.toList(), chain(rig.line), rig.starter)
        }
        if (starter != null) return RoundState(config, round, hands, deck.toList(), Line(), starter)
        val opener = opener(hands)
        val first = hands.indexOfFirst { opener in it }
        return RoundState(config, round, hands, deck.toList(), Line(), first, opener = opener)
    }

    /**
     * La chaîne déjà posée d'une manche arrangée, de gauche à droite : le premier domino est tourné
     * pour toucher le deuxième, chacun des suivants s'ajoute à droite.
     */
    fun chain(tiles: List<Tile>): Line {
        val first = tiles.firstOrNull() ?: return Line()
        val second = tiles.getOrNull(1)
        val flip = second != null && !first.isDouble && second.has(first.low) && !second.has(first.high)
        var line = Line(listOf(Placed(first, if (flip) first.high else first.low, if (flip) first.low else first.high, -1)))
        tiles.drop(1).forEach { line = line.add(it, End.RIGHT, -1) }
        return line
    }

    /** Le domino qui ouvre la première manche : le plus gros double distribué, sinon le plus lourd. */
    fun opener(hands: List<List<Tile>>): Tile {
        val dealt = hands.flatten()
        return dealt.filter { it.isDouble }.maxByOrNull { it.high }
            ?: dealt.maxWith(compareBy({ it.pips }, { it.high }))
    }

    private const val ROUND_MULT = 1_000_003L
}
