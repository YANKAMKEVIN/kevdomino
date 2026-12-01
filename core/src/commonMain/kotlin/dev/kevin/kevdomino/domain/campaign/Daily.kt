package dev.kevin.kevdomino.domain.campaign

import dev.kevin.kevdomino.domain.model.MatchConfig
import dev.kevin.kevdomino.domain.model.Opponent

/**
 * Le défi du jour : une partie par jour, la même pour tout le monde (la graine vient du jour), à
 * quatre en 50 points, avec Tonton Ablaye en partenaire contre Bintou et Mami Adjoa. La graine retenue
 * est la première du jour dont la partie se gagne.
 */
object Daily {
    /** Places 1, 2 (le partenaire) et 3. */
    val OPPONENTS = listOf(Opponent.BINTOU, Opponent.ABLAYE, Opponent.ADJOA)
    const val TARGET = 50

    fun config(day: Long): MatchConfig {
        val build = { seed: Long -> MatchConfig(Campaign.seats(OPPONENTS), TARGET, seed) }
        return build(Verifier.firstWinnable(DAY_SEED + day * DAY_STRIDE, build = build))
    }

    /** Série après une victoire le jour [day], sachant la dernière victoire [lastDay] et la série [streak]. */
    fun nextStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int =
        when (day) {
            lastDay -> streak
            lastDay + 1 -> streak + 1
            else -> 1
        }

    /** Série encore vivante le jour [day] (elle tombe si un jour entier a été sauté). */
    fun liveStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int = if (day - lastDay <= 1) streak else 0

    private const val DAY_SEED = 500_000L
    private const val DAY_STRIDE = 64L
}
