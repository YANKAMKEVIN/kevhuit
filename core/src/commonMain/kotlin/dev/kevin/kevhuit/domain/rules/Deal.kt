package dev.kevin.kevhuit.domain.rules

import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.Rank
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.RuleSet
import dev.kevin.kevhuit.domain.model.TableConfig
import dev.kevin.kevhuit.domain.model.TableState
import dev.kevin.kit.random.Mulberry32
import dev.kevin.kit.save.fnv1a

/**
 * La donne, reproductible et vérifiable : le paquet est mélangé par Fisher-Yates avec Mulberry32 et la
 * graine de la donne ; chaque mélange de la défausse a sa propre graine, dérivée de la première.
 * L'empreinte (FNV-1a de l'ordre du paquet) permet de vérifier après coup que rien n'a été arrangé.
 */
object Deal {
    /** Le paquet mélangé avec [seed]. */
    fun shuffled(
        cards: List<Card>,
        seed: Long,
    ): List<Card> {
        val random = Mulberry32(seed)
        val out = cards.toMutableList()
        for (i in out.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = out[i]
            out[i] = out[j]
            out[j] = tmp
        }
        return out
    }

    /** Ordre du paquet avant la distribution (cartes imposées d'abord, pour une donne arrangée). */
    fun deck(config: TableConfig): List<Card> {
        val rig = config.rig ?: return shuffled(Card.ALL, config.seed)
        val fixed = (rig.hands.flatten() + rig.top + rig.pile).toSet()
        return shuffled(Card.ALL.filterNot { it in fixed }, config.seed)
    }

    /** Empreinte de la donne : huit chiffres hexadécimaux, les mêmes pour la même graine. */
    fun fingerprint(config: TableConfig): String = fnv1a(deck(config).joinToString(",") { it.id.toString() }).uppercase()

    /** Graine du mélange numéro [round] (1, 2…) de la défausse. */
    fun reshuffleSeed(
        seed: Long,
        round: Int,
    ): Long = seed * RESHUFFLE_MULT + round

    /**
     * Distribue : chaque place reçoit sa main (une carte à la fois, en tournant), puis on retourne la
     * première carte. Une carte spéciale (selon les règles actives) ne peut pas ouvrir : elle repart
     * sous la pioche et on retourne la suivante.
     */
    fun initial(config: TableConfig): TableState {
        require(config.players in 2..MAX_PLAYERS) { "De 2 à 4 joueurs" }
        val deck = ArrayDeque(deck(config))
        val rig = config.rig
        val hands = List(config.players) { seat -> rig?.hands?.getOrNull(seat)?.toMutableList() ?: mutableListOf() }
        val rigged = List(config.players) { seat -> rig?.hands?.getOrNull(seat)?.isNotEmpty() == true }
        repeat(config.handSize) {
            for (seat in 0 until config.players) {
                if (!rigged[seat]) hands[seat] += deck.removeFirst()
            }
        }
        val top: Card
        val pile: List<Card>
        if (rig != null) {
            top = rig.top
            pile = rig.pile + deck
        } else {
            var guard = deck.size
            while (isSpecial(deck.first(), config.rules) && guard-- > 0) deck.addLast(deck.removeFirst())
            top = deck.removeFirst()
            pile = deck.toList()
        }
        return TableState(config, hands, pile, listOf(top), top.suit, turn = 0)
    }

    /** Carte qui déclenche un effet avec ces règles. */
    fun isSpecial(
        card: Card,
        rules: RuleSet,
    ): Boolean =
        when (card.rank) {
            Rank.HUIT -> Rule.HUIT in rules
            Rank.DEUX -> Rule.DEUX in rules
            Rank.VALET -> Rule.VALET in rules
            Rank.AS -> Rule.AS in rules
            else -> false
        }

    const val MAX_PLAYERS = 4
    private const val RESHUFFLE_MULT = 1_000_003L
}
