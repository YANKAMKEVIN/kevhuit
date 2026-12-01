package dev.kevin.kevhuit.domain.campaign

import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.Seat
import dev.kevin.kevhuit.domain.model.TableConfig
import dev.kevin.kevhuit.domain.model.TableSetup

/** La partie libre : la table que le joueur a réglée, et les dos de cartes gagnés dans les coffres. */
object FreeTable {
    /** La donne d'une partie libre : le joueur en bas, son partenaire de canapé ensuite, puis les adversaires. */
    fun config(
        setup: TableSetup,
        seed: Long,
    ): TableConfig {
        val humans = if (setup.duo) listOf(Seat.Human(0), Seat.Human(1)) else listOf(Seat.Human(0))
        return TableConfig(humans + setup.opponents.map { Seat.Bot(it) }, setup.rules, setup.handSize, seed)
    }

    /** Le réglage, rendu valide : 2 à 4 joueurs, adversaires distincts, taille de main bornée. */
    fun normalize(setup: TableSetup): TableSetup {
        val max = Campaign.MAX_OPPONENTS - if (setup.duo) 1 else 0
        var opponents =
            setup.opponents
                .distinct()
                .sortedBy { it.ordinal }
                .take(max)
        if (!setup.duo && opponents.isEmpty()) opponents = listOf(Opponent.AWA)
        return setup.copy(opponents = opponents, handSize = setup.handSize.coerceIn(TableSetup.MIN_HAND, TableSetup.MAX_HAND))
    }

    /** Ajoute ou retire [opponent] de la table, en restant dans les limites. */
    fun toggle(
        setup: TableSetup,
        opponent: Opponent,
    ): TableSetup {
        val next = if (opponent in setup.opponents) setup.opponents - opponent else setup.opponents + opponent
        val max = Campaign.MAX_OPPONENTS - if (setup.duo) 1 else 0
        if (next.size > max || (!setup.duo && next.isEmpty())) return setup
        return normalize(setup.copy(opponents = next))
    }

    /** Graine d'une nouvelle donne, tirée de l'horloge : affichée, elle permet de rejouer la même. */
    fun freshSeed(nowMillis: Long): Long = (nowMillis % SEED_RANGE).let { if (it < 0) -it else it }

    /** Dos de cartes : un de départ, puis un par coffre. */
    const val BACKS = Campaign.STAGES + 1

    /** Dos de cartes disponibles après [won] défis gagnés. */
    fun backsOpen(won: Int): Int = 1 + Campaign.chests(won)

    private const val SEED_RANGE = 1_000_000_000L
}
