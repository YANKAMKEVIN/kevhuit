package dev.kevin.kevhuit.ui.game

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import dev.kevin.kevhuit.game.GameUiState
import dev.kevin.kevhuit.resources.Res
import dev.kevin.kevhuit.resources.bubble_announce
import dev.kevin.kevhuit.resources.bubble_forgot
import dev.kevin.kevhuit.resources.bubble_pass
import dev.kevin.kevhuit.ui.text.seatName
import dev.kevin.kevhuit.ui.theme.MaquisColors
import dev.kevin.kevhuit.ui.theme.MaquisTheme
import org.jetbrains.compose.resources.stringResource

/** Les textes de la table, traduits une fois par composition (le dessin n'appelle pas les ressources). */
@Composable
fun tableLabels(state: GameUiState): TableLabels {
    val type = MaquisTheme.type
    return TableLabels(
        names =
            state.table.config.seats
                .map { seatName(it) },
        announce = stringResource(Res.string.bubble_announce),
        forgot = stringResource(Res.string.bubble_forgot),
        pass = stringResource(Res.string.bubble_pass),
        nameStyle = type.label.copy(color = MaquisColors.Ink),
        countStyle = type.label.copy(color = MaquisColors.Ink),
        penaltyStyle = type.number.copy(color = MaquisColors.White),
        bubbleStyle = type.number.copy(color = MaquisColors.White, fontSize = BUBBLE_SP.sp),
    )
}

private const val BUBBLE_SP = 18
