package dev.kevin.kevhuit.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.ui.theme.MaquisColors

/** Portrait d'un adversaire (ou de Margo pour le second joueur à deux, si [opponent] est nul). */
@Composable
fun Portrait(
    opponent: Opponent?,
    modifier: Modifier = Modifier,
    mood: Mood = Mood.HAPPY,
) {
    Canvas(modifier.clearAndSetSemantics {}) {
        drawPortrait(opponent, Offset(size.width / 2, size.height / 2), size.minDimension / 2, mood)
    }
}

/** Couleur de fond du médaillon de chaque adversaire (jamais seule : le visage et le nom suivent). */
val Opponent.tone: Color
    get() =
        when (this) {
            Opponent.AWA -> Color(0xFFFFD873)
            Opponent.MOUSSA -> Color(0xFF9FD9B4)
            Opponent.FANTA -> Color(0xFF9CC1F0)
            Opponent.KOFI -> Color(0xFFD1B3E6)
        }

/**
 * Médaillon rond de rayon [r] centré en [c] : Awa et ses deux macarons, Moussa et sa casquette,
 * Tantie Fanta et son foulard noué, le doyen Kofi, son bonnet brodé, ses lunettes et sa barbe blanche.
 */
@Suppress("LongMethod", "CyclomaticComplexMethod")
fun DrawScope.drawPortrait(
    opponent: Opponent?,
    c: Offset,
    r: Float,
    mood: Mood = Mood.HAPPY,
) {
    drawCircle(MaquisColors.Paper, r, c)
    if (opponent == null) {
        drawCircle(Color(0xFFFFE2B8), r * INNER, c)
        drawMascot(mood, c, 2 * r * INNER * MASCOT_FIT)
        drawCircle(MaquisColors.SandLine, r, c, style = Stroke(r * RING))
        return
    }
    drawCircle(opponent.tone, r * INNER, c)
    val u = r / UNITS

    fun at(
        x: Float,
        y: Float,
    ) = Offset(c.x + x * u, c.y + y * u)
    val skin =
        when (opponent) {
            Opponent.AWA -> Color(0xFF8A5A3B)
            Opponent.MOUSSA -> Color(0xFF6B4026)
            Opponent.FANTA -> Color(0xFF7A4A2C)
            Opponent.KOFI -> Color(0xFF5A3420)
        }
    // Épaules et habit.
    val cloth =
        when (opponent) {
            Opponent.AWA -> Color(0xFFE0482B)
            Opponent.MOUSSA -> Color(0xFF243A7A)
            Opponent.FANTA -> Color(0xFFF2A81D)
            Opponent.KOFI -> Color(0xFFFFFBF3)
        }
    drawOval(cloth, at(-56f, 48f), Size(112 * u, 70 * u))
    // Coiffures derrière la tête.
    when (opponent) {
        Opponent.AWA -> {
            drawCircle(Color(0xFF2B1C12), 17 * u, at(-34f, -40f))
            drawCircle(Color(0xFF2B1C12), 17 * u, at(34f, -40f))
        }
        Opponent.FANTA -> drawOval(Color(0xFF0F6B4F), at(-44f, -72f), Size(88 * u, 56 * u))
        else -> Unit
    }
    // Visage.
    drawOval(skin, at(-32f, -42f), Size(64 * u, 80 * u))
    drawCircle(skin, 8 * u, at(-32f, 0f))
    drawCircle(skin, 8 * u, at(32f, 0f))
    when (opponent) {
        Opponent.AWA -> drawOval(Color(0xFF2B1C12), at(-31f, -46f), Size(62 * u, 26 * u))
        Opponent.MOUSSA -> {
            drawRoundRect(Color(0xFFD9412B), at(-33f, -52f), Size(66 * u, 26 * u), CornerRadius(12 * u))
            drawRoundRect(Color(0xFFA82A18), at(-6f, -32f), Size(46 * u, 9 * u), CornerRadius(5 * u))
        }
        Opponent.FANTA -> {
            drawOval(Color(0xFF0F6B4F), at(-36f, -58f), Size(72 * u, 34 * u))
            drawCircle(Color(0xFFFFC53D), 5 * u, at(-14f, -44f))
            drawCircle(Color(0xFFFFC53D), 5 * u, at(10f, -48f))
            drawCircle(Color(0xFFFFC53D), 4 * u, at(26f, -38f))
        }
        Opponent.KOFI -> {
            drawRoundRect(Color(0xFF7E3AA0), at(-28f, -56f), Size(56 * u, 22 * u), CornerRadius(6 * u))
            drawLine(Color(0xFFFFC53D), at(-24f, -46f), at(24f, -46f), 3 * u, StrokeCap.Round)
            val beard = Path()
            beard.moveTo(c.x - 26 * u, c.y + 10 * u)
            beard.quadraticTo(c.x, c.y + 58 * u, c.x + 26 * u, c.y + 10 * u)
            beard.close()
            drawPath(beard, Color(0xFFF3EDE4))
        }
    }
    // Yeux, sourire.
    val eyeY = -6f
    val sad = mood == Mood.SAD
    for (x in listOf(-12f, 12f)) {
        drawCircle(MaquisColors.Ink, 4.2f * u, at(x, eyeY))
        drawCircle(MaquisColors.White, 1.3f * u, at(x - 1.2f, eyeY - 1.4f))
    }
    if (opponent == Opponent.KOFI) {
        for (x in listOf(-12f, 12f)) drawCircle(MaquisColors.Ink, 9 * u, at(x, eyeY), style = Stroke(2.2f * u))
        drawLine(MaquisColors.Ink, at(-3f, eyeY), at(3f, eyeY), 2.2f * u)
    }
    val mouth = Path()
    val mouthY = if (opponent == Opponent.KOFI) 16f else 18f
    mouth.moveTo(c.x - 10 * u, c.y + mouthY * u)
    mouth.quadraticTo(c.x, c.y + (mouthY + if (sad) -6f else 9f) * u, c.x + 10 * u, c.y + mouthY * u)
    drawPath(mouth, MaquisColors.Ink, style = Stroke(3f * u, cap = StrokeCap.Round))
    drawCircle(MaquisColors.SandLine, r, c, style = Stroke(r * RING))
}

private const val UNITS = 70f
private const val INNER = 0.9f
private const val RING = 0.08f
private const val MASCOT_FIT = 0.9f
