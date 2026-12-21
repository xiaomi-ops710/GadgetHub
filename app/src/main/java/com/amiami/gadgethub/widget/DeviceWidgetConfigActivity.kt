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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.lifecycleScope
import com.amiami.gadgethub.data.AppPreferencesRepository
import com.amiami.gadgethub.data.AppSettings
import com.amiami.gadgethub.data.AppThemeMode
import com.amiami.gadgethub.data.DarkBackgroundStyle
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.GadgetDatabase
import com.amiami.gadgethub.ui.components.DeviceArtwork
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.theme.MyGadgetHubTheme
import com.amiami.gadgethub.util.DeviceDetailSpecSplitter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * M3E Compose configuration & reconfiguration activity for [DeviceMiniSpecWidget].
 * Persists `appWidgetId -> deviceId` so multiple widget instances can showcase different gadgets.
 */
class DeviceWidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setResult(RESULT_CANCELED)
        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val initialSelectedId = WidgetPreferencesStore.getSelectedDeviceId(this, appWidgetId)

        setContent {
            var settings by remember { mutableStateOf(AppSettings()) }
            var devices by remember { mutableStateOf<List<DeviceEntity>>(emptyList()) }
            var loaded by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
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
                    currentSelectedId = initialSelectedId,
                    onCancel = { finish() },
                    onSelectDevice = { chosen ->
                        saveAndFinish(chosen.id)
                    },
                )
            }
        }
    }

    private fun saveAndFinish(deviceId: Long) {
        WidgetPreferencesStore.saveSelectedDeviceId(this, appWidgetId, deviceId)
        val resultIntent = Intent().apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        setResult(RESULT_OK, resultIntent)
        lifecycleScope.launch {
            runCatching {
                val manager = GlanceAppWidgetManager(applicationContext)
                val glanceId = manager.getGlanceIdBy(appWidgetId)
                DeviceMiniSpecWidget().update(applicationContext, glanceId)
            }
            finish()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetDevicePickerScreen(
    devices: List<DeviceEntity>,
    loaded: Boolean,
    currentSelectedId: Long?,
    onCancel: () -> Unit,
    onSelectDevice: (DeviceEntity) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("widget_picker_close_button"),
                    ) {
                        Icon(imageVector = AppIcons.Close, contentDescription = "閉じる")
                    }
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items = devices, key = { it.id }) { device ->
                    val isSelected = device.id == currentSelectedId
                    Surface(
                        onClick = { onSelectDevice(device) },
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
                                val sub = listOfNotNull(
                                    device.statusEnum.label,
                                    DeviceDetailSpecSplitter.cleanValue(device.soc).takeIf { it.isNotEmpty() },
                                    DeviceDetailSpecSplitter.cleanValue(device.memoryStorage).takeIf { it.isNotEmpty() },
                                ).joinToString(" · ")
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
