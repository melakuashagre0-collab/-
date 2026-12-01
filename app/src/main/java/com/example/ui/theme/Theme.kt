package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val LocalIsDarkTheme = staticCompositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = SchoolPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5EDFF),
    onPrimaryContainer = SchoolPrimaryDark,
    secondary = SchoolPrimaryLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE7FF),
    onSecondaryContainer = Color(0xFF0F2B6B),
    tertiary = SchoolGold,
    onTertiary = Color(0xFF382A00),
    tertiaryContainer = SchoolGoldLight,
    onTertiaryContainer = Color(0xFF4C3A00),
    background = SchoolBgLight,
    onBackground = SchoolTextDark,
    surface = SchoolSurfaceLight,
    onSurface = SchoolTextDark,
    surfaceVariant = Color(0xFFEEF2FA),
    onSurfaceVariant = SchoolMuted,
    outline = SchoolCardBorder,
    error = SchoolError,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = SchoolDarkPrimary,
    onPrimary = Color(0xFF0B132B),
    primaryContainer = SchoolDarkPrimaryContainer,
    onPrimaryContainer = SchoolDarkOnPrimaryContainer,
    secondary = Color(0xFF93C5FD),
    onSecondary = Color(0xFF0B132B),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = SchoolGold,
    onTertiary = Color(0xFF382A00),
    tertiaryContainer = Color(0xFF4C3A00),
    onTertiaryContainer = SchoolGoldLight,
    background = SchoolDarkBg,
    onBackground = SchoolDarkText,
    surface = SchoolDarkSurface,
    onSurface = SchoolDarkText,
    surfaceVariant = SchoolDarkSurfaceVariant,
    onSurfaceVariant = SchoolDarkMuted,
    outline = SchoolDarkBorder,
    error = Color(0xFFFF6B6B),
    onError = Color.Black
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Keep school brand colors consistent
    appLanguage: AppLanguage = AppLanguage.AMHARIC,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(
        LocalIsDarkTheme provides darkTheme,
        LocalAppLanguage provides appLanguage
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
