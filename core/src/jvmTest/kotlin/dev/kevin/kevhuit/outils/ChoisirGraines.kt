package dev.kevin.kevhuit.outils

import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.campaign.Difficulty
import dev.kevin.kevhuit.domain.campaign.Tutorials
import kotlin.test.Test

/**
 * Outil de conception : choisit la graine de chaque défi de la campagne pour suivre la courbe de
 * difficulté (combien de façons de jouer gagnent cette donne). À lancer avec `KEV_GRAINES=1`, puis
 * recopier la table dans `Campaign.SEEDS`.
 */
class ChoisirGraines {
    @Test
    fun `choisit les graines de la campagne`() {
        if (System.getenv("KEV_GRAINES") == null) return
        val seeds = LongArray(Campaign.LEVELS)
        for (number in 1..Campaign.LEVELS) {
            if (number in Tutorials.BY_NUMBER) continue
            val base = number * SEED_SPAN
            val chosen = (base until base + SEED_SPAN).firstOrNull { Difficulty.fits(number, it) }
            checkNotNull(chosen) { "Aucune graine pour le défi $number" }
            seeds[number - 1] = chosen
            println("défi $number : graine $chosen, ${Difficulty.winners(Campaign.configFor(number, chosen))} façons de gagner")
        }
        println(seeds.joinToString(",\n", "longArrayOf(\n", "\n)") { "    $it" })
    }

    private companion object {
        const val SEED_SPAN = 1_000L
    }
}
