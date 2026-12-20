package com.amiami.gadgethub.ui.theme

import androidx.compose.ui.graphics.Color
import com.amiami.gadgethub.data.AccentColorPreset

// Neutral dark surface hierarchy (Pixel-inspired calm dark)
val DarkBackground = Color(0xFF0E1014)
val DarkOnBackground = Color(0xFFF2F4F8)
val DarkSurface = Color(0xFF0E1014)
val DarkOnSurface = Color(0xFFF2F4F8)
val DarkSurfaceVariant = Color(0xFF1E2127)
val DarkOnSurfaceVariant = Color(0xFF9BA3B1)
val DarkSurfaceContainerLowest = Color(0xFF090B0E)
val DarkSurfaceContainerLow = Color(0xFF14171C)
val DarkSurfaceContainer = Color(0xFF191C22)
val DarkSurfaceContainerHigh = Color(0xFF21242B)
val DarkSurfaceContainerHighest = Color(0xFF2B2F38)
val DarkOutline = Color(0xFF6B7380)
val DarkOutlineVariant = Color(0xFF2B303A)

// Pure Black OLED dark overrides
val PureBlackBackground = Color(0xFF000000)
val PureBlackSurface = Color(0xFF000000)
val PureBlackSurfaceContainerLowest = Color(0xFF000000)
val PureBlackSurfaceContainerLow = Color(0xFF0B0D10)
val PureBlackSurfaceContainer = Color(0xFF121418)
val PureBlackSurfaceContainerHigh = Color(0xFF1E2025)
val PureBlackSurfaceContainerHighest = Color(0xFF282B32)

// Neutral light surface hierarchy applied cleanly over expressiveLightColorScheme()
val LightBackground = Color(0xFFF5F6FA)
val LightSurface = Color(0xFFF5F6FA)
val LightOnSurface = Color(0xFF111418)
val LightOnSurfaceVariant = Color(0xFF5D6674)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFFAFBFD)
val LightSurfaceContainer = Color(0xFFFFFFFF)
val LightSurfaceContainerHigh = Color(0xFFECEFF5)
val LightSurfaceContainerHighest = Color(0xFFE2E6EE)
val LightOutline = Color(0xFF747C8A)
val LightOutlineVariant = Color(0xFFDCE1EA)

/**
 * Full light & dark accent tokens plus Pixel "Wallpaper & style" 3-tone swatch colors
 * (top 180° = bright primaryContainer, bottom-left 90° = secondary/tertiary, bottom-right 90° = rich primary).
 */
data class AccentPaletteSpec(
    val preset: AccentColorPreset,
    val swatchTop: Color,
    val swatchBottomLeft: Color,
    val swatchBottomRight: Color,
    // Light tokens
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val lightSecondary: Color,
    val lightOnSecondary: Color,
    val lightSecondaryContainer: Color,
    val lightOnSecondaryContainer: Color,
    val lightTertiary: Color,
    val lightOnTertiary: Color,
    val lightTertiaryContainer: Color,
    val lightOnTertiaryContainer: Color,
    // Dark tokens
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
    val darkSecondary: Color,
    val darkOnSecondary: Color,
    val darkSecondaryContainer: Color,
    val darkOnSecondaryContainer: Color,
    val darkTertiary: Color,
    val darkOnTertiary: Color,
    val darkTertiaryContainer: Color,
    val darkOnTertiaryContainer: Color,
)

private val AccentPaletteMap: Map<AccentColorPreset, AccentPaletteSpec> = listOf(
    AccentPaletteSpec(
        preset = AccentColorPreset.PIXEL_BLUE,
        swatchTop = Color(0xFFADC8FF),
        swatchBottomLeft = Color(0xFF6B7B99),
        swatchBottomRight = Color(0xFF3E63B8),
        lightPrimary = Color(0xFF2962CC),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFDCE7FF),
        lightOnPrimaryContainer = Color(0xFF0A2B66),
        lightSecondary = Color(0xFF515F78),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFE4ECF9),
        lightOnSecondaryContainer = Color(0xFF1A2D46),
        lightTertiary = Color(0xFF2E6B53),
        lightOnTertiary = Color(0xFFFFFFFF),
        lightTertiaryContainer = Color(0xFFD2F3E2),
        lightOnTertiaryContainer = Color(0xFF0A3825),
        darkPrimary = Color(0xFF9BB8FF),
        darkOnPrimary = Color(0xFF062552),
        darkPrimaryContainer = Color(0xFF1D3863),
        darkOnPrimaryContainer = Color(0xFFDCE7FF),
        darkSecondary = Color(0xFFBBC6DA),
        darkOnSecondary = Color(0xFF212E40),
        darkSecondaryContainer = Color(0xFF263144),
        darkOnSecondaryContainer = Color(0xFFE0E9F8),
        darkTertiary = Color(0xFF8CD3B0),
        darkOnTertiary = Color(0xFF0A3825),
        darkTertiaryContainer = Color(0xFF1A4B36),
        darkOnTertiaryContainer = Color(0xFFCFF3DF),
    ),
    AccentPaletteSpec(
        preset = AccentColorPreset.SAGE_GREEN,
        swatchTop = Color(0xFFB5DBA8),
        swatchBottomLeft = Color(0xFF6F7E68),
        swatchBottomRight = Color(0xFF3E7748),
        lightPrimary = Color(0xFF2F6B3E),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFD4F0D7),
        lightOnPrimaryContainer = Color(0xFF0B3216),
        lightSecondary = Color(0xFF536350),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFDFECDA),
        lightOnSecondaryContainer = Color(0xFF182A16),
        lightTertiary = Color(0xFF3A6572),
        lightOnTertiary = Color(0xFFFFFFFF),
        lightTertiaryContainer = Color(0xFFCDEAF4),
        lightOnTertiaryContainer = Color(0xFF0B313B),
        darkPrimary = Color(0xFF9CD6A5),
        darkOnPrimary = Color(0xFF0C3819),
        darkPrimaryContainer = Color(0xFF1F4E2B),
        darkOnPrimaryContainer = Color(0xFFD4F0D7),
        darkSecondary = Color(0xFFBACCB6),
        darkOnSecondary = Color(0xFF243423),
        darkSecondaryContainer = Color(0xFF2C3B2B),
        darkOnSecondaryContainer = Color(0xFFD9EBD5),
        darkTertiary = Color(0xFF9DD0DF),
        darkOnTertiary = Color(0xFF0C3540),
        darkTertiaryContainer = Color(0xFF1F4955),
        darkOnTertiaryContainer = Color(0xFFCDEAF4),
    ),
    AccentPaletteSpec(
        preset = AccentColorPreset.TEAL,
        swatchTop = Color(0xFF9DDCE2),
        swatchBottomLeft = Color(0xFF5F7A82),
        swatchBottomRight = Color(0xFF1E7581),
        lightPrimary = Color(0xFF0F6B75),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFC5EFF4),
        lightOnPrimaryContainer = Color(0xFF002E33),
        lightSecondary = Color(0xFF4B6367),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFDCECEF),
        lightOnSecondaryContainer = Color(0xFF12282B),
        lightTertiary = Color(0xFF4F5E85),
        lightOnTertiary = Color(0xFFFFFFFF),
        lightTertiaryContainer = Color(0xFFDFE6FB),
        lightOnTertiaryContainer = Color(0xFF162444),
        darkPrimary = Color(0xFF81D4DF),
        darkOnPrimary = Color(0xFF00363C),
        darkPrimaryContainer = Color(0xFF0B4E56),
        darkOnPrimaryContainer = Color(0xFFC5EFF4),
        darkSecondary = Color(0xFFB3CBD0),
        darkOnSecondary = Color(0xFF1E3438),
        darkSecondaryContainer = Color(0xFF243A3E),
        darkOnSecondaryContainer = Color(0xFFD5EAEF),
        darkTertiary = Color(0xFFB7C6EE),
        darkOnTertiary = Color(0xFF203052),
        darkTertiaryContainer = Color(0xFF2D3C5F),
        darkOnTertiaryContainer = Color(0xFFDFE6FB),
    ),
    AccentPaletteSpec(
        preset = AccentColorPreset.AMBER,
        swatchTop = Color(0xFFF6D08A),
        swatchBottomLeft = Color(0xFF8A7559),
        swatchBottomRight = Color(0xFFB87018),
        lightPrimary = Color(0xFF8C5A08),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFFFE5B8),
        lightOnPrimaryContainer = Color(0xFF331D00),
        lightSecondary = Color(0xFF705B3E),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFF7E5CB),
        lightOnSecondaryContainer = Color(0xFF2B1E0A),
        lightTertiary = Color(0xFF506544),
        lightOnTertiary = Color(0xFFFFFFFF),
        lightTertiaryContainer = Color(0xFFD9ECCB),
        lightOnTertiaryContainer = Color(0xFF14270D),
        darkPrimary = Color(0xFFF1C16D),
        darkOnPrimary = Color(0xFF452A00),
        darkPrimaryContainer = Color(0xFF613E00),
        darkOnPrimaryContainer = Color(0xFFFFE5B8),
        darkSecondary = Color(0xFFD9C4A7),
        darkOnSecondary = Color(0xFF3B2C16),
        darkSecondaryContainer = Color(0xFF423523),
        darkOnSecondaryContainer = Color(0xFFF7E5CB),
        darkTertiary = Color(0xFFB4CFA3),
        darkOnTertiary = Color(0xFF223618),
        darkTertiaryContainer = Color(0xFF324826),
        darkOnTertiaryContainer = Color(0xFFD9ECCB),
    ),
    AccentPaletteSpec(
        preset = AccentColorPreset.CORAL,
        swatchTop = Color(0xFFFFBFA9),
        swatchBottomLeft = Color(0xFF8C6B63),
        swatchBottomRight = Color(0xFFC45B3E),
        lightPrimary = Color(0xFFA6432B),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFFFDDD3),
        lightOnPrimaryContainer = Color(0xFF3D0D04),
        lightSecondary = Color(0xFF765850),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFF9E1DA),
        lightOnSecondaryContainer = Color(0xFF2E1711),
        lightTertiary = Color(0xFF6D5E38),
        lightOnTertiary = Color(0xFFFFFFFF),
        lightTertiaryContainer = Color(0xFFF3E4BC),
        lightOnTertiaryContainer = Color(0xFF261D05),
        darkPrimary = Color(0xFFFFB49E),
        darkOnPrimary = Color(0xFF591B0B),
        darkPrimaryContainer = Color(0xFF772D1A),
        darkOnPrimaryContainer = Color(0xFFFFDDD3),
        darkSecondary = Color(0xFFE3BEB5),
        darkOnSecondary = Color(0xFF422922),
        darkSecondaryContainer = Color(0xFF49322B),
        darkOnSecondaryContainer = Color(0xFFF9E1DA),
        darkTertiary = Color(0xFFD9C699),
        darkOnTertiary = Color(0xFF3B2F11),
        darkTertiaryContainer = Color(0xFF4D4020),
        darkOnTertiaryContainer = Color(0xFFF3E4BC),
    ),
    AccentPaletteSpec(
        preset = AccentColorPreset.ROSE,
        swatchTop = Color(0xFFF7B8CC),
        swatchBottomLeft = Color(0xFF856774),
        swatchBottomRight = Color(0xFFB3466E),
        lightPrimary = Color(0xFF9A365B),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFFFD9E4),
        lightOnPrimaryContainer = Color(0xFF3B081D),
        lightSecondary = Color(0xFF735762),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFF7DFEA),
        lightOnSecondaryContainer = Color(0xFF2B1620),
        lightTertiary = Color(0xFF795944),
        lightOnTertiary = Color(0xFFFFFFFF),
        lightTertiaryContainer = Color(0xFFFADFC9),
        lightOnTertiaryContainer = Color(0xFF2D1709),
        darkPrimary = Color(0xFFFFB0C9),
        darkOnPrimary = Color(0xFF56122E),
        darkPrimaryContainer = Color(0xFF742343),
        darkOnPrimaryContainer = Color(0xFFFFD9E4),
        darkSecondary = Color(0xFFE0BDCB),
        darkOnSecondary = Color(0xFF402933),
        darkSecondaryContainer = Color(0xFF48313A),
        darkOnSecondaryContainer = Color(0xFFF7DFEA),
        darkTertiary = Color(0xFFE8BFA5),
        darkOnTertiary = Color(0xFF442B1A),
        darkTertiaryContainer = Color(0xFF563A28),
        darkOnTertiaryContainer = Color(0xFFFADFC9),
    ),
    AccentPaletteSpec(
        preset = AccentColorPreset.LAVENDER,
        swatchTop = Color(0xFFCFC2FA),
        swatchBottomLeft = Color(0xFF716A88),
        swatchBottomRight = Color(0xFF6A55B2),
        lightPrimary = Color(0xFF5E4BA1),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFE9E0FF),
        lightOnPrimaryContainer = Color(0xFF1F114C),
        lightSecondary = Color(0xFF605B73),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFE8E3F6),
        lightOnSecondaryContainer = Color(0xFF1E192E),
        lightTertiary = Color(0xFF7A536A),
        lightOnTertiary = Color(0xFFFFFFFF),
        lightTertiaryContainer = Color(0xFFFCDCEC),
        lightOnTertiaryContainer = Color(0xFF301325),
        darkPrimary = Color(0xFFCBBEFF),
        darkOnPrimary = Color(0xFF301D6F),
        darkPrimaryContainer = Color(0xFF453385),
        darkOnPrimaryContainer = Color(0xFFE9E0FF),
        darkSecondary = Color(0xFFC9C3DC),
        darkOnSecondary = Color(0xFF312D42),
        darkSecondaryContainer = Color(0xFF383449),
        darkOnSecondaryContainer = Color(0xFFE8E3F6),
        darkTertiary = Color(0xFFEAB8D4),
        darkOnTertiary = Color(0xFF472539),
        darkTertiaryContainer = Color(0xFF5A374C),
        darkOnTertiaryContainer = Color(0xFFFCDCEC),
    ),
    AccentPaletteSpec(
        preset = AccentColorPreset.MONOCHROME_SLATE,
        swatchTop = Color(0xFFE0E3E8),
        swatchBottomLeft = Color(0xFF8C929B),
        swatchBottomRight = Color(0xFF444A54),
        lightPrimary = Color(0xFF2D333B),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFE2E6EC),
        lightOnPrimaryContainer = Color(0xFF12161B),
        lightSecondary = Color(0xFF545B66),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFE6E9EE),
        lightOnSecondaryContainer = Color(0xFF1A1E24),
        lightTertiary = Color(0xFF5E6570),
        lightOnTertiary = Color(0xFFFFFFFF),
        lightTertiaryContainer = Color(0xFFE8EBF0),
        lightOnTertiaryContainer = Color(0xFF1E2228),
        darkPrimary = Color(0xFFD5DAE3),
        darkOnPrimary = Color(0xFF171B21),
        darkPrimaryContainer = Color(0xFF303640),
        darkOnPrimaryContainer = Color(0xFFECEFF4),
        darkSecondary = Color(0xFFB5BCC7),
        darkOnSecondary = Color(0xFF232830),
        darkSecondaryContainer = Color(0xFF2A2F38),
        darkOnSecondaryContainer = Color(0xFFE2E6EC),
        darkTertiary = Color(0xFFA9B1BC),
        darkOnTertiary = Color(0xFF232830),
        darkTertiaryContainer = Color(0xFF2F353E),
        darkOnTertiaryContainer = Color(0xFFE0E4EA),
    ),
).associateBy { it.preset }

fun accentPaletteFor(preset: AccentColorPreset): AccentPaletteSpec =
    AccentPaletteMap[preset] ?: AccentPaletteMap.getValue(AccentColorPreset.PIXEL_BLUE)

// Swatch presets for device representative colors
data class DeviceColorSwatch(
    val name: String,
    val colorHex: Long,
)

val DefaultDeviceColorSwatches = listOf(
    DeviceColorSwatch("ティール", 0xFF2B7A8C),
    DeviceColorSwatch("ブラック", 0xFF333942),
    DeviceColorSwatch("シルバー", 0xFFA2ABB8),
    DeviceColorSwatch("ブルー", 0xFF3D7BD9),
    DeviceColorSwatch("グレー", 0xFF687280),
    DeviceColorSwatch("ホワイト", 0xFFE3E7EE),
    DeviceColorSwatch("グリーン", 0xFF478A6B),
    DeviceColorSwatch("チタニウム", 0xFF9C9284),
)
