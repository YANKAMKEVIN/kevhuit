package dev.kevin.kevhuit.outils

import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.campaign.Verifier
import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.RuleSet
import dev.kevin.kevhuit.domain.model.TableConfig
import kotlin.test.Test

/**
 * Outil de conception : mesure la force des adversaires (taux de victoire de chaque façon de jouer,
 * en tête-à-tête et à quatre, sur 400 donnes). À lancer avec `KEV_ETALON=1`.
 */
class Etalonner {
    @Test
    fun `mesure la force des adversaires`() {
        if (System.getenv("KEV_ETALON") == null) return
        val styles: List<Opponent?> = Opponent.entries + null
        for (opponents in listOf(listOf(Opponent.AWA), listOf(Opponent.KOFI), listOf(Opponent.MOUSSA, Opponent.FANTA, Opponent.KOFI))) {
            for (style in styles) {
                val wins =
                    (1..DEALS).count { seed ->
                        Verifier.humanWins(TableConfig(Campaign.seats(opponents), RuleSet.ALL, 7, seed.toLong()), style)
                    }
                println("contre $opponents, joué comme ${style ?: "le conseiller"} : ${wins * 100 / DEALS} %")
            }
        }
    }

    private companion object {
        const val DEALS = 400
    }
}
