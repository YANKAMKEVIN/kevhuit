package dev.kevin.kevhuit.rendu

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevhuit.App
import dev.kevin.kevhuit.di.appModules
import dev.kevin.kevhuit.domain.model.Progress
import dev.kevin.kevhuit.domain.repository.ProgressRepository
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
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * L'habillage « dos de cartes en wax » : le paquet de l'accueil porte le verbe du jeu, et chaque
 * carte-bouton (paquet, cartes à icône, outils de la partie, fenêtre de pause) offre au doigt au moins
 * 48 dp dans ses deux dimensions.
 */
@OptIn(ExperimentalTestApi::class)
class HabillageTest {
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

    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

    /** Chaque bouton nommé de l'habillage mesure au moins 48 dp dans ses deux dimensions. */
    private fun ComposeUiTest.assertBig(tags: List<String>) {
        waitForIdle()
        tags.forEach { tag ->
            val size = onNodeWithTag(tag).fetchSemanticsNode().size
            assertTrue(size.width >= MIN_TARGET && size.height >= MIN_TARGET, "$tag : ${size.width} x ${size.height} dp")
        }
    }

    @Test
    fun `le paquet de l'accueil porte le verbe, et les cartes-boutons font au moins 48 dp`() =
        runComposeUiTest(testTimeout = 5.minutes) {
            GlobalContext.get().get<ProgressRepository>().update { Progress(level = LEVEL, stars = List(LEVEL - 1) { 2 }) }
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            assertTrue(
                onAllNodes(hasTestTag("jouer") and hasText(VERB, substring = true)).fetchSemanticsNodes().isNotEmpty(),
                "verbe absent du paquet",
            )
            assertBig(listOf("jouer", "jour", "libre", "deux", "carnet", "reglages"))
            onNodeWithTag("jouer").performClick()
            waitTag("ecran-partie")
            waitUntil(timeoutMillis = TIMEOUT) { onAllNodes(hasTestTag("indice") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
            assertBig(listOf("pause", "recommencer", "indice", "passer"))
            onNodeWithTag("pause").performClick()
            waitTag("pause-fenetre")
            assertBig(listOf("reprendre", "accueil"))
        }

    private companion object {
        const val TIMEOUT = 20_000L
        const val LEVEL = 12
        const val MIN_TARGET = 48
        const val VERB = "Donner"
    }
}

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class Resumed : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

/** L'appli dans un téléphone en portrait de 360 x 800 dp (densité 1 : un pixel vaut un dp). */
@Composable
private fun Phone(content: @Composable () -> Unit) {
    val owner = remember { Resumed() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner) {
        Box(Modifier.size(360.dp, 800.dp)) { content() }
    }
}
