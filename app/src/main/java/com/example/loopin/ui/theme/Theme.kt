package com.example.loopin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// LoopIn has a single dark, orange-accented look. Material components (dialogs, switches,
// text fields, progress indicators…) take their colours from here, so they match the
// brand instead of the phone's wallpaper.
private val LoopInColorScheme = darkColorScheme(
    primary = OrangePrimary,
    onPrimary = Color.White,
    primaryContainer = AvatarBgDark,
    onPrimaryContainer = OrangeSecondary,
    secondary = OrangeSecondary,
    onSecondary = Color.White,
    tertiary = Info,
    onTertiary = Color.White,
    background = BgBase,
    onBackground = TextPrimary,
    surface = Surface1,
    onSurface = TextPrimary,
    surfaceVariant = Surface2,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = BgBase,
    surfaceContainerLow = BgSecondary,
    surfaceContainer = CardDefault,
    surfaceContainerHigh = Surface2,
    surfaceContainerHighest = Surface3,
    inverseSurface = TextPrimary,
    inverseOnSurface = BgBase,
    error = Error,
    onError = Color.Black,
    outline = Border,
    outlineVariant = DividerSubtle
)

@Composable
fun LoopInTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LoopInColorScheme,
        typography = Typography,
        content = content
    )
}
