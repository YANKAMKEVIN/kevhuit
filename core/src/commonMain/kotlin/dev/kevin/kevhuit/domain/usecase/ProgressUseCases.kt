package dev.kevin.kevhuit.domain.usecase

import dev.kevin.kevhuit.domain.campaign.Daily
import dev.kevin.kevhuit.domain.campaign.FreeTable
import dev.kevin.kevhuit.domain.model.GameSettings
import dev.kevin.kevhuit.domain.model.Progress
import dev.kevin.kevhuit.domain.model.SavedTable
import dev.kevin.kevhuit.domain.model.TableSetup
import dev.kevin.kevhuit.domain.repository.Calendar
import dev.kevin.kevhuit.domain.repository.ProgressRepository
import dev.kevin.kevhuit.domain.repository.WallClock
import dev.kevin.kevhuit.domain.session.SavedRun
import kotlinx.coroutines.flow.StateFlow

class ObserveProgressUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(): StateFlow<Progress> = repository.progress
}

/** Garde la partie en cours du défi de la campagne (`null` pour l'effacer). */
class SaveRunUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(run: SavedRun?): Boolean =
        repository.update {
            it.copy(
                run =
                    run?.takeIf { r ->
                        r.actions.isNotEmpty() ||
                            r.hints > 0
                    },
            )
        }
}

/** Garde la partie en cours du défi du jour. */
class SaveDailyRunUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(
        day: Long,
        run: SavedRun?,
    ): Boolean =
        repository.update {
            it.copy(daily = it.daily.copy(runDay = day, run = run?.takeIf { r -> r.actions.isNotEmpty() || r.hints > 0 }))
        }
}

/** Garde la partie libre en cours (`null` ou sans coup : effacée). */
class SaveTableUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(table: SavedTable?): Boolean =
        repository.update {
            it.copy(
                table =
                    table?.takeIf { t ->
                        t.run.actions.isNotEmpty() ||
                            t.run.hints > 0
                    },
            )
        }
}

/** Victoire sur le défi [level] de la campagne : étoiles enregistrées, défi suivant ouvert. */
class RecordWinUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(
        level: Int,
        stars: Int,
    ): Boolean =
        repository.update { p ->
            if (level != p.level) p else p.copy(level = p.level + 1, stars = p.stars + stars.coerceIn(1, MAX_STARS), run = null)
        }

    private companion object {
        const val MAX_STARS = 3
    }
}

/** Victoire sur le défi du jour : la série avance (une fois par jour). */
class RecordDailyWinUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(day: Long): Boolean =
        repository.update { p ->
            val d = p.daily
            val streak = Daily.nextStreak(day, d.lastWin, d.streak)
            p.copy(daily = d.copy(run = null, runDay = day, lastWin = day, streak = streak, bestStreak = maxOf(d.bestStreak, streak)))
        }
}

/** Fin d'une partie libre contre des adversaires : comptée, gagnée ou non ; la partie en cours s'efface. */
class RecordTableUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(won: Boolean): Boolean =
        repository.update {
            it.copy(table = null, tablePlayed = it.tablePlayed + 1, tableWins = it.tableWins + if (won) 1 else 0)
        }
}

/** Retient le réglage de la partie libre (seul ou à deux). */
class SaveSetupUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(setup: TableSetup): Boolean {
        val clean = FreeTable.normalize(setup)
        return repository.update { if (clean.duo) it.copy(duo = clean) else it.copy(solo = clean) }
    }
}

/** Choisit le dos des cartes, parmi ceux ouverts par les coffres. */
class ChooseBackUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(back: Int): Boolean =
        repository.update { p -> if (back in 0 until FreeTable.backsOpen(p.won)) p.copy(back = back) else p }
}

class UpdateSettingsUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(transform: (GameSettings) -> GameSettings): Boolean =
        repository.update { it.copy(settings = transform(it.settings)) }
}

class ResetProgressUseCase(
    private val repository: ProgressRepository,
) {
    /** Efface la progression mais garde les réglages. */
    operator fun invoke() {
        val settings = repository.progress.value.settings
        repository.reset()
        repository.update { it.copy(settings = settings) }
    }
}

class TodayUseCase(
    private val calendar: Calendar,
) {
    operator fun invoke(): Long = calendar.today()
}

/** Graine d'une nouvelle donne libre (affichée en fin de partie, elle permet de la rejouer). */
class NewSeedUseCase(
    private val clock: WallClock,
) {
    operator fun invoke(): Long = FreeTable.freshSeed(clock.millis())
}
