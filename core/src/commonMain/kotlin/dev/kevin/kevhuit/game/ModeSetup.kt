package dev.kevin.kevhuit.game

import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.campaign.Daily
import dev.kevin.kevhuit.domain.campaign.FreeTable
import dev.kevin.kevhuit.domain.campaign.Tutorial
import dev.kevin.kevhuit.domain.model.Progress
import dev.kevin.kevhuit.domain.model.SavedTable
import dev.kevin.kevhuit.domain.model.TableConfig
import dev.kevin.kevhuit.domain.session.SavedRun

/** Ce qu'il faut pour lancer une donne : sa configuration, la partie gardée et la leçon éventuelle. */
data class ModeSetup(
    val config: TableConfig,
    val saved: SavedRun?,
    val tutorial: Tutorial? = null,
    /** Tours pour la troisième étoile (campagne). */
    val par: Int = Int.MAX_VALUE,
) {
    companion object {
        fun of(
            mode: GameMode,
            progress: Progress,
        ): ModeSetup =
            when (mode) {
                is GameMode.Challenge -> {
                    val challenge = Campaign.challenge(mode.number)
                    ModeSetup(challenge.config, progress.run.takeIf { mode.number == progress.level }, challenge.tutorial, challenge.par)
                }
                is GameMode.Daily ->
                    ModeSetup(
                        Daily.config(mode.day),
                        progress.daily.run.takeIf { progress.daily.runDay == mode.day },
                        par =
                            Daily.HAND + PAR,
                    )
                is GameMode.Table -> {
                    val saved = progress.table?.takeIf { it.setup == mode.setup && it.seed == mode.seed }
                    ModeSetup(FreeTable.config(mode.setup, mode.seed), saved?.run, par = mode.setup.handSize + PAR)
                }
            }

        private const val PAR = 2

        /** Ce qu'il faut garder d'une partie libre en cours. */
        fun table(
            mode: GameMode.Table,
            run: SavedRun?,
        ): SavedTable? = run?.let { SavedTable(mode.setup, mode.seed, it) }
    }
}
