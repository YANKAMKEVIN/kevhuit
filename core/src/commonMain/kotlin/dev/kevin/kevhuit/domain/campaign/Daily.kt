package dev.kevin.kevhuit.domain.campaign

import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.RuleSet
import dev.kevin.kevhuit.domain.model.TableConfig

/**
 * Le défi du jour : une donne par jour, la même pour tout le monde (la graine vient du jour), toutes
 * les règles, trois adversaires. La graine retenue est la première du jour dont la donne se gagne.
 */
object Daily {
    val OPPONENTS = listOf(Opponent.MOUSSA, Opponent.FANTA, Opponent.KOFI)
    const val HAND = 7

    fun config(day: Long): TableConfig {
        val build = { seed: Long -> TableConfig(Campaign.seats(OPPONENTS), RuleSet.ALL, HAND, seed) }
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
