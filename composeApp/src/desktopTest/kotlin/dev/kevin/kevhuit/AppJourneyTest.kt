package dev.kevin.kevhuit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevhuit.di.appModules
import dev.kevin.kevhuit.domain.ai.SeatView
import dev.kevin.kevhuit.domain.ai.Strategist
import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.campaign.Daily
import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.model.Progress
import dev.kevin.kevhuit.domain.model.TableConfig
import dev.kevin.kevhuit.domain.model.TableState
import dev.kevin.kevhuit.domain.repository.ProgressRepository
import dev.kevin.kevhuit.domain.session.Match
import dev.kevin.kevhuit.domain.usecase.TodayUseCase
import dev.kevin.kevhuit.presentation.AppConfig
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * Parcours de l'interface complète (bureau, écran de téléphone en portrait) : du premier lancement au
 * premier coffre, avec coup refusé, échec puis donne rejouée, pause, reprise, défi du jour, partie à
 * deux, carnet et réglages. Les coups sont ceux du conseiller, rejoués en miroir sur une donne en
 * Kotlin pur : la donne étant reproductible, le miroir et l'écran restent d'accord du début à la fin.
 * Puis les contrôles d'ergonomie de la grille QA : écrans avant de jouer, taille des cibles, place du
 * bouton principal, aucun toucher sans effet.
 */
@OptIn(ExperimentalTestApi::class)
class AppJourneyTest {
    @BeforeTest
    fun start() {
        stopKoin()
        startKoin {
            modules(
                appModules(
                    PlatformServices(frenchStore(), NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, version = "test"),
                ),
            )
        }
    }

    @AfterTest
    fun stop() = stopKoin()

    /** Le parcours se joue en français, quelle que soit la langue du poste. */
    private fun frenchStore() = MemoryStore().also { LanguagePreference(it).select(AppLanguage.FRENCH) }

    private val progress: Progress
        get() =
            GlobalContext
                .get()
                .get<ProgressRepository>()
                .progress.value

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.enabled(tag: String) = onAllNodes(hasTestTag(tag) and isEnabled()).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

    private fun ComposeUiTest.waitGone(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { !exists(tag) }

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        // Un bouton au bas d'un écran qui défile doit d'abord être amené à l'écran.
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    /** Le coup du conseiller (Kofi) : celui qui gagne chaque défi de la campagne. */
    private val wise: (TableState) -> Action = { Strategist.choose(SeatView(it), counting = true) }

    /** Le coup du joueur qui ne pose jamais rien : il pioche, puis passe. Il finit par perdre. */
    private val stubborn: (TableState) -> Action = { if (it.drawn != null) Action.Pass else Action.Draw }

    /**
     * Joue la donne [config] à l'écran avec [policy], en la rejouant en miroir ; s'arrête à la victoire ou à
     * l'échec, ou après [limit] coups du joueur.
     */
    private fun ComposeUiTest.playDeal(
        config: TableConfig,
        policy: (TableState) -> Action,
        limit: Int = Int.MAX_VALUE,
    ): Match {
        val mirror = Match(config)
        var moves = 0
        while (!mirror.isOver && moves < limit) {
            while (mirror.botStep() != null) Unit
            if (mirror.isOver) break
            waitUntil(timeoutMillis = TIMEOUT) { enabled("indice") }
            val action = policy(mirror.state)
            perform(action)
            mirror.human(action)
            moves++
        }
        if (mirror.isOver) waitTag(if (mirror.state.winner == 0) "victoire" else "echec")
        return mirror
    }

    private fun ComposeUiTest.perform(action: Action) {
        when (action) {
            is Action.Play -> {
                if (action.announce) tap("annonce")
                tap("carte-${action.card.id}")
                if (exists("choix-couleur")) tap("couleur-${assertNotNull(action.suit).name.lowercase()}")
            }
            Action.Draw -> tap("pioche")
            Action.Pass -> tap("passer")
        }
    }

    private fun ComposeUiTest.win(config: TableConfig) {
        val mirror = playDeal(config, wise)
        assertEquals(0, mirror.state.winner)
    }

    @Test
    fun `du premier lancement au premier coffre - puis defi du jour - partie a deux - carnet et reglages`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            firstChallenges()
            loseThenReplay()
            pauseThenResume()
            reachFirstChest()
            dailyRun()
            duoTable()
            albumAndSettings()
        }

    /** Un écran, un bouton : le premier défi se gagne en un geste. Au deuxième, un coup refusé se dit. */
    private fun ComposeUiTest.firstChallenges() {
        waitTag("ecran-accueil")
        assertFalse(enabled("jour"))
        tap("jouer")
        waitTag("ecran-partie")
        assertTrue(exists("conseil"))
        val first = Campaign.challenge(1)
        assertEquals(1, first.tutorial?.script?.size)
        tap("carte-${(first.tutorial?.script?.single() as Action.Play).card.id}")
        waitTag("victoire")
        assertEquals(2, progress.level)
        assertEquals(listOf(3), progress.stars)
        next()

        // Défi 2 : la carte en main ne va pas ; la toucher est refusé et le bandeau dit pourquoi.
        val two = Campaign.challenge(2)
        val card =
            two.config.rig!!
                .hands[0]
                .first()
        tap("carte-${card.id}")
        assertTrue(exists("conseil"))
        assertNull(progress.run)
        win(two.config)
        next()
    }

    /** Défi 3 : à force de ne rien poser, on perd ; l'échec s'explique et la même donne se rejoue d'un toucher. */
    private fun ComposeUiTest.loseThenReplay() {
        val three = Campaign.challenge(3)
        val lost = playDeal(three.config, stubborn)
        assertTrue(lost.state.winner != 0)
        assertTrue(exists("graine"))
        tap("rejouer")
        waitGone("echec")
        assertNull(progress.run)
        win(three.config)
        next()
    }

    /** Défi 4 : quelques coups, pause, accueil ; la donne est gardée et reprend là où elle en était. */
    private fun ComposeUiTest.pauseThenResume() {
        val config = Campaign.challenge(4).config
        val mirror = playDeal(config, wise, limit = 1)
        tap("pause")
        waitTag("pause-fenetre")
        tap("reprendre")
        waitGone("pause-fenetre")
        tap("pause")
        tap("accueil")
        waitTag("ecran-accueil")
        assertEquals(mirror.snapshot().actions, progress.run?.actions)
        tap("jouer")
        waitTag("ecran-partie")
        while (mirror.botStep() != null) Unit
        waitUntil(timeoutMillis = TIMEOUT) { enabled("indice") }
        tap("indice")
        waitUntil(timeoutMillis = TIMEOUT) { progress.run?.hints == 1 }
        // La donne reprend : le miroir continue de la même position.
        while (!mirror.isOver) {
            while (mirror.botStep() != null) Unit
            if (mirror.isOver) break
            waitUntil(timeoutMillis = TIMEOUT) { enabled("indice") }
            val action = wise(mirror.state)
            perform(action)
            mirror.human(action)
        }
        waitTag("victoire")
        assertTrue(progress.stars.last() <= 2)
        next()
    }

    /** Jusqu'au défi 10 : le coffre de la première étape s'ouvre (et un nouveau dos de cartes). */
    private fun ComposeUiTest.reachFirstChest() {
        for (n in FIRST_FREE..Campaign.STAGE) {
            win(Campaign.challenge(n).config)
            if (n < Campaign.STAGE) next()
        }
        assertTrue(exists("coffre"))
        assertEquals(Campaign.STAGE + 1, progress.level)
        tap("victoire-accueil")
        waitTag("ecran-accueil")
    }

    /** Défi du jour : une victoire fait naître la série, puis il se ferme jusqu'à demain. */
    private fun ComposeUiTest.dailyRun() {
        val day = GlobalContext.get().get<TodayUseCase>()()
        assertTrue(enabled("jour"))
        tap("jour")
        waitTag("ecran-partie")
        win(Daily.config(day))
        assertEquals(1, progress.daily.streak)
        tap("suivant")
        waitTag("ecran-accueil")
        assertFalse(enabled("jour"))
    }

    /** À deux : on se passe le téléphone, la main de l'autre reste cachée tant qu'il ne l'a pas pris. */
    private fun ComposeUiTest.duoTable() {
        tap("deux")
        waitTag("ecran-table")
        tap("distribuer")
        waitTag("ecran-partie")
        waitUntil(timeoutMillis = TIMEOUT) { enabled("indice") }
        tap("pioche")
        if (enabled("passer")) tap("passer")
        waitTag("passage")
        tap("je-joue")
        waitGone("passage")
        waitUntil(timeoutMillis = TIMEOUT) { enabled("indice") }
        assertNotNull(progress.table)
        tap("pause")
        tap("accueil")
        waitTag("ecran-accueil")
    }

    private fun ComposeUiTest.albumAndSettings() {
        tap("carnet")
        waitTag("ecran-carnet")
        assertTrue(exists("etape-0"))
        tap("dos-1")
        assertEquals(1, progress.back)
        tap("retour")
        waitTag("ecran-accueil")
        tap("reglages")
        waitTag("ecran-reglages")
        tap("vibrations")
        assertFalse(progress.settings.haptics)
        tap("retour")
        waitTag("ecran-accueil")
    }

    private fun ComposeUiTest.next() {
        tap("suivant")
        waitGone("victoire")
    }

    @Test
    fun `ergonomie - un seul ecran avant de jouer - bouton principal sous le pouce - cibles d'au moins 44 dp`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")

            // Le bouton principal : au moins 240 x 52 dp, centré entre 70 et 80 % de la hauteur.
            val play = onNodeWithTag("jouer").fetchSemanticsNode()
            assertTrue(play.size.width >= MAIN_WIDTH && play.size.height >= MAIN_HEIGHT, "bouton principal : ${play.size}")
            val center = play.boundsInRoot.center.y / PHONE_HEIGHT
            assertTrue(center in MAIN_FROM..MAIN_TO, "bouton principal à ${center * PERCENT} % de la hauteur")
            assertTargets("accueil")

            // Un toucher, et on joue : la table est le deuxième écran, et une carte suffit à gagner.
            tap("jouer")
            waitTag("ecran-partie")
            assertTargets("défi 1")
            tap("pause")
            waitTag("pause-fenetre")
            assertTargets("pause")
            tap("reprendre")
            val card =
                (
                    Campaign
                        .challenge(1)
                        .tutorial
                        ?.script
                        ?.single() as Action.Play
                ).card
            tap("carte-${card.id}")
            waitTag("victoire")
            assertTargets("victoire")
        }

    @Test
    fun `ergonomie - les cibles restent assez grandes avec les plus grosses mains et quatre joueurs`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            for (level in listOf(Campaign.STAGE * 2 + 5, Campaign.STAGE * 4 + 5, Campaign.LEVELS)) {
                GlobalContext.get().get<ProgressRepository>().update { Progress(level = level, stars = List(level - 1) { 1 }) }
                waitForIdle()
                tap("jouer")
                waitTag("ecran-partie")
                assertTargets("défi $level")
                // Une main qui grossit à force de piocher : les cartes restent touchables, puis l'échec aussi.
                playDeal(Campaign.challenge(level).config, stubborn, limit = GROW_MOVES)
                assertTargets("défi $level, main pleine")
                if (exists("echec")) {
                    tap("echec-accueil")
                } else {
                    tap("pause")
                    tap("accueil")
                }
                waitTag("ecran-accueil")
            }
        }

    @Test
    fun `aucun toucher sans effet a l'accueil - chaque bouton mene quelque part`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            GlobalContext.get().get<ProgressRepository>().update { Progress(level = 12, stars = List(11) { 2 }) }
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            val clickable = onAllNodes(hasClickAction()).fetchSemanticsNodes().size
            val destinations =
                listOf(
                    "jouer" to "ecran-partie",
                    "jour" to "ecran-partie",
                    "libre" to "ecran-table",
                    "deux" to "ecran-table",
                    "carnet" to "ecran-carnet",
                    "reglages" to "ecran-reglages",
                )
            assertEquals(destinations.size, clickable)
            destinations.forEach { (button, screen) ->
                tap(button)
                waitTag(screen)
                if (screen == "ecran-partie") {
                    tap("pause")
                    tap("accueil")
                } else {
                    tap("retour")
                }
                waitTag("ecran-accueil")
            }
        }

    /** Toute cible tactile à l'écran mesure au moins 44 dp dans ses deux dimensions. */
    private fun ComposeUiTest.assertTargets(where: String) {
        waitForIdle()
        val nodes = onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue(nodes.isNotEmpty(), "$where : aucune cible")
        nodes.forEach { node ->
            val size = node.size
            assertTrue(size.width >= MIN_TARGET && size.height >= MIN_TARGET, "$where : cible de ${size.width} x ${size.height} dp")
        }
    }

    private companion object {
        const val TIMEOUT = 20_000L
        const val FIRST_FREE = 5
        const val GROW_MOVES = 12
        const val MIN_TARGET = 44
        const val MAIN_WIDTH = 240
        const val MAIN_HEIGHT = 52
        const val MAIN_FROM = 0.72f
        const val MAIN_TO = 0.79f
        const val PERCENT = 100
        val TEST_TIMEOUT = 10.minutes
    }
}

private const val PHONE_WIDTH = 360
private const val PHONE_HEIGHT = 800

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

/** L'appli dans un petit écran de téléphone en portrait, 360 x 800 dp (densité 1 : un pixel vaut un dp). */
@Composable
private fun Phone(content: @Composable () -> Unit) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner) {
        Box(Modifier.size(PHONE_WIDTH.dp, PHONE_HEIGHT.dp)) { content() }
    }
}
