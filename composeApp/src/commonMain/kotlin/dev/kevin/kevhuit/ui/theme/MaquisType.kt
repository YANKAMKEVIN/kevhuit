package dev.kevin.kevhuit.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.kevin.kevhuit.resources.Res
import dev.kevin.kevhuit.resources.nunito_bold
import dev.kevin.kevhuit.resources.nunito_extrabold
import dev.kevin.kevhuit.resources.nunito_regular
import dev.kevin.kevhuit.resources.shrikhand_regular
import dev.kevin.kit.ui.i18n.scriptAware
import org.jetbrains.compose.resources.Font

/**
 * Typographie : Shrikhand (SIL OFL, embarquée), le lettrage gras et penché des enseignes peintes et des
 * lisières de pagne, pour le nom du jeu, les titres, les boutons et les chiffres ; Nunito pour le texte.
 * Shrikhand n'a qu'une graisse : ses styles restent en poids normal (jamais de gras simulé). Échelle
 * courte : six tailles.
 */
@Immutable
data class MaquisTypography(
    /** Nom du jeu et titres d'émotion (victoire) : grands, penchés, imprimés en deux passes. */
    val display: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val button: TextStyle,
    val number: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
)

@Composable
fun maquisTypography(): MaquisTypography {
    val paintedLatin = FontFamily(Font(Res.font.shrikhand_regular, FontWeight.Normal))
    val sansLatin =
        FontFamily(
            Font(Res.font.nunito_regular, FontWeight.Normal),
            Font(Res.font.nunito_bold, FontWeight.Bold),
            Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
        )
    val painted = scriptAware(paintedLatin)
    val sans = scriptAware(sansLatin)
    return MaquisTypography(
        display =
            TextStyle(
                fontFamily = painted,
                fontWeight = FontWeight.Normal,
                fontSize = 44.sp,
                lineHeight = 46.sp,
                color = MaquisColors.Action,
            ),
        title =
            TextStyle(
                fontFamily = painted,
                fontWeight = FontWeight.Normal,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                color = MaquisColors.Ink,
            ),
        heading =
            TextStyle(
                fontFamily = painted,
                fontWeight = FontWeight.Normal,
                fontSize = 19.sp,
                lineHeight = 24.sp,
                color = MaquisColors.Ink,
            ),
        button = TextStyle(fontFamily = painted, fontWeight = FontWeight.Normal, fontSize = 20.sp, color = MaquisColors.Paper),
        number = TextStyle(fontFamily = painted, fontWeight = FontWeight.Normal, fontSize = 20.sp, color = MaquisColors.Ink),
        body = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp, color = MaquisColors.Ink),
        bodyStrong =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = MaquisColors.Ink,
            ),
        label =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                color = MaquisColors.InkSoft,
            ),
        caption =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = MaquisColors.InkSoft,
            ),
    )
}

val LocalMaquisTypography = staticCompositionLocalOf<MaquisTypography> { error("MaquisTheme absent") }
