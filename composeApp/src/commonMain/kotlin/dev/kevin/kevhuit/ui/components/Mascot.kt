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
import dev.kevin.kevhuit.ui.theme.MaquisColors

/** Humeurs de Margo, le margouillat mascotte. */
enum class Mood { HAPPY, CHEER, SAD, THINK }

/**
 * Margo, le margouillat des murs de la cour : tête orange, corps bleu, il hoche la tête comme ses
 * cousins au soleil. Il tient une carte (un 8, bien sûr) et suit l'humeur du moment. Dessiné en code.
 */
@Composable
fun Mascot(
    mood: Mood,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.clearAndSetSemantics {}) { drawMascot(mood) }
}

/** Dessine Margo dans tout l'espace disponible. */
fun DrawScope.drawMascot(mood: Mood) = drawMascot(mood, center, size.minDimension)

/** Dessine Margo dans le carré de côté [side] centré en [middle] (sert aussi aux portraits). */
@Suppress("LongMethod")
fun DrawScope.drawMascot(
    mood: Mood,
    middle: Offset,
    side: Float,
) {
    val u = side / UNITS
    val left = middle.x - side / 2
    val top = middle.y - side / 2

    fun at(
        x: Float,
        y: Float,
    ) = Offset(left + x * u, top + y * u)

    fun oval(
        color: Color,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
    ) = drawOval(color, at(x, y), Size(w * u, h * u))

    // Ombre, queue enroulée et pattes.
    oval(MaquisColors.Shadow, 18f, 90f, 64f, 8f)
    val tail = Path()
    tail.moveTo(left + 66 * u, top + 86 * u)
    tail.cubicTo(left + 90 * u, top + 90 * u, left + 96 * u, top + 70 * u, left + 84 * u, top + 64 * u)
    drawPath(tail, MascotColors.BodyDark, style = Stroke(7 * u, cap = StrokeCap.Round))
    oval(MascotColors.BodyDark, 24f, 80f, 16f, 11f)
    oval(MascotColors.BodyDark, 60f, 80f, 16f, 11f)
    // Corps bleu, ventre clair.
    oval(MascotColors.BodyDark, 26f, 52f, 48f, 40f)
    oval(MascotColors.Body, 28f, 53.5f, 44f, 36f)
    oval(MascotColors.Belly, 38f, 62f, 24f, 24f)
    // La carte tenue contre le ventre (un 8 : le roi de la table).
    val tilt = if (mood == Mood.CHEER) -6f else 0f
    drawRoundRect(MaquisColors.CardEdge, at(41f, 62f + tilt), Size(18 * u, 25 * u), CornerRadius(3 * u))
    drawRoundRect(MaquisColors.CardFace, at(42f, 63f + tilt), Size(16 * u, 23 * u), CornerRadius(2.5f * u))
    drawCircle(MascotColors.Eight, 3.2f * u, at(50f, 71f + tilt), style = Stroke(1.8f * u))
    drawCircle(MascotColors.Eight, 3.8f * u, at(50f, 78.5f + tilt), style = Stroke(1.8f * u))
    // Bras : levés pour la fête, croisés sous le menton pour réfléchir.
    val armY = if (mood == Mood.CHEER) 50f else 70f
    drawLine(MascotColors.Body, at(31f, 64f), at(22f, armY), 6 * u, StrokeCap.Round)
    val chin = if (mood == Mood.THINK) at(60f, 50f) else at(78f, armY)
    drawLine(MascotColors.Body, at(69f, 64f), chin, 6 * u, StrokeCap.Round)
    // Tête orange, crête et joues.
    oval(MascotColors.HeadDark, 18f, 12f, 64f, 48f)
    oval(MascotColors.Head, 20f, 13.5f, 60f, 44f)
    for (i in 0 until CREST) {
        drawCircle(MascotColors.Crest, 3.6f * u, at(38f + i * 8f, 13f - if (i == 1) 2f else 0f))
    }
    oval(MascotColors.Cheek, 22f, 38f, 11f, 7f)
    oval(MascotColors.Cheek, 67f, 38f, 11f, 7f)
    // Les yeux sur les côtés de la tête, comme un vrai lézard.
    val gaze =
        when (mood) {
            Mood.HAPPY -> Offset.Zero
            Mood.CHEER -> Offset(0f, -1.2f * u)
            Mood.SAD -> Offset(0f, 1.4f * u)
            Mood.THINK -> Offset(1.6f * u, -1.6f * u)
        }
    for (x in listOf(32f, 68f)) {
        drawCircle(MascotColors.HeadDark, 9.5f * u, at(x, 31f))
        drawCircle(MaquisColors.White, 8f * u, at(x, 31f))
        if (mood == Mood.CHEER) {
            val arc = Path()
            arc.moveTo(left + (x - 5) * u, top + 32 * u)
            arc.quadraticTo(left + x * u, top + 25 * u, left + (x + 5) * u, top + 32 * u)
            drawPath(arc, MaquisColors.Ink, style = Stroke(2.6f * u, cap = StrokeCap.Round))
        } else {
            drawCircle(MaquisColors.Ink, 4.2f * u, at(x, 31f) + gaze)
            drawCircle(MaquisColors.White, 1.4f * u, at(x - 1.5f, 29.4f) + gaze)
        }
    }
    if (mood == Mood.SAD) {
        drawLine(MaquisColors.Ink, at(24f, 21f), at(37f, 23.5f), 2.4f * u, StrokeCap.Round)
        drawLine(MaquisColors.Ink, at(76f, 21f), at(63f, 23.5f), 2.4f * u, StrokeCap.Round)
    }
    drawMouth(mood, left, top, u)
}

private fun DrawScope.drawMouth(
    mood: Mood,
    left: Float,
    top: Float,
    u: Float,
) {
    val mouth = Path()
    when (mood) {
        Mood.HAPPY -> {
            mouth.moveTo(left + 38 * u, top + 44 * u)
            mouth.quadraticTo(left + 50 * u, top + 53 * u, left + 62 * u, top + 44 * u)
            drawPath(mouth, MaquisColors.Ink, style = Stroke(2.8f * u, cap = StrokeCap.Round))
        }
        Mood.CHEER -> {
            mouth.moveTo(left + 37 * u, top + 42 * u)
            mouth.quadraticTo(left + 50 * u, top + 60 * u, left + 63 * u, top + 42 * u)
            mouth.close()
            drawPath(mouth, MaquisColors.Ink)
            drawOval(MascotColors.Tongue, Offset(left + 45 * u, top + 48 * u), Size(10 * u, 5 * u))
        }
        Mood.SAD -> {
            mouth.moveTo(left + 41 * u, top + 50 * u)
            mouth.quadraticTo(left + 50 * u, top + 43 * u, left + 59 * u, top + 50 * u)
            drawPath(mouth, MaquisColors.Ink, style = Stroke(2.8f * u, cap = StrokeCap.Round))
        }
        Mood.THINK -> {
            drawLine(MaquisColors.Ink, Offset(left + 42 * u, top + 47 * u), Offset(left + 56 * u, top + 45 * u), 2.8f * u, StrokeCap.Round)
        }
    }
}

private object MascotColors {
    val Head = Color(0xFFF28A2E)
    val HeadDark = Color(0xFFC0611A)
    val Crest = Color(0xFFE0482B)
    val Cheek = Color(0x66E0482B)
    val Body = Color(0xFF3B6FD0)
    val BodyDark = Color(0xFF274C93)
    val Belly = Color(0xFFBFD3F2)
    val Tongue = Color(0xFFFF7A6B)
    val Eight = Color(0xFF7E3AA0)
}

private const val UNITS = 100f
private const val CREST = 3
