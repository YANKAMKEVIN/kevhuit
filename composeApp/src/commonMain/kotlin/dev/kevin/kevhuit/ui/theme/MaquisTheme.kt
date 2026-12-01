package dev.kevin.kevhuit.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : sable clair, encre brune, violet bissap pour agir ; Material 3 pour les composants système. */
@Composable
fun MaquisTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = MaquisColors.Action,
            onPrimary = MaquisColors.White,
            secondary = MaquisColors.Sun,
            onSecondary = MaquisColors.Ink,
            background = MaquisColors.Sand,
            onBackground = MaquisColors.Ink,
            surface = MaquisColors.Paper,
            onSurface = MaquisColors.Ink,
            surfaceVariant = MaquisColors.SandDeep,
            onSurfaceVariant = MaquisColors.InkSoft,
            outline = MaquisColors.SandLine,
            error = MaquisColors.Danger,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalMaquisTypography provides maquisTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `MaquisTheme.type.title`. */
object MaquisTheme {
    val type: MaquisTypography
        @Composable @ReadOnlyComposable
        get() = LocalMaquisTypography.current
}
