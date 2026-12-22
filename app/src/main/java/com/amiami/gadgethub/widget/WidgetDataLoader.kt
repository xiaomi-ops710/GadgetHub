package com.amiami.gadgethub.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import androidx.core.content.edit
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.amiami.gadgethub.data.AppPreferencesRepository
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceIllustrationPreset
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.data.GadgetDatabase
import com.amiami.gadgethub.util.DateUtils
import com.amiami.gadgethub.util.DeviceDetailSpecSplitter
import com.amiami.gadgethub.util.DeviceIllustrationBitmapRenderer
import com.amiami.gadgethub.util.EffectiveCostCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale

/**
 * Persists per-instance widget bindings (`appWidgetId -> deviceId`) synchronously via [commit]
 * so rapid widget creation, reconfiguration, and launcher resize queries never read stale data.
 */
object WidgetPreferencesStore {
    private const val PREF_NAME = "gadget_hub_widget_prefs"
    private const val KEY_DEVICE_PREFIX = "mini_spec_device_"

    fun getSelectedDeviceId(context: Context, appWidgetId: Int): Long? {
        if (appWidgetId <= 0) return null
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getLong("$KEY_DEVICE_PREFIX$appWidgetId", -1L)
        return raw.takeIf { it > 0L }
    }

    fun saveSelectedDeviceId(context: Context, appWidgetId: Int, deviceId: Long): Boolean {
        if (appWidgetId <= 0 || deviceId <= 0L) return false
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong("$KEY_DEVICE_PREFIX$appWidgetId", deviceId)
            .commit()
    }

    fun removeWidgetBinding(context: Context, appWidgetId: Int) {
        if (appWidgetId <= 0) return
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit(commit = true) {
                remove("$KEY_DEVICE_PREFIX$appWidgetId")
            }
    }

    fun getAllBoundWidgetIds(context: Context): Map<Int, Long> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.all.mapNotNull { (key, value) ->
            if (!key.startsWith(KEY_DEVICE_PREFIX)) return@mapNotNull null
            val widgetId = key.removePrefix(KEY_DEVICE_PREFIX).toIntOrNull() ?: return@mapNotNull null
            val deviceId = (value as? Long)?.takeIf { it > 0L } ?: return@mapNotNull null
            widgetId to deviceId
        }.toMap()
    }
}

enum class CountdownWidgetLayout { COMPACT, SQUARE, WIDE }

enum class DeviceMiniWidgetLayout { COMPACT, WIDE, LARGE }

data class OwnedListLayoutSpec(
    val headerTitle: String,
    val showRowBadge: Boolean,
    val showRowSubSpec: Boolean,
)

/**
 * Pure, deterministic responsive breakpoint resolver shared by all 3 widgets and unit tests.
 * Guarantees every non-negative width/height maps to a valid non-blank layout.
 */
object WidgetLayoutResolver {
    fun resolveCountdownLayout(widthDp: Float, heightDp: Float): CountdownWidgetLayout = when {
        heightDp < 96f -> CountdownWidgetLayout.COMPACT
        widthDp >= 215f -> CountdownWidgetLayout.WIDE
        else -> CountdownWidgetLayout.SQUARE
    }

    fun resolveDeviceMiniLayout(widthDp: Float, heightDp: Float): DeviceMiniWidgetLayout = when {
        widthDp < 200f -> DeviceMiniWidgetLayout.COMPACT
        widthDp >= 240f && heightDp >= 195f -> DeviceMiniWidgetLayout.LARGE
        else -> DeviceMiniWidgetLayout.WIDE
    }

    fun resolveOwnedListLayout(phoneCount: Int, widthDp: Float): OwnedListLayoutSpec {
        val safeCount = phoneCount.coerceAtLeast(0)
        val header = if (widthDp < 190f) {
            "スマホ $safeCount"
        } else {
            "所持スマホ (${safeCount}台)"
        }
        return OwnedListLayoutSpec(
            headerTitle = header,
            showRowBadge = widthDp >= 205f,
            showRowSubSpec = widthDp >= 155f,
        )
    }
}

data class CountdownWidgetSnapshot(
    val label: String,
    val dateIso: String,
    val formattedDate: String,
    val daysRemaining: Long?,
    val progressFraction: Float,
    val remainingWeeksLabel: String?,
)

enum class DeviceMiniSpecIconType {
    MEMORY,
    STORAGE,
    BATTERY,
    CAMERA,
    SCALE,
    COST,
    HEADPHONES,
    BLUETOOTH,
    GRAPHIC_EQ,
    NOISE_CONTROL,
    WATER_DROP,
    WATCH,
    LOCATION,
    CONTACTLESS,
    HEART,
    DISPLAY,
    LAPTOP,
    COMPUTER,
    USB,
    LAN,
}

data class DeviceMiniSpecTile(
    val iconType: DeviceMiniSpecIconType,
    val label: String,
    val value: String,
)

data class DeviceMiniWidgetSnapshot(
    val device: DeviceEntity?,
    val osLine: String,
    val roleBadge: String?,
    val specTiles: List<DeviceMiniSpecTile>,
    val monthlyCostLine: String?,
    val artworkBitmap: Bitmap?,
    val isDeletedBinding: Boolean,
)

data class OwnedSmartphoneRowSnapshot(
    val id: Long,
    val name: String,
    val osShort: String,
    val socShort: String,
    val memShort: String,
    val roleBadge: String?,
    val thumbBitmap: Bitmap?,
)

data class OwnedSmartphonesWidgetSnapshot(
    val phones: List<OwnedSmartphoneRowSnapshot>,
)

object WidgetDataLoader {

    // Strict IPC bitmap bounds prevent RemoteViews TransactionTooLargeException on resize.
    const val HERO_BITMAP_MAX_DIM = 280
    const val LIST_THUMB_MAX_DIM = 96

    suspend fun loadCountdownSnapshot(context: Context): CountdownWidgetSnapshot =
        withContext(Dispatchers.IO) {
            val settings = runCatching {
                AppPreferencesRepository(context.applicationContext).settingsFlow.first()
            }.getOrNull()
            val label = settings?.returnTargetLabel
                ?.replace("返却目標", "返却まで")
                ?.trim()
                ?.ifBlank { "返却予定" }
                ?: "返却予定"
            val dateIso = settings?.returnTargetDateIso?.trim().orEmpty()
            val days = DateUtils.daysUntilIsoDate(dateIso)
            val progress = if (days == null) {
                0f
            } else {
                val cycle = 730f
                ((cycle - days.coerceIn(0L, 730L)) / cycle).coerceIn(0.06f, 1f)
            }
            val weeksLabel = when {
                days == null -> null
                days > 13L -> "あと約${(days / 7L).coerceAtLeast(1L)}週"
                days in 1L..13L -> "まもなく期限"
                days == 0L -> "本日が返却日"
                else -> "期限を過ぎています"
            }
            CountdownWidgetSnapshot(
                label = label,
                dateIso = dateIso,
                formattedDate = if (dateIso.isBlank()) "" else dateIso.replace("-", "/"),
                daysRemaining = days,
                progressFraction = progress,
                remainingWeeksLabel = weeksLabel,
            )
        }

    suspend fun loadDeviceMiniSnapshot(
        context: Context,
        preferredDeviceId: Long?,
        appWidgetId: Int,
    ): DeviceMiniWidgetSnapshot = withContext(Dispatchers.IO) {
        val db = GadgetDatabase.getInstance(context.applicationContext)
        val allDevices = runCatching {
            db.deviceDao().getAllDevicesOnce().filterNot { it.isArchived }
        }.getOrDefault(emptyList())

        val boundId = preferredDeviceId?.takeIf { it > 0L }
            ?: WidgetPreferencesStore.getSelectedDeviceId(context.applicationContext, appWidgetId)

        val matchedById = boundId?.let { targetId -> allDevices.firstOrNull { it.id == targetId } }
        val isDeletedBinding = boundId != null && matchedById == null

        val target = when {
            matchedById != null -> matchedById
            isDeletedBinding -> null
            else -> allDevices.firstOrNull {
                it.statusEnum == DeviceOwnershipStatus.OWNED && it.categoryEnum == DeviceCategory.SMARTPHONE
            } ?: allDevices.firstOrNull {
                it.statusEnum == DeviceOwnershipStatus.OWNED
            } ?: allDevices.firstOrNull()
        }

        if (target == null) {
            return@withContext DeviceMiniWidgetSnapshot(
                device = null,
                osLine = "",
                roleBadge = null,
                specTiles = emptyList(),
                monthlyCostLine = null,
                artworkBitmap = null,
                isDeletedBinding = isDeletedBinding,
            )
        }

        val role = extractCompactRoleBadge(target.role)
        val costSummary = EffectiveCostCalculator.calculate(target)
        val monthlyCost = costSummary?.monthlyCostYen?.let { yen ->
            val fmt = NumberFormat.getNumberInstance(Locale.JAPAN).format(yen)
            "実質 ¥$fmt/月"
        }

        val osLine: String
        val tiles: List<DeviceMiniSpecTile>
        if (target.isEarphones) {
            val audio = target.audioSpecs
            osLine = audio.formatHeroHeadline()
            val bt = audio.formatBluetoothLabel()
            val codecs = audio.formatCodecsSummary(maxItems = 3)
            val anc = audio.formatAncSummary()
            val batt = audio.formatCompactBatterySummary()
            val water = DeviceDetailSpecSplitter.cleanValue(audio.waterResistance)
                .ifEmpty { DeviceDetailSpecSplitter.cleanValue(target.waterResistance) }
            val driver = DeviceDetailSpecSplitter.cleanValue(audio.driverConfig)
            val weight = audio.formatCompactWeightLabel(target.weight)
            tiles = buildList {
                if (bt.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.BLUETOOTH, "Bluetooth", bt))
                }
                if (codecs.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.GRAPHIC_EQ, "コーデック", codecs))
                }
                if (anc.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.NOISE_CONTROL, "ANC", anc))
                }
                if (batt.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.BATTERY, "再生時間", batt))
                }
                if (water.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.WATER_DROP, "防水・防塵", water))
                }
                if (driver.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.HEADPHONES, "ドライバー", driver))
                }
                if (weight.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.SCALE, "重さ", weight))
                }
                if (monthlyCost != null) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.COST, "実質月額", monthlyCost))
                }
            }
        } else if (target.isSmartwatch) {
            val watch = target.watchSpecs
            osLine = watch.formatHeroHeadline(target.osRom)
            val disp = watch.formatDisplaySummary(target.displaySpec)
            val batt = watch.formatCompactBatteryLabel(target.battery)
            val gps = watch.gpsTypeLabel
            val nfc = watch.nfcPaymentLabel
            val water = DeviceDetailSpecSplitter.cleanValue(watch.waterDurability)
                .ifEmpty { DeviceDetailSpecSplitter.cleanValue(target.waterResistance) }
            val caseInfo = watch.formatCaseSummary()
            val sensors = watch.formatSensorsSummary(maxItems = 2)
            val weight = watch.formatCompactWeightLabel(target.weight)
            tiles = buildList {
                if (disp.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.DISPLAY, "画面", disp))
                }
                if (batt.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.BATTERY, "バッテリー", batt))
                }
                if (gps.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.LOCATION, "GPS", gps))
                }
                if (nfc.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.CONTACTLESS, "決済", nfc))
                }
                if (water.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.WATER_DROP, "防水・耐久", water))
                }
                if (caseInfo.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.WATCH, "ケース", caseInfo))
                }
                if (sensors.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.HEART, "センサー", sensors))
                }
                if (weight.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.SCALE, "重さ", weight))
                }
                if (monthlyCost != null) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.COST, "実質月額", monthlyCost))
                }
            }
        } else if (target.isPc) {
            val pc = target.pcSpecs
            osLine = pc.formatHeroHeadline(target.osRom)
            val cpu = pc.formatCompactCpuLabel(target.soc)
            val gpu = pc.formatGpuSummary()
            val memStorage = pc.formatCompactMemoryStorage(target.memoryStorage)
            val display = pc.formatDisplaySummary(target.displaySpec)
            val ports = pc.formatPortsSummary(maxItems = 3)
            val network = pc.formatWirelessSummary()
            val power = pc.formatPowerOrBatterySummary(target.battery, target.charging)
            val weight = pc.formatWeightSummary(target.weight)
            tiles = buildList {
                if (cpu.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.MEMORY, "CPU", cpu))
                }
                if (gpu.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.COMPUTER, "GPU", gpu))
                }
                if (memStorage.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.STORAGE, "メモリ/SSD", memStorage))
                }
                if (display.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.DISPLAY, "画面", display))
                } else if (ports.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.USB, "ポート", ports))
                }
                if (network.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.LAN, "通信", network))
                }
                if (power.isNotEmpty()) {
                    val powerLabel = if (pc.subtypeEnum?.isDesktopClass == true || pc.subtypeEnum?.isMiniPcClass == true) {
                        "電源"
                    } else {
                        "バッテリー"
                    }
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.BATTERY, powerLabel, power))
                }
                if (weight.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.SCALE, "重さ", weight))
                }
                if (monthlyCost != null) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.COST, "実質月額", monthlyCost))
                }
            }
        } else {
            val soc = DeviceDetailSpecSplitter.cleanValue(target.soc)
            val memStorage = DeviceDetailSpecSplitter.cleanValue(target.memoryStorage)
            val battery = DeviceDetailSpecSplitter.cleanValue(target.battery)
            val camera = DeviceDetailSpecSplitter.cleanValue(target.cameraSummary)
                .substringBefore("\n")
                .take(26)
            val weight = DeviceDetailSpecSplitter.cleanValue(target.weight)
            osLine = DeviceDetailSpecSplitter.cleanValue(target.osRom)

            tiles = buildList {
                if (soc.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.MEMORY, "SoC", soc))
                }
                if (memStorage.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.STORAGE, "メモリ/容量", memStorage))
                }
                if (battery.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.BATTERY, "バッテリー", battery))
                }
                if (camera.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.CAMERA, "カメラ", camera))
                }
                if (weight.isNotEmpty()) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.SCALE, "重さ", weight))
                }
                if (monthlyCost != null) {
                    add(DeviceMiniSpecTile(DeviceMiniSpecIconType.COST, "実質月額", monthlyCost))
                }
            }
        }

        val artwork = runCatching {
            decodeDeviceArtworkBitmap(
                context = context.applicationContext,
                device = target,
                maxDim = HERO_BITMAP_MAX_DIM,
            )
        }.getOrNull()

        DeviceMiniWidgetSnapshot(
            device = target,
            osLine = osLine,
            roleBadge = role,
            specTiles = tiles,
            monthlyCostLine = monthlyCost,
            artworkBitmap = artwork,
            isDeletedBinding = false,
        )
    }

    /**
     * Pure filter for [OwnedSmartphonesWidget]: keeps only non-archived, currently OWNED
     * [DeviceCategory.SMARTPHONE] devices (explicitly excluding Tablets, Earphones, Smartwatches, Wishlist, and Past).
     */
    fun filterOwnedSmartphones(devices: List<DeviceEntity>): List<DeviceEntity> =
        devices.filter {
            !it.isArchived &&
                it.statusEnum == DeviceOwnershipStatus.OWNED &&
                it.categoryEnum == DeviceCategory.SMARTPHONE
        }

    suspend fun loadOwnedSmartphonesSnapshot(context: Context): OwnedSmartphonesWidgetSnapshot =
        withContext(Dispatchers.IO) {
            val db = GadgetDatabase.getInstance(context.applicationContext)
            val allDevices = runCatching {
                db.deviceDao().getAllDevicesOnce().filterNot { it.isArchived }
            }.getOrDefault(emptyList())

            val phones = filterOwnedSmartphones(allDevices)

            // Keep IPC payload compact even when the user owns 10+ smartphones.
            val thumbDim = if (phones.size >= 8) 72 else LIST_THUMB_MAX_DIM

            val rows = phones.map { device ->
                val os = DeviceDetailSpecSplitter.cleanValue(device.osRom)
                val soc = DeviceDetailSpecSplitter.cleanValue(device.soc)
                val mem = DeviceDetailSpecSplitter.cleanValue(device.memoryStorage)
                val roleBadge = extractCompactRoleBadge(device.role)
                val thumb = runCatching {
                    decodeDeviceArtworkBitmap(
                        context = context.applicationContext,
                        device = device,
                        maxDim = thumbDim,
                    )
                }.getOrNull()
                OwnedSmartphoneRowSnapshot(
                    id = device.id,
                    name = device.name,
                    osShort = os,
                    socShort = soc,
                    memShort = mem,
                    roleBadge = roleBadge,
                    thumbBitmap = thumb,
                )
            }
            OwnedSmartphonesWidgetSnapshot(phones = rows)
        }

    fun extractCompactRoleBadge(usageRole: String): String? {
        val role = DeviceDetailSpecSplitter.cleanValue(usageRole)
        return when {
            role.contains("メイン") -> "メイン"
            role.contains("サブ") -> "サブ"
            role.contains("検証") || role.contains("ROM") -> "検証"
            role.isNotEmpty() -> role.take(5)
            else -> null
        }
    }

    fun decodeDeviceArtworkBitmap(
        context: Context,
        device: DeviceEntity,
        maxDim: Int,
    ): Bitmap? {
        val safeMaxDim = maxDim.coerceIn(48, HERO_BITMAP_MAX_DIM)
        val rendered = DeviceIllustrationBitmapRenderer.loadOrRenderDeviceArtwork(
            device = device,
            targetSizePx = safeMaxDim,
        )
        if (rendered != null) return rendered
        return renderCompactSilhouetteBitmap(device.categoryEnum, device.colorHex, safeMaxDim)
    }

    private fun renderCompactSilhouetteBitmap(
        category: DeviceCategory,
        colorHex: Long,
        sizePx: Int,
    ): Bitmap {
        val w = sizePx.coerceIn(48, HERO_BITMAP_MAX_DIM)
        val h = sizePx.coerceIn(48, HERO_BITMAP_MAX_DIM)
        if (category == DeviceCategory.EARPHONES || category == DeviceCategory.SMARTWATCH || category == DeviceCategory.PC) {
            return DeviceIllustrationBitmapRenderer.renderPresetToBitmap(
                preset = DeviceIllustrationPreset.defaultFor(category, colorHex),
                widthPx = w,
                heightPx = h,
            )
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val isTablet = category == DeviceCategory.TABLET
        val bodyW = if (isTablet) w * 0.72f else w * 0.50f
        val bodyH = if (isTablet) h * 0.82f else h * 0.84f
        val left = (w - bodyW) / 2f
        val top = (h - bodyH) / 2f
        val radius = bodyW * 0.22f

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorHex.toInt()
        }
        canvas.drawRoundRect(RectF(left, top, left + bodyW, top + bodyH), radius, radius, bodyPaint)

        val bezel = (bodyW * 0.10f).coerceAtLeast(2f)
        val screenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xE6FFFFFF.toInt()
        }
        canvas.drawRoundRect(
            RectF(left + bezel, top + bezel, left + bodyW - bezel, top + bodyH - bezel),
            (radius - bezel * 0.5f).coerceAtLeast(2f),
            (radius - bezel * 0.5f).coerceAtLeast(2f),
            screenPaint,
        )
        return bmp
    }
}

/**
 * Safe helper to refresh all active GadgetHub home-screen widgets after in-app mutations.
 * Updates Glance state nonces before triggering `updateAll` so Glance never skips re-composition.
 */
object GadgetWidgetUpdater {
    suspend fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        val nonce = System.currentTimeMillis()
        val manager = GlanceAppWidgetManager(appContext)

        runCatching {
            val ids = manager.getGlanceIds(ReturnCountdownWidget::class.java)
            ids.forEach { glanceId ->
                updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[ReturnCountdownWidget.KEY_REFRESH_NONCE] = nonce
                    }
                }
            }
            ReturnCountdownWidget().updateAll(appContext)
        }
        runCatching {
            val ids = manager.getGlanceIds(DeviceMiniSpecWidget::class.java)
            ids.forEach { glanceId ->
                updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[DeviceMiniSpecWidget.KEY_REFRESH_NONCE] = nonce
                    }
                }
            }
            DeviceMiniSpecWidget().updateAll(appContext)
        }
        runCatching {
            val ids = manager.getGlanceIds(OwnedSmartphonesWidget::class.java)
            ids.forEach { glanceId ->
                updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[OwnedSmartphonesWidget.KEY_REFRESH_NONCE] = nonce
                    }
                }
            }
            OwnedSmartphonesWidget().updateAll(appContext)
        }
    }
}
