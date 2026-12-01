package dev.kevin.kevhuit.ui.theme

import androidx.compose.ui.graphics.Color
import dev.kevin.kevhuit.domain.model.Suit

/**
 * Palette du maquis : fond crème, encre brune, natte de raphia sous les cartes. Une seule couleur
 * d'action, le violet du bissap, qu'aucune enseigne n'utilise. Les quatre enseignes restent distinctes
 * pour les trois daltonismes (vérifié par les tests) et portent chacune son symbole.
 */
object MaquisColors {
    val Sand = Color(0xFFFBF1DE)
    val SandDeep = Color(0xFFF3E2C4)
    val SandLine = Color(0xFFDFC59A)
    val Paper = Color(0xFFFFFBF3)
    val Ink = Color(0xFF4A2B1A)
    val InkSoft = Color(0xFF6B4E3A)
    val InkFaint = Color(0x666B4E3A)
    val Action = Color(0xFF7E3AA0)
    val ActionLight = Color(0xFFA564C4)
    val ActionDeep = Color(0xFF5A2675)
    val Sun = Color(0xFFFFC53D)
    val SunDeep = Color(0xFFD98A0B)
    val Danger = Color(0xFFB8321F)
    val White = Color(0xFFFFFFFF)
    val Shadow = Color(0x33301808)
    val Scrim = Color(0xB82A1608)

    /** La natte de raphia sur laquelle on joue, et le bois de la table. */
    val Mat = Color(0xFFEBCB92)
    val MatWeave = Color(0xFFD9B272)
    val Wood = Color(0xFFA9713E)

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
