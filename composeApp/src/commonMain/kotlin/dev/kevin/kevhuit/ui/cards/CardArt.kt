package dev.kevin.kevhuit.ui.cards

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.Rank
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.RuleSet
import dev.kevin.kevhuit.domain.model.Suit
import dev.kevin.kevhuit.ui.theme.MaquisColors
import dev.kevin.kevhuit.ui.theme.colors
import dev.kevin.kevhuit.ui.theme.edge
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ce qu'il faut pour écrire sur une carte : le mesureur de texte, la police des valeurs et les valeurs
 * écrites dans la langue en cours ([indices], « V » ou « J » pour le valet).
 */
class CardInk(
    val measurer: TextMeasurer,
    val style: TextStyle,
    val indices: Map<Rank, String>,
)

/**
 * Face d'une carte, coin haut-gauche en [topLeft] et largeur [w] : la valeur et le symbole dans deux
 * coins opposés, le grand symbole au centre. Les cartes spéciales portent le pictogramme de leur effet,
 * seulement quand la règle est en jeu (on n'apprend qu'une règle à la fois).
 */
fun DrawScope.drawCardFace(
    card: Card,
    topLeft: Offset,
    w: Float,
    ink: CardInk,
    rules: RuleSet,
) {
    val h = w * CARD_RATIO
    val colors = card.suit.colors
    drawCardBase(topLeft, w, MaquisColors.CardFace)
    val corner = w * CORNER_TEXT
    val text =
        ink.measurer.measure(
            ink.indices[card.rank] ?: card.rank.short,
            ink.style.copy(color = colors.dark, fontSize = corner.toSp()),
        )
    val pad = w * PAD
    drawText(text, topLeft = Offset(topLeft.x + pad, topLeft.y + pad * HALF))
    val small = w * SMALL_SUIT
    val markY = topLeft.y + pad * HALF + text.size.height + small
    drawSuit(card.suit, Offset(topLeft.x + pad + small, markY), small, colors.main, edge = card.suit.edge)
    rotate(HALF_TURN, Offset(topLeft.x + w / 2, topLeft.y + h / 2)) {
        drawText(text, topLeft = Offset(topLeft.x + pad, topLeft.y + pad * HALF))
        drawSuit(card.suit, Offset(topLeft.x + pad + small, markY), small, colors.main, edge = card.suit.edge)
    }
    val center = Offset(topLeft.x + w / 2, topLeft.y + h / 2)
    if (card.rank == Rank.HUIT && Rule.HUIT in rules) {
        // Le 8 se pose sur tout : les quatre symboles autour du sien.
        drawCircle(MaquisColors.Action.copy(alpha = WILD_HALO), w * WILD_RING, center)
        Suit.entries.forEachIndexed { i, s ->
            val a = (i * 2 + 1) * PI.toFloat() / 4
            drawSuit(
                s,
                Offset(center.x + cos(a) * w * WILD_ORBIT, center.y + sin(a) * w * WILD_ORBIT),
                w * WILD_SMALL,
                s.colors.main,
                edge = s.edge,
            )
        }
        drawSuit(card.suit, center, w * WILD_BIG, colors.main, edge = card.suit.edge)
    } else {
        drawSuit(card.suit, center, w * BIG_SUIT, colors.main, edge = card.suit.edge)
    }
    effectOf(card, rules)?.let { effect ->
        drawEffect(effect, Offset(topLeft.x + w - pad - w * BADGE, topLeft.y + pad + w * BADGE), w * BADGE, ink)
    }
}

/** Effet d'une carte spéciale quand sa règle est active. */
enum class Effect { DRAW_TWO, SKIP, REVERSE }

fun effectOf(
    card: Card,
    rules: RuleSet,
): Effect? =
    when {
        card.rank == Rank.DEUX && Rule.DEUX in rules -> Effect.DRAW_TWO
        card.rank == Rank.VALET && Rule.VALET in rules -> Effect.SKIP
        card.rank == Rank.AS && Rule.AS in rules -> Effect.REVERSE
        else -> null
    }

/** Pastille d'un effet : « +2 », le sens interdit du valet, les flèches de l'as. */
fun DrawScope.drawEffect(
    effect: Effect,
    center: Offset,
    r: Float,
    ink: CardInk,
    fill: Color = MaquisColors.Ink,
) {
    drawCircle(fill, r, center)
    val line = r * EFFECT_LINE
    when (effect) {
        Effect.DRAW_TWO -> {
            val text = ink.measurer.measure("+2", ink.style.copy(color = MaquisColors.White, fontSize = (r * PLUS_TEXT).toSp()))
            drawText(text, topLeft = Offset(center.x - text.size.width / 2f, center.y - text.size.height / 2f))
        }
        Effect.SKIP -> {
            drawCircle(MaquisColors.White, r * SKIP_RING, center, style = Stroke(line))
            val d = r * SKIP_RING * DIAGONAL
            drawLine(MaquisColors.White, Offset(center.x - d, center.y + d), Offset(center.x + d, center.y - d), line, StrokeCap.Round)
        }
        Effect.REVERSE -> drawReverse(center, r * ARROW_R, MaquisColors.White, line)
    }
}

/** Deux flèches qui tournent l'une après l'autre : le sens du jeu s'inverse. */
fun DrawScope.drawReverse(
    center: Offset,
    r: Float,
    color: Color,
    width: Float,
) {
    for (half in 0..1) {
        val start = half * HALF_TURN + ARC_GAP
        drawArc(
            color,
            start,
            HALF_TURN - 2 * ARC_GAP,
            false,
            Offset(center.x - r, center.y - r),
            Size(2 * r, 2 * r),
            style = Stroke(width, cap = StrokeCap.Round),
        )
        val end = ((start + HALF_TURN - 2 * ARC_GAP) * PI / HALF_TURN).toFloat()
        val tip = Offset(center.x + cos(end) * r, center.y + sin(end) * r)
        val head = Path()
        val along = end + PI.toFloat() / 2
        head.moveTo(tip.x + cos(along) * width * HEAD, tip.y + sin(along) * width * HEAD)
        head.lineTo(tip.x + cos(end) * width * HEAD, tip.y + sin(end) * width * HEAD)
        head.lineTo(tip.x - cos(end) * width * HEAD, tip.y - sin(end) * width * HEAD)
        head.close()
        drawPath(head, color)
    }
}

/** Fond de carte : tranche, ombre légère et coins arrondis. */
fun DrawScope.drawCardBase(
    topLeft: Offset,
    w: Float,
    face: Color,
) {
    val h = w * CARD_RATIO
    val radius = CornerRadius(w * RADIUS)
    drawRoundRect(MaquisColors.Shadow, Offset(topLeft.x, topLeft.y + w * SHADOW), Size(w, h), radius)
    drawRoundRect(MaquisColors.CardEdge, topLeft, Size(w, h), radius)
    val edge = w * EDGE
    drawRoundRect(face, Offset(topLeft.x + edge, topLeft.y + edge), Size(w - 2 * edge, h - 2 * edge), CornerRadius(w * RADIUS - edge))
}

const val CARD_RATIO = 1.45f
private const val RADIUS = 0.1f
private const val SHADOW = 0.035f
private const val EDGE = 0.025f
private const val CORNER_TEXT = 0.26f
private const val PAD = 0.08f
private const val HALF = 0.5f
private const val SMALL_SUIT = 0.075f
private const val BIG_SUIT = 0.26f
private const val WILD_RING = 0.36f
private const val WILD_HALO = 0.12f
private const val WILD_ORBIT = 0.25f
private const val WILD_SMALL = 0.07f
private const val WILD_BIG = 0.17f
private const val BADGE = 0.13f
private const val HALF_TURN = 180f
private const val EFFECT_LINE = 0.16f
private const val PLUS_TEXT = 0.9f
private const val SKIP_RING = 0.6f
private const val DIAGONAL = 0.7f
private const val ARROW_R = 0.55f
private const val ARC_GAP = 25f
private const val HEAD = 1.3f
