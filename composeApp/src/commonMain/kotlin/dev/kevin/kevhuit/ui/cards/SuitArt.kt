package dev.kevin.kevhuit.ui.cards

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.kevin.kevhuit.domain.model.Suit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Les symboles des enseignes, dessinés en code : chaque couleur a sa forme, que l'on reconnaît même en
 * niveaux de gris. Le cauri (coquillage-monnaie), le tambour (djembé), la feuille, le soleil.
 * [r] est le rayon de l'emprise ; [detail] la couleur des traits intérieurs ; [edge] un contour, pour
 * une couleur trop claire sur le blanc de la carte (le soleil).
 */
fun DrawScope.drawSuit(
    suit: Suit,
    center: Offset,
    r: Float,
    color: Color,
    detail: Color = Color.White,
    edge: Color? = null,
) {
    when (suit) {
        Suit.CAURI -> drawCowrie(center, r, color, detail)
        Suit.TAMBOUR -> drawDrum(center, r, color, detail)
        Suit.FEUILLE -> drawLeaf(center, r, color, detail)
        Suit.SOLEIL -> drawSun(center, r, color, detail, edge)
    }
}

/** Cauri : un ovale dodu, fendu au milieu, avec ses petites dents. */
private fun DrawScope.drawCowrie(
    c: Offset,
    r: Float,
    color: Color,
    detail: Color,
) {
    val w = r * COWRIE_W
    drawOval(color, Offset(c.x - w, c.y - r), Size(2 * w, 2 * r))
    val slit = Path()
    slit.moveTo(c.x, c.y - r * SLIT)
    slit.quadraticTo(c.x + w * SLIT_BULGE, c.y, c.x, c.y + r * SLIT)
    slit.quadraticTo(c.x - w * SLIT_BULGE, c.y, c.x, c.y - r * SLIT)
    slit.close()
    drawPath(slit, detail)
    val tooth = r * TOOTH
    for (i in -2..2) {
        val y = c.y + i * r * TOOTH_GAP
        val half = w * SLIT_BULGE * (1f - (i * i) * TOOTH_TAPER)
        drawLine(detail, Offset(c.x - half - tooth, y), Offset(c.x - half, y), r * LINE, StrokeCap.Round)
        drawLine(detail, Offset(c.x + half, y), Offset(c.x + half + tooth, y), r * LINE, StrokeCap.Round)
    }
}

/** Tambour : la peau en haut, le fût en calice, le pied ; deux cordages en croix. */
private fun DrawScope.drawDrum(
    c: Offset,
    r: Float,
    color: Color,
    detail: Color,
) {
    val top = c.y - r
    val body = Path()
    body.moveTo(c.x - r * DRUM_HEAD, top + r * HEAD_H / 2)
    body.quadraticTo(c.x - r * DRUM_WAIST, c.y + r * WAIST_Y, c.x - r * DRUM_FOOT, c.y + r)
    body.lineTo(c.x + r * DRUM_FOOT, c.y + r)
    body.quadraticTo(c.x + r * DRUM_WAIST, c.y + r * WAIST_Y, c.x + r * DRUM_HEAD, top + r * HEAD_H / 2)
    body.close()
    drawPath(body, color)
    drawOval(color, Offset(c.x - r * DRUM_HEAD, top), Size(2 * r * DRUM_HEAD, r * HEAD_H))
    drawOval(detail, Offset(c.x - r * DRUM_SKIN, top + r * HEAD_H * SKIN_INSET), Size(2 * r * DRUM_SKIN, r * HEAD_H * SKIN_H))
    val y0 = top + r * HEAD_H
    val y1 = c.y + r * ROPE_END
    drawLine(detail, Offset(c.x - r * ROPE_X, y0), Offset(c.x + r * ROPE_X * ROPE_IN, y1), r * LINE, StrokeCap.Round)
    drawLine(detail, Offset(c.x + r * ROPE_X, y0), Offset(c.x - r * ROPE_X * ROPE_IN, y1), r * LINE, StrokeCap.Round)
}

/** Feuille : pointue en haut, une tige, une nervure et ses veines. */
private fun DrawScope.drawLeaf(
    c: Offset,
    r: Float,
    color: Color,
    detail: Color,
) {
    val tip = Offset(c.x + r * LEAF_LEAN, c.y - r)
    val base = Offset(c.x - r * LEAF_LEAN, c.y + r * LEAF_BASE)
    val leaf = Path()
    leaf.moveTo(tip.x, tip.y)
    leaf.cubicTo(c.x + r * LEAF_W, c.y - r * LEAF_CURVE, c.x + r * LEAF_W, c.y + r * LEAF_CURVE, base.x, base.y)
    leaf.cubicTo(c.x - r * LEAF_W, c.y + r * LEAF_CURVE, c.x - r * LEAF_W, c.y - r * LEAF_CURVE, tip.x, tip.y)
    leaf.close()
    drawPath(leaf, color)
    drawLine(color, base, Offset(base.x - r * STEM_X, c.y + r), r * STEM, StrokeCap.Round)
    drawLine(detail, base, Offset(tip.x, tip.y + r * VEIN_TOP), r * LINE, StrokeCap.Round)
    for (i in 1..VEINS) {
        val t = i / (VEINS + 1f)
        val p = Offset(base.x + (tip.x - base.x) * t, base.y + (tip.y - base.y) * t)
        drawLine(detail, p, Offset(p.x + r * VEIN_W, p.y - r * VEIN_UP), r * THIN, StrokeCap.Round)
        drawLine(detail, p, Offset(p.x - r * VEIN_W, p.y - r * VEIN_UP), r * THIN, StrokeCap.Round)
    }
}

/** Soleil : un disque et huit rayons en pointe. */
private fun DrawScope.drawSun(
    c: Offset,
    r: Float,
    color: Color,
    detail: Color,
    edge: Color?,
) {
    val rays = Path()
    for (i in 0 until RAYS) {
        val a = i * 2 * PI.toFloat() / RAYS
        val side = PI.toFloat() / RAYS * RAY_SPREAD
        rays.moveTo(c.x + cos(a) * r, c.y + sin(a) * r)
        rays.lineTo(c.x + cos(a + side) * r * SUN_CORE, c.y + sin(a + side) * r * SUN_CORE)
        rays.lineTo(c.x + cos(a - side) * r * SUN_CORE, c.y + sin(a - side) * r * SUN_CORE)
        rays.close()
    }
    if (edge != null) drawPath(rays, edge, style = Stroke(r * EDGE))
    drawPath(rays, color)
    if (edge != null) drawCircle(edge, r * SUN_CORE + r * EDGE / 2, c)
    drawCircle(color, r * SUN_CORE, c)
    drawCircle(detail, r * SUN_RING, c, style = Stroke(r * THIN))
}

private const val COWRIE_W = 0.72f
private const val SLIT = 0.78f
private const val SLIT_BULGE = 0.22f
private const val TOOTH = 0.14f
private const val TOOTH_GAP = 0.26f
private const val TOOTH_TAPER = 0.12f
private const val LINE = 0.11f
private const val THIN = 0.08f
private const val DRUM_HEAD = 0.78f
private const val DRUM_SKIN = 0.6f
private const val DRUM_WAIST = 0.18f
private const val DRUM_FOOT = 0.5f
private const val WAIST_Y = 0.35f
private const val HEAD_H = 0.5f
private const val SKIN_INSET = 0.18f
private const val SKIN_H = 0.55f
private const val ROPE_X = 0.55f
private const val ROPE_IN = 0.45f
private const val ROPE_END = 0.35f
private const val LEAF_LEAN = 0.18f
private const val LEAF_BASE = 0.72f
private const val LEAF_W = 0.85f
private const val LEAF_CURVE = 0.25f
private const val STEM_X = 0.12f
private const val STEM = 0.12f
private const val VEIN_TOP = 0.2f
private const val VEINS = 3
private const val VEIN_W = 0.32f
private const val VEIN_UP = 0.22f
private const val RAYS = 8
private const val RAY_SPREAD = 0.55f
private const val SUN_CORE = 0.6f
private const val SUN_RING = 0.38f
private const val EDGE = 0.16f
