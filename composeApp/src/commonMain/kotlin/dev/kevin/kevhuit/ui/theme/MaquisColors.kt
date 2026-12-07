package dev.kevin.kevhuit.ui.theme

import androidx.compose.ui.graphics.Color
import dev.kevin.kevhuit.domain.model.Suit

/**
 * Palette du wax : le tapis de jeu est un pagne imprimé (fond crème doré, motifs or, vert et violet),
 * les boutons sont des dos de cartes en wax violet, les fenêtres des faces de cartes crème. Encre brune
 * pour le texte. Une seule couleur d'action, le violet du pagne, qu'aucune enseigne n'utilise. Les quatre
 * enseignes restent distinctes pour les trois daltonismes (vérifié par les tests) et portent chacune
 * son symbole.
 */
object MaquisColors {
    val Sand = Color(0xFFF6E3BA)
    val SandDeep = Color(0xFFEED7A6)
    val SandLine = Color(0xFFD9B97A)
    val Paper = Color(0xFFFFF6E0)
    val Ink = Color(0xFF4A2B1A)
    val InkSoft = Color(0xFF6B4E3A)
    val InkFaint = Color(0x666B4E3A)
    val Action = Color(0xFF6A2C91)
    val ActionLight = Color(0xFF8A4BB0)
    val ActionDeep = Color(0xFF4A1D66)
    val Sun = Color(0xFFF4B41A)
    val SunDeep = Color(0xFFC98A06)
    val Danger = Color(0xFFB8321F)
    val White = Color(0xFFFFFFFF)
    val Shadow = Color(0x33301808)
    val Scrim = Color(0xB82A1608)

    /** Le vert du wax : deuxième couleur des motifs, jamais seule pour dire quelque chose. */
    val Leaf = Color(0xFF12805C)

    /** Le tapis de jeu en wax sur lequel on joue (le fond du pagne). */
    val Mat = Color(0xFFF6E3BA)

    /** Face et tranche des cartes. */
    val CardFace = Color(0xFFFFFDF7)
    val CardEdge = Color(0xFFD8C7A8)
}

/** Couleur d'une enseigne (symbole) et sa nuance sombre (valeur écrite sur la carte blanche). */
data class SuitColors(
    val main: Color,
    val dark: Color,
)

val Suit.colors: SuitColors
    get() =
        when (this) {
            Suit.CAURI -> SuitColors(Color(0xFF2C63C9), Color(0xFF1D4690))
            Suit.TAMBOUR -> SuitColors(Color(0xFFD9412B), Color(0xFFA82A18))
            Suit.FEUILLE -> SuitColors(Color(0xFF0F6B4F), Color(0xFF0A4F3A))
            Suit.SOLEIL -> SuitColors(Color(0xFFF2A81D), Color(0xFF8F5A00))
        }

/**
 * Couleur du bord d'un symbole sur le blanc d'une carte : sa couleur, ou sa nuance sombre quand elle est
 * trop claire pour s'y détacher (le jaune du soleil). Vérifié par les tests (contraste ≥ 3).
 */
val Suit.edge: Color
    get() = if (this == Suit.SOLEIL) colors.dark else colors.main
