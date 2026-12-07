package dev.kevin.kevhuit.ui.wax

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import dev.kevin.kevhuit.ui.components.LocalAnimated

/**
 * Le mouvement du jeu au repos : l'éventail de cartes respire, il s'ouvre et se referme de quelques
 * degrés, comme dans la main d'un joueur qui hésite. La valeur va de 0 (fermé) à 1 (ouvert) ; elle reste
 * à mi-course quand les animations sont coupées. Seule la rotation des calques change : rien n'est
 * redessiné.
 */
@Composable
fun rememberSouffle(periodMs: Int = BREATH_MS): State<Float> {
    if (!LocalAnimated.current) return remember { mutableFloatStateOf(REST) }
    return rememberInfiniteTransition(label = "souffle").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(periodMs, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "souffle",
    )
}

/**
 * L'éventail de l'accueil : [count] dos de cartes en wax pivotant sur leur pied, de largeur [card], et
 * devant eux [content] (Margo). Décoratif : aucune cible, aucune sémantique, rien ne déborde de sa boîte
 * au point de faire défiler l'écran (les calques tournés ne changent pas la mise en page).
 */
@Composable
fun Eventail(
    card: Dp,
    modifier: Modifier = Modifier,
    count: Int = FAN_CARDS,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val wax = rememberWax(Imprime.DOS)
    val breath by rememberSouffle()
    Box(modifier, contentAlignment = Alignment.BottomCenter) {
        val middle = (count - 1) / 2f
        repeat(count) { i ->
            val side = i - middle
            Box(
                Modifier
                    .size(card, card * CARD_TALL)
                    .clearAndSetSemantics {}
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, PIVOT)
                        rotationZ = side * (OPEN_MIN + (OPEN_MAX - OPEN_MIN) * breath)
                    }.dosDeCarte(wax),
            )
        }
        content()
    }
}

/** Hauteur d'une carte pour une largeur de 1 (proportions d'une carte à jouer). */
const val CARD_TALL = 1.4f
private const val FAN_CARDS = 3
private const val BREATH_MS = 3200
private const val REST = 0.5f
private const val OPEN_MIN = 11f
private const val OPEN_MAX = 17f
private const val PIVOT = 1.15f
