package dev.kevin.kevhuit.presentation.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevhuit.domain.usecase.NewSeedUseCase
import dev.kevin.kevhuit.game.GameController
import dev.kevin.kevhuit.game.GameDeps
import dev.kevin.kevhuit.game.GameEvent
import dev.kevin.kevhuit.game.GameMode
import dev.kevin.kevhuit.game.GameUiState
import dev.kevin.kevhuit.game.Overlay
import dev.kevin.kevhuit.presentation.GameClock
import dev.kevin.kevhuit.presentation.feedback.GameFeedback
import dev.kevin.kevhuit.presentation.navigation.AppNavigator
import dev.kevin.kevhuit.presentation.navigation.Route
import dev.kevin.kevhuit.scene.TableScene
import kotlinx.coroutines.flow.StateFlow

/** Une partie à l'écran : le déroulé vit dans [GameController] (Kotlin pur), ici la navigation. */
class GameViewModel(
    mode: GameMode,
    deps: GameDeps,
    private val navigator: AppNavigator,
    private val feedback: GameFeedback,
    private val clock: GameClock,
    private val newSeed: NewSeedUseCase,
) : ViewModel() {
    private val controller = GameController(mode, deps, viewModelScope)

    val state: StateFlow<GameUiState> = controller.state

    val scene: TableScene get() = controller.scene

    /** Dos de cartes choisi dans le carnet. */
    val back: Int =
        deps.store
            .observeProgress()
            .value.back

    fun now(): Long = clock.now()

    fun onEvent(event: GameEvent) {
        when (event) {
            GameEvent.NextClicked -> next()
            GameEvent.HomeClicked -> navigator.home()
            else -> controller.onEvent(event)
        }
    }

    /** Retour système : ouvre la pause, ou la referme ; ailleurs, retour à l'accueil. */
    fun onBack() {
        when (state.value.overlay) {
            Overlay.None -> controller.onEvent(GameEvent.PauseClicked)
            Overlay.Pause -> controller.onEvent(GameEvent.ResumeClicked)
            is Overlay.ChooseSuit -> controller.onEvent(GameEvent.SuitDismissed)
            else -> navigator.home()
        }
    }

    fun starShown(index: Int) = feedback.star(index)

    fun chestShown() = feedback.chest()

    /** Après une victoire : défi suivant, nouvelle donne libre (même table), ou accueil après le défi du jour. */
    private fun next() {
        if (state.value.overlay !is Overlay.Won) {
            navigator.home()
            return
        }
        when (val mode = controller.mode) {
            is GameMode.Challenge -> navigator.replace(Route.Game(GameMode.Challenge(mode.number + 1)))
            is GameMode.Table -> navigator.replace(Route.Game(GameMode.Table(mode.setup, newSeed())))
            is GameMode.Daily -> navigator.home()
        }
    }
}
