package dev.kevin.kevhuit.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevhuit.domain.model.Opponent
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.domain.model.TableSetup
import dev.kevin.kevhuit.presentation.setup.SetupEvent
import dev.kevin.kevhuit.presentation.setup.SetupUiState
import dev.kevin.kevhuit.presentation.setup.SetupViewModel
import dev.kevin.kevhuit.resources.Res
import dev.kevin.kevhuit.resources.back
import dev.kevin.kevhuit.resources.game_duo
import dev.kevin.kevhuit.resources.game_free
import dev.kevin.kevhuit.resources.setup_duo_text
import dev.kevin.kevhuit.resources.setup_hand
import dev.kevin.kevhuit.resources.setup_hand_less
import dev.kevin.kevhuit.resources.setup_hand_more
import dev.kevin.kevhuit.resources.setup_opponents
import dev.kevin.kevhuit.resources.setup_play
import dev.kevin.kevhuit.resources.setup_resume
import dev.kevin.kevhuit.resources.setup_rules
import dev.kevin.kevhuit.resources.setup_score
import dev.kevin.kevhuit.ui.components.AppButton
import dev.kevin.kevhuit.ui.components.ButtonStyle
import dev.kevin.kevhuit.ui.components.MaquisIcons
import dev.kevin.kevhuit.ui.components.MenuScaffold
import dev.kevin.kevhuit.ui.components.Panel
import dev.kevin.kevhuit.ui.components.Portrait
import dev.kevin.kevhuit.ui.components.RoundIconButton
import dev.kevin.kevhuit.ui.text.blurb
import dev.kevin.kevhuit.ui.text.label
import dev.kevin.kevhuit.ui.text.text
import dev.kevin.kevhuit.ui.theme.Dimens
import dev.kevin.kevhuit.ui.theme.MaquisColors
import dev.kevin.kevhuit.ui.theme.MaquisTheme
import dev.kevin.kevhuit.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun SetupScreen(
    duo: Boolean,
    viewModel: SetupViewModel = koinViewModel { parametersOf(duo) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SetupScreenContent(state, viewModel::onEvent)
}

/**
 * La partie libre : qui s'assoit à la table (de la plus tendre au plus redoutable), quelles règles de
 * quartier sont en jeu, combien de cartes en main. « Jouer » distribue une nouvelle donne.
 */
@Composable
fun SetupScreenContent(
    state: SetupUiState,
    onEvent: (SetupEvent) -> Unit,
) {
    val setup = state.setup
    val title = stringResource(if (setup.duo) Res.string.game_duo else Res.string.game_free)
    MenuScaffold(title, stringResource(Res.string.back), { onEvent(SetupEvent.BackClicked) }, "ecran-table") {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            if (setup.duo) Text(stringResource(Res.string.setup_duo_text), style = MaquisTheme.type.body)
            Panel(Modifier.fillMaxWidth()) {
                Heading(stringResource(Res.string.setup_opponents))
                Opponent.entries.forEach { opponent ->
                    val seated = opponent in setup.opponents
                    OpponentRow(opponent, seated, enabled = seated || state.canAdd) { onEvent(SetupEvent.OpponentToggled(opponent)) }
                }
            }
            Panel(Modifier.fillMaxWidth()) {
                Heading(stringResource(Res.string.setup_rules))
                Rule.entries.forEach { rule -> RuleRow(rule, rule in setup.rules) { onEvent(SetupEvent.RuleToggled(rule)) } }
            }
            Panel(Modifier.fillMaxWidth()) { HandRow(setup.handSize, onEvent) }
            if (!setup.duo && state.played > 0) {
                Text(
                    stringResource(Res.string.setup_score, state.wins, state.played),
                    style = MaquisTheme.type.label,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            AppButton(
                stringResource(Res.string.setup_play),
                { onEvent(SetupEvent.PlayClicked) },
                Modifier.fillMaxWidth().testTag("distribuer"),
                ButtonStyle.PRIMARY,
            )
            if (state.canResume) {
                AppButton(
                    stringResource(Res.string.setup_resume),
                    { onEvent(SetupEvent.ResumeClicked) },
                    Modifier.fillMaxWidth().testTag("reprendre-table"),
                    small = true,
                )
            }
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, style = MaquisTheme.type.heading, modifier = Modifier.semantics { heading() })
}

/** Un adversaire : portrait, nom, façon de jouer ; assis ou non (case cochée, pas seulement colorée). */
@Composable
private fun OpponentRow(
    opponent: Opponent,
    seated: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (seated) MaquisColors.SandDeep else MaquisColors.Paper)
            .border(Dimens.border, if (seated) MaquisColors.Action else MaquisColors.SandLine, shape)
            .toggleable(seated, enabled = enabled, role = Role.Checkbox) { onToggle() }
            .padding(Spacing.s)
            .testTag("adversaire-${opponent.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Portrait(opponent, Modifier.size(Dimens.portraitSmall))
        Column(Modifier.weight(1f)) {
            Text(stringResource(opponent.label), style = MaquisTheme.type.bodyStrong)
            Text(stringResource(opponent.blurb), style = MaquisTheme.type.label)
        }
        if (seated) Icon(MaquisIcons.Check, contentDescription = null, tint = MaquisColors.Action, modifier = Modifier.size(Dimens.icon))
    }
}

@Composable
private fun RuleRow(
    rule: Rule,
    on: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(on, role = Role.Switch) { onToggle() }
            .testTag("regle-${rule.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(rule.label), style = MaquisTheme.type.bodyStrong)
            Text(stringResource(rule.text), style = MaquisTheme.type.label)
        }
        Switch(
            checked = on,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = MaquisColors.Action, checkedThumbColor = MaquisColors.White),
        )
    }
}

@Composable
private fun HandRow(
    size: Int,
    onEvent: (SetupEvent) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Text(stringResource(Res.string.setup_hand, size), style = MaquisTheme.type.bodyStrong, modifier = Modifier.weight(1f))
        RoundIconButton(
            MaquisIcons.Minus,
            stringResource(Res.string.setup_hand_less),
            { onEvent(SetupEvent.HandMinus) },
            Modifier.testTag("main-moins"),
            enabled = size > TableSetup.MIN_HAND,
        )
        RoundIconButton(
            MaquisIcons.Plus,
            stringResource(Res.string.setup_hand_more),
            { onEvent(SetupEvent.HandPlus) },
            Modifier.testTag("main-plus"),
            enabled = size < TableSetup.MAX_HAND,
        )
    }
}
