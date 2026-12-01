package dev.kevin.kevhuit.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.drawText
import dev.kevin.kevhuit.domain.model.Card
import dev.kevin.kevhuit.domain.model.Seat
import dev.kevin.kevhuit.domain.model.Status
import dev.kevin.kevhuit.game.GameUiState
import dev.kevin.kevhuit.game.Overlay
import dev.kevin.kevhuit.game.Pointer
import dev.kevin.kevhuit.scene.HandOrder
import dev.kevin.kevhuit.scene.Pt
import dev.kevin.kevhuit.scene.Spot
import dev.kevin.kevhuit.scene.TableGeometry
import dev.kevin.kevhuit.scene.TableScene
import dev.kevin.kevhuit.ui.cards.CardInk
import dev.kevin.kevhuit.ui.cards.drawCardBack
import dev.kevin.kevhuit.ui.cards.drawCardFace
import dev.kevin.kevhuit.ui.cards.drawSuit
import dev.kevin.kevhuit.ui.components.drawPortrait
import dev.kevin.kevhuit.ui.theme.MaquisColors
import dev.kevin.kevhuit.ui.theme.colors
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Ce que le dessin d'une image de la table doit savoir en plus de l'état et de la scène. */
class TablePaint(
    val ink: CardInk,
    val labels: TableLabels,
    /** Dos de cartes choisi par le joueur. */
    val back: Int,
    /** Animations en cours d'image (faux pendant les parcours automatisés). */
    val animated: Boolean,
)

/** Toute la table à l'instant [t] : natte, adversaires, pioche et défausse, main, cartes en vol, effets. */
fun DrawScope.drawTable(
    g: TableGeometry,
    state: GameUiState,
    scene: TableScene,
    t: Long,
    paint: TablePaint,
) {
    drawMat()
    val flying = scene.inFlight(t)
    drawSeats(g, state, flying, t, paint)
    drawDirection(g, state)
    drawPiles(g, state, flying, paint)
    drawHand(g, state, scene, flying, t, paint)
    val count = state.table.handOf(state.viewer).size
    scene.flying(t).forEach { pose ->
        val f = pose.flight
        val p = TableGeometry.easeOut(pose.progress)
        val from = g.spot(f.from, count)
        val to = g.spot(f.to, count)
        val at = TableGeometry.lerp(from, to, p)
        val s0 = scaleAt(g, f.from)
        val s1 = scaleAt(g, f.to)
        val w = g.cardW * (s0 + (s1 - s0) * p)
        val left = Offset(at.x - w / 2, at.y - w * TableGeometry.RATIO / 2)
        if (f.faceUp) drawCardFace(f.card, left, w, paint.ink, state.table.config.rules) else drawCardBack(paint.back, left, w)
    }
    drawBursts(g, state, scene, t, paint)
}

/** Taille d'une carte à un endroit : réduite chez un adversaire. */
private fun scaleAt(
    g: TableGeometry,
    spot: Spot,
): Float = if (spot is Spot.Hand && g.relative(spot.seat) != 0) OPPONENT_CARD else 1f

/** La natte de raphia : un fond tressé, bordé de bois. */
private fun DrawScope.drawMat() {
    val radius = CornerRadius(size.minDimension * MAT_RADIUS)
    drawRoundRect(MaquisColors.Wood, Offset.Zero, size, radius)
    val rim = size.minDimension * MAT_RIM
    drawRoundRect(MaquisColors.Mat, Offset(rim, rim), Size(size.width - 2 * rim, size.height - 2 * rim), radius)
    val step = size.minDimension * WEAVE
    var y = rim + step
    var row = 0
    while (y < size.height - rim) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(step * 2, step), if (row % 2 == 0) 0f else step * 1.5f)
        drawLine(MaquisColors.MatWeave, Offset(rim, y), Offset(size.width - rim, y), step * WEAVE_LINE, pathEffect = dash)
        y += step
        row++
    }
}

/** Les adversaires (et le partenaire à deux), en haut : portrait, nom, cartes en main, tour et réflexion. */
private fun DrawScope.drawSeats(
    g: TableGeometry,
    state: GameUiState,
    flying: Set<Card>,
    t: Long,
    paint: TablePaint,
) {
    val table = state.table
    val r = g.avatar / 2
    table.config.seats.forEachIndexed { seat, who ->
        if (g.relative(seat) == 0) return@forEachIndexed
        val c = g.seat(seat).offset
        if (table.turn == seat && table.status == Status.PLAYING) {
            drawCircle(MaquisColors.Action, r * TURN_RING, c, style = Stroke(r * TURN_WIDTH))
        }
        drawPortrait((who as? Seat.Bot)?.opponent, c, r)
        val cards = table.handOf(seat).count { it !in flying }
        // Petit éventail de dos à droite du portrait, et le nombre écrit dessus.
        val w = g.cardW * FAN_CARD
        repeat(min(cards, FAN_MAX)) { i ->
            rotate((i - FAN_MAX / 2) * FAN_TILT, Offset(c.x + r, c.y + r * FAN_Y)) {
                drawCardBack(paint.back, Offset(c.x + r * FAN_X - w / 2, c.y + r * FAN_Y - w), w)
            }
        }
        val badge =
            paint.ink.measurer.measure(
                "$cards",
                paint.ink.style.copy(color = MaquisColors.White, fontSize = (r * BADGE_TEXT).toSp()),
            )
        val bc = Offset(c.x + r * FAN_X, c.y + r * BADGE_Y)
        drawCircle(if (cards == 1) MaquisColors.Danger else MaquisColors.Ink, max(badge.size.width, badge.size.height) * BADGE_PAD, bc)
        drawText(badge, topLeft = Offset(bc.x - badge.size.width / 2f, bc.y - badge.size.height / 2f))
        val name = paint.ink.measurer.measure(paint.labels.name(seat), paint.labels.nameStyle)
        drawText(name, topLeft = Offset(c.x - name.size.width / 2f, c.y + r * NAME_Y))
        if (state.thinking == seat) drawThinking(Offset(c.x - r * DOTS_X, c.y - r * DOTS_Y), r, t, paint.animated)
    }
}

/** Trois points qui sautillent : l'adversaire réfléchit. */
private fun DrawScope.drawThinking(
    at: Offset,
    r: Float,
    t: Long,
    animated: Boolean,
) {
    drawRoundRect(MaquisColors.Paper, Offset(at.x - r * DOTS_W / 2, at.y - r * DOTS_H / 2), Size(r * DOTS_W, r * DOTS_H), CornerRadius(r))
    for (i in 0..2) {
        val hop = if (animated) sin((t / DOT_PERIOD - i * DOT_PHASE) * 2 * PI).toFloat().coerceAtLeast(0f) else 0f
        drawCircle(MaquisColors.Ink, r * DOT_R, Offset(at.x + (i - 1) * r * DOT_GAP, at.y - hop * r * DOT_HOP))
    }
}

/** Le sens du jeu : une grande flèche qui tourne autour de la pioche (à 3 ou 4 joueurs). */
private fun DrawScope.drawDirection(
    g: TableGeometry,
    state: GameUiState,
) {
    if (state.table.config.players < MIN_FOR_DIRECTION) return
    val c = g.center.offset
    val r = g.cardW * DIRECTION_R
    val clockwise = state.table.direction > 0
    val sweep = if (clockwise) DIRECTION_SWEEP else -DIRECTION_SWEEP
    val start = if (clockwise) DIRECTION_START else HALF_TURN - DIRECTION_START
    drawArc(
        MaquisColors.Ink.copy(alpha = DIRECTION_ALPHA),
        start,
        sweep,
        false,
        Offset(c.x - r, c.y - r),
        Size(2 * r, 2 * r),
        style = Stroke(g.cardW * DIRECTION_WIDTH),
    )
}

/** La pioche (dos empilés, nombre de cartes) et la défausse (carte du dessus, couleur demandée, pénalité). */
private fun DrawScope.drawPiles(
    g: TableGeometry,
    state: GameUiState,
    flying: Set<Card>,
    paint: TablePaint,
) {
    val table = state.table
    val w = g.cardW
    val pileBox = g.pileBox
    if (table.pile.isEmpty()) {
        drawRoundRect(
            MaquisColors.Ink.copy(alpha = EMPTY_ALPHA),
            Offset(pileBox.x, pileBox.y),
            Size(pileBox.w, pileBox.h),
            CornerRadius(w * CARD_CORNER),
            style = Stroke(w * EMPTY_LINE, pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * DASH, w * DASH))),
        )
    } else {
        val layers = min(table.pile.size, PILE_LAYERS)
        for (i in layers - 1 downTo 0) drawCardBack(paint.back, Offset(pileBox.x - i * w * PILE_STEP, pileBox.y - i * w * PILE_STEP), w)
        val text = paint.ink.measurer.measure("${table.pile.size}", paint.labels.countStyle)
        drawText(text, topLeft = Offset(pileBox.center.x - text.size.width / 2f, pileBox.y + pileBox.h + w * LABEL_GAP))
    }
    val shown = table.discard.filter { it !in flying }
    val box = g.discardBox
    shown.takeLast(DISCARD_SHOWN).forEach { card ->
        rotate(tiltOf(card), Offset(box.center.x, box.center.y)) {
            drawCardFace(card, Offset(box.x, box.y), w, paint.ink, table.config.rules)
        }
    }
    val top = shown.lastOrNull() ?: return
    if (top == table.top && table.suit != top.suit) {
        // Un 8 a demandé une autre couleur : la pastille le dit, symbole compris.
        val c = Offset(box.x + box.w, box.y)
        drawCircle(MaquisColors.Paper, w * ASKED_R, c)
        drawCircle(MaquisColors.Action, w * ASKED_R, c, style = Stroke(w * ASKED_RING))
        drawSuit(table.suit, c, w * ASKED_R * ASKED_SYMBOL, table.suit.colors.main)
    }
    if (table.penalty > 0) {
        val text = paint.ink.measurer.measure("+${table.penalty}", paint.labels.penaltyStyle)
        val c = Offset(box.x, box.y + box.h)
        drawCircle(MaquisColors.Danger, max(text.size.width, text.size.height) * BADGE_PAD, c)
        drawText(text, topLeft = Offset(c.x - text.size.width / 2f, c.y - text.size.height / 2f))
    }
}

/** Petite inclinaison propre à chaque carte posée, pour une défausse naturelle. */
private fun tiltOf(card: Card): Float = (card.id * TILT_MIX % TILT_SPAN - TILT_SPAN / 2).toFloat()

/** La main du joueur du bas, triée ; les cartes jouables se soulèvent, celle à jouer brille. */
private fun DrawScope.drawHand(
    g: TableGeometry,
    state: GameUiState,
    scene: TableScene,
    flying: Set<Card>,
    t: Long,
    paint: TablePaint,
) {
    val hand = HandOrder.of(state.table.handOf(state.viewer))
    val hidden = state.overlay is Overlay.Handover
    val marked = (state.pointer as? Pointer.AtCard)?.card ?: state.hint?.card
    val glow = if (paint.animated) (sin(t / GLOW_PERIOD * 2 * PI).toFloat() + 1f) / 2f else 1f
    hand.forEachIndexed { i, card ->
        if (card in flying) return@forEachIndexed
        val box = g.handCard(i, hand.size)
        val shake = scene.shaking(card, t)
        val dx = if (shake >= 0f) sin(shake * SHAKES * PI).toFloat() * g.cardW * SHAKE else 0f
        val left = Offset(box.x + dx, box.y - liftOf(state, card, g))
        if (hidden) {
            drawCardBack(paint.back, left, g.cardW)
            return@forEachIndexed
        }
        if (card == marked) {
            val pad = g.cardW * GLOW_PAD
            drawRoundRect(
                MaquisColors.Sun.copy(alpha = GLOW_MIN + (1f - GLOW_MIN) * glow),
                Offset(left.x - pad, left.y - pad),
                Size(g.cardW + 2 * pad, g.cardH + 2 * pad),
                CornerRadius(g.cardW * CARD_CORNER + pad),
            )
        }
        drawCardFace(card, left, g.cardW, paint.ink, state.table.config.rules)
        if (state.myTurn && card !in state.playable) {
            drawRoundRect(MaquisColors.Ink.copy(alpha = DIM), left, Size(g.cardW, g.cardH), CornerRadius(g.cardW * CARD_CORNER))
        }
    }
}

/** Hauteur dont une carte jouable se soulève. */
fun liftOf(
    state: GameUiState,
    card: Card,
    g: TableGeometry,
): Float = if (state.myTurn && card in state.playable && state.overlay !is Overlay.Handover) g.cardH * LIFT else 0f

val Pt.offset: Offset get() = Offset(x, y)

const val OPPONENT_CARD = 0.45f
private const val MAT_RADIUS = 0.06f
private const val MAT_RIM = 0.018f
private const val WEAVE = 0.035f
private const val WEAVE_LINE = 0.35f
private const val TURN_RING = 1.14f
private const val TURN_WIDTH = 0.12f
private const val FAN_CARD = 0.36f
private const val FAN_MAX = 3
private const val FAN_TILT = 12f
private const val FAN_X = 1.35f
private const val FAN_Y = 0.55f
private const val BADGE_Y = 0.05f
private const val BADGE_TEXT = 0.42f
private const val BADGE_PAD = 0.72f
private const val NAME_Y = 1.12f
private const val DOTS_X = 0.9f
private const val DOTS_Y = 0.95f
private const val DOTS_W = 1.4f
private const val DOTS_H = 0.6f
private const val DOT_R = 0.1f
private const val DOT_GAP = 0.34f
private const val DOT_HOP = 0.14f
private const val DOT_PERIOD = 700.0
private const val DOT_PHASE = 0.2
private const val MIN_FOR_DIRECTION = 3
private const val DIRECTION_R = 1.55f
private const val DIRECTION_SWEEP = 300f
private const val DIRECTION_START = 120f
private const val HALF_TURN = 180f
private const val DIRECTION_ALPHA = 0.18f
private const val DIRECTION_WIDTH = 0.07f
private const val EMPTY_ALPHA = 0.35f
private const val EMPTY_LINE = 0.03f
private const val DASH = 0.08f
private const val CARD_CORNER = 0.1f
private const val PILE_LAYERS = 3
private const val PILE_STEP = 0.025f
private const val LABEL_GAP = 0.05f
private const val DISCARD_SHOWN = 3
private const val ASKED_R = 0.22f
private const val ASKED_RING = 0.04f
private const val ASKED_SYMBOL = 0.7f
private const val TILT_MIX = 37
private const val TILT_SPAN = 13
private const val GLOW_PERIOD = 900.0
private const val GLOW_PAD = 0.07f
private const val GLOW_MIN = 0.35f
private const val SHAKES = 6
private const val SHAKE = 0.06f
private const val DIM = 0.28f
private const val LIFT = 0.12f
