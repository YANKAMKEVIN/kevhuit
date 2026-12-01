package dev.kevin.kevhuit.ui.game

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevhuit.game.GameEvent
import dev.kevin.kevhuit.game.GameMode
import dev.kevin.kevhuit.game.GameUiState
import dev.kevin.kevhuit.game.Overlay
import dev.kevin.kevhuit.presentation.game.GameViewModel
import dev.kevin.kevhuit.scene.TableScene
import dev.kevin.kevhuit.ui.components.ScreenBackground
import dev.kevin.kevhuit.ui.theme.Spacing
import dev.kevin.kit.ui.KeepScreenOn
import dev.kevin.kit.ui.PlatformBackHandler
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun GameScreen(
    mode: GameMode,
    viewModel: GameViewModel = koinViewModel { parametersOf(mode) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    KeepScreenOn()
    PlatformBackHandler(enabled = true) { viewModel.onBack() }
    GameScreenContent(
        state,
        viewModel.scene,
        viewModel::now,
        viewModel.back,
        viewModel::onEvent,
        viewModel::starShown,
        viewModel::chestShown,
    )
}

/**
 * L'écran de jeu. De haut en bas, toujours au même endroit : la barre de la donne, le bandeau de
 * conseil (hauteur fixe : la table ne bouge jamais), la table, puis les trois outils sous le pouce.
 * Les fenêtres (pause, couleur du 8, passage du téléphone, issue) s'ouvrent par-dessus, sur un voile.
 */
@Composable
fun GameScreenContent(
    state: GameUiState,
    scene: TableScene,
    now: () -> Long,
    back: Int,
    onEvent: (GameEvent) -> Unit,
    onStar: (Int) -> Unit = {},
    onChest: () -> Unit = {},
) {
    ScreenBackground(Modifier.testTag("ecran-partie")) {
        Column(Modifier.fillMaxSize()) {
            GameTopBar(state, onEvent)
            MessageStrip(state)
            TableView(
                state = state,
                scene = scene,
                now = now,
                back = back,
                onEvent = onEvent,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.s),
            )
            GameToolBar(state, onEvent)
        }
        when (val overlay = state.overlay) {
            Overlay.None -> Unit
            Overlay.Pause -> PauseSheet(state, onEvent)
            is Overlay.ChooseSuit -> SuitPicker(state, onEvent)
            is Overlay.Handover -> HandoverSheet(overlay, onEvent)
            is Overlay.Won -> WinOverlay(overlay, state, onEvent, onStar, onChest)
            is Overlay.Lost -> LostOverlay(overlay, onEvent)
        }
    }
}
