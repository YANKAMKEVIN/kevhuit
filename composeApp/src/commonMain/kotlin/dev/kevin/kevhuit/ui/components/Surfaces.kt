package dev.kevin.kevhuit.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import dev.kevin.kevhuit.domain.model.Suit
import dev.kevin.kevhuit.ui.theme.Dimens
import dev.kevin.kevhuit.ui.theme.MaquisColors
import dev.kevin.kevhuit.ui.theme.MaquisTheme
import dev.kevin.kevhuit.ui.theme.Spacing
import dev.kevin.kevhuit.ui.wax.Imprime
import dev.kevin.kevhuit.ui.wax.faceDeCarte
import dev.kevin.kevhuit.ui.wax.lisiere
import dev.kevin.kevhuit.ui.wax.rememberWax

/**
 * Fond de tous les écrans : le tapis de jeu, un pagne wax clair imprimé une fois puis répété, bordé en
 * haut de sa lisière violette ; le contenu reste dans la zone sûre.
 */
@Composable
fun ScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val tapis = rememberWax(Imprime.TAPIS)
    Box(
        modifier
            .fillMaxSize()
            .background(tapis)
            .lisiere()
            .safeDrawingPadding(),
        content = content,
    )
}

/**
 * Face de carte : le support des textes hors de la table (fenêtres, accueil). Crème, tranche dorée, un 8
 * et le symbole de [suit] aux deux coins ; la marge laisse ces indices hors du texte.
 */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    suit: Suit = Suit.SOLEIL,
    content: @Composable ColumnScope.() -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val index = MaquisTheme.type.number.copy(color = MaquisColors.Action, fontSize = Dimens.indexText)
    Column(
        modifier
            .faceDeCarte(suit, measurer to index)
            .padding(horizontal = Spacing.xl, vertical = Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
        content = content,
    )
}

/** Écran secondaire (réglages, carnet) : carte retour, titre peint, contenu centré de largeur bornée. */
@Composable
fun MenuScaffold(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    tag: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    ScreenBackground(Modifier.testTag(tag)) {
        Column(Modifier.fillMaxSize().padding(horizontal = Spacing.l)) {
            Row(Modifier.fillMaxWidth().height(Dimens.topBar), verticalAlignment = Alignment.CenterVertically) {
                CardIconButton(MaquisIcons.Back, backLabel, onBack, Modifier.testTag("retour"))
                Text(
                    title,
                    style =
                        MaquisTheme.type.title.copy(
                            color = MaquisColors.Action,
                        ),
                    modifier =
                        Modifier.padding(start = Spacing.m).semantics {
                            heading()
                        },
                )
            }
            Column(
                Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth().align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
                content = content,
            )
        }
    }
}

/** Rangée d'étoiles : [count] pleines sur [of]. La couleur n'est pas seule à parler : les vides sont creuses. */
@Composable
fun StarRow(
    count: Int,
    modifier: Modifier = Modifier,
    of: Int = MAX_STARS,
    size: Dp = Dimens.star,
) {
    Row(modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        repeat(of) { i ->
            Icon(
                MaquisIcons.Star,
                contentDescription = null,
                tint = if (i < count) MaquisColors.Sun else MaquisColors.InkFaint,
                modifier = Modifier.size(size),
            )
        }
    }
}

const val MAX_STARS = 3
