package dev.kevin.kevhuit.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevhuit.ui.theme.Dimens
import dev.kevin.kevhuit.ui.theme.MaquisColors
import dev.kevin.kevhuit.ui.theme.MaquisTheme
import dev.kevin.kevhuit.ui.theme.Spacing
import dev.kevin.kevhuit.ui.wax.Imprime
import dev.kevin.kevhuit.ui.wax.couture
import dev.kevin.kevhuit.ui.wax.dosDeCarte
import dev.kevin.kevhuit.ui.wax.faceDeCarte
import dev.kevin.kevhuit.ui.wax.rememberWax

/**
 * Les trois rangs de bouton, tirés des cartes : l'action est un paquet de cartes posé dos en l'air, en
 * wax violet (une seule par écran) ; le secondaire, une carte posée face visible ; le discret, un mot
 * souligné d'une couture.
 */
enum class ButtonStyle { PRIMARY, SECONDARY, GHOST }

/**
 * Bouton du jeu. Il s'enfonce sous le doigt, joue le son d'interface et un effleurement haptique. Sur le
 * paquet, le mot est imprimé en crème dans un cartouche violet (lisible sur n'importe quel endroit du
 * wax) et [detail] s'écrit dessous, plus petit (ex. « Donner », puis « Défi 12 »).
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.SECONDARY,
    enabled: Boolean = true,
    small: Boolean = false,
    detail: String? = null,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    val wax = rememberWax(Imprime.DOS)
    val height = if (small) Dimens.buttonHeightSmall else Dimens.buttonHeight
    val surface =
        when (style) {
            ButtonStyle.PRIMARY -> Modifier.dosDeCarte(wax, stacked = true)
            ButtonStyle.SECONDARY -> Modifier.faceDeCarte()
            ButtonStyle.GHOST -> Modifier
        }
    Box(
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.alpha(if (enabled) 1f else DISABLED_ALPHA)
                .defaultMinSize(minHeight = height)
                .then(surface)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                }.padding(horizontal = Spacing.xl, vertical = Spacing.s),
        contentAlignment = Alignment.Center,
    ) {
        when (style) {
            ButtonStyle.PRIMARY -> Cartouche(text, detail)
            ButtonStyle.SECONDARY ->
                Text(
                    text,
                    style = MaquisTheme.type.button.copy(color = MaquisColors.Ink),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            ButtonStyle.GHOST ->
                Text(
                    text,
                    style = MaquisTheme.type.heading.copy(color = MaquisColors.Ink),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.couture().padding(horizontal = Spacing.s, vertical = Spacing.xs),
                )
        }
    }
}

/** Le cartouche du paquet : violet profond, filet d'or, le mot en crème et son détail dessous. */
@Composable
private fun Cartouche(
    text: String,
    detail: String?,
) {
    val shape = RoundedCornerShape(Dimens.cartouche)
    Column(
        Modifier
            .background(MaquisColors.ActionDeep, shape)
            .border(Dimens.border, MaquisColors.Sun, shape)
            .padding(horizontal = Spacing.l, vertical = Spacing.xxs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text,
            style = MaquisTheme.type.button,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (detail != null) {
            Text(detail, style = MaquisTheme.type.label.copy(color = MaquisColors.Sun), textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}

private const val PRESSED_SCALE = 0.95f
private const val DISABLED_ALPHA = 0.45f
