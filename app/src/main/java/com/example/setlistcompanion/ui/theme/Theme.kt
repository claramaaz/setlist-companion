package com.example.setlistcompanion.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = VioletLight,
    onPrimary = Color(0xFF2E0A7A),
    primaryContainer = VioletDarkContainer,
    onPrimaryContainer = VioletContainer,
    secondary = FuchsiaLight,
    onSecondary = Color(0xFF5E0040),
    secondaryContainer = FuchsiaDarkContainer,
    onSecondaryContainer = FuchsiaContainer,
    tertiary = OrchidLight,
    background = DarkBackground,
    surface = DarkBackground
)

private val LightColorScheme = lightColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    primaryContainer = VioletContainer,
    onPrimaryContainer = OnVioletContainer,
    secondary = Fuchsia,
    onSecondary = Color.White,
    secondaryContainer = FuchsiaContainer,
    onSecondaryContainer = OnFuchsiaContainer,
    tertiary = Orchid
)

@Composable
fun SetlistCompanionTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Off: the phone's wallpaper colors would replace our violet and fuchsia.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}