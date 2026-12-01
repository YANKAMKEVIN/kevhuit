package dev.kevin.kevhuit.ui.cards

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import dev.kevin.kevhuit.domain.model.Suit
import dev.kevin.kevhuit.ui.theme.MaquisColors

/** Un dos de cartes : un motif de pagne, sa couleur de fond et celle du motif. */
private class Back(
    val ground: Color,
    val motif: Color,
    val accent: Color,
)

private val BACKS =
    listOf(
        // Bissap : losanges blancs sur violet (celui du départ).
        Back(Color(0xFF6A2F8A), Color(0xFFF3E6FA), Color(0xFFFFC53D)),
        // Indigo noué : cercles concentriques.
        Back(Color(0xFF243A7A), Color(0xFFB9C9F2), Color(0xFFF3E6FA)),
        // Bandes tissées : blocs or, vert, rouge.
        Back(Color(0xFF1F5C3E), Color(0xFFFFC53D), Color(0xFFD9412B)),
        // Bogolan : zigzags crème sur terre brune.
        Back(Color(0xFF5B3520), Color(0xFFF3E2C4), Color(0xFF1B1B1B)),
        // Wax : ronds bleus sur orange.
        Back(Color(0xFFD9672B), Color(0xFF243A7A), Color(0xFFFFF4DA)),
        // Feuillage : chevrons verts.
        Back(Color(0xFF0F6B4F), Color(0xFFBFE6C9), Color(0xFFFFC53D)),
        // Or et nuit : soleils.
        Back(Color(0xFF2B1C12), Color(0xFFFFC53D), Color(0xFFD98A0B)),
    )

/** Nombre de dos dessinés (un de départ, un par coffre). */
val BACK_COUNT: Int = BACKS.size

/** Dos de carte n° [index] : cadre clair, puis le motif de pagne, découpé aux coins arrondis. */
fun DrawScope.drawCardBack(
    index: Int,
    topLeft: Offset,
    w: Float,
) {
    val back = BACKS[index.coerceIn(0, BACKS.size - 1)]
    drawCardBase(topLeft, w, MaquisColors.CardFace)
    val h = w * CARD_RATIO
    val inset = w * INSET
    val inner = Rect(topLeft.x + inset, topLeft.y + inset, topLeft.x + w - inset, topLeft.y + h - inset)
    val clip = Path()
    clip.addRoundRect(RoundRect(inner, CornerRadius(w * INNER_RADIUS)))
    clipPath(clip) {
        drawRect(back.ground, inner.topLeft, inner.size)
        val cell = w * CELL
        when (index.coerceIn(0, BACKS.size - 1)) {
            0 -> diamonds(inner, cell, back)
            1 -> rings(inner, cell, back)
            2 -> weave(inner, cell, back)
            3 -> zigzag(inner, cell, back)
            4 -> wax(inner, cell, back)
            5 -> chevrons(inner, cell, back)
            else -> suns(inner, cell, back)
        }
    }
}

private fun DrawScope.grid(
    area: Rect,
    cell: Float,
    each: (Offset, Int, Int) -> Unit,
) {
    var row = 0
    var y = area.top + cell / 2
    while (y < area.bottom + cell) {
        var col = 0
        var x = area.left + if (row % 2 == 0) cell / 2 else 0f
        while (x < area.right + cell) {
            each(Offset(x, y), row, col)
            x += cell
            col++
        }
        y += cell
        row++
    }
}

private fun DrawScope.diamonds(
    area: Rect,
    cell: Float,
    back: Back,
) = grid(area, cell) { c, row, _ ->
    val d = Path()
    val r = cell * DIAMOND
    d.moveTo(c.x, c.y - r)
    d.lineTo(c.x + r, c.y)
    d.lineTo(c.x, c.y + r)
    d.lineTo(c.x - r, c.y)
    d.close()
    drawPath(d, if (row % 3 == 1) back.accent else back.motif)
}

private fun DrawScope.rings(
    area: Rect,
    cell: Float,
    back: Back,
) = grid(area, cell * 2) { c, _, _ ->
    drawCircle(back.motif, cell * RING_OUT, c, style = Stroke(cell * STROKE))
    drawCircle(back.accent, cell * RING_IN, c, style = Stroke(cell * STROKE))
    drawCircle(back.motif, cell * DOT, c)
}

private fun DrawScope.weave(
    area: Rect,
    cell: Float,
    back: Back,
) = grid(area, cell) { c, row, col ->
    val color = if ((row + col) % 2 == 0) back.motif else back.accent
    if ((row * 3 + col) % 4 != 3) drawRect(color, Offset(c.x - cell * BLOCK, c.y - cell * BLOCK / 2), Size(cell * BLOCK * 2, cell * BLOCK))
}

private fun DrawScope.zigzag(
    area: Rect,
    cell: Float,
    back: Back,
) {
    var y = area.top
    var line = 0
    while (y < area.bottom + cell) {
        val p = Path()
        var x = area.left - cell
        p.moveTo(x, y)
        var up = true
        while (x < area.right + cell) {
            x += cell / 2
            p.lineTo(x, if (up) y - cell / 3 else y)
            up = !up
        }
        drawPath(p, if (line % 3 == 2) back.accent else back.motif, style = Stroke(cell * STROKE * 1.5f))
        y += cell * ZIG_GAP
        line++
    }
}

private fun DrawScope.wax(
    area: Rect,
    cell: Float,
    back: Back,
) = grid(area, cell * WAX_CELL) { c, row, _ ->
    drawCircle(back.motif, cell * WAX_R, c)
    drawCircle(back.accent, cell * WAX_R * if (row % 2 == 0) WAX_IN else WAX_DOT, c)
}

private fun DrawScope.chevrons(
    area: Rect,
    cell: Float,
    back: Back,
) = grid(area, cell) { c, row, _ ->
    val p = Path()
    p.moveTo(c.x - cell * CHEV, c.y + cell * CHEV / 2)
    p.lineTo(c.x, c.y - cell * CHEV / 2)
    p.lineTo(c.x + cell * CHEV, c.y + cell * CHEV / 2)
    drawPath(p, if (row % 4 == 0) back.accent else back.motif, style = Stroke(cell * STROKE * 1.4f))
}

private fun DrawScope.suns(
    area: Rect,
    cell: Float,
    back: Back,
) = grid(area, cell * SUN_CELL) { c, _, col ->
    drawSuit(Suit.SOLEIL, c, cell * SUN_R, if (col % 2 == 0) back.motif else back.accent, back.ground)
}

private const val INSET = 0.07f
private const val INNER_RADIUS = 0.06f
private const val CELL = 0.2f
private const val DIAMOND = 0.34f
private const val RING_OUT = 0.75f
private const val RING_IN = 0.45f
private const val DOT = 0.15f
private const val STROKE = 0.12f
private const val BLOCK = 0.4f
private const val ZIG_GAP = 0.7f
private const val WAX_CELL = 1.4f
private const val WAX_R = 0.48f
private const val WAX_IN = 0.45f
private const val WAX_DOT = 0.2f
private const val CHEV = 0.4f
private const val SUN_CELL = 1.5f
private const val SUN_R = 0.5f
