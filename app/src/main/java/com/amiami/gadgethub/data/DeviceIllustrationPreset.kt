package com.amiami.gadgethub.data

import androidx.compose.runtime.Immutable

/**
 * Pure vector device illustration preset stored inside [DeviceEntity.imagePath] using the
 * lightweight URI format:
 * `preset://v1?type=SMARTPHONE&orient=PORTRAIT&cutout=CENTER_PUNCH&frame=FULL_SCREEN&color=MIDNIGHT_BLACK&home=false`
 *
 * Benefits:
 * - Zero Room schema migration required (fully backward-compatible with v1.0 / v1.1 databases).
 * - Zero disk I/O or bitmap decoding (crisp at any DPI and ideal for Android 7.0 / low-RAM devices).
 * - Safely portable in JSON backups via the dedicated `"illustrationPreset"` field without ever
 *   exposing local device file paths.
 */
enum class IllustrationDeviceType(val label: String) {
    SMARTPHONE("スマホ"),
    TABLET("タブレット"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationDeviceType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SMARTPHONE
    }
}

enum class IllustrationOrientation(val label: String) {
    PORTRAIT("縦向き"),
    LANDSCAPE("横向き"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationOrientation =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: PORTRAIT
    }
}

enum class IllustrationCutoutType(val label: String, val shortLabel: String) {
    LEFT_PUNCH("左パンチホール", "左パンチ"),
    CENTER_PUNCH("中央パンチホール", "中央パンチ"),
    TEARDROP("中央しずく型", "しずく型"),
    DYNAMIC_ISLAND("Dynamic Island", "Dynamic"),
    NONE("なし（ノッチなし）", "なし"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationCutoutType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: CENTER_PUNCH
    }
}

enum class IllustrationFrameStyle(val label: String, val description: String) {
    FULL_SCREEN("フルスクリーン", "細ベゼル・全面画面"),
    CLASSIC("クラシック", "上下にベゼルあり"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationFrameStyle =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: FULL_SCREEN
    }
}

enum class IllustrationFrameColor(
    val label: String,
    val frameArgb: Long,
    val frameHighlightArgb: Long,
    val wallpaperTopArgb: Long,
    val wallpaperMidArgb: Long,
    val wallpaperBottomArgb: Long,
    val accentOrbArgb: Long,
) {
    BLACK(
        label = "ブラック",
        frameArgb = 0xFF1F2227L,
        frameHighlightArgb = 0xFF3E434CL,
        wallpaperTopArgb = 0xFF182A46L,
        wallpaperMidArgb = 0xFF284673L,
        wallpaperBottomArgb = 0xFF151E30L,
        accentOrbArgb = 0xFF6EA8FEL,
    ),
    WHITE(
        label = "ホワイト",
        frameArgb = 0xFFECEFF4L,
        frameHighlightArgb = 0xFFFFFFFFL,
        wallpaperTopArgb = 0xFF427AA1L,
        wallpaperMidArgb = 0xFF67A8D6L,
        wallpaperBottomArgb = 0xFFA2D2F2L,
        accentOrbArgb = 0xFFFFE5B4L,
    ),
    SILVER(
        label = "シルバー",
        frameArgb = 0xFFC5CCD6L,
        frameHighlightArgb = 0xFFE5EAF0L,
        wallpaperTopArgb = 0xFF335C81L,
        wallpaperMidArgb = 0xFF5682A8L,
        wallpaperBottomArgb = 0xFF8FB8DCL,
        accentOrbArgb = 0xFFB8E1FFL,
    ),
    GOLD(
        label = "ゴールド",
        frameArgb = 0xFFD9C08CL,
        frameHighlightArgb = 0xFFF1E0B8L,
        wallpaperTopArgb = 0xFF6B4E2EL,
        wallpaperMidArgb = 0xFFA47A46L,
        wallpaperBottomArgb = 0xFFD6B27CL,
        accentOrbArgb = 0xFFFFE4A3L,
    ),
    BLUE(
        label = "ブルー",
        frameArgb = 0xFF2C5B8FL,
        frameHighlightArgb = 0xFF4F82BAL,
        wallpaperTopArgb = 0xFF123663L,
        wallpaperMidArgb = 0xFF2768B2L,
        wallpaperBottomArgb = 0xFF53A3F0L,
        accentOrbArgb = 0xFF9CD8FFL,
    ),
    GREEN(
        label = "グリーン",
        frameArgb = 0xFF2E614AL,
        frameHighlightArgb = 0xFF4B8A6EL,
        wallpaperTopArgb = 0xFF143C2CL,
        wallpaperMidArgb = 0xFF287354L,
        wallpaperBottomArgb = 0xFF56AD87L,
        accentOrbArgb = 0xFFA4F0C8L,
    ),
    RED(
        label = "レッド",
        frameArgb = 0xFF8E2B36L,
        frameHighlightArgb = 0xFFB84856L,
        wallpaperTopArgb = 0xFF4B1520L,
        wallpaperMidArgb = 0xFF932D3EL,
        wallpaperBottomArgb = 0xFFD46374L,
        accentOrbArgb = 0xFFFFB7C3L,
    ),
    PURPLE(
        label = "パープル",
        frameArgb = 0xFF58407AL,
        frameHighlightArgb = 0xFF7D62A6L,
        wallpaperTopArgb = 0xFF2D1E4EL,
        wallpaperMidArgb = 0xFF61449AL,
        wallpaperBottomArgb = 0xFF9F7ED6L,
        accentOrbArgb = 0xFFD9BFFFL,
    ),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationFrameColor =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: BLACK

        fun closestForColorHex(colorHex: Long): IllustrationFrameColor {
            val r = ((colorHex shr 16) and 0xFF).toInt()
            val g = ((colorHex shr 8) and 0xFF).toInt()
            val b = (colorHex and 0xFF).toInt()
            return entries.minByOrNull { preset ->
                val pr = ((preset.frameArgb shr 16) and 0xFF).toInt()
                val pg = ((preset.frameArgb shr 8) and 0xFF).toInt()
                val pb = (preset.frameArgb and 0xFF).toInt()
                val dr = r - pr
                val dg = g - pg
                val db = b - pb
                dr * dr + dg * dg + db * db
            } ?: BLACK
        }
    }
}

@Immutable
data class DeviceIllustrationPreset(
    val deviceType: IllustrationDeviceType = IllustrationDeviceType.SMARTPHONE,
    val orientation: IllustrationOrientation = IllustrationOrientation.PORTRAIT,
    val cutout: IllustrationCutoutType = IllustrationCutoutType.CENTER_PUNCH,
    val frameStyle: IllustrationFrameStyle = IllustrationFrameStyle.FULL_SCREEN,
    val frameColor: IllustrationFrameColor = IllustrationFrameColor.BLACK,
    val classicHomeButton: Boolean = true,
) {
    /**
     * Effective cutout: classic frames have an upper bezel, so screen-edge cutouts aren't drawn on the screen.
     */
    val effectiveCutout: IllustrationCutoutType
        get() = if (frameStyle == IllustrationFrameStyle.CLASSIC) IllustrationCutoutType.NONE else cutout

    fun toUriString(): String = buildString {
        append(URI_PREFIX)
        append("type=").append(deviceType.name)
        append("&orient=").append(orientation.name)
        append("&cutout=").append(cutout.name)
        append("&frame=").append(frameStyle.name)
        append("&color=").append(frameColor.name)
        append("&home=").append(if (classicHomeButton) "1" else "0")
    }

    fun summaryLabel(): String = buildString {
        append(deviceType.label)
        append(" · ")
        append(orientation.label)
        append(" · ")
        append(frameColor.label)
    }

    companion object {
        const val URI_SCHEME = "preset://"
        const val URI_PREFIX = "preset://v1?"

        fun isPresetUri(raw: String?): Boolean =
            raw != null && raw.trim().startsWith(URI_SCHEME, ignoreCase = true)

        /**
         * Parses a `preset://v1?...` URI into a [DeviceIllustrationPreset].
         * Returns `null` for non-preset strings (empty strings or local file paths).
         * Unknown or malformed query parameters safely fall back to defaults.
         */
        fun parse(raw: String?): DeviceIllustrationPreset? {
            val trimmed = raw?.trim().orEmpty()
            if (!trimmed.startsWith(URI_SCHEME, ignoreCase = true)) return null
            val queryIndex = trimmed.indexOf('?')
            if (queryIndex < 0 || queryIndex == trimmed.lastIndex) {
                return DeviceIllustrationPreset()
            }
            val query = trimmed.substring(queryIndex + 1)
            val params = mutableMapOf<String, String>()
            query.split('&').forEach { pair ->
                if (pair.isBlank()) return@forEach
                val eq = pair.indexOf('=')
                if (eq > 0 && eq < pair.lastIndex) {
                    val key = pair.substring(0, eq).trim().lowercase()
                    val value = pair.substring(eq + 1).trim()
                    if (key.isNotEmpty() && value.isNotEmpty()) {
                        params[key] = value
                    }
                }
            }
            val homeRaw = params["home"]?.lowercase()
            val homeButton = when (homeRaw) {
                "0", "false", "no" -> false
                "1", "true", "yes" -> true
                else -> true
            }
            return DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.fromRaw(params["type"]),
                orientation = IllustrationOrientation.fromRaw(params["orient"]),
                cutout = IllustrationCutoutType.fromRaw(params["cutout"]),
                frameStyle = IllustrationFrameStyle.fromRaw(params["frame"]),
                frameColor = IllustrationFrameColor.fromRaw(params["color"]),
                classicHomeButton = homeButton,
            )
        }

        fun defaultFor(
            category: DeviceCategory,
            colorHex: Long = 0xFF1F2227L,
        ): DeviceIllustrationPreset = when (category) {
            DeviceCategory.TABLET -> DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.TABLET,
                orientation = IllustrationOrientation.LANDSCAPE,
                cutout = IllustrationCutoutType.NONE,
                frameStyle = IllustrationFrameStyle.FULL_SCREEN,
                frameColor = IllustrationFrameColor.closestForColorHex(colorHex),
                classicHomeButton = false,
            )
            else -> DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.SMARTPHONE,
                orientation = IllustrationOrientation.PORTRAIT,
                cutout = IllustrationCutoutType.CENTER_PUNCH,
                frameStyle = IllustrationFrameStyle.FULL_SCREEN,
                frameColor = IllustrationFrameColor.closestForColorHex(colorHex),
                classicHomeButton = true,
            )
        }

        /**
         * Curated 1-tap presets for quick setup inside the illustration builder.
         */
        val QuickPresets: List<Pair<String, DeviceIllustrationPreset>> = listOf(
            "Android 標準" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.SMARTPHONE,
                orientation = IllustrationOrientation.PORTRAIT,
                cutout = IllustrationCutoutType.CENTER_PUNCH,
                frameStyle = IllustrationFrameStyle.FULL_SCREEN,
                frameColor = IllustrationFrameColor.BLACK,
            ),
            "Dynamic Island" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.SMARTPHONE,
                orientation = IllustrationOrientation.PORTRAIT,
                cutout = IllustrationCutoutType.DYNAMIC_ISLAND,
                frameStyle = IllustrationFrameStyle.FULL_SCREEN,
                frameColor = IllustrationFrameColor.SILVER,
            ),
            "左パンチ" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.SMARTPHONE,
                orientation = IllustrationOrientation.PORTRAIT,
                cutout = IllustrationCutoutType.LEFT_PUNCH,
                frameStyle = IllustrationFrameStyle.FULL_SCREEN,
                frameColor = IllustrationFrameColor.BLUE,
            ),
            "クラシック端末" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.SMARTPHONE,
                orientation = IllustrationOrientation.PORTRAIT,
                cutout = IllustrationCutoutType.NONE,
                frameStyle = IllustrationFrameStyle.CLASSIC,
                frameColor = IllustrationFrameColor.WHITE,
                classicHomeButton = true,
            ),
            "タブレット（横）" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.TABLET,
                orientation = IllustrationOrientation.LANDSCAPE,
                cutout = IllustrationCutoutType.NONE,
                frameStyle = IllustrationFrameStyle.FULL_SCREEN,
                frameColor = IllustrationFrameColor.SILVER,
            ),
            "タブレット（縦）" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.TABLET,
                orientation = IllustrationOrientation.PORTRAIT,
                cutout = IllustrationCutoutType.NONE,
                frameStyle = IllustrationFrameStyle.CLASSIC,
                frameColor = IllustrationFrameColor.GOLD,
                classicHomeButton = true,
            ),
        )
    }
}
