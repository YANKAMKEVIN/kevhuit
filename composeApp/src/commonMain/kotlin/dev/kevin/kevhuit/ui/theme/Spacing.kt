package dev.kevin.kevhuit.ui.theme

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Espacements (jetons) : jamais de valeur en dur dans les écrans. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

/** Tailles des éléments récurrents. */
object Dimens {
    /** Bouton principal : au moins 240 x 52 dp, sous le pouce. */
    val buttonHeight = 60.dp
    val buttonHeightSmall = 48.dp
    val buttonMinWidth = 240.dp
    val buttonLip = 5.dp
    val iconButton = 48.dp
    val toolButton = 52.dp
    val icon = 24.dp
    val fanCard = 64.dp
    val misprint = 3.dp
    val border = 2.dp
    val contentMaxWidth = 520.dp
    val menuMaxWidth = 320.dp
    val cardRadius = 12.dp
    val dialogRadius = 12.dp

    /** Coin d'une carte-bouton, marge crème du dos, décalage d'une carte du paquet, tranche d'une face. */
    val cardCorner = 10.dp
    val cardRim = 3.dp
    val stackStep = 2.dp
    val faceLine = 1.5.dp
    val indexText = 14.sp
    val cartouche = 8.dp

    /** Symbole aux coins d'une face (rayon) et sa marge au bord. */
    val pip = 5.dp
    val pipMargin = 6.dp

    /** Galon des consignes : hauteur des dents, couture ; lisière du haut des écrans. */
    val tooth = 4.dp
    val stripInset = 6.dp
    val stitch = 1.5.dp
    val selvedge = 7.dp

    /** Cartes du chemin vers le coffre. */
    val talonCard = 15.dp
    val talonGap = 5.dp

    /** Une carte-bouton à icône est plus haute que large, comme une carte. */
    const val ICON_CARD_TALL = 1.17f
    val topBar = 56.dp
    val toolBar = 80.dp
    val star = 22.dp
    val starBig = 54.dp
    val mascot = 150.dp
    val mascotBig = 190.dp
    val stamp = 64.dp
    val progressBar = 14.dp
    val hand = 54.dp
    val messageStrip = 60.dp
    val toolWidth = 76.dp
    val mascotSmall = 96.dp
    val titleOutline = 6.dp
    val logoOutline = 8.dp
    val chip = 36.dp

    /** Cible tactile minimale d'une carte de la main (la partie visible d'une carte recouverte). */
    val minTarget = 46.dp
    val portrait = 64.dp
    val portraitSmall = 52.dp
    val suitButton = 76.dp
    val backSwatch = 54.dp
    val modeIcon = 60.dp
}
