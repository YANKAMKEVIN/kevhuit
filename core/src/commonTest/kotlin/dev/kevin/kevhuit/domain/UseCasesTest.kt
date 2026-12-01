package dev.kevin.kevhuit.domain

import dev.kevin.kevhuit.FakeProgressRepository
import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.Progress
import dev.kevin.kevhuit.domain.model.SavedTable
import dev.kevin.kevhuit.domain.model.TableSetup
import dev.kevin.kevhuit.domain.session.SavedRun
import dev.kevin.kevhuit.domain.usecase.ChooseBackUseCase
import dev.kevin.kevhuit.domain.usecase.NewSeedUseCase
import dev.kevin.kevhuit.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevhuit.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevhuit.domain.usecase.RecordTableUseCase
import dev.kevin.kevhuit.domain.usecase.RecordWinUseCase
import dev.kevin.kevhuit.domain.usecase.ResetProgressUseCase
import dev.kevin.kevhuit.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevhuit.domain.usecase.SaveRunUseCase
import dev.kevin.kevhuit.domain.usecase.SaveSetupUseCase
import dev.kevin.kevhuit.domain.usecase.SaveTableUseCase
import dev.kevin.kevhuit.domain.usecase.TodayUseCase
import dev.kevin.kevhuit.domain.usecase.UpdateSettingsUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UseCasesTest {
    private val repo = FakeProgressRepository()
    private val progress get() = ObserveProgressUseCase(repo)().value

    @Test
    fun `la partie en cours est gardee puis effacee`() {
        val save = SaveRunUseCase(repo)
        assertTrue(save(SavedRun(listOf(1, 2))))
        assertEquals(SavedRun(listOf(1, 2)), progress.run)
        save(SavedRun(emptyList()))
        assertNull(progress.run)
        save(SavedRun(emptyList(), hints = 3))
        assertEquals(3, progress.run?.hints)
        save(SavedRun(listOf(1)))
        save(null)
        assertNull(progress.run)
    }

    @Test
    fun `gagner ouvre le defi suivant et efface la partie en cours`() {
        SaveRunUseCase(repo)(SavedRun(listOf(0)))
        RecordWinUseCase(repo)(1, 3)
        assertEquals(2, progress.level)
        assertEquals(listOf(3), progress.stars)
        assertNull(progress.run)
        // Une victoire sur un autre défi que le défi courant ne compte pas deux fois.
        RecordWinUseCase(repo)(1, 2)
        assertEquals(2, progress.level)
        RecordWinUseCase(repo)(2, 9)
        assertEquals(listOf(3, 3), progress.stars)
    }

    @Test
    fun `le defi du jour garde sa partie et fait avancer la serie`() {
        SaveDailyRunUseCase(repo)(100, SavedRun(listOf(4)))
        assertEquals(100, progress.daily.runDay)
        assertEquals(SavedRun(listOf(4)), progress.daily.run)
        val win = RecordDailyWinUseCase(repo)
        win(100)
        assertNull(progress.daily.run)
        assertEquals(1, progress.daily.streak)
        win(100)
        assertEquals(1, progress.daily.streak)
        win(101)
        win(102)
        assertEquals(3, progress.daily.streak)
        win(110)
        assertEquals(1, progress.daily.streak)
        assertEquals(3, progress.daily.bestStreak)
        assertEquals(110, progress.daily.lastWin)
        SaveDailyRunUseCase(repo)(111, null)
        assertEquals(111, progress.daily.runDay)
    }

    @Test
    fun `la partie libre se garde - se compte et retient ses reglages`() {
        val table = SavedTable(TableSetup(), 5, SavedRun(listOf(3)))
        SaveTableUseCase(repo)(table)
        assertEquals(table, progress.table)
        SaveTableUseCase(repo)(table.copy(run = SavedRun()))
        assertNull(progress.table)
        SaveTableUseCase(repo)(table)
        RecordTableUseCase(repo)(true)
        RecordTableUseCase(repo)(false)
        assertNull(progress.table)
        assertEquals(1, progress.tableWins)
        assertEquals(2, progress.tablePlayed)
        SaveSetupUseCase(repo)(TableSetup(listOf(Opponent.KOFI, Opponent.KOFI)))
        assertEquals(listOf(Opponent.KOFI), progress.solo.opponents)
        SaveSetupUseCase(repo)(TableSetup.DUO.copy(opponents = listOf(Opponent.AWA)))
        assertEquals(listOf(Opponent.AWA), progress.duo.opponents)
        assertEquals(listOf(Opponent.KOFI), progress.solo.opponents)
    }

    @Test
    fun `un dos de cartes ne se choisit qu'une fois son coffre ouvert`() {
        ChooseBackUseCase(repo)(2)
        assertEquals(0, progress.back)
        val veteran = FakeProgressRepository(Progress(level = 31))
        ChooseBackUseCase(veteran)(3)
        assertEquals(3, veteran.progress.value.back)
        ChooseBackUseCase(veteran)(4)
        assertEquals(3, veteran.progress.value.back)
    }

    @Test
    fun `les reglages changent et survivent a l'effacement de la progression`() {
        UpdateSettingsUseCase(repo)() { it.copy(music = 0.0, haptics = false) }
        RecordWinUseCase(repo)(1, 3)
        ResetProgressUseCase(repo)()
        assertEquals(1, progress.level)
        assertEquals(0.0, progress.settings.music)
        assertFalse(progress.settings.haptics)
    }

    @Test
    fun `une ecriture refusee est signalee`() {
        val full = FakeProgressRepository(Progress(), fail = true)
        assertFalse(SaveRunUseCase(full)(SavedRun(listOf(1))))
    }

    @Test
    fun `le jour vient du calendrier fourni`() {
        assertEquals(20_800L, TodayUseCase { 20_800L }())
        assertEquals(123_456L, NewSeedUseCase { 5_000_123_456L }())
    }
}
