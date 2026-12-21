package com.amiami.gadgethub.widget

import android.os.Build
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.glance.GlanceTheme
import androidx.glance.material3.ColorProviders

private val FallbackLightColors = lightColorScheme(
    primary = Color(0xFF1A60A5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD3E4FF),
    onPrimaryContainer = Color(0xFF001C38),
    secondary = Color(0xFF535F70),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD7E3F7),
    onSecondaryContainer = Color(0xFF101C2B),
    tertiary = Color(0xFF6B5778),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF2DAFF),
    onTertiaryContainer = Color(0xFF251431),
    background = Color(0xFFF3F6FC),
    onBackground = Color(0xFF191C20),
    surface = Color(0xFFF3F6FC),
    onSurface = Color(0xFF191C20),
    surfaceVariant = Color(0xFFE4E9F4),
    onSurfaceVariant = Color(0xFF43474E),
    outline = Color(0xFF73777F),
)

private val FallbackDarkColors = darkColorScheme(
    primary = Color(0xFFA2C9FF),
    onPrimary = Color(0xFF00315C),
    primaryContainer = Color(0xFF004882),
    onPrimaryContainer = Color(0xFFD3E4FF),
    secondary = Color(0xFFBBC7DB),
    onSecondary = Color(0xFF253140),
    secondaryContainer = Color(0xFF3B4858),
    onSecondaryContainer = Color(0xFFD7E3F7),
    tertiary = Color(0xFFD6BEE4),
    onTertiary = Color(0xFF3B2948),
    tertiaryContainer = Color(0xFF523F5F),
    onTertiaryContainer = Color(0xFFF2DAFF),
    background = Color(0xFF161920),
    onBackground = Color(0xFFE2E2E9),
    surface = Color(0xFF161920),
    onSurface = Color(0xFFE2E2E9),
    surfaceVariant = Color(0xFF262B35),
    onSurfaceVariant = Color(0xFFC3C6CF),
    outline = Color(0xFF8D9199),
)

private val FallbackColorProviders = ColorProviders(
    light = FallbackLightColors,
    dark = FallbackDarkColors,
)

/**
 * Applies Android 12+ Material You Dynamic Color automatically via GlanceTheme, and
 * falls back cleanly to GadgetHub's two-layer M3E tonal light/dark palette on API 24–30.
 */
@Composable
fun GadgetGlanceTheme(content: @Composable () -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        GlanceTheme(content = content)
    } else {
        GlanceTheme(colors = FallbackColorProviders, content = content)
    }
}
