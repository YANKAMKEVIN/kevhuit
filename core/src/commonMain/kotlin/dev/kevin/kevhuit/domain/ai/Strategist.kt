package dev.kevin.kevhuit.domain.ai

import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.Rank
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.Suit
import kotlin.math.pow

/**
 * Jeu réfléchi : Tantie Fanta (sans mémoire) et le doyen Kofi (qui compte les cartes). C'est aussi
 * Kofi qui souffle les indices au joueur, et qui vérifie dans les tests que chaque défi se gagne.
 */
object Strategist {
    fun choose(
        view: SeatView,
        counting: Boolean,
    ): Action {
        val drawn = view.drawn
        if (drawn != null) return Brains.play(view, drawn, true, suitFor(view, view.hand - drawn, counting))
        if (view.penalty > 0) return view.playable.firstOrNull()?.let { Brains.play(view, it, true, null) } ?: Action.Draw
        return best(view, counting) ?: Action.Draw
    }

    /** Le meilleur coup parmi les cartes jouables (`null` s'il n'y en a pas). */
    fun best(
        view: SeatView,
        counting: Boolean,
    ): Action.Play? {
        val card = view.playable.maxByOrNull { score(view, it, counting) } ?: return null
        return Brains.play(view, card, true, suitFor(view, view.hand - card, counting))
    }

    /** Intérêt de poser [card] maintenant : plus c'est haut, mieux c'est. */
    fun score(
        view: SeatView,
        card: Card,
        counting: Boolean,
    ): Double {
        val rest = view.hand - card
        val wild = view.isWild(card)
        val after = if (wild) suitFor(view, rest, counting) else card.suit
        var score = view.count(after, rest) * SUIT_WEIGHT + card.rank.points.coerceAtMost(MAX_DUMP) * DUMP_WEIGHT
        // Le 8 se garde pour quand rien d'autre ne passe.
        if (wild && view.playable.any { !view.isWild(it) }) score -= KEEP_WILD
        val victim = view.next
        if (Brains.isAttack(view, card)) {
            score +=
                when {
                    view.handSize(victim) <= 2 -> ATTACK_CLOSE
                    view.handSize(victim) <= ATTACK_MID_HAND -> ATTACK_MID
                    else -> -SAVE_ATTACK
                }
        }
        if (card.rank == Rank.AS && view.has(Rule.AS) && view.players > 2) {
            // Inverser le sens pour que la main la plus courte attende son tour.
            score += if (view.handSize(view.nextAfter(card)) > view.handSize(victim)) REVERSE_GAIN else -REVERSE_GAIN
        }
        if (counting) score -= danger(view, card, after)
        return score
    }

    /** Risque que le joueur suivant puisse répondre, d'après les cartes encore jamais vues. */
    private fun danger(
        view: SeatView,
        card: Card,
        after: Suit,
    ): Double {
        val unseen = view.unseen
        if (unseen.isEmpty()) return 0.0
        val who = view.nextAfter(card)
        val matching = unseen.count { it.suit == after || it.rank == card.rank || view.isWild(it) }
        val single = matching.toDouble() / unseen.size
        val hand = view.handSize(who)
        var chance = 1 - (1 - single).pow(hand)
        if (view.isVoid(who, after)) chance *= VOID_DISCOUNT
        return chance * if (hand <= 2) DANGER_CLOSE else DANGER_FAR
    }

    /** Couleur à demander avec un 8 : la mieux fournie, et pour Kofi celle qui manque au suivant. */
    fun suitFor(
        view: SeatView,
        rest: List<Card>,
        counting: Boolean,
    ): Suit {
        if (!counting) return Brains.bestSuit(view, rest)
        val unseen = view.unseen
        return Suit.entries.maxBy { s ->
            view.count(s, rest) * SUIT_WEIGHT +
                (if (view.isVoid(view.next, s)) VOID_BONUS else 0.0) -
                unseen.count { it.suit == s } * UNSEEN_WEIGHT
        }
    }

    private const val SUIT_WEIGHT = 4.0
    private const val DUMP_WEIGHT = 0.5
    private const val MAX_DUMP = 10
    private const val KEEP_WILD = 40.0
    private const val ATTACK_CLOSE = 30.0
    private const val ATTACK_MID = 5.0
    private const val ATTACK_MID_HAND = 4
    private const val SAVE_ATTACK = 6.0
    private const val REVERSE_GAIN = 4.0
    private const val VOID_DISCOUNT = 0.5
    private const val DANGER_CLOSE = 30.0
    private const val DANGER_FAR = 8.0
    private const val VOID_BONUS = 6.0
    private const val UNSEEN_WEIGHT = 0.3
}
