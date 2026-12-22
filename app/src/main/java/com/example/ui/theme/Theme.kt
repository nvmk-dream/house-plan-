package com.example.ui.theme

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
    primary = BlueprintSky,
    onPrimary = Color(0xFF061A2F),
    primaryContainer = Color(0xFF163B63),
    onPrimaryContainer = Color(0xFFD5E7FF),
    secondary = DraftingAmberBright,
    onSecondary = Color(0xFF281600),
    secondaryContainer = Color(0xFF4B2D00),
    onSecondaryContainer = Color(0xFFFFDFB0),
    tertiary = DraftingTealLight,
    onTertiary = Color(0xFF04222D),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = Color(0xFFF87171)
)

private val LightColorScheme = lightColorScheme(
    primary = BlueprintCobalt,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E8FA),
    onPrimaryContainer = BlueprintNavy,
    secondary = DraftingAmber,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF0D6),
    onSecondaryContainer = Color(0xFF5C3100),
    tertiary = DraftingTeal,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = ErrorCrimson
)

@Composable
fun PlanCraftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> DarkColorScheme
            else -> LightColorScheme
        }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PlanCraftTypography,
        content = content
    )
}
