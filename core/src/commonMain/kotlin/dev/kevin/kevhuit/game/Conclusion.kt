package dev.kevin.kevhuit.game

import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.Seat
import dev.kevin.kevhuit.domain.session.Match
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Sauvegarde et issue d'une donne : la partie en cours est gardée coup par coup selon le mode ; à la
 * fin, le résultat est enregistré tout de suite (rien ne se perd si l'appli se ferme), puis la fenêtre
 * de victoire ou d'échec s'ouvre quand la dernière carte est posée.
 */
internal class Conclusion(
    private val mode: GameMode,
    private val setup: ModeSetup,
    private val deps: GameDeps,
) {
    private var job: Job? = null
    private var recorded: Match? = null

    fun cancel() {
        job?.cancel()
    }

    fun save(match: Match) {
        val run = match.snapshot().takeIf { !match.isOver }
        when (mode) {
            is GameMode.Challenge -> deps.store.saveRun(run)
            is GameMode.Daily -> deps.store.saveDailyRun(mode.day, run)
            is GameMode.Table -> deps.store.saveTable(ModeSetup.table(mode, run))
        }
    }

    fun present(
        scope: CoroutineScope,
        match: Match,
        settleAt: Long,
        show: (Overlay) -> Unit,
    ) {
        val overlay = outcome(match)
        job?.cancel()
        job =
            scope.launch {
                delay((settleAt - deps.clock()).coerceIn(0, MAX_WAIT))
                if (overlay is Overlay.Won) deps.feedback.win() else deps.feedback.lose()
                show(overlay)
            }
    }

    /** Enregistre le résultat (une seule fois par donne) et prépare la fenêtre qui l'annonce. */
    private fun outcome(match: Match): Overlay {
        val first = recorded !== match
        recorded = match
        val winner = match.state.config.seats[match.state.winner ?: 0]
        val seed = match.config.seed
        if (winner is Seat.Bot) {
            if (first) lost()
            return Overlay.Lost(winner.opponent, match.tip(), seed, match.fingerprint)
        }
        val human = (winner as Seat.Human).index
        val stars = 1 + (if (match.hints == 0) 1 else 0) + (if (match.humanTurns <= setup.par) 1 else 0)
        val base = Overlay.Won(stars, 0, 0, -1, null, 0, human, match.humanTurns, match.hints, seed, match.fingerprint)
        return when (mode) {
            is GameMode.Challenge -> {
                if (first) deps.store.recordWin(mode.number, stars)
                val n = mode.number
                val onRoute = n <= Campaign.LEVELS
                base.copy(
                    title = (n * TITLE_STEP + stars) % VICTORY_TITLES,
                    toChest = if (onRoute) Campaign.toNextChest(n) % Campaign.STAGE else 0,
                    chest = if (onRoute && n % Campaign.STAGE == 0) n / Campaign.STAGE - 1 else -1,
                    unlocks = Campaign.newRuleAt(n + 1),
                )
            }
            is GameMode.Daily -> {
                if (first) deps.store.recordDailyWin(mode.day)
                base.copy(
                    title = ((mode.day % VICTORY_TITLES).toInt() + stars) % VICTORY_TITLES,
                    streak =
                        deps.store
                            .observeProgress()
                            .value.daily.streak,
                )
            }
            is GameMode.Table -> {
                if (first && !mode.setup.duo) deps.store.recordTable(true)
                base.copy(title = (seed % VICTORY_TITLES).toInt())
            }
        }
    }

    private fun lost() {
        when (mode) {
            is GameMode.Challenge -> deps.store.saveRun(null)
            is GameMode.Daily -> deps.store.saveDailyRun(mode.day, null)
            is GameMode.Table -> if (mode.setup.duo) deps.store.saveTable(null) else deps.store.recordTable(false)
        }
    }

    companion object {
        /** Nombre de titres de victoire différents. */
        const val VICTORY_TITLES = 8
        private const val TITLE_STEP = 3
        private const val MAX_WAIT = 10_000L

        /** L'adversaire le plus fort d'une table, pour le titre d'une partie. */
        fun strongest(opponents: List<Opponent>): Opponent? = opponents.maxByOrNull { it.ordinal }
    }
}
