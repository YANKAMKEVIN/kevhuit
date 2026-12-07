package dev.kevin.kevhuit.ui.wax

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import dev.kevin.kevhuit.ui.theme.Dimens
import dev.kevin.kevhuit.ui.theme.MaquisColors

/**
 * Le galon : une bande de pagne coupée aux ciseaux à cranter, dents en haut et en bas, piquée d'une
 * couture de [stitch] le long de chaque bord. C'est le support des consignes en partie (à la place
 * d'une bulle) : sa couleur dit le ton, l'icône le redit.
 */
fun Modifier.galon(
    color: Color,
    stitch: Color,
): Modifier =
    drawWithCache {
        val tooth = Dimens.tooth.toPx()
        val path = pinked(size, tooth)
        val line = Dimens.stitch.toPx()
        val dash = PathEffect.dashPathEffect(floatArrayOf(line * DASH_ON, line * DASH_OFF))
        val inset = tooth + line * 2
        onDrawBehind {
            drawPath(path, color)
            drawLine(stitch, Offset(tooth, inset), Offset(size.width - tooth, inset), line, pathEffect = dash)
            drawLine(stitch, Offset(tooth, size.height - inset), Offset(size.width - tooth, size.height - inset), line, pathEffect = dash)
        }
    }

/** Le contour cranté : dents de hauteur [tooth] sur les bords haut et bas, flancs droits. */
private fun pinked(
    size: Size,
    tooth: Float,
): Path {
    val n = (size.width / (tooth * 2)).toInt().coerceAtLeast(1)
    val step = size.width / n
    return Path().apply {
        moveTo(0f, tooth)
        for (i in 0 until n) {
            lineTo(i * step + step / 2, 0f)
            lineTo((i + 1) * step, tooth)
        }
        lineTo(size.width, size.height - tooth)
        for (i in n downTo 1) {
            lineTo(i * step - step / 2, size.height)
            lineTo((i - 1) * step, size.height - tooth)
        }
        close()
    }
}

/**
 * La lisière du pagne, en haut de chaque écran : une bande violette, un filet d'or et un filet vert,
 * comme le bord imprimé d'un coupon de wax. Purement décorative, dessinée derrière le contenu.
 */
fun Modifier.lisiere(): Modifier =
    drawBehind {
        val band = Dimens.selvedge.toPx()
        val line = Dimens.stitch.toPx()
        drawRect(MaquisColors.Action, Offset.Zero, Size(size.width, band))
        drawRect(MaquisColors.Sun, Offset(0f, band), Size(size.width, line * 2))
        drawRect(MaquisColors.Leaf, Offset(0f, band + line * 2), Size(size.width, line))
        val dot = band / DOT_SHARE
        var x = dot * 2
        while (x < size.width) {
            drawCircle(MaquisColors.Sun, dot / 2, Offset(x, band / 2))
            x += dot * DOT_GAP
        }
    }

/** Couture en pointillé sous un mot : le soulignement des boutons discrets. */
fun Modifier.couture(color: Color = MaquisColors.Action): Modifier =
    drawBehind {
        val line = Dimens.stitch.toPx()
        val y = size.height - line * 2
        val dash = PathEffect.dashPathEffect(floatArrayOf(line * DASH_ON, line * DASH_OFF))
        drawLine(color, Offset(size.width * SEAM_FROM, y), Offset(size.width * (1f - SEAM_FROM), y), line, pathEffect = dash)
    }

private const val DASH_ON = 3f
private const val DASH_OFF = 2.5f
private const val DOT_SHARE = 3f
private const val DOT_GAP = 4f
private const val SEAM_FROM = 0.12f
