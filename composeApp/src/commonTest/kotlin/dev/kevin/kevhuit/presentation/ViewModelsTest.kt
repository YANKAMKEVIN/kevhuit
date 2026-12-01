package dev.kevin.kevhuit.presentation

import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.DailyProgress
import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.Progress
import dev.kevin.kevhuit.domain.model.Rank
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.SavedTable
import dev.kevin.kevhuit.domain.model.Suit
import dev.kevin.kevhuit.domain.model.TableSetup
import dev.kevin.kevhuit.domain.repository.Calendar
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
import dev.kevin.kevhuit.game.GameDeps
import dev.kevin.kevhuit.game.GameEvent
import dev.kevin.kevhuit.game.GameMode
import dev.kevin.kevhuit.game.GameStore
import dev.kevin.kevhuit.game.Overlay
import dev.kevin.kevhuit.presentation.album.AlbumViewModel
import dev.kevin.kevhuit.presentation.feedback.Sounds
import dev.kevin.kevhuit.presentation.game.GameViewModel
import dev.kevin.kevhuit.presentation.home.HomeEvent
import dev.kevin.kevhuit.presentation.home.HomeViewModel
import dev.kevin.kevhuit.presentation.navigation.AppNavigator
import dev.kevin.kevhuit.presentation.navigation.Route
import dev.kevin.kevhuit.presentation.settings.SettingsEvent
import dev.kevin.kevhuit.presentation.settings.SettingsViewModel
import dev.kevin.kevhuit.presentation.setup.SetupEvent
import dev.kevin.kevhuit.presentation.setup.SetupViewModel
import dev.kevin.kevhuit.scene.Timing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ViewModelsTest {
    private val day = 20_000L
    private val calendar = Calendar { day }
    private val navigator = AppNavigator()
    private val config = AppConfig(fast = true, version = "1.2.3")
    private val seeds = NewSeedUseCase { 4_242L }

    private fun home(repo: FakeProgressRepository) = HomeViewModel(ObserveProgressUseCase(repo), TodayUseCase(calendar), navigator, config)

    private fun game(
        repo: FakeProgressRepository,
        mode: GameMode,
        sounds: RecordingSounds = RecordingSounds(),
    ): GameViewModel {
        val feedback = feedbackFor(repo, sounds)
        val clock = GameClock()
        val store =
            GameStore(
                ObserveProgressUseCase(repo),
                SaveRunUseCase(repo),
                SaveDailyRunUseCase(repo),
                SaveTableUseCase(repo),
                RecordWinUseCase(repo),
                RecordDailyWinUseCase(repo),
                RecordTableUseCase(repo),
            )
        return GameViewModel(mode, GameDeps(store, feedback, Timing.INSTANT, clock::now), navigator, feedback, clock, seeds)
    }

    private fun setup(
        repo: FakeProgressRepository,
        duo: Boolean,
    ) = SetupViewModel(duo, ObserveProgressUseCase(repo), SaveSetupUseCase(repo), seeds, navigator)

    @Test
    fun `l'accueil d'un nouveau joueur propose le defi 1 - annonce le 8 et ferme le defi du jour`() =
        withMain {
            val vm = home(FakeProgressRepository())
            val s = vm.state.value
            assertEquals(1, s.level)
            assertEquals(0, s.stage)
            assertFalse(s.inProgress)
            assertFalse(s.dailyOpen)
            assertEquals(Rule.HUIT, s.nextRule)
            assertEquals(Campaign.STAGE, s.toChest)
            assertEquals("1.2.3", s.version)
            vm.onEvent(HomeEvent.DailyClicked)
            assertEquals(Route.Home, navigator.current)
            vm.onEvent(HomeEvent.PlayClicked)
            assertEquals(Route.Game(GameMode.Challenge(1)), navigator.current)
            navigator.home()
            vm.onEvent(HomeEvent.FreeClicked)
            assertEquals(Route.Setup(duo = false), navigator.current)
            navigator.home()
            vm.onEvent(HomeEvent.DuoClicked)
            assertEquals(Route.Setup(duo = true), navigator.current)
        }

    @Test
    fun `l'accueil suit la progression - donne en cours - etoiles - coffre - regle qui vient et serie`() =
        withMain {
            val repo =
                FakeProgressRepository(
                    Progress(
                        level = 14,
                        stars = List(13) { 2 },
                        run = SavedRun(listOf(1)),
                        daily = DailyProgress(lastWin = day - 1, streak = 4, bestStreak = 6),
                    ),
                )
            val vm = home(repo)
            val s = vm.state.value
            assertEquals(14, s.level)
            assertEquals(1, s.stage)
            assertTrue(s.inProgress)
            assertEquals(26, s.stars)
            assertEquals(7, s.toChest)
            assertEquals(Rule.DEUX, s.nextRule)
            assertTrue(s.dailyOpen)
            assertFalse(s.dailyDone)
            assertEquals(4, s.streak)
            vm.onEvent(HomeEvent.DailyClicked)
            assertEquals(Route.Game(GameMode.Daily(day)), navigator.current)
            navigator.home()
            vm.onEvent(HomeEvent.AlbumClicked)
            assertEquals(Route.Album, navigator.current)
            navigator.home()
            vm.onEvent(HomeEvent.SettingsClicked)
            assertEquals(Route.Settings, navigator.current)
        }

    @Test
    fun `une serie interrompue retombe a zero et le defi du jour gagne se ferme`() =
        withMain {
            val broken = home(FakeProgressRepository(Progress(level = 12, daily = DailyProgress(lastWin = day - 3, streak = 5))))
            assertEquals(0, broken.state.value.streak)
            val done = home(FakeProgressRepository(Progress(level = 12, daily = DailyProgress(lastWin = day, streak = 5))))
            assertTrue(done.state.value.dailyDone)
            assertEquals(5, done.state.value.streak)
        }

    @Test
    fun `les reglages s'ecrivent tout de suite et l'effacement demande deux touchers`() =
        withMain {
            val repo = FakeProgressRepository(Progress(level = 8, stars = List(7) { 3 }))
            navigator.open(Route.Settings)
            val vm =
                SettingsViewModel(ObserveProgressUseCase(repo), UpdateSettingsUseCase(repo), ResetProgressUseCase(repo), navigator, config)
            vm.onEvent(SettingsEvent.MusicChanged(0.2f))
            vm.onEvent(SettingsEvent.SfxChanged(7f))
            vm.onEvent(SettingsEvent.HapticsToggled)
            assertEquals(0.2f, vm.state.value.music)
            assertEquals(1f, vm.state.value.sfx)
            assertFalse(vm.state.value.haptics)
            vm.onEvent(SettingsEvent.ResetClicked)
            assertTrue(vm.state.value.isResetArmed)
            assertEquals(8, repo.progress.value.level)
            vm.onEvent(SettingsEvent.ResetClicked)
            assertFalse(vm.state.value.isResetArmed)
            assertEquals(1, repo.progress.value.level)
            assertFalse(repo.progress.value.settings.haptics)
            vm.onEvent(SettingsEvent.BackClicked)
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `le carnet tamponne les etapes finies - ouvre les dos gagnes et compte les parties libres`() =
        withMain {
            val repo =
                FakeProgressRepository(
                    Progress(level = 14, stars = List(13) { 3 }, daily = DailyProgress(bestStreak = 6), tableWins = 2, tablePlayed = 5),
                )
            navigator.open(Route.Album)
            val vm = AlbumViewModel(ObserveProgressUseCase(repo), ChooseBackUseCase(repo), navigator)
            val s = vm.state.value
            assertEquals(Campaign.STAGES, s.stages.size)
            assertTrue(s.stages[0].stamped)
            assertEquals(30, s.stages[0].stars)
            assertEquals(3, s.stages[1].won)
            assertTrue(s.stages[1].current)
            assertFalse(s.stages[1].stamped)
            assertEquals(0, s.stages[2].won)
            assertEquals(39, s.stars)
            assertEquals(6, s.bestStreak)
            assertEquals(0, s.beyond)
            assertEquals(2, s.backsOpen)
            assertEquals(2 to 5, s.tableWins to s.tablePlayed)
            assertTrue(vm.onBackChosen(1))
            assertEquals(1, vm.state.value.back)
            vm.onBackChosen(5)
            assertEquals(1, vm.state.value.back)
            vm.onBack()
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `apres la campagne le carnet compte les defis en plus`() =
        withMain {
            val repo = FakeProgressRepository(Progress(level = 64, stars = List(63) { 1 }))
            val s = AlbumViewModel(ObserveProgressUseCase(repo), ChooseBackUseCase(repo), navigator).state.value
            assertTrue(s.stages.all { it.stamped && !it.current })
            assertEquals(3, s.beyond)
            assertEquals(Campaign.STAGES + 1, s.backsOpen)
        }

    @Test
    fun `gagner le defi 1 en posant le 7 de cauri - puis suivant ouvre le defi 2 a la place`() =
        withMain {
            val repo = FakeProgressRepository()
            val sounds = RecordingSounds()
            navigator.open(Route.Game(GameMode.Challenge(1)))
            val vm = game(repo, GameMode.Challenge(1), sounds)
            assertTrue(vm.now() >= 0)
            assertEquals(0, vm.back)
            vm.onEvent(GameEvent.CardTapped(Card(Suit.CAURI, Rank.SEPT)))
            val won = assertIs<Overlay.Won>(vm.state.value.overlay)
            assertEquals(3, won.stars)
            assertEquals(2, repo.progress.value.level)
            vm.starShown(0)
            vm.chestShown()
            assertEquals(listOf(Sounds.star(0), Sounds.CHEST), sounds.played.takeLast(2))
            vm.onEvent(GameEvent.NextClicked)
            assertEquals(listOf(Route.Home, Route.Game(GameMode.Challenge(2))), navigator.entries.value.map { it.route })
        }

    @Test
    fun `le retour systeme ouvre la pause puis la referme et quitte une donne finie`() =
        withMain {
            val repo = FakeProgressRepository()
            navigator.open(Route.Game(GameMode.Challenge(1)))
            val vm = game(repo, GameMode.Challenge(1))
            vm.onBack()
            assertEquals(Overlay.Pause, vm.state.value.overlay)
            vm.onBack()
            assertEquals(Overlay.None, vm.state.value.overlay)
            vm.onEvent(GameEvent.CardTapped(Card(Suit.CAURI, Rank.SEPT)))
            vm.onBack()
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `le retour systeme referme le choix de couleur du 8`() =
        withMain {
            val repo = FakeProgressRepository(Progress(level = 11))
            val vm = game(repo, GameMode.Challenge(11))
            val eight =
                vm.state.value.table
                    .handOf(0)
                    .first { it.rank == Rank.HUIT }
            vm.onEvent(GameEvent.CardTapped(eight))
            assertIs<Overlay.ChooseSuit>(vm.state.value.overlay)
            vm.onBack()
            assertEquals(Overlay.None, vm.state.value.overlay)
        }

    @Test
    fun `accueil depuis la pause et suite du defi du jour ramenent a l'accueil`() =
        withMain {
            val repo = FakeProgressRepository(Progress(level = 12))
            navigator.open(Route.Game(GameMode.Daily(day)))
            val vm = game(repo, GameMode.Daily(day))
            vm.onEvent(GameEvent.PauseClicked)
            vm.onEvent(GameEvent.HomeClicked)
            assertEquals(Route.Home, navigator.current)
            navigator.open(Route.Game(GameMode.Daily(day)))
            vm.onEvent(GameEvent.NextClicked)
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `la partie libre se regle - se distribue et se reprend`() =
        withMain {
            val repo = FakeProgressRepository()
            navigator.open(Route.Setup(duo = false))
            val vm = setup(repo, duo = false)
            assertEquals(listOf(Opponent.AWA), vm.state.value.setup.opponents)
            vm.onEvent(SetupEvent.OpponentToggled(Opponent.KOFI))
            vm.onEvent(SetupEvent.OpponentToggled(Opponent.FANTA))
            assertFalse(vm.state.value.canAdd)
            vm.onEvent(SetupEvent.RuleToggled(Rule.AS))
            vm.onEvent(SetupEvent.HandMinus)
            vm.onEvent(SetupEvent.HandPlus)
            vm.onEvent(SetupEvent.HandPlus)
            val s = vm.state.value.setup
            assertEquals(listOf(Opponent.AWA, Opponent.FANTA, Opponent.KOFI), s.opponents)
            assertFalse(Rule.AS in s.rules)
            assertEquals(TableSetup.DEFAULT_HAND + 1, s.handSize)
            assertEquals(s, repo.progress.value.solo)
            assertFalse(vm.state.value.canResume)
            vm.onEvent(SetupEvent.ResumeClicked)
            assertEquals(Route.Setup(duo = false), navigator.current)
            vm.onEvent(SetupEvent.PlayClicked)
            assertEquals(Route.Game(GameMode.Table(s, 4_242L)), navigator.current)
            repo.update { it.copy(table = SavedTable(s, 77L, SavedRun(listOf(3)))) }
            navigator.home()
            navigator.open(Route.Setup(duo = false))
            assertTrue(vm.state.value.canResume)
            vm.onEvent(SetupEvent.ResumeClicked)
            assertEquals(Route.Game(GameMode.Table(s, 77L)), navigator.current)
            vm.onEvent(SetupEvent.BackClicked)
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `a deux - la table n'a pas besoin d'adversaire et la donne libre perdue ramene a l'accueil`() =
        withMain {
            val repo = FakeProgressRepository()
            val vm = setup(repo, duo = true)
            assertTrue(vm.state.value.setup.duo)
            assertEquals(emptyList<Opponent>(), vm.state.value.setup.opponents)
            vm.onEvent(SetupEvent.OpponentToggled(Opponent.MOUSSA))
            assertEquals(listOf(Opponent.MOUSSA), repo.progress.value.duo.opponents)
            val table = game(repo, GameMode.Table(TableSetup.DUO, 9L))
            assertEquals(2, table.state.value.table.config.players)
            navigator.open(Route.Game(GameMode.Table(TableSetup.DUO, 9L)))
            table.onEvent(GameEvent.NextClicked)
            assertEquals(Route.Home, navigator.current)
        }
}
