package dev.kevin.kevhuit.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import dev.kevin.kevhuit.game.GameEvent
import dev.kevin.kevhuit.game.GameUiState
import dev.kevin.kevhuit.game.Overlay
import dev.kevin.kevhuit.game.Pointer
import dev.kevin.kevhuit.scene.HandOrder
import dev.kevin.kevhuit.scene.TableGeometry
import dev.kevin.kevhuit.scene.TableScene
import dev.kevin.kevhuit.ui.cards.CardInk
import dev.kevin.kevhuit.ui.components.GhostHand
import dev.kevin.kevhuit.ui.components.LocalAnimated
import dev.kevin.kevhuit.ui.text.StateText
import dev.kevin.kevhuit.ui.text.cardIndices
import dev.kevin.kevhuit.ui.text.cardLabel
import dev.kevin.kevhuit.ui.text.discardLabel
import dev.kevin.kevhuit.ui.text.pileLabel
import dev.kevin.kevhuit.ui.text.stateText
import dev.kevin.kevhuit.ui.theme.Dimens
import dev.kevin.kevhuit.ui.theme.MaquisTheme
import dev.kevin.kevhuit.ui.wax.Imprime
import dev.kevin.kevhuit.ui.wax.rememberWax
import kotlin.math.roundToInt
import dev.kevin.kevhuit.scene.Box as Area

/** Les textes que la table écrit elle-même (noms, bulles), déjà traduits, et leurs styles. */
class TableLabels(
    private val names: List<String>,
    val announce: String,
    val forgot: String,
    val pass: String,
    val nameStyle: TextStyle,
    val countStyle: TextStyle,
    val penaltyStyle: TextStyle,
    val bubbleStyle: TextStyle,
) {
    fun name(seat: Int): String = names.getOrElse(seat) { "" }
}

/**
 * La table : dessinée d'après la scène à l'instant présent, elle ne redessine en continu que pendant
 * qu'une animation court (ou qu'une carte conseillée brille) ; au repos, elle ne coûte rien. Chaque
 * carte de la main et la pioche sont aussi des cibles tactiles lisibles par un lecteur d'écran.
 */
@Composable
fun TableView(
    state: GameUiState,
    scene: TableScene,
    now: () -> Long,
    back: Int,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val animated = LocalAnimated.current
    var frame by remember { mutableLongStateOf(now()) }
    val glowing = animated && (state.hint?.card != null || state.pointer != null || state.thinking != null)
    LaunchedEffect(state.table, state.refused?.stamp, state.viewer, state.overlay, glowing) {
        do {
            withFrameNanos { }
            frame = now()
        } while (scene.animating(frame) || glowing)
    }
    val measurer = rememberTextMeasurer(cacheSize = TEXT_CACHE)
    val labels = tableLabels(state)
    val type = MaquisTheme.type
    val indices = cardIndices()
    val mat = rememberWax(Imprime.TAPIS)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val minTarget = with(density) { Dimens.minTarget.toPx() }
        val g =
            remember(constraints.maxWidth, constraints.maxHeight, state.table.config.players, state.viewer) {
                TableGeometry(
                    constraints.maxWidth.toFloat(),
                    constraints.maxHeight.toFloat(),
                    state.table.config.players,
                    state.viewer,
                    minTarget,
                )
            }
        val paint = TablePaint(CardInk(measurer, type.number, indices), labels, back, animated, mat)
        Canvas(Modifier.fillMaxSize().testTag("table")) { drawTable(g, state, scene, frame, paint) }
        Targets(g, state, onEvent)
        val pointed = pointerArea(g, state)
        if (pointed != null) {
            val hand = with(density) { Dimens.hand.toPx() }
            GhostHand(
                Modifier.offset {
                    IntOffset(
                        (pointed.center.x - hand * HAND_TIP_X).roundToInt(),
                        (pointed.center.y - hand * HAND_TIP_Y).roundToInt(),
                    )
                },
            )
        }
    }
}

/** Où la main fantôme du tutoriel pointe sur la table (une carte ou la pioche), s'il y a lieu. */
private fun pointerArea(
    g: TableGeometry,
    state: GameUiState,
): Area? {
    if (state.overlay != Overlay.None) return null
    return when (val p = state.pointer) {
        is Pointer.AtCard -> {
            val hand = HandOrder.of(state.table.handOf(state.viewer))
            val i = hand.indexOf(p.card)
            if (i < 0) null else g.handCard(i, hand.size)
        }
        Pointer.AtPile -> g.pileBox
        else -> null
    }
}

/** Les cibles tactiles : chaque carte de la main (sa partie visible, 44 dp au moins) et la pioche. */
@Composable
private fun Targets(
    g: TableGeometry,
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    if (state.overlay is Overlay.Handover) return
    val hand = HandOrder.of(state.table.handOf(state.viewer))
    val playable = stateText(StateText.PLAYABLE)
    val waiting = stateText(StateText.NOT_PLAYABLE)
    hand.forEachIndexed { i, card ->
        val area = g.handTarget(i, hand.size)
        val lift = liftOf(state, card, g)
        Target(
            Area(area.x, area.y - lift, area.w, area.h),
            "carte-${card.id}",
            cardLabel(card),
            if (card in state.playable) playable else waiting,
        ) { onEvent(GameEvent.CardTapped(card)) }
    }
    Target(g.pileBox, "pioche", pileLabel(state.table.pile.size), null) { onEvent(GameEvent.PileTapped) }
    Target(g.discardBox, "defausse", discardLabel(state), null, onClick = null)
}

@Composable
private fun Target(
    area: Area,
    tag: String,
    label: String,
    status: String?,
    onClick: (() -> Unit)?,
) {
    val density = LocalDensity.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .offset { IntOffset(area.x.roundToInt(), area.y.roundToInt()) }
            .size(with(density) { area.w.toDp() }, with(density) { area.h.toDp() })
            .testTag(tag)
            .semantics {
                contentDescription = label
                if (status != null) stateDescription = status
            }.then(
                if (onClick == null) {
                    Modifier
                } else {
                    Modifier.clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                        onClick()
                    }
                },
            ),
    )
}

private const val TEXT_CACHE = 64
private const val HAND_TIP_X = 0.38f
private const val HAND_TIP_Y = 0.12f
