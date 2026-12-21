package com.amiami.gadgethub.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.expressiveLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.AccentColorPreset
import com.amiami.gadgethub.ui.components.LocalNeuralGlowEnabled
import com.amiami.gadgethub.ui.haptics.LocalAppHapticsEnabled
import com.amiami.gadgethub.util.DevicePerformanceProfile

val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalIsLowSpecDevice = staticCompositionLocalOf { false }
val LocalExpressiveMotionEnabled = staticCompositionLocalOf { true }

private fun ColorScheme.withPureBlackDark(): ColorScheme = copy(
    background = PureBlackBackground,
    surface = PureBlackSurface,
    surfaceContainerLowest = PureBlackSurfaceContainerLowest,
    surfaceContainerLow = PureBlackSurfaceContainerLow,
    surfaceContainer = PureBlackSurfaceContainer,
    surfaceContainerHigh = PureBlackSurfaceContainerHigh,
    surfaceContainerHighest = PureBlackSurfaceContainerHighest,
)

private fun buildDarkColorScheme(preset: AccentColorPreset): ColorScheme {
    val palette = accentPaletteFor(preset)
    return darkColorScheme(
        primary = palette.darkPrimary,
        onPrimary = palette.darkOnPrimary,
        primaryContainer = palette.darkPrimaryContainer,
        onPrimaryContainer = palette.darkOnPrimaryContainer,
        secondary = palette.darkSecondary,
        onSecondary = palette.darkOnSecondary,
        secondaryContainer = palette.darkSecondaryContainer,
        onSecondaryContainer = palette.darkOnSecondaryContainer,
        tertiary = palette.darkTertiary,
        onTertiary = palette.darkOnTertiary,
        tertiaryContainer = palette.darkTertiaryContainer,
        onTertiaryContainer = palette.darkOnTertiaryContainer,
        background = DarkBackground,
        onBackground = DarkOnBackground,
        surface = DarkSurface,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkOnSurfaceVariant,
        surfaceContainerLowest = DarkSurfaceContainerLowest,
        surfaceContainerLow = DarkSurfaceContainerLow,
        surfaceContainer = DarkSurfaceContainer,
        surfaceContainerHigh = DarkSurfaceContainerHigh,
        surfaceContainerHighest = DarkSurfaceContainerHighest,
        outline = DarkOutline,
        outlineVariant = DarkOutlineVariant,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun buildLightColorScheme(preset: AccentColorPreset): ColorScheme {
    val palette = accentPaletteFor(preset)
    return expressiveLightColorScheme().copy(
        primary = palette.lightPrimary,
        onPrimary = palette.lightOnPrimary,
        primaryContainer = palette.lightPrimaryContainer,
        onPrimaryContainer = palette.lightOnPrimaryContainer,
        secondary = palette.lightSecondary,
        onSecondary = palette.lightOnSecondary,
        secondaryContainer = palette.lightSecondaryContainer,
        onSecondaryContainer = palette.lightOnSecondaryContainer,
        tertiary = palette.lightTertiary,
        onTertiary = palette.lightOnTertiary,
        tertiaryContainer = palette.lightTertiaryContainer,
        onTertiaryContainer = palette.lightOnTertiaryContainer,
        background = LightBackground,
        surface = LightSurface,
        onSurface = LightOnSurface,
        onSurfaceVariant = LightOnSurfaceVariant,
        surfaceContainerLowest = LightSurfaceContainerLowest,
        surfaceContainerLow = LightSurfaceContainerLow,
        surfaceContainer = LightSurfaceContainer,
        surfaceContainerHigh = LightSurfaceContainerHigh,
        surfaceContainerHighest = LightSurfaceContainerHighest,
        outline = LightOutline,
        outlineVariant = LightOutlineVariant,
    )
}

fun resolveAppColorScheme(
    context: Context,
    darkTheme: Boolean,
    dynamicColor: Boolean,
    accentPreset: AccentColorPreset,
    pureBlackDark: Boolean,
): ColorScheme {
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> buildDarkColorScheme(accentPreset)
        else -> buildLightColorScheme(accentPreset)
    }
    return if (darkTheme && pureBlackDark) {
        baseScheme.withPureBlackDark()
    } else {
        baseScheme
    }
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MyGadgetHubTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    accentPreset: AccentColorPreset = AccentColorPreset.PIXEL_BLUE,
    pureBlackDark: Boolean = false,
    expressiveMotion: Boolean = true,
    hapticsEnabled: Boolean = true,
    neuralGlowEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = resolveAppColorScheme(
        context = context,
        darkTheme = darkTheme,
        dynamicColor = dynamicColor,
        accentPreset = accentPreset,
        pureBlackDark = pureBlackDark,
    )
    val animatorDisabled = remember(context) {
        DevicePerformanceProfile.isSystemAnimatorDisabled(context)
    }
    val lowSpecDevice = remember(context) {
        DevicePerformanceProfile.memoryBudget(context).isLowRamDevice ||
            !DevicePerformanceProfile.isBlurSafeApi()
    }
    val effectiveExpressiveMotion = expressiveMotion && !animatorDisabled
    val effectiveNeuralGlow = neuralGlowEnabled && effectiveExpressiveMotion

    CompositionLocalProvider(
        LocalIsDarkTheme provides darkTheme,
        LocalIsLowSpecDevice provides lowSpecDevice,
        LocalExpressiveMotionEnabled provides effectiveExpressiveMotion,
        LocalAppHapticsEnabled provides hapticsEnabled,
        LocalNeuralGlowEnabled provides effectiveNeuralGlow,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = if (effectiveExpressiveMotion) MotionScheme.expressive() else MotionScheme.standard(),
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
