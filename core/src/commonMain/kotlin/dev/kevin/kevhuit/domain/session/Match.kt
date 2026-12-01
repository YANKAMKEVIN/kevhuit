package dev.kevin.kevhuit.domain.session

import dev.kevin.kevhuit.domain.ai.Brains
import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.model.Outcome
import dev.kevin.kevhuit.domain.model.Refusal
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.Seat
import dev.kevin.kevhuit.domain.model.Status
import dev.kevin.kevhuit.domain.model.TableConfig
import dev.kevin.kevhuit.domain.model.TableEvent
import dev.kevin.kevhuit.domain.model.TableState
import dev.kevin.kevhuit.domain.rules.Deal
import dev.kevin.kevhuit.domain.rules.Rules

/** Partie en cours, telle qu'on la sauvegarde : les coups des joueurs humains (encodés) et les indices. */
data class SavedRun(
    val actions: List<Int> = emptyList(),
    val hints: Int = 0,
)

/** Ce qui a coûté la donne au joueur : l'écran d'échec explique la règle en cause. */
enum class Tip {
    /** Il a oublié d'annoncer sa dernière carte. */
    ANNOUNCE,

    /** Il a pioché la pénalité d'un 2 sans pouvoir la renvoyer. */
    STACK,

    /** Garder ses 8 pour la fin. */
    EIGHT,

    /** Suivre la couleur qu'on a en nombre. */
    FOLLOW,
}

/**
 * Une donne : l'état, le journal des coups humains (la donne se rejoue à l'identique à partir de la
 * graine et de ce journal) et le décompte utile aux étoiles et aux conseils.
 */
class Match(
    val config: TableConfig,
    saved: SavedRun = SavedRun(),
) {
    private val log = ArrayList<Int>()

    var state: TableState = Deal.initial(config)
        private set

    var hints: Int = saved.hints
        private set

    /** Tours joués par les humains (une pioche suivie d'une pose compte pour un). */
    var humanTurns: Int = 0
        private set

    var forgot: Int = 0
        private set

    var penalties: Int = 0
        private set

    val fingerprint: String by lazy { Deal.fingerprint(config) }

    init {
        // Une sauvegarde abîmée s'arrête au premier coup impossible : la donne reste jouable.
        while (botStep() != null) Unit
        for (code in saved.actions) {
            val action = ActionCodec.decode(code) ?: break
            if (!isHumanTurn || human(action) !is Outcome.Done) break
            while (botStep() != null) Unit
        }
    }

    val isHumanTurn: Boolean get() = state.status == Status.PLAYING && config.seats[state.turn] is Seat.Human

    val isOver: Boolean get() = state.status == Status.OVER

    /** Un coup d'un joueur humain. */
    fun human(action: Action): Outcome {
        if (!isHumanTurn) return Outcome.Refused(Refusal.NOT_YOUR_TURN)
        val before = state
        val outcome = Rules.apply(state, action)
        if (outcome is Outcome.Done) {
            log += ActionCodec.encode(action)
            if (before.drawn == null) humanTurns++
            count(outcome.events)
            state = outcome.state
        }
        return outcome
    }

    /** Fait jouer l'adversaire dont c'est le tour ; `null` si c'est à un humain ou si la donne est finie. */
    fun botStep(): Outcome.Done? {
        if (state.status != Status.PLAYING) return null
        val seat = config.seats[state.turn] as? Seat.Bot ?: return null
        val outcome = Rules.apply(state, Brains.decide(state, seat.opponent))
        // Les adversaires ne proposent que des coups permis ; par sûreté, un refus devient une pioche.
        val done = outcome as? Outcome.Done ?: Rules.apply(state, Action.Draw) as Outcome.Done
        state = done.state
        return done
    }

    private fun count(events: List<TableEvent>) {
        for (e in events) {
            when (e) {
                is TableEvent.Forgot -> forgot++
                is TableEvent.Drew -> if (e.forced) penalties++
                else -> Unit
            }
        }
    }

    fun useHint() {
        hints++
    }

    fun snapshot(): SavedRun = SavedRun(log.toList(), hints)

    /** La règle à rappeler après une donne perdue. */
    fun tip(): Tip =
        when {
            forgot > 0 -> Tip.ANNOUNCE
            penalties > 0 && Rule.DEUX in config.rules -> Tip.STACK
            Rule.HUIT in config.rules -> Tip.EIGHT
            else -> Tip.FOLLOW
        }
}
