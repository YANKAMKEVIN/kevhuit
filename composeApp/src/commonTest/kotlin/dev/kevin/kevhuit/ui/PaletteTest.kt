package dev.kevin.kevhuit.ui

import androidx.compose.ui.graphics.Color
import dev.kevin.kevhuit.domain.model.Suit
import dev.kevin.kevhuit.ui.theme.MaquisColors
import dev.kevin.kevhuit.ui.theme.colors
import dev.kevin.kevhuit.ui.theme.edge
import dev.kevin.kevhuit.ui.wax.Imprime
import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * La palette est vérifiée, pas supposée : contraste des textes (WCAG), lisibilité des symboles et des
 * valeurs sur la carte blanche, et enseignes qui restent distinctes pour les trois daltonismes
 * (simulation de Machado, 2009).
 */
class PaletteTest {
    private fun linear(c: Float): Double = if (c <= 0.04045f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun rgb(c: Color) = doubleArrayOf(linear(c.red), linear(c.green), linear(c.blue))

    private fun luminance(c: Color): Double = rgb(c).let { 0.2126 * it[0] + 0.7152 * it[1] + 0.0722 * it[2] }

    private fun contrast(
        a: Color,
        b: Color,
    ): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun simulate(
        c: Color,
        m: Array<DoubleArray>,
    ): DoubleArray {
        val v = rgb(c)
        return DoubleArray(3) { r -> (m[r][0] * v[0] + m[r][1] * v[1] + m[r][2] * v[2]).coerceIn(0.0, 1.0) }
    }

    private fun lab(v: DoubleArray): DoubleArray {
        fun f(t: Double) = if (t > 0.008856) cbrt(t) else 7.787 * t + 16.0 / 116
        val fx = f((0.4124 * v[0] + 0.3576 * v[1] + 0.1805 * v[2]) / 0.95047)
        val fy = f(0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2])
        val fz = f((0.0193 * v[0] + 0.1192 * v[1] + 0.9505 * v[2]) / 1.08883)
        return doubleArrayOf(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz))
    }

    private fun distance(
        a: DoubleArray,
        b: DoubleArray,
    ): Double = sqrt((0..2).sumOf { (a[it] - b[it]).pow(2) })

    @Test
    fun `les textes ont un contraste suffisant sur leurs fonds`() {
        val pairs =
            listOf(
                "encre sur papier" to (MaquisColors.Ink to MaquisColors.Paper),
                "encre sur sable" to (MaquisColors.Ink to MaquisColors.Sand),
                "encre sur sable fonce" to (MaquisColors.Ink to MaquisColors.SandDeep),
                "encre sur jaune" to (MaquisColors.Ink to MaquisColors.Sun),
                "encre douce sur papier" to (MaquisColors.InkSoft to MaquisColors.Paper),
                "encre douce sur sable" to (MaquisColors.InkSoft to MaquisColors.Sand),
                "encre douce sur sable fonce" to (MaquisColors.InkSoft to MaquisColors.SandDeep),
                "blanc sur son contour de bouton" to (MaquisColors.White to MaquisColors.ActionDeep),
                "blanc sur le voile" to (MaquisColors.White to Color(0xFF2A1608)),
                "encre sur le tapis" to (MaquisColors.Ink to MaquisColors.Mat),
                "creme sur le dos de carte" to (MaquisColors.Paper to MaquisColors.Action),
                "creme sur le cartouche" to (MaquisColors.Paper to MaquisColors.ActionDeep),
                "or sur le cartouche" to (MaquisColors.Sun to MaquisColors.ActionDeep),
                "creme sur le galon violet" to (MaquisColors.Paper to MaquisColors.Action),
                "encre sur le galon d'or" to (MaquisColors.Ink to MaquisColors.Sun),
                "creme sur le galon rouge" to (MaquisColors.Paper to MaquisColors.Danger),
                "violet du titre sur la face de carte" to (MaquisColors.Action to MaquisColors.Paper),
                "blanc sur la bulle d'annonce" to (MaquisColors.White to MaquisColors.Action),
                "blanc sur la pastille de penalite" to (MaquisColors.White to MaquisColors.Danger),
                "blanc sur la bulle de passe" to (MaquisColors.White to MaquisColors.InkSoft),
            )
        pairs.forEach { (name, colors) ->
            val ratio = contrast(colors.first, colors.second)
            assertTrue(ratio >= TEXT_CONTRAST, "$name : $ratio")
        }
    }

    @Test
    fun `le texte pose sur le tapis de wax se lit sur chaque couleur du motif`() {
        Imprime.TAPIS.darkest.forEach { under ->
            assertTrue(contrast(MaquisColors.Ink, under) >= TEXT_CONTRAST, "encre sur $under")
            assertTrue(contrast(MaquisColors.InkSoft, under) >= TEXT_CONTRAST, "encre douce sur $under")
            assertTrue(contrast(MaquisColors.Action, under) >= TEXT_CONTRAST, "titre violet sur $under")
        }
    }

    @Test
    fun `le motif du dos de carte se detache de son fond violet`() {
        val back = Imprime.DOS
        listOf(back.ring, back.heart, back.dot).forEach { motif ->
            assertTrue(contrast(motif, back.ground) >= MOTIF_CONTRAST, "motif $motif sur le violet")
        }
    }

    @Test
    fun `valeurs et symboles se lisent sur la carte blanche`() {
        Suit.entries.forEach { suit ->
            val value = contrast(suit.colors.dark, MaquisColors.CardFace)
            val symbol = contrast(suit.edge, MaquisColors.CardFace)
            assertTrue(value >= TEXT_CONTRAST, "valeur $suit : $value")
            assertTrue(symbol >= SYMBOL_CONTRAST, "symbole $suit : $symbol")
        }
    }

    @Test
    fun `les enseignes restent distinctes pour les trois daltonismes`() {
        val views = mapOf("vision courante" to NORMAL, "protanopie" to PROTAN, "deuteranopie" to DEUTAN, "tritanopie" to TRITAN)
        views.forEach { (view, matrix) ->
            val seen = Suit.entries.associateWith { lab(simulate(it.colors.main, matrix)) }
            for (a in Suit.entries) {
                for (b in Suit.entries) {
                    if (a.ordinal < b.ordinal) {
                        val d = distance(seen.getValue(a), seen.getValue(b))
                        assertTrue(d >= MIN_DISTANCE, "$view : $a et $b trop proches ($d)")
                    }
                }
            }
            val action = lab(simulate(MaquisColors.Action, matrix))
            Suit.entries.forEach { suit ->
                val d = distance(seen.getValue(suit), action)
                assertTrue(d >= MIN_DISTANCE, "$view : $suit trop proche du violet d'action ($d)")
            }
        }
    }

    private companion object {
        const val TEXT_CONTRAST = 4.5
        const val SYMBOL_CONTRAST = 3.0

        /** Un motif de wax se voit sur son fond sans crier : un écart net, pas un texte. */
        const val MOTIF_CONTRAST = 1.5

        /** Écart de couleur (ΔE 1976) en dessous duquel deux teintes se confondent d'un coup d'œil. */
        const val MIN_DISTANCE = 12.0
        val NORMAL = arrayOf(doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, 1.0, 0.0), doubleArrayOf(0.0, 0.0, 1.0))
        val PROTAN =
            arrayOf(
                doubleArrayOf(0.152286, 1.052583, -0.204868),
                doubleArrayOf(0.114503, 0.786281, 0.099216),
                doubleArrayOf(-0.003882, -0.048116, 1.051998),
            )
        val DEUTAN =
            arrayOf(
                doubleArrayOf(0.367322, 0.860646, -0.227968),
                doubleArrayOf(0.280085, 0.672501, 0.047413),
                doubleArrayOf(-0.011820, 0.042940, 0.968881),
            )
        val TRITAN =
            arrayOf(
                doubleArrayOf(1.255528, -0.076749, -0.178779),
                doubleArrayOf(-0.078411, 0.930809, 0.147602),
                doubleArrayOf(0.004733, 0.691367, 0.303900),
            )
    }
}
