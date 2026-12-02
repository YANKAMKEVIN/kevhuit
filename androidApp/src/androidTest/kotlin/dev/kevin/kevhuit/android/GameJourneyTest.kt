package dev.kevin.kevhuit.android

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.kevin.kevhuit.domain.ai.SeatView
import dev.kevin.kevhuit.domain.ai.Strategist
import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.model.Action
import dev.kevin.kevhuit.domain.model.TableState
import dev.kevin.kevhuit.domain.session.Match
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.ui.AndroidStore
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Parcours complet sur un vrai Android : accueil, premier défi gagné en un geste, défis suivants joués
 * comme le conseiller (rejoués en miroir : la donne est reproductible), coup refusé, échec puis donne
 * rejouée, retour système (pause), reprise après fermeture, carnet et réglages. Mesure le temps jusqu'au
 * premier geste et prend une capture à chaque étape (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private var launchedAt = 0L

    @Before
    fun launch() {
        context
            .getSharedPreferences("kevhuit", 0)
            .edit()
            .clear()
            .commit()
        // Le parcours ne dépend pas de la langue (repères de test), mais les captures restent en français.
        LanguagePreference(AndroidStore(context, "kevhuit")).select(AppLanguage.FRENCH)
        launchedAt = SystemClock.elapsedRealtime()
        scenario = ActivityScenario.launch(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_FAST, true))
    }

    @After
    fun close() = scenario.close()

    private fun ComposeTestRule.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.enabled(tag: String) = onAllNodes(hasTestTag(tag) and isEnabled()).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.waitTag(tag: String) = waitUntil(TIMEOUT) { exists(tag) }

    private fun ComposeTestRule.waitGone(tag: String) = waitUntil(TIMEOUT) { !exists(tag) }

    private fun ComposeTestRule.tap(tag: String) {
        waitTag(tag)
        // Un bouton au bas d'un écran qui défile doit d'abord être amené à l'écran.
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    private val wise: (TableState) -> Action = { Strategist.choose(SeatView(it), counting = true) }

    private val stubborn: (TableState) -> Action = { if (it.drawn != null) Action.Pass else Action.Draw }

    /** Joue à l'écran les coups de [policy] en les rejouant sur [mirror], jusqu'à la fin ou [limit] coups. */
    private fun play(
        mirror: Match,
        policy: (TableState) -> Action,
        limit: Int = Int.MAX_VALUE,
    ) {
        var moves = 0
        while (!mirror.isOver && moves < limit) {
            while (mirror.botStep() != null) Unit
            if (mirror.isOver) break
            rule.waitUntil(TIMEOUT) { rule.enabled("indice") }
            val action = policy(mirror.state)
            when (action) {
                is Action.Play -> {
                    if (action.announce) rule.tap("annonce")
                    rule.tap("carte-${action.card.id}")
                    if (rule.exists("choix-couleur")) rule.tap("couleur-${checkNotNull(action.suit).name.lowercase()}")
                }
                Action.Draw -> rule.tap("pioche")
                Action.Pass -> rule.tap("passer")
            }
            mirror.human(action)
            moves++
        }
        if (mirror.isOver) rule.waitTag(if (mirror.state.winner == 0) "victoire" else "echec")
    }

    private fun win(number: Int) {
        play(Match(Campaign.challenge(number).config), wise)
        rule.tap("suivant")
        rule.waitGone("victoire")
    }

    @Test
    fun deLAccueilAuSixiemeDefi() {
        // Premier geste : accueil, un bouton, la table. Moins de dix secondes, deux écrans.
        rule.waitTag("ecran-accueil")
        capture("01-accueil")
        rule.tap("jouer")
        val first =
            (
                Campaign
                    .challenge(1)
                    .tutorial
                    ?.script
                    ?.single() as Action.Play
            ).card
        rule.waitTag("carte-${first.id}")
        val firstGesture = SystemClock.elapsedRealtime() - launchedAt
        assertTrue("Premier geste possible après $firstGesture ms", firstGesture < FIRST_GESTURE_MS)
        capture("02-defi-1")
        rule.tap("carte-${first.id}")
        rule.waitTag("victoire")
        capture("03-victoire")
        rule.tap("suivant")
        rule.waitGone("victoire")

        // Défi 2 : la carte en main ne va pas ; la toucher est refusé, et le bandeau dit pourquoi.
        val refused = checkNotNull(Campaign.challenge(2).config.rig).hands[0].first()
        rule.tap("carte-${refused.id}")
        capture("04-refus")
        win(2)

        // Défi 3 : à force de ne rien poser, on perd ; l'échec s'explique et la donne se rejoue.
        play(Match(Campaign.challenge(3).config), stubborn)
        rule.waitTag("echec")
        capture("05-echec")
        rule.tap("rejouer")
        rule.waitGone("echec")
        win(3)
        capture("06-defi-4")
        win(4)
        win(5)

        // Défi 6 : un coup, retour système (pause), puis l'appli se ferme et reprend la donne.
        val six = Match(Campaign.challenge(6).config)
        play(six, wise, limit = 1)
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("pause-fenetre")
        capture("07-pause")
        rule.tap("accueil")
        rule.waitTag("ecran-accueil")
        capture("08-accueil-en-cours")
        scenario.recreate()
        rule.waitTag("ecran-accueil")
        rule.tap("jouer")
        rule.waitTag("ecran-partie")
        capture("09-reprise")
        play(six, wise)
        rule.tap("victoire-accueil")
        rule.waitTag("ecran-accueil")

        // Partie libre, carnet et réglages.
        rule.tap("libre")
        rule.waitTag("ecran-table")
        capture("10-partie-libre")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
        rule.tap("carnet")
        rule.waitTag("ecran-carnet")
        capture("11-carnet")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
        rule.tap("reglages")
        rule.waitTag("ecran-reglages")
        capture("12-reglages")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
    }

    private companion object {
        const val TIMEOUT = 30_000L
        const val PNG_QUALITY = 100
        const val FIRST_GESTURE_MS = 10_000L
    }
}
