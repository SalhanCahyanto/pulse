package com.example.pulse.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Skema Warna Kustom Pulse
private val CustomDarkColorScheme = darkColorScheme(
    primary = LimeGreen,
    background = DarkBackground,
    surface = DarkCard,
    onPrimary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White
)

private val CustomLightColorScheme = lightColorScheme(
    primary = LimeGreen,
    background = LightBackground,
    surface = LightBackground,
    onPrimary = DarkCard,
    onBackground = DarkCard,
    onSurface = DarkCard
)

@Composable
fun PulseTheme(
    darkTheme: Boolean = false, // Set default false agar tema terang Kustom SORA digunakan
    dynamicColor: Boolean = false, // Diset false agar warna kustom LimeGreen konsisten
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> CustomDarkColorScheme
        else -> CustomLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
