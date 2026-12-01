package dev.kevin.kevhuit.domain.ai

import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.Rank
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.Suit
import dev.kevin.kevhuit.domain.model.TableState
import dev.kevin.kevhuit.domain.rules.Rules
import dev.kevin.kit.random.Mulberry32

/**
 * Ce qu'un joueur assis à la place du tour a le droit de savoir : sa main, la défausse, le nombre de
 * cartes des autres et ce qu'ils ont montré (les couleurs qu'ils n'ont pas pu fournir). Les adversaires
 * ne lisent que cette vue : personne ne triche.
 */
class SeatView(
    private val state: TableState,
) {
    val seat: Int = state.turn
    val hand: List<Card> = state.handOf(seat)
    val playable: List<Card> = Rules.playable(state)
    val penalty: Int = state.penalty
    val drawn: Card? = state.drawn
    val suit: Suit = state.suit
    val top: Card = state.top
    val players: Int = state.config.players

    fun has(rule: Rule): Boolean = rule in state.config.rules

    fun handSize(of: Int): Int = state.handOf(of).size

    /** La place qui jouera après un coup de [card] (selon valet, as et sens du jeu). */
    fun nextAfter(card: Card): Int {
        val skip =
            (card.rank == Rank.VALET && has(Rule.VALET)) || (card.rank == Rank.AS && has(Rule.AS) && players == 2)
        val reverse = card.rank == Rank.AS && has(Rule.AS) && players > 2
        val dir = if (reverse) -state.direction else state.direction
        return (seat + dir * (if (skip) 2 else 1)).mod(players)
    }

    /** La place suivante dans le sens du jeu. */
    val next: Int get() = state.next(seat)

    fun isVoid(
        of: Int,
        suit: Suit,
    ): Boolean = state.voids[of] and (1 shl suit.ordinal) != 0

    fun isWild(card: Card): Boolean = Rules.isWild(state, card)

    fun needsSuit(card: Card): Boolean = Rules.needsSuit(state, card)

    val mustAnnounce: Boolean get() = Rules.mustAnnounce(state)

    /** Cartes que ce joueur n'a jamais vues : ni dans sa main, ni sur la défausse. */
    val unseen: List<Card> by lazy {
        val known = (hand + state.discard).toSet()
        Card.ALL.filterNot { it in known }
    }

    /** Cartes de [suit] dans la main, sans compter les 8 qui sont des jokers. */
    fun count(
        suit: Suit,
        cards: List<Card> = hand,
    ): Int = cards.count { it.suit == suit && !isWild(it) }

    /** Tirage propre à ce tour et à cette place : la même position donne toujours la même décision. */
    fun random(): Mulberry32 = Mulberry32(state.config.seed * SEED_MULT + state.turns * TURN_MULT + seat * SEAT_MULT + 1)

    private companion object {
        const val SEED_MULT = 7_919L
        const val TURN_MULT = 31L
        const val SEAT_MULT = 7L
    }
}
