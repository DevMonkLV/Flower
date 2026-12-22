package com.example.kbt_kval_darbs.ui.theme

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
    primary = FlowerPurpleLight,
    onPrimary = Color(0xFF211637),
    secondary = FlowerPurple,
    tertiary = LeafGreen,
    background = Color(0xFF121218),
    surface = Color(0xFF1E1E2A)
)

private val LightColorScheme = lightColorScheme(
    primary = FlowerPurple,
    primaryContainer = FlowerPurpleBg,
    secondary = FlowerPurpleLight,
    tertiary = LeafGreen,
    background = FlowerBackground,
    surface = FlowerSurface,
    surfaceContainerLow = FlowerSurface,
    onPrimary = Color.White,
    onBackground = Color(0xFF1C1C28),
    onSurface = Color(0xFF1C1C28)
)

@Composable
fun KBT_Kval_DarbsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Set to false to maintain strict Figma branding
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
