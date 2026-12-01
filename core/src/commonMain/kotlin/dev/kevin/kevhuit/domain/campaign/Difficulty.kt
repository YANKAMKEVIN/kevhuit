package dev.kevin.kevhuit.domain.campaign

import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.TableConfig

/**
 * Difficulté d'une donne : combien de façons de jouer la gagnent, parmi quatre (le conseiller, puis
 * en imitant Fanta, Moussa et Awa). Une donne facile se gagne de presque toutes les façons ; une donne
 * corsée ne se gagne qu'en jouant bien.
 */
object Difficulty {
    private val STYLES: List<Opponent?> = listOf(null, Opponent.FANTA, Opponent.MOUSSA, Opponent.AWA)

    fun winners(config: TableConfig): Int = STYLES.count { Verifier.humanWins(config, it) }

    /** La graine [seed] donne-t-elle au défi [number] la difficulté voulue (et se gagne-t-elle) ? */
    fun fits(
        number: Int,
        seed: Long,
    ): Boolean {
        val config = Campaign.configFor(number, seed)
        if (!Verifier.humanWins(config)) return false
        val wins = winners(config)
        return when {
            Campaign.isHard(number) -> wins <= 2
            Campaign.step(number) <= EARLY_STEP -> wins >= EASY
            else -> wins in 2..EASY
        }
    }

    private const val EARLY_STEP = 3
    private const val EASY = 3
}
