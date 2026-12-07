package dev.kevin.kevhuit.ui.wax

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kevin.kevhuit.ui.theme.MaquisColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * La matière du jeu : le pagne wax. Un motif répété de « bouches de puits » (anneaux concentriques),
 * de graines en losange et de pois, comme sur les wax des marchés. [tile] est le pas du motif.
 * Les couleurs sont déjà mêlées au fond (aucune transparence au dessin) : le contraste du texte posé
 * dessus se vérifie sur [Imprime.darkest].
 */
enum class Imprime(
    val ground: Color,
    /** Grand anneau du puits. */
    val ring: Color,
    /** Cœur du puits. */
    val heart: Color,
    /** Pois du centre et couronne de pois. */
    val dot: Color,
    /** Graines en losange, aux bords du carreau. */
    val seed: Color,
    val tile: Dp,
) {
    /** Le tapis de jeu, fond de tous les écrans : un wax clair, doré, qui laisse le texte se lire. */
    TAPIS(
        ground = MaquisColors.Mat,
        ring = Color(0xFFF1D594),
        heart = Color(0xFFE2DCB6),
        dot = Color(0xFFE8CCBC),
        seed = Color(0xFFECD7BD),
        tile = 84.dp,
    ),

    /** Le dos des cartes-boutons : wax violet, or et vert, serré. */
    DOS(
        ground = MaquisColors.Action,
        ring = MaquisColors.Sun,
        heart = MaquisColors.Leaf,
        dot = MaquisColors.Paper,
        seed = Color(0xFF9B62BF),
        tile = 30.dp,
    ),
    ;

    /** Couleurs sous un texte posé sur ce wax : le contraste se vérifie sur chacune. */
    val darkest: List<Color> get() = listOf(ground, ring, heart, dot, seed)
}

/**
 * Le pinceau de wax : un carreau imprimé une seule fois par densité d'écran, puis répété. Peindre un fond
 * ou un dos de carte ne coûte ensuite qu'un remplissage.
 */
@Composable
fun rememberWax(imprime: Imprime = Imprime.TAPIS): Brush {
    val density = LocalDensity.current
    return remember(imprime, density.density) { WaxTiles.brush(imprime, density) }
}

/** Les carreaux déjà imprimés (deux wax, une densité par écran) : jamais redessinés. */
private object WaxTiles {
    private val brushes = HashMap<Pair<Imprime, Float>, Brush>()

    fun brush(
        imprime: Imprime,
        density: Density,
    ): Brush =
        brushes.getOrPut(imprime to density.density) {
            ShaderBrush(ImageShader(waxTile(imprime, density), TileMode.Repeated, TileMode.Repeated))
        }
}

/** Un carreau carré qui se raccorde à lui-même : le puits au centre, les graines à cheval sur les bords. */
internal fun waxTile(
    imprime: Imprime,
    density: Density,
): ImageBitmap {
    val side = with(density) { imprime.tile.toPx() }.roundToInt().coerceAtLeast(MIN_TILE)
    val image = ImageBitmap(side, side)
    val size = Size(side.toFloat(), side.toFloat())
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(image), size) { drawPrint(imprime, side.toFloat()) }
    return image
}

private fun DrawScope.drawPrint(
    imprime: Imprime,
    s: Float,
) {
    drawRect(imprime.ground)
    val c = Offset(s / 2, s / 2)
    // Le puits : un anneau large, un cœur plein, un pois au milieu.
    drawCircle(imprime.ring, s * RING_R, c, style = Stroke(s * RING_W))
    drawCircle(imprime.heart, s * HEART_R, c)
    drawCircle(imprime.dot, s * DOT_R, c)
    // La couronne de pois autour du puits.
    for (i in 0 until CROWN) {
        val a = 2 * PI * i / CROWN
        drawCircle(imprime.dot, s * CROWN_DOT, Offset(c.x + cos(a).toFloat() * s * CROWN_R, c.y + sin(a).toFloat() * s * CROWN_R))
    }
    // Les graines, coupées en deux par les bords : elles se recollent au carreau voisin.
    listOf(Offset(s / 2, 0f), Offset(s / 2, s), Offset(0f, s / 2), Offset(s, s / 2)).forEach { seed(it, s, imprime.seed) }
    // Aux coins, un demi-puits qui se recolle en un petit anneau.
    listOf(Offset.Zero, Offset(s, 0f), Offset(0f, s), Offset(s, s)).forEach {
        drawCircle(imprime.ring, s * CORNER_R, it, style = Stroke(s * CORNER_W))
    }
}

/** Une graine en losange allongé, couchée en biais. */
private fun DrawScope.seed(
    at: Offset,
    s: Float,
    color: Color,
) {
    val l = s * SEED_L
    val w = s * SEED_W
    val p =
        Path().apply {
            moveTo(at.x - l, at.y - l)
            quadraticTo(at.x + w, at.y - w, at.x + l, at.y + l)
            quadraticTo(at.x - w, at.y + w, at.x - l, at.y - l)
            close()
        }
    drawPath(p, color)
}

private const val MIN_TILE = 8
private const val RING_R = 0.27f
private const val RING_W = 0.08f
private const val HEART_R = 0.13f
private const val DOT_R = 0.045f
private const val CROWN = 10
private const val CROWN_R = 0.4f
private const val CROWN_DOT = 0.025f
private const val SEED_L = 0.1f
private const val SEED_W = 0.07f
private const val CORNER_R = 0.12f
private const val CORNER_W = 0.05f
