package dev.kevin.kevhuit.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevhuit.domain.campaign.Campaign
import dev.kevin.kevhuit.presentation.home.HomeEvent
import dev.kevin.kevhuit.presentation.home.HomeUiState
import dev.kevin.kevhuit.presentation.home.HomeViewModel
import dev.kevin.kevhuit.resources.Res
import dev.kevin.kevhuit.resources.album_title
import dev.kevin.kevhuit.resources.app_title
import dev.kevin.kevhuit.resources.chest_in
import dev.kevin.kevhuit.resources.game_beyond
import dev.kevin.kevhuit.resources.game_challenge
import dev.kevin.kevhuit.resources.game_daily
import dev.kevin.kevhuit.resources.game_duo
import dev.kevin.kevhuit.resources.game_free
import dev.kevin.kevhuit.resources.home_daily_done
import dev.kevin.kevhuit.resources.home_daily_locked
import dev.kevin.kevhuit.resources.home_resume
import dev.kevin.kevhuit.resources.settings_title
import dev.kevin.kevhuit.resources.stars
import dev.kevin.kevhuit.resources.streak
import dev.kevin.kevhuit.resources.upcoming
import dev.kevin.kevhuit.resources.verb_deal
import dev.kevin.kevhuit.ui.components.AppButton
import dev.kevin.kevhuit.ui.components.ButtonStyle
import dev.kevin.kevhuit.ui.components.CardIconButton
import dev.kevin.kevhuit.ui.components.MaquisIcons
import dev.kevin.kevhuit.ui.components.Mascot
import dev.kevin.kevhuit.ui.components.Mood
import dev.kevin.kevhuit.ui.components.Panel
import dev.kevin.kevhuit.ui.components.ScreenBackground
import dev.kevin.kevhuit.ui.components.pulse
import dev.kevin.kevhuit.ui.text.label
import dev.kevin.kevhuit.ui.text.stageName
import dev.kevin.kevhuit.ui.theme.Dimens
import dev.kevin.kevhuit.ui.theme.MaquisColors
import dev.kevin.kevhuit.ui.theme.MaquisTheme
import dev.kevin.kevhuit.ui.theme.Spacing
import dev.kevin.kevhuit.ui.wax.Eventail
import dev.kevin.kevhuit.ui.wax.Talon
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(viewModel: HomeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreenContent(state, viewModel::onEvent)
}

/**
 * L'accueil, posé sur le tapis de wax : le nom du jeu peint en biais à gauche, Margo devant un éventail de
 * dos de cartes qui respire, l'étape en cours sur une face de carte (le chemin du coffre compté en cartes)
 * et, sous le pouce, le paquet « Donner » qui lance le prochain défi. Les autres façons de jouer (défi du
 * jour, partie libre, à deux) sont de petites cartes sous le paquet.
 */
@Composable
fun HomeScreenContent(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    ScreenBackground(Modifier.testTag("ecran-accueil")) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val screen = maxHeight
            val buttonTop = screen * BUTTON_AT
            Column(Modifier.fillMaxWidth().height(buttonTop), horizontalAlignment = Alignment.CenterHorizontally) {
                TopRow(state, onEvent)
                Column(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.l),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterVertically),
                ) {
                    Box(Modifier.fillMaxWidth()) {
                        Eventail(min(Dimens.fanCard, screen * FAN_SHARE), Modifier.align(Alignment.CenterEnd).padding(end = Spacing.l))
                        PaintedTitle(stringResource(Res.string.app_title), Modifier.align(Alignment.CenterStart))
                    }
                    Mascot(
                        Mood.HAPPY,
                        Modifier.align(Alignment.CenterHorizontally).size(min(Dimens.mascot, screen * MASCOT_SHARE)),
                    )
                    Journey(state, Modifier.align(Alignment.CenterHorizontally))
                }
            }
            Column(
                Modifier.align(Alignment.TopCenter).offset(y = buttonTop).padding(horizontal = Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                val beat by pulse(active = state.level == 1 && !state.inProgress)
                AppButton(
                    stringResource(if (state.inProgress) Res.string.home_resume else Res.string.verb_deal, state.level),
                    { onEvent(HomeEvent.PlayClicked) },
                    Modifier
                        .widthIn(min = Dimens.buttonMinWidth)
                        .testTag("jouer")
                        .graphicsLayer {
                            scaleX = 1f + beat * PLAY_GROW
                            scaleY = 1f + beat * PLAY_GROW
                        },
                    ButtonStyle.PRIMARY,
                    detail = if (state.inProgress) null else stringResource(Res.string.game_challenge, state.level),
                )
                Modes(state, onEvent)
            }
        }
    }
}

/**
 * Le nom du jeu, peint en Shrikhand, penché, aligné à gauche : un passage d'or décalé sous le violet,
 * comme l'impression à deux couleurs d'un wax quand les rouleaux ne tombent pas tout à fait juste.
 */
@Composable
private fun PaintedTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    val type = MaquisTheme.type.display
    Box(
        modifier
            .padding(start = Spacing.s, top = Spacing.xs)
            .graphicsLayer { rotationZ = TITLE_TILT }
            .semantics { heading() },
    ) {
        Text(
            title,
            style = type.copy(color = MaquisColors.Sun),
            modifier = Modifier.offset(x = Dimens.misprint, y = Dimens.misprint).clearAndSetSemantics {},
        )
        Text(title, style = type)
    }
}

/** Étoiles à gauche ; carnet de route et réglages à droite. */
@Composable
private fun TopRow(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    val starsLabel = pluralStringResource(Res.plurals.stars, state.stars, state.stars)
    val chip = RoundedCornerShape(Dimens.cartouche)
    Row(
        Modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Row(
            Modifier
                .background(MaquisColors.Paper, chip)
                .border(Dimens.faceLine, MaquisColors.CardEdge, chip)
                .padding(horizontal = Spacing.m, vertical = Spacing.xs)
                .clearAndSetSemantics { contentDescription = starsLabel },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(MaquisIcons.Star, contentDescription = null, tint = MaquisColors.SunDeep, modifier = Modifier.size(Dimens.star))
            Text("${state.stars}", style = MaquisTheme.type.number)
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.End)) {
            CardIconButton(
                MaquisIcons.Album,
                stringResource(Res.string.album_title),
                { onEvent(HomeEvent.AlbumClicked) },
                Modifier.testTag("carnet"),
            )
            CardIconButton(
                MaquisIcons.Settings,
                stringResource(Res.string.settings_title),
                { onEvent(HomeEvent.SettingsClicked) },
                Modifier.testTag("reglages"),
            )
        }
    }
}

/**
 * Où en est la campagne, sur une face de carte : l'étape en cours, le chemin jusqu'au prochain coffre
 * (une carte posée par défi gagné), la règle qui arrive.
 */
@Composable
private fun Journey(
    state: HomeUiState,
    modifier: Modifier = Modifier,
) {
    Panel(modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth()) {
        val beyond = state.level > Campaign.LEVELS
        Text(
            stringResource(if (beyond) Res.string.game_beyond else stageName(state.stage)),
            style = MaquisTheme.type.heading,
        )
        if (!beyond) {
            Talon(Campaign.STAGE - state.toChest, Campaign.STAGE)
            Text(pluralStringResource(Res.plurals.chest_in, state.toChest, state.toChest), style = MaquisTheme.type.label)
        }
        state.nextRule?.let {
            Text(
                stringResource(Res.string.upcoming, stringResource(it.label), Campaign.introducedAt(it)),
                style = MaquisTheme.type.label,
            )
        }
    }
}

/** Les autres façons de jouer, en petites cartes : le défi du jour (fermé au début), la partie libre, à deux. */
@Composable
private fun Modes(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
        val daily =
            when {
                !state.dailyOpen -> stringResource(Res.string.home_daily_locked, HomeViewModel.DAILY_FROM)
                state.dailyDone -> stringResource(Res.string.home_daily_done)
                state.streak > 0 -> pluralStringResource(Res.plurals.streak, state.streak, state.streak)
                else -> stringResource(Res.string.game_daily)
            }
        ModeIcon(
            if (state.dailyOpen) MaquisIcons.Calendar else MaquisIcons.Lock,
            daily,
            "jour",
            enabled = state.dailyOpen && !state.dailyDone,
        ) { onEvent(HomeEvent.DailyClicked) }
        ModeIcon(MaquisIcons.Cards, stringResource(Res.string.game_free), "libre") { onEvent(HomeEvent.FreeClicked) }
        ModeIcon(MaquisIcons.Duo, stringResource(Res.string.game_duo), "deux") { onEvent(HomeEvent.DuoClicked) }
    }
}

/** Une petite carte de mode, son nom dessous (jamais l'icône seule). */
@Composable
private fun ModeIcon(
    icon: ImageVector,
    label: String,
    tag: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Column(
        Modifier.widthIn(min = Dimens.toolWidth, max = Dimens.toolWidth * 1.4f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        CardIconButton(icon, label, onClick, Modifier.testTag(tag), enabled = enabled, size = Dimens.modeIcon)
        Text(
            label,
            style = MaquisTheme.type.label,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

private const val BUTTON_AT = 0.72f
private const val MASCOT_SHARE = 0.18f
private const val FAN_SHARE = 0.07f
private const val TITLE_TILT = -4f
private const val PLAY_GROW = 0.05f
