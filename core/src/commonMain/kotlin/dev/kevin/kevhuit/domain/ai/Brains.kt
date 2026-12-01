package dev.kevin.kevhuit.domain.ai

import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.Rank
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.Suit
import dev.kevin.kevhuit.domain.model.TableState
import dev.kevin.kit.random.Mulberry32

/**
 * Les quatre adversaires. Chacun décide à partir de la seule [SeatView] de sa place, et d'un tirage
 * propre au tour : une même position donne toujours la même décision (parties rejouables).
 */
object Brains {
    fun decide(
        state: TableState,
        opponent: Opponent,
    ): Action {
        val view = SeatView(state)
        val random = view.random()
        return when (opponent) {
            Opponent.AWA -> awa(view, random)
            Opponent.MOUSSA -> moussa(view, random)
            Opponent.FANTA -> Strategist.choose(view, counting = false)
            Opponent.KOFI -> Strategist.choose(view, counting = true)
        }
    }

    /** Hasard pondéré : la couleur plutôt que la valeur, le 8 rarement ; elle pioche parfois sans raison. */
    private fun awa(
        view: SeatView,
        random: Mulberry32,
    ): Action {
        val announce = random.next() < AWA_ANNOUNCE
        val drawn = view.drawn
        if (drawn != null) {
            return if (random.next() < AWA_PLAYS_DRAWN) play(view, drawn, announce, randomSuit(view, random)) else Action.Pass
        }
        if (view.penalty > 0) {
            val two = view.playable.firstOrNull()
            return if (two != null && random.next() < AWA_STACKS) play(view, two, announce, null) else Action.Draw
        }
        if (view.playable.isEmpty() || random.next() < AWA_WHIM) return Action.Draw
        val weights =
            view.playable.map {
                when {
                    view.isWild(it) -> 1.0
                    it.suit == view.suit -> 3.0
                    else -> 2.0
                }
            }
        return play(view, view.playable[weighted(weights, random)], announce, randomSuit(view, random))
    }

    /** Glouton : sa plus grosse carte d'abord, 8 compris. */
    private fun moussa(
        view: SeatView,
        random: Mulberry32,
    ): Action {
        val announce = random.next() < MOUSSA_ANNOUNCE
        val drawn = view.drawn
        if (drawn != null) return play(view, drawn, announce, null)
        val card = view.playable.maxByOrNull { it.rank.points } ?: return Action.Draw
        return play(view, card, announce, null)
    }

    /** Couleur au hasard, pondérée par ce qu'on a en main. */
    private fun randomSuit(
        view: SeatView,
        random: Mulberry32,
    ): Suit {
        val weights = Suit.entries.map { view.count(it) + 1.0 }
        return Suit.entries[weighted(weights, random)]
    }

    /** Index tiré au hasard, proportionnellement aux [weights]. */
    private fun weighted(
        weights: List<Double>,
        random: Mulberry32,
    ): Int {
        var pick = random.next() * weights.sum()
        for (i in weights.indices) {
            pick -= weights[i]
            if (pick < 0) return i
        }
        return weights.lastIndex
    }

    /** Pose [card] : couleur la mieux fournie après un 8 (sauf choix imposé), annonce si demandé. */
    fun play(
        view: SeatView,
        card: Card,
        announce: Boolean,
        suit: Suit?,
    ): Action.Play {
        val chosen = if (view.needsSuit(card)) suit ?: bestSuit(view, view.hand - card) else null
        return Action.Play(card, chosen, announce && view.mustAnnounce)
    }

    /** La couleur dont on a le plus de cartes (8 exclus) ; à égalité, la plus forte en points. */
    fun bestSuit(
        view: SeatView,
        cards: List<Card>,
    ): Suit =
        Suit.entries.maxWith(
            compareBy<Suit>({ view.count(it, cards) }, { s -> cards.filter { it.suit == s }.sumOf { it.rank.points } }),
        )

    /** Carte d'attaque (2 ou valet) avec les règles actives. */
    fun isAttack(
        view: SeatView,
        card: Card,
    ): Boolean = (card.rank == Rank.DEUX && view.has(Rule.DEUX)) || (card.rank == Rank.VALET && view.has(Rule.VALET))

    private const val AWA_ANNOUNCE = 0.5
    private const val AWA_PLAYS_DRAWN = 0.7
    private const val AWA_STACKS = 0.6
    private const val AWA_WHIM = 0.12
    private const val MOUSSA_ANNOUNCE = 0.85
}
