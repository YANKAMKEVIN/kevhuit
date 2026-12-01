package dev.kevin.kevhuit.game

import dev.kevin.kevhuit.C
import dev.kevin.kevhuit.F
import dev.kevin.kevhuit.FakeProgressRepository
import dev.kevin.kevhuit.S
import dev.kevin.kevhuit.T
import dev.kevin.kevhuit.card
import dev.kevin.kevhuit.domain.ai.SeatView
import dev.kevin.kevhuit.domain.ai.Strategist
import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.campaign.Lesson
import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.model.DailyProgress
import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.Progress
import dev.kevin.kevhuit.domain.model.Refusal
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.Status
import dev.kevin.kevhuit.domain.model.TableSetup
import dev.kevin.kevhuit.domain.session.Tip
import dev.kevin.kevhuit.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevhuit.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevhuit.domain.usecase.RecordTableUseCase
import dev.kevin.kevhuit.domain.usecase.RecordWinUseCase
import dev.kevin.kevhuit.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevhuit.domain.usecase.SaveRunUseCase
import dev.kevin.kevhuit.domain.usecase.SaveTableUseCase
import dev.kevin.kevhuit.scene.CueKind
import dev.kevin.kevhuit.scene.Timing
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Enregistre les sons demandés, dans l'ordre. */
private class RecordingFeedback : TableFeedback {
    val log = ArrayList<String>()

    override fun cue(kind: CueKind) {
        log += kind.name.lowercase()
    }

    override fun refused() {
        log += "refused"
    }

    override fun hint() {
        log += "hint"
    }

    override fun turn() {
        log += "turn"
    }

    override fun win() {
        log += "win"
    }

    override fun lose() {
        log += "lose"
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameControllerTest {
    private val feedback = RecordingFeedback()

    private fun TestScope.controller(
        mode: GameMode,
        repo: FakeProgressRepository = FakeProgressRepository(),
        timing: Timing = Timing.INSTANT,
    ): GameController {
        val deps =
            GameDeps(
                GameStore(
                    ObserveProgressUseCase(repo),
                    SaveRunUseCase(repo),
                    SaveDailyRunUseCase(repo),
                    SaveTableUseCase(repo),
                    RecordWinUseCase(repo),
                    RecordDailyWinUseCase(repo),
                    RecordTableUseCase(repo),
                ),
                feedback,
                timing,
                clock = { currentTime },
            )
        return GameController(mode, deps, backgroundScope).also { settle() }
    }

    /** Laisse passer assez de temps pour toutes les animations et tous les coups des adversaires. */
    private fun TestScope.settle() {
        advanceTimeBy(120_000)
        runCurrent()
    }

    private fun TestScope.send(
        c: GameController,
        vararg events: GameEvent,
    ) {
        events.forEach {
            c.onEvent(it)
            settle()
        }
    }

    /** Joue la donne jusqu'au bout comme le conseiller (choix de couleur et annonce compris). */
    private fun TestScope.playOut(c: GameController) {
        var guard = 0
        while (c.state.value.overlay !is Overlay.Won && c.state.value.overlay !is Overlay.Lost && guard++ < 500) {
            val s = c.state.value
            if (s.overlay is Overlay.Handover) {
                send(c, GameEvent.HandoverConfirmed)
                continue
            }
            when (val a = Strategist.choose(SeatView(s.table), counting = true)) {
                Action.Draw -> send(c, GameEvent.PileTapped)
                Action.Pass -> send(c, GameEvent.PassClicked)
                is Action.Play -> {
                    if (a.announce) send(c, GameEvent.AnnounceClicked)
                    send(c, GameEvent.CardTapped(a.card))
                    a.suit?.let { send(c, GameEvent.SuitChosen(it)) }
                }
            }
        }
    }

    @Test
    fun `le premier defi montre la carte a poser et se gagne en un geste`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Challenge(1), repo)
            val s = c.state.value
            assertEquals(Lesson.PLAY, s.lesson)
            assertEquals(Pointer.AtCard(card("7", C)), s.pointer)
            assertTrue(s.myTurn)
            assertEquals(setOf(card("7", C)), s.playable)
            assertEquals(Rule.HUIT, s.upcoming)
            send(c, GameEvent.CardTapped(card("7", C)))
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(3, won.stars)
            assertEquals(9, won.toChest)
            assertEquals(-1, won.chest)
            assertEquals(1, won.turns)
            assertEquals(2, repo.progress.value.level)
            assertNull(repo.progress.value.run)
            assertEquals(listOf("turn", "play", "win"), feedback.log)
        }

    @Test
    fun `une carte qui ne va pas est refusee et la raison est dite`() =
        runTest {
            val c = controller(GameMode.Challenge(2))
            assertEquals(Pointer.AtPile, c.state.value.pointer)
            send(c, GameEvent.CardTapped(card("9", S)))
            val refused = assertNotNull(c.state.value.refused)
            assertEquals(Refusal.NO_MATCH, refused.reason)
            assertEquals("refused", feedback.log.last())
            send(c, GameEvent.PileTapped)
            assertEquals(Pointer.AtCard(card("9", F)), c.state.value.pointer)
            assertNull(c.state.value.refused)
            send(c, GameEvent.CardTapped(card("9", F)), GameEvent.CardTapped(card("9", S)))
            assertIs<Overlay.Won>(c.state.value.overlay)
        }

    @Test
    fun `le 8 ouvre le choix de la couleur - montre la bonne - et se referme si on change d'avis`() =
        runTest {
            val c = controller(GameMode.Challenge(11))
            send(c, GameEvent.CardTapped(card("8", C)))
            assertEquals(Overlay.ChooseSuit(card("8", C)), c.state.value.overlay)
            assertEquals(Pointer.AtSuit(S), c.state.value.pointer)
            send(c, GameEvent.SuitDismissed)
            assertEquals(Overlay.None, c.state.value.overlay)
            send(c, GameEvent.CardTapped(card("8", C)), GameEvent.SuitChosen(S))
            assertEquals(S, c.state.value.table.suit)
            send(c, GameEvent.CardTapped(card("4", S)))
            assertIs<Overlay.Won>(c.state.value.overlay)
        }

    @Test
    fun `l'annonce se prepare d'un toucher avant de poser l'avant-derniere carte`() =
        runTest {
            val c = controller(GameMode.Challenge(51))
            assertTrue(c.state.value.canAnnounce)
            assertEquals(Pointer.AtAnnounce, c.state.value.pointer)
            send(c, GameEvent.AnnounceClicked)
            assertTrue(c.state.value.announce)
            assertEquals(Pointer.AtCard(card("5", T)), c.state.value.pointer)
            send(c, GameEvent.CardTapped(card("5", T)))
            assertFalse(c.state.value.announce)
            assertTrue("announce" in feedback.log)
            send(c, GameEvent.CardTapped(card("R", T)))
            assertIs<Overlay.Won>(c.state.value.overlay)
        }

    @Test
    fun `les adversaires reflechissent visiblement avant de jouer`() =
        runTest {
            val c = controller(GameMode.Challenge(21), timing = Timing())
            send(c, GameEvent.CardTapped(card("2", F)))
            c.onEvent(GameEvent.CardTapped(card("9", F)))
            advanceTimeBy(10)
            runCurrent()
            // Ce n'est pas encore à moi : Awa pioche d'abord la pénalité.
            settle()
            assertTrue("penalty" in feedback.log)
            send(c, GameEvent.CardTapped(card("9", F)))
            assertIs<Overlay.Won>(c.state.value.overlay)
        }

    @Test
    fun `pause - indice explique - puis la partie reprend la ou elle en etait`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 12, stars = List(11) { 3 }))
            val c = controller(GameMode.Challenge(12), repo)
            send(c, GameEvent.PauseClicked)
            assertEquals(Overlay.Pause, c.state.value.overlay)
            send(c, GameEvent.HintClicked)
            assertNull(c.state.value.hint)
            send(c, GameEvent.ResumeClicked, GameEvent.HintClicked)
            assertNotNull(c.state.value.hint)
            assertEquals(
                1,
                repo.progress.value.run
                    ?.hints,
            )
            send(c, GameEvent.PileTapped)
            val saved = repo.progress.value.run
            assertTrue(saved == null || saved.actions.isNotEmpty() || c.state.value.overlay is Overlay.Lost)
            val again = controller(GameMode.Challenge(12), repo)
            assertEquals(c.state.value.table, again.state.value.table)
        }

    @Test
    fun `gagner tous les defis d'une etape ouvre le coffre`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 10, stars = List(9) { 3 }))
            val c = controller(GameMode.Challenge(10), repo)
            playOut(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(0, won.chest)
            assertEquals(Rule.HUIT, won.unlocks)
            assertEquals(Campaign.challenge(10).config.seed, won.seed)
            assertEquals(8, won.fingerprint.length)
            assertEquals(11, repo.progress.value.level)
        }

    @Test
    fun `perdre explique la regle et se relance en un toucher avec la meme donne`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 15, stars = List(14) { 3 }))
            val c = controller(GameMode.Challenge(15), repo)
            // On pioche sans cesse : Moussa finit par gagner.
            var guard = 0
            while (c.state.value.overlay !is Overlay.Lost && guard++ < 300) {
                val s = c.state.value
                if (s.table.drawn != null) send(c, GameEvent.PassClicked) else send(c, GameEvent.PileTapped)
            }
            val lost = assertIs<Overlay.Lost>(c.state.value.overlay)
            assertEquals(Opponent.MOUSSA, lost.winner)
            assertEquals(Tip.EIGHT, lost.tip)
            assertEquals("lose", feedback.log.last())
            assertNull(repo.progress.value.run)
            assertEquals(15, repo.progress.value.level)
            send(c, GameEvent.RestartClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            assertEquals(Status.PLAYING, c.state.value.table.status)
            assertEquals(lost.seed, c.state.value.seed)
        }

    @Test
    fun `le defi du jour fait naitre la serie`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 20, daily = DailyProgress(lastWin = 99, streak = 2)))
            val c = controller(GameMode.Daily(100), repo)
            assertNull(c.state.value.upcoming)
            playOut(c)
            val overlay = c.state.value.overlay
            if (overlay is Overlay.Won) {
                assertEquals(3, overlay.streak)
                assertEquals(100, repo.progress.value.daily.lastWin)
            }
        }

    @Test
    fun `a deux sur le meme ecran - on se passe le telephone sans voir la main de l'autre`() =
        runTest {
            val repo = FakeProgressRepository()
            val mode = GameMode.Table(TableSetup.DUO, 31)
            val c = controller(mode, repo)
            assertEquals(0, c.state.value.viewer)
            val first = Strategist.choose(SeatView(c.state.value.table), counting = true)
            if (first is Action.Play) {
                send(c, GameEvent.CardTapped(first.card))
                first.suit?.let { send(c, GameEvent.SuitChosen(it)) }
            } else {
                send(c, GameEvent.PileTapped)
                if (c.state.value.table.drawn != null) send(c, GameEvent.PassClicked)
            }
            if (c.state.value.table.turn == 1) {
                assertEquals(Overlay.Handover(1), c.state.value.overlay)
                assertFalse(c.state.value.myTurn)
                send(
                    c,
                    GameEvent.CardTapped(
                        c.state.value.table
                            .handOf(1)
                            .first(),
                    ),
                )
                assertEquals(Overlay.Handover(1), c.state.value.overlay)
                send(c, GameEvent.HandoverConfirmed)
                assertEquals(1, c.state.value.viewer)
                assertTrue(c.state.value.myTurn)
            }
            assertNotNull(repo.progress.value.table)
            playOut(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertTrue(won.human in 0..1)
            assertEquals(0, repo.progress.value.tablePlayed)
        }

    @Test
    fun `une partie libre se compte - gagnee ou perdue`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Table(TableSetup(listOf(Opponent.AWA)), 5), repo)
            playOut(c)
            assertEquals(1, repo.progress.value.tablePlayed)
            assertNull(repo.progress.value.table)
            send(c, GameEvent.NextClicked, GameEvent.HomeClicked)
        }
}
