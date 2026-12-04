package dev.kevin.kevdomino.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : la table du maquis (vert bouteille, ivoire, craie) ; Material 3 pour les composants système. */
@Composable
fun QuartierTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = QuartierColors.Action,
            onPrimary = QuartierColors.White,
            secondary = QuartierColors.Sun,
            onSecondary = QuartierColors.Ink,
            background = QuartierColors.Table,
            onBackground = QuartierColors.Chalk,
            surface = QuartierColors.Ivory,
            onSurface = QuartierColors.Ink,
            surfaceVariant = QuartierColors.SandDeep,
            onSurfaceVariant = QuartierColors.InkSoft,
            outline = QuartierColors.SandLine,
            error = QuartierColors.Danger,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalQuartierTypography provides quartierTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `QuartierTheme.type.title`. */
object QuartierTheme {
    val type: QuartierTypography
        @Composable @ReadOnlyComposable
        get() = LocalQuartierTypography.current
}
