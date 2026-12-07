package dev.kevin.kevhuit.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevhuit.domain.model.Rule
import dev.kevin.kevhuit.game.GameEvent
import dev.kevin.kevhuit.game.GameUiState
import dev.kevin.kevhuit.game.Overlay
import dev.kevin.kevhuit.resources.Res
import dev.kevin.kevhuit.resources.handover_go
import dev.kevin.kevhuit.resources.handover_text
import dev.kevin.kevhuit.resources.handover_title
import dev.kevin.kevhuit.resources.lost_replay
import dev.kevin.kevhuit.resources.lost_title
import dev.kevin.kevhuit.resources.pause_base_rule
import dev.kevin.kevhuit.resources.pause_home
import dev.kevin.kevhuit.resources.pause_restart
import dev.kevin.kevhuit.resources.pause_resume
import dev.kevin.kevhuit.resources.pause_rule_line
import dev.kevin.kevhuit.resources.pause_rules
import dev.kevin.kevhuit.resources.pause_saved
import dev.kevin.kevhuit.resources.pause_title
import dev.kevin.kevhuit.resources.seed_line
import dev.kevin.kevhuit.ui.components.AppButton
import dev.kevin.kevhuit.ui.components.ButtonStyle
import dev.kevin.kevhuit.ui.components.Mascot
import dev.kevin.kevhuit.ui.components.Mood
import dev.kevin.kevhuit.ui.components.Panel
import dev.kevin.kevhuit.ui.components.Portrait
import dev.kevin.kevhuit.ui.text.label
import dev.kevin.kevhuit.ui.text.text
import dev.kevin.kevhuit.ui.theme.Dimens
import dev.kevin.kevhuit.ui.theme.MaquisColors
import dev.kevin.kevhuit.ui.theme.MaquisTheme
import dev.kevin.kevhuit.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Voile sombre qui arrête les touchers : la table reste visible dessous, à sa place. */
@Composable
fun Scrim(
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxSize()
            .background(MaquisColors.Scrim)
            .pointerInput(onDismiss) { detectTapGestures { onDismiss?.invoke() } },
        content = content,
    )
}

/** Fenêtre centrée sur le voile, de largeur bornée. */
@Composable
private fun CenterPanel(
    tag: String,
    onDismiss: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scrim(Modifier.testTag(tag), onDismiss = onDismiss) {
        Panel(
            Modifier
                .align(Alignment.Center)
                .padding(Spacing.xl)
                .widthIn(max = Dimens.menuMaxWidth)
                .fillMaxWidth(),
        ) { content() }
    }
}

@Composable
private fun Title(text: String) {
    Text(
        text,
        style = MaquisTheme.type.title.copy(color = MaquisColors.Action),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().semantics { heading() },
    )
}

@Composable
private fun Body(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text, style = MaquisTheme.type.body, textAlign = TextAlign.Center, modifier = modifier.fillMaxWidth())
}

/** Pause : reprendre est le geste évident (toucher à côté reprend aussi) ; les règles en jeu sont rappelées. */
@Composable
fun PauseSheet(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    CenterPanel("pause-fenetre", onDismiss = { onEvent(GameEvent.ResumeClicked) }) {
        Title(stringResource(Res.string.pause_title))
        Body(stringResource(Res.string.pause_saved))
        Text(stringResource(Res.string.pause_rules), style = MaquisTheme.type.bodyStrong)
        Text("• " + stringResource(Res.string.pause_base_rule), style = MaquisTheme.type.label)
        Rule.entries.filter { it in state.table.config.rules }.forEach {
            Text(
                "• " + stringResource(Res.string.pause_rule_line, stringResource(it.label), stringResource(it.text)),
                style = MaquisTheme.type.label,
            )
        }
        AppButton(
            stringResource(Res.string.pause_resume),
            { onEvent(GameEvent.ResumeClicked) },
            Modifier.fillMaxWidth().testTag("reprendre"),
            ButtonStyle.PRIMARY,
        )
        AppButton(stringResource(Res.string.pause_restart), { onEvent(GameEvent.RestartClicked) }, Modifier.fillMaxWidth(), small = true)
        AppButton(
            stringResource(Res.string.pause_home),
            { onEvent(GameEvent.HomeClicked) },
            Modifier.fillMaxWidth().testTag("accueil"),
            small = true,
        )
    }
}

/** À deux : le voile cache la main tant que l'autre joueur n'a pas pris le téléphone. */
@Composable
fun HandoverSheet(
    overlay: Overlay.Handover,
    onEvent: (GameEvent) -> Unit,
) {
    CenterPanel("passage") {
        Mascot(Mood.THINK, Modifier.size(Dimens.mascotSmall).align(Alignment.CenterHorizontally))
        Title(stringResource(Res.string.handover_title, overlay.human + 1))
        Body(stringResource(Res.string.handover_text), Modifier.padding(bottom = Spacing.s))
        AppButton(
            stringResource(Res.string.handover_go),
            { onEvent(GameEvent.HandoverConfirmed) },
            Modifier.fillMaxWidth().testTag("je-joue"),
            ButtonStyle.PRIMARY,
        )
    }
}

/**
 * Échec : court, expliqué, sans punition. Qui a gagné, la règle à retenir, et la même donne se rejoue
 * en un toucher (la graine est affichée : on peut aussi la noter).
 */
@Composable
fun LostOverlay(
    overlay: Overlay.Lost,
    onEvent: (GameEvent) -> Unit,
) {
    Scrim(Modifier.testTag("echec")) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(Spacing.l)
                .padding(bottom = Spacing.xxl)
                .widthIn(max = Dimens.contentMaxWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Portrait(overlay.winner, Modifier.size(Dimens.portrait))
            Panel(Modifier.fillMaxWidth()) {
                Title(stringResource(Res.string.lost_title, stringResource(overlay.winner.label)))
                Body(stringResource(overlay.tip.text), Modifier.padding(bottom = Spacing.s))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    AppButton(
                        stringResource(Res.string.lost_replay),
                        { onEvent(GameEvent.RestartClicked) },
                        Modifier.fillMaxWidth().testTag("rejouer"),
                        ButtonStyle.PRIMARY,
                    )
                    AppButton(
                        stringResource(Res.string.pause_home),
                        { onEvent(GameEvent.HomeClicked) },
                        Modifier.fillMaxWidth().testTag("echec-accueil"),
                        ButtonStyle.GHOST,
                        small = true,
                    )
                }
                SeedLine(overlay.seed, overlay.fingerprint)
            }
        }
    }
}

/** La graine et l'empreinte de la donne : de quoi la rejouer et vérifier qu'elle n'a pas été arrangée. */
@Composable
fun SeedLine(
    seed: Long,
    fingerprint: String,
) {
    Text(
        stringResource(Res.string.seed_line, seed.toString(), fingerprint),
        style = MaquisTheme.type.caption,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().testTag("graine"),
    )
}
