package dev.kevin.kevhuit.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevhuit.domain.model.Rank
import dev.kevin.kevhuit.domain.model.Suit
import dev.kevin.kevhuit.game.GameEvent
import dev.kevin.kevhuit.game.GameUiState
import dev.kevin.kevhuit.game.Pointer
import dev.kevin.kevhuit.resources.Res
import dev.kevin.kevhuit.resources.suit_count
import dev.kevin.kevhuit.resources.suit_title
import dev.kevin.kevhuit.ui.cards.drawSuit
import dev.kevin.kevhuit.ui.components.GhostHand
import dev.kevin.kevhuit.ui.components.LocalUiFeedback
import dev.kevin.kevhuit.ui.components.Panel
import dev.kevin.kevhuit.ui.text.label
import dev.kevin.kevhuit.ui.theme.Dimens
import dev.kevin.kevhuit.ui.theme.MaquisColors
import dev.kevin.kevhuit.ui.theme.MaquisTheme
import dev.kevin.kevhuit.ui.theme.Spacing
import dev.kevin.kevhuit.ui.theme.colors
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Le 8 posé, on choisit la couleur demandée : quatre grosses touches, symbole et nom, avec le nombre de
 * cartes de chaque couleur qu'il reste en main (de quoi choisir sans compter). Toucher à côté annule.
 */
@Composable
fun SuitPicker(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val hand = state.table.handOf(state.viewer)
    val shown = (state.pointer as? Pointer.AtSuit)?.suit ?: state.hint?.suit
    Scrim(Modifier.testTag("choix-couleur"), onDismiss = { onEvent(GameEvent.SuitDismissed) }) {
        Panel(
            Modifier
                .align(Alignment.Center)
                .padding(Spacing.xl)
                .widthIn(max = Dimens.menuMaxWidth)
                .fillMaxWidth(),
        ) {
            Text(
                stringResource(Res.string.suit_title),
                style = MaquisTheme.type.title,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().semantics { heading() },
            )
            Suit.entries.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    pair.forEach { suit ->
                        SuitKey(
                            suit = suit,
                            count = hand.count { it.suit == suit && it.rank != Rank.HUIT },
                            marked = suit == shown,
                            ghost = state.pointer == Pointer.AtSuit(suit),
                            modifier = Modifier.weight(1f),
                        ) { onEvent(GameEvent.SuitChosen(suit)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SuitKey(
    suit: Suit,
    count: Int,
    marked: Boolean,
    ghost: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val feedback = LocalUiFeedback.current
    val shape = RoundedCornerShape(Dimens.cardRadius)
    val name = stringResource(suit.label)
    val countText = pluralStringResource(Res.plurals.suit_count, count, count)
    Box(modifier) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaquisColors.CardFace)
                .border(if (marked) Dimens.border * 2 else Dimens.border, if (marked) MaquisColors.Sun else MaquisColors.SandLine, shape)
                .clickable(role = Role.Button) {
                    feedback()
                    onClick()
                }.testTag("couleur-${suit.name.lowercase()}")
                .padding(Spacing.s),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Canvas(Modifier.size(Dimens.suitButton * SYMBOL_SHARE).clearAndSetSemantics {}) {
                drawSuit(suit, Offset(size.width / 2, size.height / 2), size.minDimension / 2, suit.colors.main)
            }
            Text(name, style = MaquisTheme.type.bodyStrong.copy(color = suit.colors.dark))
            Text(countText, style = MaquisTheme.type.caption)
        }
        if (ghost) GhostHand(Modifier.align(Alignment.BottomEnd).offset(x = Spacing.s, y = Spacing.s))
    }
}

private const val SYMBOL_SHARE = 0.6f
