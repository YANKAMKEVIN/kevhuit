package dev.kevin.kevhuit.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.drawText
import dev.kevin.kevhuit.game.GameUiState
import dev.kevin.kevhuit.scene.BurstKind
import dev.kevin.kevhuit.scene.BurstPose
import dev.kevin.kevhuit.scene.TableGeometry
import dev.kevin.kevhuit.scene.TableScene
import dev.kevin.kevhuit.ui.cards.Effect
import dev.kevin.kevhuit.ui.cards.drawCardBack
import dev.kevin.kevhuit.ui.cards.drawEffect
import dev.kevin.kevhuit.ui.cards.drawReverse
import dev.kevin.kevhuit.ui.cards.drawSuit
import dev.kevin.kevhuit.ui.theme.MaquisColors
import dev.kevin.kevhuit.ui.theme.colors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Les effets des règles, joués par-dessus la table : la couleur demandée par un 8, le tour sauté, le
 * sens inversé, l'annonce, la pénalité, le mélange de la défausse, le passe et la victoire. Chacun a sa
 * forme (jamais la couleur seule) et s'efface en moins d'une seconde.
 */
fun DrawScope.drawBursts(
    g: TableGeometry,
    state: GameUiState,
    scene: TableScene,
    t: Long,
    paint: TablePaint,
) {
    scene.bursts(t).forEach { pose ->
        val b = pose.burst
        val at = if (b.seat < 0) g.center.offset else seatPoint(g, b.seat)
        val grow = POP_FROM + (1f - POP_FROM) * TableGeometry.easeOut((pose.progress / POP_SHARE).coerceAtMost(1f))
        val fade = (1f - ((pose.progress - FADE_FROM) / (1f - FADE_FROM)).coerceIn(0f, 1f))
        val r = g.cardW * BURST_R * grow
        when (b.kind) {
            BurstKind.SUIT -> {
                val c = g.discard.offset
                val suit = b.suit ?: state.table.suit
                drawCircle(MaquisColors.Paper.copy(alpha = fade), r * SUIT_GROW, c)
                drawCircle(MaquisColors.Action.copy(alpha = fade), r * SUIT_GROW, c, style = Stroke(r * RING))
                drawSuit(suit, c, r * SUIT_SYMBOL, suit.colors.main.copy(alpha = fade), MaquisColors.White.copy(alpha = fade))
            }
            BurstKind.SKIP -> drawEffect(Effect.SKIP, at, r, paint.ink, MaquisColors.Danger.copy(alpha = fade))
            BurstKind.REVERSE ->
                rotate(pose.progress * SPIN * if (b.amount < 0) -1 else 1, at) {
                    drawReverse(at, g.cardW * REVERSE_R, MaquisColors.Action.copy(alpha = fade), g.cardW * REVERSE_LINE)
                }
            BurstKind.ANNOUNCE -> bubble(paint.labels.announce, at, fade, MaquisColors.Action, paint)
            BurstKind.FORGOT -> bubble(paint.labels.forgot, at, fade, MaquisColors.Danger, paint)
            BurstKind.PASS -> bubble(paint.labels.pass, at, fade, MaquisColors.InkSoft, paint)
            BurstKind.PENALTY -> bubble("+${b.amount}", at, fade, MaquisColors.Danger, paint)
            BurstKind.SHUFFLE -> shuffle(g, pose, paint)
            BurstKind.WIN -> rays(at, g.cardW * WIN_R * grow, pose.progress, fade)
        }
    }
}

/** Centre d'une place vue d'en bas (le joueur du bas : au-dessus de sa main). */
private fun seatPoint(
    g: TableGeometry,
    seat: Int,
) = if (g.relative(seat) == 0) {
    Offset(g.width / 2, g.handTop)
} else {
    g.seat(seat).offset
}

/** Une bulle de texte (annonce, oubli, passe, pénalité) au-dessus d'une place. */
private fun DrawScope.bubble(
    text: String,
    at: Offset,
    fade: Float,
    color: Color,
    paint: TablePaint,
) {
    val layout = paint.ink.measurer.measure(text, paint.labels.bubbleStyle)
    val w = layout.size.width
    val h = layout.size.height
    val pad = h * BUBBLE_PAD
    val left = Offset(at.x - w / 2 - pad, at.y - h - pad * 2)
    drawRoundRect(color.copy(alpha = fade), left, Size(w + 2 * pad, h + pad), CornerRadius(h.toFloat()))
    val tail = Path()
    tail.moveTo(at.x - pad, left.y + h + pad)
    tail.lineTo(at.x + pad, left.y + h + pad)
    tail.lineTo(at.x, left.y + h + pad * 2)
    tail.close()
    drawPath(tail, color.copy(alpha = fade))
    drawText(layout, topLeft = Offset(left.x + pad, left.y + pad / 2), alpha = fade)
}

/** Le mélange : trois dos qui tournoient sur la pioche. */
private fun DrawScope.shuffle(
    g: TableGeometry,
    pose: BurstPose,
    paint: TablePaint,
) {
    val c = g.pile.offset
    for (i in 0..2) {
        val angle = (pose.progress * SPIN + i * SHUFFLE_GAP) * if (i % 2 == 0) 1 else -1
        rotate(angle, c) {
            drawCardBack(paint.back, Offset(c.x - g.cardW / 2, c.y - g.cardH / 2), g.cardW)
        }
    }
}

/** La victoire d'un joueur : un soleil de rayons qui s'ouvre. */
private fun DrawScope.rays(
    c: Offset,
    r: Float,
    progress: Float,
    fade: Float,
) {
    for (i in 0 until WIN_RAYS) {
        val a = i * 2 * PI.toFloat() / WIN_RAYS + progress
        val inner = r * RAY_INNER
        drawLine(
            MaquisColors.Sun.copy(alpha = fade),
            Offset(c.x + cos(a) * inner, c.y + sin(a) * inner),
            Offset(c.x + cos(a) * r, c.y + sin(a) * r),
            r * RAY_WIDTH,
        )
    }
}

private const val POP_FROM = 0.5f
private const val POP_SHARE = 0.35f
private const val FADE_FROM = 0.65f
private const val BURST_R = 0.32f
private const val RING = 0.1f
private const val SUIT_GROW = 1.6f
private const val SUIT_SYMBOL = 1.05f
private const val SPIN = 180f
private const val REVERSE_R = 0.9f
private const val REVERSE_LINE = 0.12f
private const val BUBBLE_PAD = 0.4f
private const val SHUFFLE_GAP = 40f
private const val WIN_R = 1.1f
private const val WIN_RAYS = 12
private const val RAY_INNER = 0.55f
private const val RAY_WIDTH = 0.08f
