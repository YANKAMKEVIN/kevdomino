package dev.kevin.kevdomino.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : sable clair, encre brune, violet bissap pour agir ; Material 3 pour les composants système. */
@Composable
fun TerrasseTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = TerrasseColors.Action,
            onPrimary = TerrasseColors.White,
            secondary = TerrasseColors.Sun,
            onSecondary = TerrasseColors.Ink,
            background = TerrasseColors.Sand,
            onBackground = TerrasseColors.Ink,
            surface = TerrasseColors.Paper,
            onSurface = TerrasseColors.Ink,
            surfaceVariant = TerrasseColors.SandDeep,
            onSurfaceVariant = TerrasseColors.InkSoft,
            outline = TerrasseColors.SandLine,
            error = TerrasseColors.Danger,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalTerrasseTypography provides terrasseTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `TerrasseTheme.type.title`. */
object TerrasseTheme {
    val type: TerrasseTypography
        @Composable @ReadOnlyComposable
        get() = LocalTerrasseTypography.current
}
