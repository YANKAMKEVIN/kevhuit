package dev.kevin.kevhuit.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.game.GameUiState
import dev.kevin.kevhuit.resources.Res
import dev.kevin.kevhuit.resources.status_drawn
import dev.kevin.kevhuit.resources.status_penalty
import dev.kevin.kevhuit.resources.status_thinking
import dev.kevin.kevhuit.resources.status_turn
import dev.kevin.kevhuit.resources.status_turn_wild
import dev.kevin.kevhuit.resources.upcoming
import dev.kevin.kevhuit.ui.components.MaquisIcons
import dev.kevin.kevhuit.ui.text.adviceText
import dev.kevin.kevhuit.ui.text.label
import dev.kevin.kevhuit.ui.text.rankName
import dev.kevin.kevhuit.ui.text.refusalText
import dev.kevin.kevhuit.ui.text.seatName
import dev.kevin.kevhuit.ui.text.text
import dev.kevin.kevhuit.ui.theme.Dimens
import dev.kevin.kevhuit.ui.theme.MaquisColors
import dev.kevin.kevhuit.ui.theme.MaquisTheme
import dev.kevin.kevhuit.ui.theme.Spacing
import dev.kevin.kevhuit.ui.wax.galon
import org.jetbrains.compose.resources.stringResource

/** Le ton d'une consigne : la couleur du galon, celle du texte et de sa couture. */
private enum class Tone(
    val band: Color,
    val text: Color,
    val stitch: Color,
) {
    INFO(MaquisColors.Action, MaquisColors.Paper, MaquisColors.Sun),
    ADVICE(MaquisColors.Sun, MaquisColors.Ink, MaquisColors.ActionDeep),
    WARNING(MaquisColors.Danger, MaquisColors.Paper, MaquisColors.Sun),
}

private class Message(
    val text: String,
    val tone: Tone,
    val icon: ImageVector?,
)

/**
 * Le galon des consignes, de hauteur fixe : une bande de pagne crantée tendue d'un bord à l'autre, une
 * seule phrase à la fois, la plus utile sur le moment (pourquoi le coup est refusé, l'indice demandé, la
 * consigne du tutoriel, ce qu'il faut faire, qui réfléchit, la règle qui arrive). Le ton se lit à la
 * couleur du galon et à l'icône, jamais à la seule couleur.
 */
@Composable
fun MessageStrip(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    val message = messageFor(state)
    Box(
        modifier.fillMaxWidth().height(Dimens.messageStrip).padding(vertical = Spacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        if (message != null) {
            Row(
                Modifier
                    .fillMaxSize()
                    .galon(message.tone.band, message.tone.stitch)
                    .padding(horizontal = Spacing.l, vertical = Spacing.s)
                    .testTag("conseil")
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (message.icon != null) {
                    Icon(message.icon, contentDescription = null, tint = message.tone.text, modifier = Modifier.size(Dimens.star))
                }
                Text(
                    message.text,
                    style = MaquisTheme.type.bodyStrong.copy(color = message.tone.text, lineHeight = STRIP_LINE),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun messageFor(state: GameUiState): Message? {
    val table = state.table
    val refused = state.refused
    val hint = state.hint
    val lesson = state.lesson
    val thinking = state.thinking
    val upcoming = state.upcoming
    return when {
        refused != null -> Message(refusalText(refused.reason, table), Tone.WARNING, MaquisIcons.Lock)
        hint != null -> Message(adviceText(hint, table), Tone.ADVICE, MaquisIcons.Hint)
        lesson != null -> Message(stringResource(lesson.text), Tone.ADVICE, MaquisIcons.Hand)
        state.myTurn && table.penalty > 0 ->
            Message(
                stringResource(Res.string.status_penalty, table.penalty),
                Tone.WARNING,
                MaquisIcons.Cards,
            )
        state.myTurn && table.drawn != null -> Message(stringResource(Res.string.status_drawn), Tone.INFO, MaquisIcons.Pass)
        thinking != null ->
            Message(stringResource(Res.string.status_thinking, seatName(table.config.seats[thinking])), Tone.INFO, null)
        state.myTurn -> Message(turnText(state), Tone.INFO, MaquisIcons.Cards)
        upcoming != null ->
            Message(
                stringResource(Res.string.upcoming, stringResource(upcoming.label), Campaign.introducedAt(upcoming)),
                Tone.INFO,
                MaquisIcons.Lock,
            )
        else -> null
    }
}

/** « À toi : du soleil ou un 7, sinon pioche » (et le 8 quand il est en jeu). */
@Composable
private fun turnText(state: GameUiState): String {
    val table = state.table
    val suit = stringResource(table.suit.label)
    val rank = rankName(table.top.rank)
    return if (Rule.HUIT in table.config.rules) {
        stringResource(Res.string.status_turn_wild, suit, rank)
    } else {
        stringResource(Res.string.status_turn, suit, rank)
    }
}

private val STRIP_LINE = 18.sp
