package dev.kevin.kevdomino.domain.campaign

import dev.kevin.kevdomino.domain.model.Format
import dev.kevin.kevdomino.domain.model.MatchConfig
import dev.kevin.kevdomino.domain.model.Opponent
import dev.kevin.kevdomino.domain.model.Seat

/** Ce que chaque étape ajoute, annoncé à l'avance sur l'accueil. */
enum class Feature {
    /** Bouder quand rien ne va, et la partie fermée. */
    BOUDE,

    /** Compter les points : parties en 50. */
    POINTS,

    /** La vraie partie : 100 points. */
    HUNDRED,

    /** La table à quatre, par équipes. */
    TEAMS,

    /** Le grand tournoi : à quatre en 100, contre Mami Adjoa. */
    TOURNAMENT,
}

/** Un défi de la campagne : sa partie et sa leçon éventuelle. */
data class Challenge(
    val number: Int,
    val config: MatchConfig,
    val tutorial: Tutorial?,
)

/**
 * La campagne : 60 défis en 6 étapes de 10. Chaque étape apporte une chose nouvelle (bouder, compter
 * les points, la partie en 100, la table à quatre, le grand tournoi), apprise par une manche arrangée,
 * puis des voisins plus forts. Les graines sont choisies par `outils/ChoisirGraines` et vérifiées par
 * les tests : chaque défi se gagne. Après le défi 60, la campagne continue sans fin.
 */
object Campaign {
    const val LEVELS = 60
    const val STAGE = 10
    const val STAGES = LEVELS / STAGE

    fun challenge(number: Int): Challenge {
        require(number >= 1) { "Les défis commencent à 1" }
        val tutorial = Tutorials.BY_NUMBER[number]
        if (tutorial != null) {
            val config = MatchConfig(seats(tutorial.opponents), tutorial.target, number.toLong(), tutorial.rig)
            return Challenge(number, config, tutorial)
        }
        val build = { seed: Long -> configFor(number, seed) }
        val seed = if (number <= LEVELS) SEEDS[number - 1] else Verifier.firstWinnable(ENDLESS_SEED + number * SEED_STRIDE, build = build)
        return Challenge(number, build(seed), null)
    }

    /** La partie du défi [number] avec la graine [seed]. */
    fun configFor(
        number: Int,
        seed: Long,
    ): MatchConfig = MatchConfig(seats(opponents(number)), target(number), seed)

    fun seats(opponents: List<Opponent>): List<Seat> = listOf(Seat.Human()) + opponents.map { Seat.Bot(it) }

    /** Étape (0..5) du défi ; au-delà de la campagne, la dernière. */
    fun stage(number: Int): Int = ((number - 1) / STAGE).coerceIn(0, STAGES - 1)

    fun step(number: Int): Int = if (number > LEVELS) STAGE - 1 else (number - 1) % STAGE

    /** Défis corsés : le 5e et le 10e de chaque étape (et tous ceux d'après la campagne). */
    fun isHard(number: Int): Boolean = number > LEVELS || (number > STAGE / 2 && number % (STAGE / 2) == 0)

    /** Duel pour les quatre premières étapes, puis la table à quatre. */
    fun format(number: Int): Format = if (stage(number) >= TEAMS_STAGE) Format.TEAMS else Format.DUEL

    /** Score visé : une manche, puis 50, puis 100 (et de nouveau 50, puis 100, à quatre). */
    fun target(number: Int): Int = TARGETS[stage(number)]

    /** Défi où [feature] apparaît. */
    fun introducedAt(feature: Feature): Int = STAGE * (feature.ordinal + 1) + 1

    /** Nouveauté qui apparaît exactement à ce défi. */
    fun newFeatureAt(number: Int): Feature? = Feature.entries.firstOrNull { introducedAt(it) == number }

    /** Prochaine nouveauté après le défi [number], annoncée à l'avance. */
    fun upcoming(number: Int): Feature? = Feature.entries.firstOrNull { introducedAt(it) > number }

    /** Défis qu'il reste à gagner avant le prochain coffre, une fois [won] défis gagnés (1..10). */
    fun toNextChest(won: Int): Int = STAGE - won % STAGE

    /** Coffres ouverts après [won] défis gagnés. */
    fun chests(won: Int): Int = (won / STAGE).coerceAtMost(STAGES)

    /** Les voisins du défi (places 1, 2 et 3 à quatre : le partenaire est en face, place 2). */
    fun opponents(number: Int): List<Opponent> {
        val table = LINEUPS[stage(number)]
        return when (step(number)) {
            4 -> table[1]
            9 -> table[3]
            in 5..8 -> table[2]
            else -> table[0]
        }
    }

    private const val TEAMS_STAGE = 4
    private const val ENDLESS_SEED = 7_000_000L
    private const val SEED_STRIDE = 64L
    private val TARGETS = listOf(0, 0, 50, 100, 50, 100)

    private val S = Opponent.SEKOU
    private val B = Opponent.BINTOU
    private val A = Opponent.ABLAYE
    private val D = Opponent.ADJOA

    /** Par étape : début, 5e défi (corsé), suite, 10e défi (corsé). */
    private val LINEUPS: List<List<List<Opponent>>> =
        listOf(
            listOf(listOf(S), listOf(S), listOf(S), listOf(B)),
            listOf(listOf(S), listOf(B), listOf(B), listOf(A)),
            listOf(listOf(B), listOf(A), listOf(B), listOf(A)),
            listOf(listOf(A), listOf(D), listOf(A), listOf(D)),
            listOf(listOf(S, A, B), listOf(B, A, A), listOf(S, D, B), listOf(A, D, A)),
            listOf(listOf(B, D, A), listOf(A, D, D), listOf(A, A, D), listOf(D, A, D)),
        )

    /** Graines retenues par `outils/ChoisirGraines` (une par défi ; celles des manches arrangées ne servent pas). */
    private val SEEDS: LongArray =
        longArrayOf(
            0,
            0,
            3000,
            4000,
            5004,
            6005,
            7001,
            8000,
            9001,
            10006,
            0,
            12003,
            13000,
            14001,
            15010,
            16001,
            17000,
            18005,
            19001,
            20006,
            0,
            22001,
            23000,
            24000,
            25000,
            26001,
            27002,
            28005,
            29003,
            30004,
            0,
            32002,
            33002,
            34004,
            35001,
            36002,
            37000,
            38000,
            39000,
            40004,
            0,
            42000,
            43001,
            44000,
            45001,
            46000,
            47002,
            48000,
            49004,
            50000,
            0,
            52001,
            53000,
            54001,
            55015,
            56013,
            57004,
            58002,
            59000,
            60001,
        )
}
