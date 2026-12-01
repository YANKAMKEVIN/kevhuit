package dev.kevin.kevhuit.domain.campaign

import dev.kevin.kevhuit.domain.ai.Brains
import dev.kevin.kevhuit.domain.ai.SeatView
import dev.kevin.kevhuit.domain.ai.Strategist
import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.Outcome
import dev.kevin.kevhuit.domain.model.Seat
import dev.kevin.kevhuit.domain.model.Status
import dev.kevin.kevhuit.domain.model.TableConfig
import dev.kevin.kevhuit.domain.model.TableState
import dev.kevin.kevhuit.domain.rules.Deal
import dev.kevin.kevhuit.domain.rules.Rules

/**
 * Joue une donne jusqu'au bout, la place humaine tenue par un joueur virtuel. Sert à vérifier qu'un
 * défi se gagne (joué comme Kofi) et à régler la difficulté (joué comme Moussa, le moins réfléchi des
 * joueurs pressés).
 */
object Verifier {
    /** Vainqueur de la donne quand la place humaine joue comme [player] (`null` : le conseiller, Kofi). */
    fun winner(
        config: TableConfig,
        player: Opponent? = null,
    ): Int? {
        var state = Deal.initial(config)
        while (state.status == Status.PLAYING) {
            state = step(state, player)
        }
        return state.winner
    }

    /** Le joueur humain gagne-t-il en jouant comme [player] ? */
    fun humanWins(
        config: TableConfig,
        player: Opponent? = null,
    ): Boolean = winner(config, player) == 0

    private fun step(
        state: TableState,
        player: Opponent?,
    ): TableState {
        val action =
            when (val seat = state.config.seats[state.turn]) {
                is Seat.Bot -> Brains.decide(state, seat.opponent)
                is Seat.Human -> if (player == null) Strategist.choose(SeatView(state), counting = true) else Brains.decide(state, player)
            }
        return (Rules.apply(state, action) as Outcome.Done).state
    }

    /** Première graine à partir de [from] dont la donne se gagne en jouant bien (au plus [tries] essais). */
    fun firstWinnable(
        from: Long,
        tries: Int = MAX_TRIES,
        build: (Long) -> TableConfig,
    ): Long {
        for (i in 0 until tries) {
            if (humanWins(build(from + i))) return from + i
        }
        return from
    }

    private const val MAX_TRIES = 64
}
