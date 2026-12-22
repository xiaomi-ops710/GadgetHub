package com.amiami.gadgethub.data

import androidx.compose.runtime.Immutable

/**
 * Pure vector device illustration preset stored inside [DeviceEntity.imagePath] using the
 * lightweight URI format:
 * - Mobile:   `preset://v1?type=SMARTPHONE&orient=PORTRAIT&cutout=CENTER_PUNCH&frame=FULL_SCREEN&color=BLACK&home=1`
 * - Earphone: `preset://v1?type=EARPHONES&color=WHITE&aform=TWS_STICK&alayout=BUDS_AND_CASE&atip=CANAL&afinish=GLOSSY`
 *
 * Benefits:
 * - Zero disk I/O or bitmap decoding (crisp at any DPI and ideal for Android 7.0 / low-RAM devices).
 * - Safely portable in JSON/ZIP backups via `"illustrationPreset"` without exposing local paths.
 * - Backward compatible: older v1.0-v1.4 URIs and unknown params fall back cleanly to defaults.
 */
enum class IllustrationDeviceType(val label: String) {
    SMARTPHONE("スマホ"),
    TABLET("タブレット"),
    EARPHONES("イヤホン"),
    SMARTWATCH("ウォッチ"),
    LAPTOP("ノートPC"),
    DESKTOP("デスクトップ"),
    MINI_PC("ミニPC"),
    ;

    val isPcType: Boolean
        get() = this == LAPTOP || this == DESKTOP || this == MINI_PC

    companion object {
        fun fromRaw(raw: String?): IllustrationDeviceType {
            val trimmed = raw?.trim().orEmpty()
            return entries.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
                ?: when {
                    trimmed.equals("WATCH", ignoreCase = true) ||
                        trimmed.equals("WEARABLE", ignoreCase = true) -> SMARTWATCH
                    trimmed.equals("AUDIO", ignoreCase = true) ||
                        trimmed.equals("HEADPHONES", ignoreCase = true) -> EARPHONES
                    trimmed.equals("NOTEBOOK", ignoreCase = true) ||
                        trimmed.equals("PC", ignoreCase = true) -> LAPTOP
                    trimmed.equals("TOWER", ignoreCase = true) ||
                        trimmed.equals("DESKTOP_PC", ignoreCase = true) -> DESKTOP
                    trimmed.equals("MINIPC", ignoreCase = true) ||
                        trimmed.equals("NUC", ignoreCase = true) -> MINI_PC
                    else -> SMARTPHONE
                }
        }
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

enum class IllustrationAudioForm(val label: String, val shortLabel: String) {
    TWS_STICK("TWS スティック型", "スティック型"),
    TWS_BEAN("TWS ビーン型", "ビーン型"),
    OVER_EAR_HEADPHONE("オーバーイヤーヘッドホン", "ヘッドホン"),
    OPEN_EAR_CUFF("オープンイヤー / イヤーカフ型", "オープン/カフ"),
    WIRED_IEM("有線イヤホン（IEM）", "有線IEM"),
    ;

    val supportsCaseLayout: Boolean
        get() = this == TWS_STICK || this == TWS_BEAN || this == OPEN_EAR_CUFF

    val supportsTipSelection: Boolean
        get() = this == TWS_STICK || this == TWS_BEAN || this == WIRED_IEM

    companion object {
        fun fromRaw(raw: String?): IllustrationAudioForm =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: TWS_STICK
    }
}

enum class IllustrationAudioLayout(val label: String, val shortLabel: String) {
    BUDS_AND_CASE("イヤホン＋充電ケース", "本体＋ケース"),
    BUDS_ONLY("イヤホン本体のみ", "本体のみ"),
    CASE_ONLY("充電ケースのみ", "ケースのみ"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationAudioLayout =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: BUDS_AND_CASE
    }
}

enum class IllustrationAudioTip(val label: String, val shortLabel: String) {
    CANAL("カナル型（シリコンチップあり）", "カナル型"),
    INNER_EAR("インナーイヤー型（チップなし）", "インナーイヤー"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationAudioTip =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: CANAL
    }
}

enum class IllustrationAudioFinish(val label: String) {
    MATTE("マット"),
    GLOSSY("光沢"),
    SKELETON("スケルトン風"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationAudioFinish =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: MATTE
    }
}

// ===== Phase 2 Smartwatch Illustration Preset Enums =====

enum class IllustrationWatchShape(val label: String, val shortLabel: String) {
    ROUND("丸型（ラウンド）", "丸型"),
    SQUARE("スクエア（角丸四角）", "スクエア"),
    RECTANGLE("縦長（スマートバンド）", "縦長バンド"),
    CUSHION("クッション / オクタゴン", "クッション"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationWatchShape =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: ROUND
    }
}

enum class IllustrationWatchSideParts(val label: String, val shortLabel: String) {
    CROWN("デジタルクラウン", "クラウン"),
    ONE_BUTTON("サイドボタン1個", "ボタン1個"),
    TWO_BUTTONS("サイドボタン2個", "ボタン2個"),
    TOUGH_ORANGE("タフネス（ガード＋オレンジボタン）", "タフネス"),
    NONE("ボタンなし", "なし"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationWatchSideParts =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: CROWN
    }
}

enum class IllustrationWatchBezel(val label: String) {
    SLIM("スリムベゼル"),
    GRADUATED("目盛り付き回転ベゼル"),
    TOUGH("ゴツめタフネスベゼル"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationWatchBezel =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SLIM
    }
}

enum class IllustrationWatchBandMaterial(val label: String, val shortLabel: String) {
    SPORT_SILICONE("スポーツ / シリコン", "シリコン"),
    LEATHER("レザー（ステッチ）", "レザー"),
    METAL_LINK("メタルリンク", "メタル"),
    MILANESE("ミラネーゼループ", "ミラネーゼ"),
    NYLON_LOOP("ナイロンループ", "ナイロン"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationWatchBandMaterial =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SPORT_SILICONE
    }
}

enum class IllustrationWatchFace(val label: String, val shortLabel: String) {
    DIGITAL("デジタル時刻", "デジタル"),
    ANALOG("アナログ針", "アナログ"),
    ACTIVITY_RING("アクティビティリング", "アクティビティ"),
    OUTDOOR("アウトドア / コンパス", "アウトドア"),
    MINIMAL("ミニマル", "ミニマル"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationWatchFace =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: DIGITAL
    }
}

enum class IllustrationWatchBandColor(
    val label: String,
    val primaryArgb: Long,
    val secondaryArgb: Long,
) {
    BLACK("ブラック", 0xFF23272EL, 0xFF15181DL),
    WHITE("ホワイト", 0xFFEAEFF5L, 0xFFCFD7E1L),
    NAVY("ネイビー", 0xFF1F3559L, 0xFF13223CL),
    ORANGE("オレンジ", 0xFFE85D26L, 0xFFB83E10L),
    BROWN("ブラウン", 0xFF7B4B2AL, 0xFF533018L),
    SILVER("シルバー", 0xFFC5CCD6L, 0xFF99A3B0L),
    OLIVE("オリーブ", 0xFF4D5D42L, 0xFF333F2BL),
    RED("レッド", 0xFFAA2E38L, 0xFF7B1C25L),
    GRAY("グレー", 0xFF6A7078L, 0xFF494E55L),
    GOLD("ゴールド", 0xFFCDB179L, 0xFF9F834DL),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationWatchBandColor =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: BLACK
    }
}

// ===== Phase 3 PC Illustration Preset Enums (Laptop / Desktop / Mini PC) =====

enum class IllustrationLaptopForm(val label: String, val shortLabel: String) {
    CLAMSHELL("クラムシェル（薄型）", "薄型ノート"),
    GAMING("ゲーミングノート（厚め・排気口）", "ゲーミング"),
    TWO_IN_ONE("2-in-1 テント型", "2-in-1"),
    CLOSED("閉じた状態（トップビュー）", "クローズ"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationLaptopForm =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: CLAMSHELL
    }
}

enum class IllustrationLaptopBezel(val label: String, val shortLabel: String) {
    SLIM_FULL("スリム全面ベゼル", "スリム"),
    NOTCH("上部ノッチあり", "ノッチ"),
    CLASSIC("クラシック広めベゼル", "クラシック"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationLaptopBezel =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SLIM_FULL
    }
}

enum class IllustrationLaptopScreen(val label: String, val shortLabel: String) {
    DARK_GRADIENT("ダークグラデーション", "ダーク"),
    LIGHT_AURORA("ライトオーロラ", "オーロラ"),
    CODE_TERMINAL("コード / ターミナル風", "コード"),
    OFF("電源オフ（黒鏡面）", "オフ"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationLaptopScreen =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: DARK_GRADIENT
    }
}

enum class IllustrationLaptopKeyboard(val label: String, val shortLabel: String) {
    STANDARD("標準キー", "標準"),
    WHITE_BACKLIT("白バックライト", "白LED"),
    RGB_GAMING("RGBゲーミング発光", "RGB"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationLaptopKeyboard =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: STANDARD
    }
}

enum class IllustrationLaptopFinish(val label: String, val shortLabel: String) {
    ALUMINUM_MATTE("アルミマット", "アルミ"),
    BLACK_RESIN("ブラック樹脂", "マット黒"),
    ANODIZED("アルマイト調", "アルマイト"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationLaptopFinish =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: ALUMINUM_MATTE
    }
}

enum class IllustrationDesktopCase(val label: String, val shortLabel: String) {
    MID_TOWER("ミドルタワー", "ミドルタワー"),
    SFF_SLIM("省スペース（SFF）", "SFF"),
    PILLARLESS_GLASS("ピラーレスガラス", "ピラーレス"),
    CUBE("キューブ型", "キューブ"),
    ALL_IN_ONE("一体型（All-in-One）", "一体型"),
    ;

    val supportsTowerDetails: Boolean
        get() = this != ALL_IN_ONE

    companion object {
        fun fromRaw(raw: String?): IllustrationDesktopCase =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: MID_TOWER
    }
}

enum class IllustrationDesktopSidePanel(val label: String, val shortLabel: String) {
    CLEAR_GLASS("クリア強化ガラス", "クリアガラス"),
    SMOKED_GLASS("スモークガラス", "スモーク"),
    MESH("メッシュパネル", "メッシュ"),
    SOLID("ソリッド（密閉）", "ソリッド"),
    ;

    val showsInterior: Boolean
        get() = this == CLEAR_GLASS || this == SMOKED_GLASS

    companion object {
        fun fromRaw(raw: String?): IllustrationDesktopSidePanel =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: CLEAR_GLASS
    }
}

enum class IllustrationDesktopInterior(val label: String, val shortLabel: String) {
    MINIMAL_SILENT("静音ミニマル（非発光）", "静音"),
    WHITE_FANS("ホワイトファン", "白ファン"),
    RGB_FANS_GPU("RGBファン＋GPU", "RGB"),
    AIO_LIQUID("簡易水冷＋LED", "簡易水冷"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationDesktopInterior =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: MINIMAL_SILENT
    }
}

enum class IllustrationDesktopFront(val label: String, val shortLabel: String) {
    FLAT_MINIMAL("フラットミニマル", "フラット"),
    MESH_AIRFLOW("エアフローメッシュ", "メッシュ"),
    SLIT_LOUVER("縦スリットルーバー", "スリット"),
    WOOD_ACCENT("ウッドパネル調", "ウッド"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationDesktopFront =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: FLAT_MINIMAL
    }
}

enum class IllustrationDesktopSetup(val label: String, val shortLabel: String) {
    TOWER_ONLY("タワー本体のみ", "本体のみ"),
    MONITOR_AND_TOWER("モニター＋タワー構成", "モニター＋本体"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationDesktopSetup =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: TOWER_ONLY
    }
}

enum class IllustrationMiniPcShape(val label: String, val shortLabel: String) {
    SQUARE_BOX("スクエアボックス", "スクエア"),
    ROUNDED_ALUMINUM("角丸アルミ（Mac mini風）", "角丸アルミ"),
    TALL_CUBE("縦長キューブ", "キューブ"),
    ULTRA_SLIM("超薄型スリム", "超薄型"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationMiniPcShape =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SQUARE_BOX
    }
}

enum class IllustrationMiniPcPlacement(val label: String, val shortLabel: String) {
    HORIZONTAL("横置き（標準）", "横置き"),
    VERTICAL_STAND("縦置きスタンド", "縦置き"),
    EGPU_DOCK_COMBO("ミニPC＋eGPUドック", "eGPU併用"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationMiniPcPlacement =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: HORIZONTAL
    }
}

enum class IllustrationMiniPcFinish(val label: String, val shortLabel: String) {
    ALUMINUM_FLAT("アルミフラット", "アルミ"),
    SIDE_VENT_GRILL("側面排気スリット", "排気スリット"),
    TOP_MESH_SLIT("天板メッシュ", "天板メッシュ"),
    CARBON_ACCENT("カーボンアクセント", "カーボン"),
    TWO_TONE("ツートンカラー", "ツートン"),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationMiniPcFinish =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: ALUMINUM_FLAT
    }
}

enum class IllustrationPcLedColor(
    val label: String,
    val primaryArgb: Long,
    val secondaryArgb: Long,
) {
    NONE("オフ", 0xFF5A6270L, 0xFF3E444FL),
    CYAN("シアン", 0xFF22D3EEL, 0xFF0EA5E9L),
    WHITE("ホワイト", 0xFFF4F7FBL, 0xFFCBD5E1L),
    BLUE("ブルー", 0xFF3B82F6L, 0xFF1D4ED8L),
    PURPLE("パープル", 0xFFA855F7L, 0xFF7E22CEL),
    GREEN("グリーン", 0xFF22C55EL, 0xFF16A34AL),
    ORANGE("オレンジ", 0xFFF97316L, 0xFFEA580CL),
    RED("レッド", 0xFFEF4444L, 0xFFDC2626L),
    RAINBOW("レインボー", 0xFFEC4899L, 0xFF22D3EEL),
    ;

    companion object {
        fun fromRaw(raw: String?): IllustrationPcLedColor =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: CYAN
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
    TITANIUM(
        label = "チタン",
        frameArgb = 0xFF8C8881L,
        frameHighlightArgb = 0xFFB5B0A8L,
        wallpaperTopArgb = 0xFF2B2E36L,
        wallpaperMidArgb = 0xFF4B505DL,
        wallpaperBottomArgb = 0xFF757A86L,
        accentOrbArgb = 0xFFE6D5B8L,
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
    BEIGE(
        label = "ベージュ",
        frameArgb = 0xFFD8CFC2L,
        frameHighlightArgb = 0xFFEEE7DBL,
        wallpaperTopArgb = 0xFF6A5C4FL,
        wallpaperMidArgb = 0xFF9C8B7AL,
        wallpaperBottomArgb = 0xFFCDBEAEL,
        accentOrbArgb = 0xFFFFECD2L,
    ),
    NAVY(
        label = "ネイビー",
        frameArgb = 0xFF1F3252L,
        frameHighlightArgb = 0xFF385482L,
        wallpaperTopArgb = 0xFF0E1D36L,
        wallpaperMidArgb = 0xFF1F3B68L,
        wallpaperBottomArgb = 0xFF3B63A1L,
        accentOrbArgb = 0xFF8CC4FFL,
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
    // Phase 1 Audio/Earphone preset options (ignored for Smartphone/Tablet/Smartwatch)
    val audioForm: IllustrationAudioForm = IllustrationAudioForm.TWS_STICK,
    val audioLayout: IllustrationAudioLayout = IllustrationAudioLayout.BUDS_AND_CASE,
    val audioTip: IllustrationAudioTip = IllustrationAudioTip.CANAL,
    val audioFinish: IllustrationAudioFinish = IllustrationAudioFinish.MATTE,
    // Phase 2 Smartwatch preset options (ignored for Smartphone/Tablet/Earphones/PC)
    val watchShape: IllustrationWatchShape = IllustrationWatchShape.ROUND,
    val watchSideParts: IllustrationWatchSideParts = IllustrationWatchSideParts.CROWN,
    val watchBezel: IllustrationWatchBezel = IllustrationWatchBezel.SLIM,
    val watchBandMaterial: IllustrationWatchBandMaterial = IllustrationWatchBandMaterial.SPORT_SILICONE,
    val watchFace: IllustrationWatchFace = IllustrationWatchFace.DIGITAL,
    val watchBandColor: IllustrationWatchBandColor = IllustrationWatchBandColor.BLACK,
    // Phase 3 PC preset options (Laptop / Desktop / Mini PC)
    val laptopForm: IllustrationLaptopForm = IllustrationLaptopForm.CLAMSHELL,
    val laptopBezel: IllustrationLaptopBezel = IllustrationLaptopBezel.SLIM_FULL,
    val laptopScreen: IllustrationLaptopScreen = IllustrationLaptopScreen.DARK_GRADIENT,
    val laptopKeyboard: IllustrationLaptopKeyboard = IllustrationLaptopKeyboard.STANDARD,
    val laptopFinish: IllustrationLaptopFinish = IllustrationLaptopFinish.ALUMINUM_MATTE,
    val desktopCase: IllustrationDesktopCase = IllustrationDesktopCase.MID_TOWER,
    val desktopSidePanel: IllustrationDesktopSidePanel = IllustrationDesktopSidePanel.CLEAR_GLASS,
    val desktopInterior: IllustrationDesktopInterior = IllustrationDesktopInterior.MINIMAL_SILENT,
    val desktopFront: IllustrationDesktopFront = IllustrationDesktopFront.FLAT_MINIMAL,
    val desktopSetup: IllustrationDesktopSetup = IllustrationDesktopSetup.TOWER_ONLY,
    val miniPcShape: IllustrationMiniPcShape = IllustrationMiniPcShape.SQUARE_BOX,
    val miniPcPlacement: IllustrationMiniPcPlacement = IllustrationMiniPcPlacement.HORIZONTAL,
    val miniPcFinish: IllustrationMiniPcFinish = IllustrationMiniPcFinish.ALUMINUM_FLAT,
    val pcLedColor: IllustrationPcLedColor = IllustrationPcLedColor.CYAN,
) {
    /**
     * Effective cutout: classic frames have an upper bezel, so screen-edge cutouts aren't drawn on the screen.
     */
    val effectiveCutout: IllustrationCutoutType
        get() = if (frameStyle == IllustrationFrameStyle.CLASSIC) IllustrationCutoutType.NONE else cutout

    val isAudioPreset: Boolean
        get() = deviceType == IllustrationDeviceType.EARPHONES

    val isWatchPreset: Boolean
        get() = deviceType == IllustrationDeviceType.SMARTWATCH

    val isPcPreset: Boolean
        get() = deviceType.isPcType

    fun toUriString(): String = buildString {
        append(URI_PREFIX)
        append("type=").append(deviceType.name)
        when (deviceType) {
            IllustrationDeviceType.EARPHONES -> {
                append("&color=").append(frameColor.name)
                append("&aform=").append(audioForm.name)
                append("&alayout=").append(audioLayout.name)
                append("&atip=").append(audioTip.name)
                append("&afinish=").append(audioFinish.name)
            }
            IllustrationDeviceType.SMARTWATCH -> {
                append("&color=").append(frameColor.name)
                append("&wshape=").append(watchShape.name)
                append("&wside=").append(watchSideParts.name)
                append("&wbezel=").append(watchBezel.name)
                append("&wband=").append(watchBandMaterial.name)
                append("&wface=").append(watchFace.name)
                append("&wbcolor=").append(watchBandColor.name)
            }
            IllustrationDeviceType.LAPTOP -> {
                append("&color=").append(frameColor.name)
                append("&lform=").append(laptopForm.name)
                append("&lbezel=").append(laptopBezel.name)
                append("&lscreen=").append(laptopScreen.name)
                append("&lkb=").append(laptopKeyboard.name)
                append("&lfinish=").append(laptopFinish.name)
                append("&pled=").append(pcLedColor.name)
            }
            IllustrationDeviceType.DESKTOP -> {
                append("&color=").append(frameColor.name)
                append("&dcase=").append(desktopCase.name)
                append("&dside=").append(desktopSidePanel.name)
                append("&dint=").append(desktopInterior.name)
                append("&dfront=").append(desktopFront.name)
                append("&dsetup=").append(desktopSetup.name)
                append("&pled=").append(pcLedColor.name)
            }
            IllustrationDeviceType.MINI_PC -> {
                append("&color=").append(frameColor.name)
                append("&mshape=").append(miniPcShape.name)
                append("&mplace=").append(miniPcPlacement.name)
                append("&mfinish=").append(miniPcFinish.name)
                append("&pled=").append(pcLedColor.name)
            }
            else -> {
                append("&orient=").append(orientation.name)
                append("&cutout=").append(cutout.name)
                append("&frame=").append(frameStyle.name)
                append("&color=").append(frameColor.name)
                append("&home=").append(if (classicHomeButton) "1" else "0")
            }
        }
    }

    fun summaryLabel(): String = when (deviceType) {
        IllustrationDeviceType.EARPHONES -> buildList {
            add(audioForm.shortLabel)
            if (audioForm.supportsCaseLayout) add(audioLayout.shortLabel)
            add(audioFinish.label)
            add(frameColor.label)
        }.joinToString(" · ")
        IllustrationDeviceType.SMARTWATCH -> buildList {
            add(watchShape.shortLabel)
            add(watchBandMaterial.shortLabel)
            add(frameColor.label)
            add(watchFace.shortLabel)
        }.joinToString(" · ")
        IllustrationDeviceType.LAPTOP -> buildList {
            add(laptopForm.shortLabel)
            add(laptopFinish.shortLabel)
            add(frameColor.label)
            if (laptopForm != IllustrationLaptopForm.CLOSED) add(laptopKeyboard.shortLabel)
        }.joinToString(" · ")
        IllustrationDeviceType.DESKTOP -> buildList {
            add(desktopCase.shortLabel)
            if (desktopCase.supportsTowerDetails) add(desktopSidePanel.shortLabel)
            if (desktopSetup == IllustrationDesktopSetup.MONITOR_AND_TOWER && desktopCase.supportsTowerDetails) {
                add(desktopSetup.shortLabel)
            }
            add(frameColor.label)
        }.joinToString(" · ")
        IllustrationDeviceType.MINI_PC -> buildList {
            add(miniPcShape.shortLabel)
            add(miniPcPlacement.shortLabel)
            add(frameColor.label)
        }.joinToString(" · ")
        else -> buildString {
            append(deviceType.label)
            append(" · ")
            append(orientation.label)
            append(" · ")
            append(frameColor.label)
        }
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
                audioForm = IllustrationAudioForm.fromRaw(params["aform"]),
                audioLayout = IllustrationAudioLayout.fromRaw(params["alayout"]),
                audioTip = IllustrationAudioTip.fromRaw(params["atip"]),
                audioFinish = IllustrationAudioFinish.fromRaw(params["afinish"]),
                watchShape = IllustrationWatchShape.fromRaw(params["wshape"]),
                watchSideParts = IllustrationWatchSideParts.fromRaw(params["wside"]),
                watchBezel = IllustrationWatchBezel.fromRaw(params["wbezel"]),
                watchBandMaterial = IllustrationWatchBandMaterial.fromRaw(params["wband"]),
                watchFace = IllustrationWatchFace.fromRaw(params["wface"]),
                watchBandColor = IllustrationWatchBandColor.fromRaw(params["wbcolor"]),
                laptopForm = IllustrationLaptopForm.fromRaw(params["lform"]),
                laptopBezel = IllustrationLaptopBezel.fromRaw(params["lbezel"]),
                laptopScreen = IllustrationLaptopScreen.fromRaw(params["lscreen"]),
                laptopKeyboard = IllustrationLaptopKeyboard.fromRaw(params["lkb"]),
                laptopFinish = IllustrationLaptopFinish.fromRaw(params["lfinish"]),
                desktopCase = IllustrationDesktopCase.fromRaw(params["dcase"]),
                desktopSidePanel = IllustrationDesktopSidePanel.fromRaw(params["dside"]),
                desktopInterior = IllustrationDesktopInterior.fromRaw(params["dint"]),
                desktopFront = IllustrationDesktopFront.fromRaw(params["dfront"]),
                desktopSetup = IllustrationDesktopSetup.fromRaw(params["dsetup"]),
                miniPcShape = IllustrationMiniPcShape.fromRaw(params["mshape"]),
                miniPcPlacement = IllustrationMiniPcPlacement.fromRaw(params["mplace"]),
                miniPcFinish = IllustrationMiniPcFinish.fromRaw(params["mfinish"]),
                pcLedColor = IllustrationPcLedColor.fromRaw(params["pled"]),
            )
        }

        fun defaultForPc(
            subtype: PcSubtype?,
            colorHex: Long = 0xFF1F2227L,
        ): DeviceIllustrationPreset {
            val frameColor = IllustrationFrameColor.closestForColorHex(colorHex)
            return when (subtype) {
                PcSubtype.GAMING_LAPTOP -> DeviceIllustrationPreset(
                    deviceType = IllustrationDeviceType.LAPTOP,
                    frameColor = frameColor,
                    laptopForm = IllustrationLaptopForm.GAMING,
                    laptopBezel = IllustrationLaptopBezel.SLIM_FULL,
                    laptopScreen = IllustrationLaptopScreen.DARK_GRADIENT,
                    laptopKeyboard = IllustrationLaptopKeyboard.RGB_GAMING,
                    laptopFinish = IllustrationLaptopFinish.BLACK_RESIN,
                )
                PcSubtype.TWO_IN_ONE -> DeviceIllustrationPreset(
                    deviceType = IllustrationDeviceType.LAPTOP,
                    frameColor = frameColor,
                    laptopForm = IllustrationLaptopForm.TWO_IN_ONE,
                    laptopBezel = IllustrationLaptopBezel.SLIM_FULL,
                    laptopScreen = IllustrationLaptopScreen.LIGHT_AURORA,
                    laptopKeyboard = IllustrationLaptopKeyboard.WHITE_BACKLIT,
                    laptopFinish = IllustrationLaptopFinish.ALUMINUM_MATTE,
                )
                PcSubtype.DESKTOP_TOWER -> DeviceIllustrationPreset(
                    deviceType = IllustrationDeviceType.DESKTOP,
                    frameColor = frameColor,
                    desktopCase = IllustrationDesktopCase.MID_TOWER,
                    desktopSidePanel = IllustrationDesktopSidePanel.CLEAR_GLASS,
                    desktopInterior = IllustrationDesktopInterior.RGB_FANS_GPU,
                    desktopFront = IllustrationDesktopFront.MESH_AIRFLOW,
                    desktopSetup = IllustrationDesktopSetup.TOWER_ONLY,
                    pcLedColor = IllustrationPcLedColor.CYAN,
                )
                PcSubtype.DESKTOP_SFF -> DeviceIllustrationPreset(
                    deviceType = IllustrationDeviceType.DESKTOP,
                    frameColor = frameColor,
                    desktopCase = IllustrationDesktopCase.SFF_SLIM,
                    desktopSidePanel = IllustrationDesktopSidePanel.MESH,
                    desktopInterior = IllustrationDesktopInterior.MINIMAL_SILENT,
                    desktopFront = IllustrationDesktopFront.SLIT_LOUVER,
                    desktopSetup = IllustrationDesktopSetup.TOWER_ONLY,
                    pcLedColor = IllustrationPcLedColor.WHITE,
                )
                PcSubtype.ALL_IN_ONE -> DeviceIllustrationPreset(
                    deviceType = IllustrationDeviceType.DESKTOP,
                    frameColor = frameColor,
                    desktopCase = IllustrationDesktopCase.ALL_IN_ONE,
                    desktopSidePanel = IllustrationDesktopSidePanel.SOLID,
                    desktopInterior = IllustrationDesktopInterior.MINIMAL_SILENT,
                    desktopFront = IllustrationDesktopFront.FLAT_MINIMAL,
                    desktopSetup = IllustrationDesktopSetup.TOWER_ONLY,
                    pcLedColor = IllustrationPcLedColor.NONE,
                )
                PcSubtype.MINI_PC -> DeviceIllustrationPreset(
                    deviceType = IllustrationDeviceType.MINI_PC,
                    frameColor = frameColor,
                    miniPcShape = IllustrationMiniPcShape.SQUARE_BOX,
                    miniPcPlacement = IllustrationMiniPcPlacement.HORIZONTAL,
                    miniPcFinish = IllustrationMiniPcFinish.SIDE_VENT_GRILL,
                    pcLedColor = IllustrationPcLedColor.CYAN,
                )
                else -> DeviceIllustrationPreset(
                    deviceType = IllustrationDeviceType.LAPTOP,
                    frameColor = frameColor,
                    laptopForm = IllustrationLaptopForm.CLAMSHELL,
                    laptopBezel = IllustrationLaptopBezel.SLIM_FULL,
                    laptopScreen = IllustrationLaptopScreen.DARK_GRADIENT,
                    laptopKeyboard = IllustrationLaptopKeyboard.WHITE_BACKLIT,
                    laptopFinish = IllustrationLaptopFinish.ALUMINUM_MATTE,
                )
            }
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
            DeviceCategory.EARPHONES -> DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.EARPHONES,
                frameColor = IllustrationFrameColor.closestForColorHex(colorHex),
                audioForm = IllustrationAudioForm.TWS_STICK,
                audioLayout = IllustrationAudioLayout.BUDS_AND_CASE,
                audioTip = IllustrationAudioTip.CANAL,
                audioFinish = IllustrationAudioFinish.MATTE,
            )
            DeviceCategory.SMARTWATCH -> DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.SMARTWATCH,
                frameColor = IllustrationFrameColor.closestForColorHex(colorHex),
                watchShape = IllustrationWatchShape.ROUND,
                watchSideParts = IllustrationWatchSideParts.CROWN,
                watchBezel = IllustrationWatchBezel.SLIM,
                watchBandMaterial = IllustrationWatchBandMaterial.SPORT_SILICONE,
                watchFace = IllustrationWatchFace.DIGITAL,
                watchBandColor = IllustrationWatchBandColor.BLACK,
            )
            DeviceCategory.PC -> defaultForPc(PcSubtype.LAPTOP, colorHex)
            else -> DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.SMARTPHONE,
                orientation = IllustrationOrientation.PORTRAIT,
                cutout = IllustrationCutoutType.CENTER_PUNCH,
                frameStyle = IllustrationFrameStyle.FULL_SCREEN,
                frameColor = IllustrationFrameColor.closestForColorHex(colorHex),
                classicHomeButton = true,
            )
        }

        val MobileQuickPresets: List<Pair<String, DeviceIllustrationPreset>> = listOf(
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

        val EarphoneQuickPresets: List<Pair<String, DeviceIllustrationPreset>> = listOf(
            "白スティックTWS" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.EARPHONES,
                frameColor = IllustrationFrameColor.WHITE,
                audioForm = IllustrationAudioForm.TWS_STICK,
                audioLayout = IllustrationAudioLayout.BUDS_AND_CASE,
                audioTip = IllustrationAudioTip.CANAL,
                audioFinish = IllustrationAudioFinish.GLOSSY,
            ),
            "黒ビーンTWS" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.EARPHONES,
                frameColor = IllustrationFrameColor.BLACK,
                audioForm = IllustrationAudioForm.TWS_BEAN,
                audioLayout = IllustrationAudioLayout.BUDS_AND_CASE,
                audioTip = IllustrationAudioTip.CANAL,
                audioFinish = IllustrationAudioFinish.MATTE,
            ),
            "シルバーヘッドホン" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.EARPHONES,
                frameColor = IllustrationFrameColor.SILVER,
                audioForm = IllustrationAudioForm.OVER_EAR_HEADPHONE,
                audioLayout = IllustrationAudioLayout.BUDS_ONLY,
                audioTip = IllustrationAudioTip.CANAL,
                audioFinish = IllustrationAudioFinish.MATTE,
            ),
            "クリア系TWS" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.EARPHONES,
                frameColor = IllustrationFrameColor.WHITE,
                audioForm = IllustrationAudioForm.TWS_STICK,
                audioLayout = IllustrationAudioLayout.BUDS_AND_CASE,
                audioTip = IllustrationAudioTip.CANAL,
                audioFinish = IllustrationAudioFinish.SKELETON,
            ),
            "有線モニターIEM" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.EARPHONES,
                frameColor = IllustrationFrameColor.BLUE,
                audioForm = IllustrationAudioForm.WIRED_IEM,
                audioLayout = IllustrationAudioLayout.BUDS_ONLY,
                audioTip = IllustrationAudioTip.CANAL,
                audioFinish = IllustrationAudioFinish.SKELETON,
            ),
            "イヤーカフ型" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.EARPHONES,
                frameColor = IllustrationFrameColor.TITANIUM,
                audioForm = IllustrationAudioForm.OPEN_EAR_CUFF,
                audioLayout = IllustrationAudioLayout.BUDS_AND_CASE,
                audioTip = IllustrationAudioTip.INNER_EAR,
                audioFinish = IllustrationAudioFinish.MATTE,
            ),
        )

        val WatchQuickPresets: List<Pair<String, DeviceIllustrationPreset>> = listOf(
            "シルバー丸型＋レザー" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.SMARTWATCH,
                frameColor = IllustrationFrameColor.SILVER,
                watchShape = IllustrationWatchShape.ROUND,
                watchSideParts = IllustrationWatchSideParts.CROWN,
                watchBezel = IllustrationWatchBezel.GRADUATED,
                watchBandMaterial = IllustrationWatchBandMaterial.LEATHER,
                watchFace = IllustrationWatchFace.ANALOG,
                watchBandColor = IllustrationWatchBandColor.BROWN,
            ),
            "チタンスクエア＋オレンジ" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.SMARTWATCH,
                frameColor = IllustrationFrameColor.TITANIUM,
                watchShape = IllustrationWatchShape.SQUARE,
                watchSideParts = IllustrationWatchSideParts.TOUGH_ORANGE,
                watchBezel = IllustrationWatchBezel.TOUGH,
                watchBandMaterial = IllustrationWatchBandMaterial.SPORT_SILICONE,
                watchFace = IllustrationWatchFace.ACTIVITY_RING,
                watchBandColor = IllustrationWatchBandColor.ORANGE,
            ),
            "縦長スマートバンド" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.SMARTWATCH,
                frameColor = IllustrationFrameColor.BLACK,
                watchShape = IllustrationWatchShape.RECTANGLE,
                watchSideParts = IllustrationWatchSideParts.NONE,
                watchBezel = IllustrationWatchBezel.SLIM,
                watchBandMaterial = IllustrationWatchBandMaterial.SPORT_SILICONE,
                watchFace = IllustrationWatchFace.DIGITAL,
                watchBandColor = IllustrationWatchBandColor.BLACK,
            ),
            "ネイビー丸型＋メタル" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.SMARTWATCH,
                frameColor = IllustrationFrameColor.NAVY,
                watchShape = IllustrationWatchShape.ROUND,
                watchSideParts = IllustrationWatchSideParts.TWO_BUTTONS,
                watchBezel = IllustrationWatchBezel.GRADUATED,
                watchBandMaterial = IllustrationWatchBandMaterial.METAL_LINK,
                watchFace = IllustrationWatchFace.ANALOG,
                watchBandColor = IllustrationWatchBandColor.SILVER,
            ),
            "ゴールド＋ミラネーゼ" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.SMARTWATCH,
                frameColor = IllustrationFrameColor.GOLD,
                watchShape = IllustrationWatchShape.SQUARE,
                watchSideParts = IllustrationWatchSideParts.CROWN,
                watchBezel = IllustrationWatchBezel.SLIM,
                watchBandMaterial = IllustrationWatchBandMaterial.MILANESE,
                watchFace = IllustrationWatchFace.MINIMAL,
                watchBandColor = IllustrationWatchBandColor.GOLD,
            ),
            "タフネスGPSアウトドア" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.SMARTWATCH,
                frameColor = IllustrationFrameColor.BLACK,
                watchShape = IllustrationWatchShape.CUSHION,
                watchSideParts = IllustrationWatchSideParts.TOUGH_ORANGE,
                watchBezel = IllustrationWatchBezel.TOUGH,
                watchBandMaterial = IllustrationWatchBandMaterial.NYLON_LOOP,
                watchFace = IllustrationWatchFace.OUTDOOR,
                watchBandColor = IllustrationWatchBandColor.OLIVE,
            ),
        )

        val PcQuickPresets: List<Pair<String, DeviceIllustrationPreset>> = listOf(
            "シルバー薄型ノート" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.LAPTOP,
                frameColor = IllustrationFrameColor.SILVER,
                laptopForm = IllustrationLaptopForm.CLAMSHELL,
                laptopBezel = IllustrationLaptopBezel.NOTCH,
                laptopScreen = IllustrationLaptopScreen.LIGHT_AURORA,
                laptopKeyboard = IllustrationLaptopKeyboard.WHITE_BACKLIT,
                laptopFinish = IllustrationLaptopFinish.ALUMINUM_MATTE,
            ),
            "黒ゲーミングノート" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.LAPTOP,
                frameColor = IllustrationFrameColor.BLACK,
                laptopForm = IllustrationLaptopForm.GAMING,
                laptopBezel = IllustrationLaptopBezel.SLIM_FULL,
                laptopScreen = IllustrationLaptopScreen.DARK_GRADIENT,
                laptopKeyboard = IllustrationLaptopKeyboard.RGB_GAMING,
                laptopFinish = IllustrationLaptopFinish.BLACK_RESIN,
            ),
            "開発用コードノート" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.LAPTOP,
                frameColor = IllustrationFrameColor.TITANIUM,
                laptopForm = IllustrationLaptopForm.CLAMSHELL,
                laptopBezel = IllustrationLaptopBezel.SLIM_FULL,
                laptopScreen = IllustrationLaptopScreen.CODE_TERMINAL,
                laptopKeyboard = IllustrationLaptopKeyboard.WHITE_BACKLIT,
                laptopFinish = IllustrationLaptopFinish.ANODIZED,
            ),
            "白ピラーレスRGBタワー" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.DESKTOP,
                frameColor = IllustrationFrameColor.WHITE,
                desktopCase = IllustrationDesktopCase.PILLARLESS_GLASS,
                desktopSidePanel = IllustrationDesktopSidePanel.CLEAR_GLASS,
                desktopInterior = IllustrationDesktopInterior.RGB_FANS_GPU,
                desktopFront = IllustrationDesktopFront.FLAT_MINIMAL,
                desktopSetup = IllustrationDesktopSetup.TOWER_ONLY,
                pcLedColor = IllustrationPcLedColor.CYAN,
            ),
            "黒静音メッシュタワー" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.DESKTOP,
                frameColor = IllustrationFrameColor.BLACK,
                desktopCase = IllustrationDesktopCase.MID_TOWER,
                desktopSidePanel = IllustrationDesktopSidePanel.SMOKED_GLASS,
                desktopInterior = IllustrationDesktopInterior.MINIMAL_SILENT,
                desktopFront = IllustrationDesktopFront.MESH_AIRFLOW,
                desktopSetup = IllustrationDesktopSetup.TOWER_ONLY,
                pcLedColor = IllustrationPcLedColor.WHITE,
            ),
            "ウッド調SFF＋モニター" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.DESKTOP,
                frameColor = IllustrationFrameColor.BLACK,
                desktopCase = IllustrationDesktopCase.SFF_SLIM,
                desktopSidePanel = IllustrationDesktopSidePanel.MESH,
                desktopInterior = IllustrationDesktopInterior.MINIMAL_SILENT,
                desktopFront = IllustrationDesktopFront.WOOD_ACCENT,
                desktopSetup = IllustrationDesktopSetup.MONITOR_AND_TOWER,
                pcLedColor = IllustrationPcLedColor.ORANGE,
            ),
            "シルバー角丸ミニPC" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.MINI_PC,
                frameColor = IllustrationFrameColor.SILVER,
                miniPcShape = IllustrationMiniPcShape.ROUNDED_ALUMINUM,
                miniPcPlacement = IllustrationMiniPcPlacement.HORIZONTAL,
                miniPcFinish = IllustrationMiniPcFinish.ALUMINUM_FLAT,
                pcLedColor = IllustrationPcLedColor.WHITE,
            ),
            "黒メッシュ排気ミニPC" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.MINI_PC,
                frameColor = IllustrationFrameColor.BLACK,
                miniPcShape = IllustrationMiniPcShape.SQUARE_BOX,
                miniPcPlacement = IllustrationMiniPcPlacement.HORIZONTAL,
                miniPcFinish = IllustrationMiniPcFinish.SIDE_VENT_GRILL,
                pcLedColor = IllustrationPcLedColor.CYAN,
            ),
            "ミニPC＋eGPUドック" to DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.MINI_PC,
                frameColor = IllustrationFrameColor.TITANIUM,
                miniPcShape = IllustrationMiniPcShape.SQUARE_BOX,
                miniPcPlacement = IllustrationMiniPcPlacement.EGPU_DOCK_COMBO,
                miniPcFinish = IllustrationMiniPcFinish.CARBON_ACCENT,
                pcLedColor = IllustrationPcLedColor.PURPLE,
            ),
        )

        /**
         * Curated 1-tap presets for quick setup inside the illustration builder.
         */
        val QuickPresets: List<Pair<String, DeviceIllustrationPreset>> =
            MobileQuickPresets + EarphoneQuickPresets + WatchQuickPresets + PcQuickPresets

        fun quickPresetsFor(type: IllustrationDeviceType): List<Pair<String, DeviceIllustrationPreset>> = when (type) {
            IllustrationDeviceType.EARPHONES -> EarphoneQuickPresets + PcQuickPresets + WatchQuickPresets + MobileQuickPresets
            IllustrationDeviceType.SMARTWATCH -> WatchQuickPresets + PcQuickPresets + EarphoneQuickPresets + MobileQuickPresets
            IllustrationDeviceType.LAPTOP,
            IllustrationDeviceType.DESKTOP,
            IllustrationDeviceType.MINI_PC,
            -> {
                val primary = PcQuickPresets.filter { it.second.deviceType == type }
                val otherPc = PcQuickPresets.filter { it.second.deviceType != type }
                primary + otherPc + MobileQuickPresets + WatchQuickPresets + EarphoneQuickPresets
            }
            else -> MobileQuickPresets + PcQuickPresets + WatchQuickPresets + EarphoneQuickPresets
        }
    }
}
