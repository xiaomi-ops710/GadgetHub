package com.amiami.gadgethub.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.lifecycleScope
import com.amiami.gadgethub.data.AppPreferencesRepository
import com.amiami.gadgethub.data.AppSettings
import com.amiami.gadgethub.data.AppThemeMode
import com.amiami.gadgethub.data.DarkBackgroundStyle
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.data.GadgetDatabase
import com.amiami.gadgethub.ui.components.DeviceArtwork
import com.amiami.gadgethub.ui.components.ExpressiveFilterChip
import com.amiami.gadgethub.ui.components.ExpressiveTopBarIconButton
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.theme.MyGadgetHubTheme
import com.amiami.gadgethub.util.DeviceDetailSpecSplitter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class WidgetPickerFilter(val label: String) {
    OWNED("持ってる"),
    ALL("すべて"),
}

/**
 * M3E Compose configuration & reconfiguration activity for [DeviceMiniSpecWidget].
 * Persists `appWidgetId -> deviceId` synchronously via `commit()`, updates Glance Preferences
 * state + awaits `DeviceMiniSpecWidget().update(...)`, and only then returns `RESULT_OK`.
 */
class DeviceWidgetConfigActivity : ComponentActivity() {

    private var activeAppWidgetId by mutableIntStateOf(AppWidgetManager.INVALID_APPWIDGET_ID)
    private var initialSelectedDeviceId by mutableStateOf<Long?>(null)
    private var isSavingSelection by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(RESULT_CANCELED)

        if (!resolveIntentWidgetId(intent)) {
            finish()
            return
        }

        setContent {
            var settings by remember { mutableStateOf(AppSettings()) }
            var devices by remember { mutableStateOf<List<DeviceEntity>>(emptyList()) }
            var loaded by remember { mutableStateOf(false) }

            LaunchedEffect(activeAppWidgetId) {
                loaded = false
                withContext(Dispatchers.IO) {
                    settings = runCatching {
                        AppPreferencesRepository(applicationContext).settingsFlow.first()
                    }.getOrDefault(AppSettings())
                    devices = runCatching {
                        GadgetDatabase.getInstance(applicationContext)
                            .deviceDao()
                            .getAllDevicesOnce()
                            .filterNot { it.isArchived }
                    }.getOrDefault(emptyList())
                }
                loaded = true
            }

            val darkTheme = when (settings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            MyGadgetHubTheme(
                darkTheme = darkTheme,
                dynamicColor = settings.dynamicColorEnabled,
                accentPreset = settings.accentPreset,
                pureBlackDark = settings.darkBackgroundStyle == DarkBackgroundStyle.PURE_BLACK,
                expressiveMotion = settings.expressiveMotionEnabled,
                hapticsEnabled = settings.hapticsEnabled,
                neuralGlowEnabled = settings.aiEnabled && settings.neuralGlowEnabled,
            ) {
                WidgetDevicePickerScreen(
                    devices = devices,
                    loaded = loaded,
                    isSaving = isSavingSelection,
                    currentSelectedId = initialSelectedDeviceId,
                    onCancel = { finish() },
                    onSelectDevice = { chosen ->
                        saveAndFinish(chosen.id)
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        setResult(RESULT_CANCELED)
        if (!resolveIntentWidgetId(intent)) {
            finish()
        }
    }

    private fun resolveIntentWidgetId(targetIntent: Intent?): Boolean {
        val id = targetIntent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return false
        activeAppWidgetId = id
        initialSelectedDeviceId = WidgetPreferencesStore.getSelectedDeviceId(this, id)
        return true
    }

    private fun saveAndFinish(deviceId: Long) {
        if (isSavingSelection) return
        val widgetId = activeAppWidgetId
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID || deviceId <= 0L) {
            finish()
            return
        }
        isSavingSelection = true
        initialSelectedDeviceId = deviceId

        lifecycleScope.launch {
            try {
                // 1. Persist synchronously with commit() before waking Glance
                withContext(Dispatchers.IO) {
                    WidgetPreferencesStore.saveSelectedDeviceId(applicationContext, widgetId, deviceId)
                }

                // 2. Write deviceId + nonce directly into Glance Preferences state and await update()
                val manager = GlanceAppWidgetManager(applicationContext)
                val glanceId = runCatching { manager.getGlanceIdBy(widgetId) }.getOrNull()
                if (glanceId != null) {
                    runCatching {
                        updateAppWidgetState(
                            context = applicationContext,
                            definition = PreferencesGlanceStateDefinition,
                            glanceId = glanceId,
                        ) { prefs ->
                            prefs.toMutablePreferences().apply {
                                this[DeviceMiniSpecWidget.KEY_SELECTED_DEVICE_ID] = deviceId
                                this[DeviceMiniSpecWidget.KEY_REFRESH_NONCE] = System.currentTimeMillis()
                            }
                        }
                        DeviceMiniSpecWidget().update(applicationContext, glanceId)
                    }
                } else {
                    // Fallback when launcher registers widget ID only after RESULT_OK
                    runCatching {
                        GadgetWidgetUpdater.refreshAll(applicationContext)
                    }
                }

                // 3. Only after state + update complete, deliver RESULT_OK and finish
                val resultIntent = Intent().apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                }
                setResult(RESULT_OK, resultIntent)
            } finally {
                isSavingSelection = false
                finish()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetDevicePickerScreen(
    devices: List<DeviceEntity>,
    loaded: Boolean,
    isSaving: Boolean,
    currentSelectedId: Long?,
    onCancel: () -> Unit,
    onSelectDevice: (DeviceEntity) -> Unit,
) {
    val ownedCount = remember(devices) {
        devices.count { it.statusEnum == DeviceOwnershipStatus.OWNED }
    }
    var activeFilter by remember(loaded) {
        mutableStateOf(
            if (ownedCount > 0) WidgetPickerFilter.OWNED else WidgetPickerFilter.ALL,
        )
    }
    var searchQuery by remember { mutableStateOf("") }

    val filteredDevices = remember(devices, activeFilter, searchQuery) {
        val base = when (activeFilter) {
            WidgetPickerFilter.OWNED -> devices.filter { it.statusEnum == DeviceOwnershipStatus.OWNED }
            WidgetPickerFilter.ALL -> devices
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            base
        } else {
            base.filter { d ->
                d.name.lowercase().contains(q) ||
                    d.manufacturer.lowercase().contains(q) ||
                    d.categoryEnum.label.lowercase().contains(q) ||
                    d.soc.lowercase().contains(q) ||
                    d.osRom.lowercase().contains(q) ||
                    (d.isEarphones && (
                        d.audioSpecs.subtypeLabel.lowercase().contains(q) ||
                            d.audioSpecs.formatCodecsSummary().lowercase().contains(q) ||
                            d.audioSpecs.driverConfig.lowercase().contains(q)
                        )) ||
                    (d.isSmartwatch && (
                        d.watchSpecs.watchOsLabel.lowercase().contains(q) ||
                            d.watchSpecs.formatCaseSummary().lowercase().contains(q) ||
                            d.watchSpecs.nfcPaymentLabel.lowercase().contains(q) ||
                            d.watchSpecs.gpsTypeLabel.lowercase().contains(q)
                        )) ||
                    (d.isPc && (
                        d.pcSpecs.cpuModel.lowercase().contains(q) ||
                            d.pcSpecs.gpuModel.lowercase().contains(q) ||
                            d.pcSpecs.subtypeLabel.lowercase().contains(q) ||
                            d.pcSpecs.skuModelNumber.lowercase().contains(q) ||
                            d.pcSpecs.osLabel.lowercase().contains(q) ||
                            d.pcSpecs.formatPortsSummary().lowercase().contains(q)
                        ))
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    ExpressiveTopBarIconButton(
                        icon = AppIcons.Close,
                        contentDescription = "閉じる",
                        onClick = onCancel,
                        modifier = Modifier.testTag("widget_picker_close_button"),
                    )
                },
                title = {
                    Column {
                        Text(
                            text = "表示する機種を選択",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "ミニスペックカードウィジェット",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        if (loaded && devices.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "登録されている端末がありません",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "先にガジェットハブで端末を追加してからウィジェットに機種を割り当ててください。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onCancel,
                            shape = RoundedCornerShape(50),
                        ) {
                            Text("閉じる")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "widget_picker_search") {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = AppIcons.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "機種名・メーカー・CPU/SoC・OSで絞り込み",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("widget_picker_search_input"),
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("widget_picker_search_clear"),
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Close,
                                        contentDescription = "検索をクリア",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "widget_picker_filters") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        WidgetPickerFilter.entries.forEach { filter ->
                            val count = if (filter == WidgetPickerFilter.OWNED) ownedCount else devices.size
                            ExpressiveFilterChip(
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                label = "${filter.label} ($count)",
                                modifier = Modifier.testTag("widget_picker_filter_${filter.name.lowercase()}"),
                            )
                        }
                    }
                }

                if (loaded && filteredDevices.isEmpty()) {
                    item(key = "widget_picker_empty_filtered") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "条件に一致する端末がありません",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                } else {
                    items(items = filteredDevices, key = { it.id }) { device ->
                        val isSelected = device.id == currentSelectedId
                        Surface(
                            onClick = { if (!isSaving) onSelectDevice(device) },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(22.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("widget_picker_device_${device.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                DeviceArtwork(
                                    imagePath = device.imagePath,
                                    category = device.categoryEnum,
                                    colorHex = device.colorHex,
                                    contentDescription = device.name,
                                    containerWidth = 48.dp,
                                    containerHeight = 52.dp,
                                    silhouetteHeight = 32.dp,
                                    imagePadding = 4.dp,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = device.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val sub = if (device.isEarphones) {
                                        listOfNotNull(
                                            device.statusEnum.label,
                                            device.audioSpecs.formatCardSubtitle(device.waterResistance)
                                                .takeIf { it.isNotEmpty() }
                                                ?: device.categoryEnum.label,
                                        ).joinToString(" · ")
                                    } else if (device.isSmartwatch) {
                                        listOfNotNull(
                                            device.statusEnum.label,
                                            device.watchSpecs.formatCardSubtitle(device.osRom, device.waterResistance)
                                                .takeIf { it.isNotEmpty() }
                                                ?: device.categoryEnum.label,
                                        ).joinToString(" · ")
                                    } else if (device.isPc) {
                                        listOfNotNull(
                                            device.statusEnum.label,
                                            device.pcSpecs.formatCardSubtitle(device.soc, device.memoryStorage)
                                                .takeIf { it.isNotEmpty() }
                                                ?: device.categoryEnum.label,
                                        ).joinToString(" · ")
                                    } else {
                                        listOfNotNull(
                                            device.statusEnum.label,
                                            DeviceDetailSpecSplitter.cleanValue(device.soc).takeIf { it.isNotEmpty() },
                                            DeviceDetailSpecSplitter.cleanValue(device.memoryStorage).takeIf { it.isNotEmpty() },
                                        ).joinToString(" · ")
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = AppIcons.Check,
                                        contentDescription = "選択中",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
