package com.mathtugofwar.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/** The app's forest/wood color scheme, approved in the UI-polish mockup session. */
val MathTugOfWarColorScheme: ColorScheme = lightColorScheme(
    primary = HostTeamColor,
    onPrimary = PlankText,
    secondary = PlankDark,
    onSecondary = PlankText,
    tertiary = GuestTeamColor,
    onTertiary = WoodText,
    error = FlagColor,
    onError = PlankText,
    background = Parchment,
    onBackground = WoodText,
    surface = Parchment,
    onSurface = WoodText,
)

@Composable
fun MathTugOfWarTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = MathTugOfWarColorScheme, content = content)
}
