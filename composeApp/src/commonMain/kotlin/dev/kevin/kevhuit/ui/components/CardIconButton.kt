package dev.kevin.kevhuit.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import dev.kevin.kevhuit.ui.theme.Dimens
import dev.kevin.kevhuit.ui.theme.MaquisColors
import dev.kevin.kevhuit.ui.wax.Imprime
import dev.kevin.kevhuit.ui.wax.dosDeCarte
import dev.kevin.kevhuit.ui.wax.rememberWax

/**
 * Bouton à icône (pause, réglages, carnet, outils) : une carte dos en l'air, en wax, plus haute que large,
 * l'icône dans un médaillon crème au milieu du dos. [medallion] le remplit d'or quand l'outil est choisi
 * ou attendu. Cible de [size] de large (48 dp au moins) sur un peu plus de haut.
 */
@Composable
fun CardIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = Dimens.iconButton,
    medallion: Color = MaquisColors.Paper,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f)
    val wax = rememberWax(Imprime.DOS)
    Box(
        modifier =
            modifier
                .size(size, size * Dimens.ICON_CARD_TALL)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.alpha(if (enabled) 1f else DISABLED_ALPHA)
                .dosDeCarte(wax)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(size * MEDALLION)
                .background(medallion, CircleShape)
                .border(Dimens.border, MaquisColors.Sun, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = contentDescription,
                tint = MaquisColors.Ink,
                modifier =
                    Modifier.size(size * MEDALLION * ICON_SHARE),
            )
        }
    }
}

private const val PRESSED_SCALE = 0.9f
private const val DISABLED_ALPHA = 0.4f
private const val MEDALLION = 0.66f
private const val ICON_SHARE = 0.72f
