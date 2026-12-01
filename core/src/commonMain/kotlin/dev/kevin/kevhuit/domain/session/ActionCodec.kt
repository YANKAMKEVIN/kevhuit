package dev.kevin.kevhuit.domain.session

import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.Suit

/**
 * Un coup en un entier, pour la sauvegarde : carte (0..51) + 52 × (couleur demandée + 1) + 260 si
 * annonce ; 520 pour piocher, 521 pour passer.
 */
object ActionCodec {
    const val DRAW = 520
    const val PASS = 521
    private const val SUIT_STEP = Card.DECK
    private const val ANNOUNCE = Card.DECK * 5

    fun encode(action: Action): Int =
        when (action) {
            Action.Draw -> DRAW
            Action.Pass -> PASS
            is Action.Play ->
                action.card.id + SUIT_STEP * ((action.suit?.ordinal ?: -1) + 1) + if (action.announce) ANNOUNCE else 0
        }

    /** Décode ; `null` pour un nombre qui ne veut rien dire (sauvegarde abîmée). */
    fun decode(code: Int): Action? =
        when {
            code == DRAW -> Action.Draw
            code == PASS -> Action.Pass
            code !in 0 until DRAW -> null
            else -> {
                val announce = code >= ANNOUNCE
                val rest = code % ANNOUNCE
                val suit = rest / SUIT_STEP
                Action.Play(Card.of(rest % SUIT_STEP), if (suit == 0) null else Suit.entries[suit - 1], announce)
            }
        }
}
