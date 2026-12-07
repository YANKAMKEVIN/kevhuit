package dev.kevin.kevhuit.rendu

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevhuit.App
import dev.kevin.kevhuit.di.appModules
import dev.kevin.kevhuit.domain.ai.SeatView
import dev.kevin.kevhuit.domain.ai.Strategist
import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.model.Progress
import dev.kevin.kevhuit.domain.model.TableConfig
import dev.kevin.kevhuit.domain.model.TableState
import dev.kevin.kevhuit.domain.repository.ProgressRepository
import dev.kevin.kevhuit.domain.session.Match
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
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Base64
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Captures de référence de l'habillage : l'accueil, les réglages, le carnet, la table de partie libre,
 * une donne avec sa barre, son bandeau et ses outils, l'indice, la pause, la victoire et l'échec, sur un
 * téléphone en portrait (360 x 800 dp, deux pixels par dp). Les images sont écrites dans
 * `build/reports/captures/` (la CI les publie avec les rapports) : elles se relisent à l'œil à chaque
 * changement d'habillage.
 */
@OptIn(ExperimentalTestApi::class)
class CapturesTest {
    @BeforeTest
    fun start() {
        stopKoin()
        val store = MemoryStore().also { LanguagePreference(it).select(AppLanguage.FRENCH) }
        startKoin {
            modules(
                appModules(PlatformServices(store, NoHaptics, NoSounds, edgeSwipeBack = false), AppConfig(fast = true, version = "test")),
            )
        }
    }

    @AfterTest
    fun stop() = stopKoin()

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.enabled(tag: String) = onAllNodes(hasTestTag(tag) and isEnabled()).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    /** Écrit l'écran présent dans `build/reports/captures/[name].png`. */
    private fun ComposeUiTest.capture(name: String) {
        waitForIdle()
        val image = onRoot().captureToImage().toAwtImage()
        assertTrue(image.width >= WIDTH * SCALE && image.height >= HEIGHT * SCALE, "$name : ${image.width} x ${image.height}")
        val dir = File("build/reports/captures").apply { mkdirs() }
        val bytes = ByteArrayOutputStream().also { ImageIO.write(image, "png", it) }.toByteArray()
        File(dir, "$name.png").writeBytes(bytes)
        assertTrue(bytes.size > MIN_BYTES, "$name : image vide (${bytes.size} octets)")
        // Provisoire : l'image passe aussi par le journal de la CI, le temps de la mise au point.
        val flat = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_RGB)
        flat.createGraphics().apply {
            drawImage(image, 0, 0, null)
            dispose()
        }
        val jpeg = ByteArrayOutputStream().also { ImageIO.write(flat, "jpg", it) }.toByteArray()
        Base64
            .getEncoder()
            .encodeToString(jpeg)
            .chunked(CHUNK)
            .forEach { println("@@CAP $name $it") }
        println("@@FIN $name ${jpeg.size}")
    }

    /** Le coup du conseiller : celui qui gagne chaque défi de la campagne. */
    private val wise: (TableState) -> Action = { Strategist.choose(SeatView(it), counting = true) }

    /** Le joueur qui ne pose jamais rien : il pioche, puis passe. Il finit par perdre. */
    private val stubborn: (TableState) -> Action = { if (it.drawn != null) Action.Pass else Action.Draw }

    /** Joue la donne [config] à l'écran avec [policy], en la rejouant en miroir, jusqu'à son issue. */
    private fun ComposeUiTest.playDeal(
        config: TableConfig,
        policy: (TableState) -> Action,
    ) {
        val mirror = Match(config)
        while (!mirror.isOver) {
            while (mirror.botStep() != null) Unit
            if (mirror.isOver) break
            waitUntil(timeoutMillis = TIMEOUT) { enabled("indice") }
            val action = policy(mirror.state)
            when (action) {
                is Action.Play -> {
                    if (action.announce) tap("annonce")
                    tap("carte-${action.card.id}")
                    if (exists("choix-couleur")) tap("couleur-${assertNotNull(action.suit).name.lowercase()}")
                }
                Action.Draw -> tap("pioche")
                Action.Pass -> tap("passer")
            }
            mirror.human(action)
        }
        waitTag(if (mirror.state.winner == 0) "victoire" else "echec")
    }

    @Test
    fun `captures de reference - accueil, menus, partie, indice, pause, victoire, echec`() =
        runSkikoComposeUiTest(size = Size(WIDTH * SCALE, HEIGHT * SCALE), density = Density(SCALE)) {
            GlobalContext.get().get<ProgressRepository>().update { Progress(level = LEVEL, stars = List(LEVEL - 1) { 2 }) }
            setContent { CapturePhone { App() } }
            waitTag("ecran-accueil")
            capture("01-accueil")
            tap("reglages")
            waitTag("ecran-reglages")
            capture("06-reglages")
            tap("retour")
            tap("carnet")
            waitTag("ecran-carnet")
            capture("07-carnet")
            tap("retour")
            tap("libre")
            waitTag("ecran-table")
            capture("09-table")
            tap("retour")
            tap("jouer")
            waitTag("ecran-partie")
            waitUntil(timeoutMillis = TIMEOUT) { enabled("indice") }
            capture("02-partie")
            tap("indice")
            capture("03-indice")
            tap("pause")
            waitTag("pause-fenetre")
            capture("04-pause")
            tap("reprendre")
            playDeal(Campaign.challenge(LEVEL).config, wise)
            capture("05-victoire")
            tap("suivant")
            waitTag("ecran-partie")
            playDeal(Campaign.challenge(LEVEL + 1).config, stubborn)
            capture("08-echec")
        }

    private companion object {
        const val WIDTH = 360
        const val HEIGHT = 800
        const val SCALE = 2f
        const val TIMEOUT = 20_000L
        const val MIN_BYTES = 10_000
        const val LEVEL = 12
        const val CHUNK = 1000
    }
}

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class CaptureOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

/** L'appli dans un écran de téléphone en portrait de 360 x 800 dp. */
@Composable
private fun CapturePhone(content: @Composable () -> Unit) {
    val owner = remember { CaptureOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner) {
        Box(Modifier.size(360.dp, 800.dp)) { content() }
    }
}
