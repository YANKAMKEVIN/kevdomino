package dev.kevin.kevdomino.domain.campaign

import dev.kevin.kevdomino.domain.model.Format
import dev.kevin.kevdomino.domain.model.MatchConfig
import dev.kevin.kevdomino.domain.model.Opponent
import dev.kevin.kevdomino.domain.model.Seat
import dev.kevin.kevdomino.domain.model.TableSetup

/** La partie libre : la table que le joueur a réglée, et les nappes gagnées dans les coffres. */
object FreeTable {
    /**
     * La partie d'une table libre. Duel : le joueur contre un voisin (ou contre le joueur 2). À quatre :
     * le joueur en bas, son partenaire en face (un voisin, ou le joueur 2), deux voisins de part et d'autre.
     */
    fun config(
        setup: TableSetup,
        seed: Long,
    ): MatchConfig {
        val s = normalize(setup)
        val bots = s.opponents.map { Seat.Bot(it) }
        val seats: List<Seat> =
            when {
                s.format == Format.DUEL && s.duo -> listOf(Seat.Human(0), Seat.Human(1))
                s.format == Format.DUEL -> listOf(Seat.Human(0), bots[0])
                s.duo -> listOf(Seat.Human(0), bots[0], Seat.Human(1), bots[1])
                else -> listOf(Seat.Human(0), bots[0], Seat.Bot(s.partner), bots[1])
            }
        return MatchConfig(seats, s.target, seed)
    }

    /** Le réglage, rendu valide : le bon nombre d'adversaires, distincts, et un score visé connu. */
    fun normalize(setup: TableSetup): TableSetup {
        val need = setup.seatsForOpponents
        val taken = if (setup.format == Format.TEAMS && !setup.duo) setOf(setup.partner) else emptySet()
        val chosen =
            setup.opponents
                .distinct()
                .filterNot { it in taken }
                .take(need)
        val fill = Opponent.entries.filterNot { it in chosen || it in taken }
        val opponents = (chosen + fill).take(need).sortedBy { it.ordinal }
        val target = setup.target.takeIf { it in TableSetup.TARGETS } ?: TableSetup.DEFAULT_TARGET
        return setup.copy(opponents = opponents, target = target)
    }

    /** Choisit [opponent] comme adversaire : en duel il remplace l'autre ; à quatre, il prend la place du plus ancien choix. */
    fun toggle(
        setup: TableSetup,
        opponent: Opponent,
    ): TableSetup {
        val need = setup.seatsForOpponents
        if (need == 0 || opponent in setup.opponents) return normalize(setup)
        val next = (setup.opponents + opponent).takeLast(need)
        val partner = if (opponent == setup.partner) (Opponent.entries - next.toSet()).last() else setup.partner
        return normalize(setup.copy(opponents = next, partner = partner))
    }

    /** Choisit le partenaire (à quatre, seul) ; s'il était adversaire, un autre voisin prend sa place. */
    fun partner(
        setup: TableSetup,
        partner: Opponent,
    ): TableSetup = normalize(setup.copy(partner = partner, opponents = setup.opponents - partner))

    /** Passe du duel à la table à quatre, ou l'inverse. */
    fun format(
        setup: TableSetup,
        format: Format,
    ): TableSetup = normalize(setup.copy(format = format))

    /** Graine d'une nouvelle partie, tirée de l'horloge : affichée, elle permet de rejouer la même. */
    fun freshSeed(nowMillis: Long): Long = (nowMillis % SEED_RANGE).let { if (it < 0) -it else it }

    /** Nappes : une de départ, puis une par coffre. */
    const val CLOTHS = Campaign.STAGES + 1

    /** Nappes disponibles après [won] défis gagnés. */
    fun clothsOpen(won: Int): Int = 1 + Campaign.chests(won)

    private const val SEED_RANGE = 1_000_000_000L
}
