package dev.kevin.kevhuit.ui.wax

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import dev.kevin.kevhuit.domain.model.Suit
import dev.kevin.kevhuit.ui.cards.drawSuit
import dev.kevin.kevhuit.ui.theme.Dimens
import dev.kevin.kevhuit.ui.theme.MaquisColors
import dev.kevin.kevhuit.ui.theme.edge

/**
 * Le dos de carte : la forme des boutons qui agissent. Une marge crème, puis le wax violet ([wax], voir
 * [rememberWax]) cerné d'un filet d'or. [stacked] glisse deux cartes dessous, décalées : c'est le paquet,
 * réservé au bouton d'action.
 */
fun Modifier.dosDeCarte(
    wax: Brush,
    stacked: Boolean = false,
): Modifier =
    drawWithCache {
        val corner = minOf(Dimens.cardCorner.toPx(), size.minDimension * SMALL_CORNER)
        val rim = minOf(Dimens.cardRim.toPx(), size.minDimension * SMALL_RIM)
        val line = 1.dp.toPx()
        val step = Dimens.stackStep.toPx()
        val inner = Size(size.width - 2 * rim, size.height - 2 * rim)
        onDrawBehind {
            if (stacked) {
                translate(step * 2, step * 2) { card(MaquisColors.Shadow, corner) }
                translate(step, step) {
                    card(MaquisColors.CardEdge, corner)
                    card(MaquisColors.InkSoft, corner, Stroke(line))
                }
            } else {
                translate(0f, step) { card(MaquisColors.Shadow, corner) }
            }
            card(MaquisColors.Paper, corner)
            drawRoundRect(wax, Offset(rim, rim), inner, CornerRadius(corner - rim / 2))
            val gold = rim + line * 2
            drawRoundRect(
                MaquisColors.Sun,
                Offset(gold, gold),
                Size(size.width - 2 * gold, size.height - 2 * gold),
                CornerRadius(corner - gold / 2),
                style = Stroke(line),
            )
            card(MaquisColors.CardEdge, corner, Stroke(line))
        }
    }

/**
 * La face de carte : la forme des fenêtres et des boutons secondaires. Crème, tranche dorée, et aux deux
 * coins l'indice de la carte, un 8 et son symbole ([index] : le 8 est dessiné avec [style]), le second
 * renversé comme sur une vraie carte. Sans [index], seuls les symboles sont posés (petits boutons).
 */
fun Modifier.faceDeCarte(
    suit: Suit = Suit.SOLEIL,
    index: Pair<TextMeasurer, TextStyle>? = null,
    raised: Boolean = true,
): Modifier =
    drawWithCache {
        val corner = minOf(Dimens.cardCorner.toPx(), size.minDimension * SMALL_CORNER)
        val line = Dimens.faceLine.toPx()
        val pip = Dimens.pip.toPx()
        val margin = Dimens.pipMargin.toPx()
        val eight = index?.let { (measurer, style) -> measurer.measure("8", style) }
        onDrawBehind {
            if (raised) translate(0f, Dimens.stackStep.toPx()) { card(MaquisColors.Shadow, corner) }
            card(MaquisColors.Paper, corner)
            card(MaquisColors.CardEdge, corner, Stroke(line))
            // Le coin haut gauche, puis le même tourné d'un demi-tour autour du centre : le coin bas droit.
            listOf(0f, HALF_TURN).forEach { angle ->
                rotate(angle, Offset(size.width / 2, size.height / 2)) {
                    var y = margin
                    if (eight != null) {
                        drawText(eight, topLeft = Offset(margin + pip - eight.size.width / 2f, y))
                        y += eight.size.height
                    }
                    drawSuit(suit, Offset(margin + pip, y + pip), pip, suit.edge)
                }
            }
        }
    }

private fun DrawScope.card(
    color: Color,
    corner: Float,
    stroke: Stroke? = null,
) {
    if (stroke == null) {
        drawRoundRect(color, cornerRadius = CornerRadius(corner))
    } else {
        val half = stroke.width / 2
        drawRoundRect(
            color,
            Offset(half, half),
            Size(size.width - stroke.width, size.height - stroke.width),
            CornerRadius(corner),
            style = stroke,
        )
    }
}

private const val HALF_TURN = 180f
private const val SMALL_CORNER = 0.2f
private const val SMALL_RIM = 0.12f
