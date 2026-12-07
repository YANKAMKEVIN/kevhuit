package dev.kevin.kevhuit.ui.wax

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevhuit.ui.theme.Dimens
import dev.kevin.kevhuit.ui.theme.MaquisColors

/**
 * Le chemin jusqu'au coffre, compté en cartes : [done] dos de wax déjà posés, puis des places vides en
 * pointillé jusqu'à [total]. La forme parle autant que la couleur (carte pleine ou place vide). Le texte
 * qui l'accompagne porte le sens pour le lecteur d'écran.
 */
@Composable
fun Talon(
    done: Int,
    total: Int,
    modifier: Modifier = Modifier,
) {
    val wax = rememberWax(Imprime.DOS)
    Row(modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(Dimens.talonGap)) {
        repeat(total) { i ->
            val size = Modifier.size(Dimens.talonCard, Dimens.talonCard * CARD_TALL)
            if (i < done) {
                Box(size.dosDeCarte(wax))
            } else {
                Box(size.drawBehind { emptySpot() })
            }
        }
    }
}

private fun DrawScope.emptySpot() {
    val line = Dimens.stitch.toPx()
    val dash = PathEffect.dashPathEffect(floatArrayOf(line * 2, line * 2))
    drawRoundRect(
        MaquisColors.InkSoft,
        Offset(line / 2, line / 2),
        Size(size.width - line, size.height - line),
        CornerRadius(Dimens.cardCorner.toPx() / 2),
        style = Stroke(line, pathEffect = dash),
    )
}
