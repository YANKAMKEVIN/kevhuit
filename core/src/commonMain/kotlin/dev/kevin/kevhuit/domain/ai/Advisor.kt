package dev.kevin.kevhuit.domain.ai

import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.Rank
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.Status
import dev.kevin.kevhuit.domain.model.Suit
import dev.kevin.kevhuit.domain.model.TableState

/** Pourquoi l'indice conseille ce coup : c'est le raisonnement qui apprend à jouer. */
enum class Reason {
    /** Rien ne va sur la défausse : il faut piocher. */
    NOTHING_FITS,

    /** Des 2 ont été posés et on n'en a pas : on pioche la pénalité. */
    TAKE_PENALTY,

    /** On renvoie la pioche avec son propre 2. */
    STACK,

    /** La carte piochée passe : on la pose. */
    PLAY_DRAWN,

    /** Le suivant est près de gagner : on l'attaque (2 ou valet). */
    ATTACK,

    /** Seul le 8 passe : on le pose et on demande sa couleur la mieux fournie. */
    EIGHT_ONLY,

    /** Même couleur, et on garde ses 8 pour plus tard. */
    FOLLOW_SUIT,

    /** Même valeur : on passe dans une couleur où l'on est plus fort. */
    SWITCH_SUIT,

    /** L'as fait attendre la main la plus courte. */
    REVERSE,
}

/** Un indice : le coup conseillé (que le joueur fait lui-même) et sa raison. */
data class Advice(
    val action: Action,
    val reason: Reason,
    /** La carte à poser, s'il y en a une. */
    val card: Card? = null,
    /** La couleur à demander avec un 8. */
    val suit: Suit? = null,
    /** La place visée par une attaque. */
    val target: Int? = null,
    /** Penser à annoncer « Dernière ! » en même temps. */
    val announce: Boolean = false,
)

/** Le conseiller : Kofi souffle le coup et dit pourquoi. */
object Advisor {
    fun advise(state: TableState): Advice? {
        if (state.status == Status.OVER) return null
        val view = SeatView(state)
        val action = Strategist.choose(view, counting = true)
        if (action !is Action.Play) {
            val reason = if (state.penalty > 0) Reason.TAKE_PENALTY else Reason.NOTHING_FITS
            return Advice(action, reason)
        }
        val card = action.card
        val reason =
            when {
                state.penalty > 0 -> Reason.STACK
                state.drawn != null -> Reason.PLAY_DRAWN
                Brains.isAttack(view, card) && view.handSize(view.next) <= 2 -> Reason.ATTACK
                view.isWild(card) -> Reason.EIGHT_ONLY
                card.rank == Rank.AS && view.has(Rule.AS) && view.players > 2 -> Reason.REVERSE
                card.suit == state.suit -> Reason.FOLLOW_SUIT
                else -> Reason.SWITCH_SUIT
            }
        return Advice(
            action = action,
            reason = reason,
            card = card,
            suit = action.suit,
            target = if (reason == Reason.ATTACK) view.next else null,
            announce = view.mustAnnounce,
        )
    }
}
