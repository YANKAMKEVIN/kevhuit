package dev.kevin.kevhuit.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.game.GameEvent
import dev.kevin.kevhuit.game.GameMode
import dev.kevin.kevhuit.game.GameUiState
import dev.kevin.kevhuit.game.Overlay
import dev.kevin.kevhuit.game.Pointer
import dev.kevin.kevhuit.resources.Res
import dev.kevin.kevhuit.resources.game_beyond
import dev.kevin.kevhuit.resources.game_challenge
import dev.kevin.kevhuit.resources.game_daily
import dev.kevin.kevhuit.resources.game_duo
import dev.kevin.kevhuit.resources.game_free
import dev.kevin.kevhuit.resources.game_hard
import dev.kevin.kevhuit.resources.game_pause
import dev.kevin.kevhuit.resources.game_rules_count
import dev.kevin.kevhuit.resources.tool_announce
import dev.kevin.kevhuit.resources.tool_announced
import dev.kevin.kevhuit.resources.tool_hint
import dev.kevin.kevhuit.resources.tool_pass
import dev.kevin.kevhuit.resources.tool_restart
import dev.kevin.kevhuit.ui.components.CardIconButton
import dev.kevin.kevhuit.ui.components.GhostHand
import dev.kevin.kevhuit.ui.components.MaquisIcons
import dev.kevin.kevhuit.ui.components.pulse
import dev.kevin.kevhuit.ui.text.stageName
import dev.kevin.kevhuit.ui.theme.Dimens
import dev.kevin.kevhuit.ui.theme.MaquisColors
import dev.kevin.kevhuit.ui.theme.MaquisTheme
import dev.kevin.kevhuit.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Barre du haut : la carte pause à gauche, la donne au centre (titre peint), la carte recommencer à droite. */
@Composable
fun GameTopBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    Box(Modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.m)) {
        CardIconButton(
            MaquisIcons.Pause,
            stringResource(Res.string.game_pause),
            { onEvent(GameEvent.PauseClicked) },
            Modifier.align(Alignment.CenterStart).testTag("pause"),
        )
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            val (title, subtitle) = titles(state)
            Text(title, style = MaquisTheme.type.heading.copy(color = MaquisColors.Action), modifier = Modifier.semantics { heading() })
            Text(subtitle, style = MaquisTheme.type.label.copy(color = MaquisColors.Ink))
        }
        CardIconButton(
            MaquisIcons.Restart,
            stringResource(Res.string.tool_restart),
            { onEvent(GameEvent.RestartClicked) },
            Modifier.align(Alignment.CenterEnd).testTag("recommencer"),
            enabled = state.overlay == Overlay.None,
        )
    }
}

/** Titre et sous-titre de la donne selon le mode. */
@Composable
private fun titles(state: GameUiState): Pair<String, String> {
    val rules = state.table.config.rules.active.size
    val rulesText = pluralStringResource(Res.plurals.game_rules_count, rules, rules)
    return when (val mode = state.mode) {
        is GameMode.Challenge -> {
            val n = mode.number
            stringResource(Res.string.game_challenge, n) to
                when {
                    n > Campaign.LEVELS -> stringResource(Res.string.game_beyond)
                    Campaign.isHard(n) -> stringResource(Res.string.game_hard)
                    else -> stringResource(stageName(Campaign.stage(n)))
                }
        }
        is GameMode.Daily -> stringResource(Res.string.game_daily) to rulesText
        is GameMode.Table -> stringResource(if (mode.setup.duo) Res.string.game_duo else Res.string.game_free) to rulesText
    }
}

/**
 * Les trois outils sous le pouce : « Dernière ! » (seulement quand la règle de l'annonce est en jeu),
 * l'indice (gratuit, sans limite, il explique sans jouer) et « Passer » (après avoir pioché).
 */
@Composable
fun GameToolBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val free = state.overlay == Overlay.None
    Row(
        Modifier.fillMaxWidth().height(Dimens.toolBar).padding(horizontal = Spacing.l),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (Rule.ANNONCE in state.table.config.rules) {
            Box(contentAlignment = Alignment.Center) {
                Tool(
                    MaquisIcons.Announce,
                    stringResource(if (state.announce) Res.string.tool_announced else Res.string.tool_announce),
                    "annonce",
                    enabled = free && state.canAnnounce,
                    selected = state.announce,
                    urgent = state.pointer == Pointer.AtAnnounce,
                ) { onEvent(GameEvent.AnnounceClicked) }
                if (state.pointer == Pointer.AtAnnounce && free) GhostHand(Modifier.offset(x = Spacing.l, y = Spacing.l))
            }
        }
        Tool(MaquisIcons.Hint, stringResource(Res.string.tool_hint), "indice", enabled = free && state.myTurn) {
            onEvent(GameEvent.HintClicked)
        }
        Tool(
            MaquisIcons.Pass,
            stringResource(Res.string.tool_pass),
            "passer",
            enabled = free && state.myTurn && state.table.drawn != null,
        ) { onEvent(GameEvent.PassClicked) }
    }
}

/** Un outil : une carte dos en l'air et son nom dessous. [urgent] la fait battre ; [selected] dore son médaillon. */
@Composable
private fun Tool(
    icon: ImageVector,
    label: String,
    tag: String,
    enabled: Boolean,
    selected: Boolean = false,
    urgent: Boolean = false,
    onClick: () -> Unit,
) {
    val beat by pulse(urgent)
    Column(
        Modifier.widthIn(min = Dimens.toolWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        CardIconButton(
            icon = icon,
            contentDescription = label,
            onClick = onClick,
            enabled = enabled,
            size = Dimens.toolButton,
            medallion = if (selected || urgent) MaquisColors.Sun else MaquisColors.Paper,
            modifier =
                Modifier
                    .testTag(tag)
                    .semantics { this.selected = selected }
                    .graphicsLayer {
                        scaleX = 1f + beat * URGENT_GROW
                        scaleY = 1f + beat * URGENT_GROW
                    },
        )
        Text(
            label,
            style = MaquisTheme.type.label.copy(color = if (enabled) MaquisColors.Ink else MaquisColors.InkSoft),
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

private const val URGENT_GROW = 0.12f
