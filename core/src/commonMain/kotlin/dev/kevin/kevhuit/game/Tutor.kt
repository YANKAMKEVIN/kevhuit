package dev.kevin.kevhuit.game

import dev.kevin.kevhuit.domain.campaign.Tutorial
import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.rules.Rules
import dev.kevin.kevhuit.domain.session.Match

/** La main fantôme des tutoriels : elle montre le prochain geste du script, s'il est encore possible. */
object Tutor {
    fun pointer(
        tutorial: Tutorial?,
        match: Match,
        announceArmed: Boolean,
        overlay: Overlay,
    ): Pointer? {
        val script = tutorial?.script ?: return null
        val state = match.state
        return when (val action = script.getOrNull(match.snapshot().actions.size)) {
            null, Action.Pass -> null
            Action.Draw -> if (state.drawn == null && Rules.playable(state).isEmpty()) Pointer.AtPile else null
            is Action.Play ->
                when {
                    !Rules.canPlay(state, action.card) -> null
                    overlay is Overlay.ChooseSuit -> action.suit?.let { Pointer.AtSuit(it) }
                    action.announce && !announceArmed && Rules.mustAnnounce(state) -> Pointer.AtAnnounce
                    else -> Pointer.AtCard(action.card)
                }
        }
    }
}
