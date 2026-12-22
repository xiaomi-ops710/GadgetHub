package com.amiami.gadgethub.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.amiami.gadgethub.MainActivity
import com.amiami.gadgethub.R
import com.amiami.gadgethub.data.DeviceCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Material 3 Expressive two-layer tonal Bento widget showcasing a chosen gadget's specs.
 * Uses [SizeMode.Exact] + Glance Preferences state so resizing and reconfiguration always
 * reflect the exact chosen device without IPC bloat or blank containers.
 */
class DeviceMiniSpecWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val manager = GlanceAppWidgetManager(context.applicationContext)
        val appWidgetId = runCatching { manager.getAppWidgetId(id) }
            .getOrDefault(AppWidgetManager.INVALID_APPWIDGET_ID)

        val stateDeviceId = runCatching {
            val prefs = getAppWidgetState<Preferences>(
                context = context.applicationContext,
                definition = PreferencesGlanceStateDefinition,
                glanceId = id,
            )
            prefs[KEY_SELECTED_DEVICE_ID]?.takeIf { it > 0L }
        }.getOrNull()

        val snapshot = runCatching {
            WidgetDataLoader.loadDeviceMiniSnapshot(
                context = context.applicationContext,
                preferredDeviceId = stateDeviceId,
                appWidgetId = appWidgetId,
            )
        }.getOrElse {
            DeviceMiniWidgetSnapshot(
                device = null,
                osLine = "",
                roleBadge = null,
                specTiles = emptyList(),
                monthlyCostLine = null,
                artworkBitmap = null,
                isDeletedBinding = false,
            )
        }

        val targetDevice = snapshot.device
        val clickIntent = if (targetDevice != null) {
            com.amiami.gadgethub.util.AppDeepLinks.createIntent(
                context = context,
                destination = com.amiami.gadgethub.util.AppDeepLinkDestination.DeviceDetail(targetDevice.id),
            )
        } else {
            Intent(context, DeviceWidgetConfigActivity::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_CONFIGURE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        }

        provideContent {
            GadgetGlanceTheme {
                val size = LocalSize.current
                val layout = WidgetLayoutResolver.resolveDeviceMiniLayout(
                    widthDp = size.width.value,
                    heightDp = size.height.value,
                )
                DeviceMiniSpecWidgetRoot(
                    snapshot = snapshot,
                    layout = layout,
                    clickIntent = clickIntent,
                )
            }
        }
    }

    companion object {
        val KEY_SELECTED_DEVICE_ID = longPreferencesKey("selected_device_id")
        val KEY_REFRESH_NONCE = longPreferencesKey("mini_spec_refresh_nonce")
    }
}

@Composable
private fun DeviceMiniSpecWidgetRoot(
    snapshot: DeviceMiniWidgetSnapshot,
    layout: DeviceMiniWidgetLayout,
    clickIntent: Intent,
) {
    val tapAction = actionStartActivity(clickIntent)
    val device = snapshot.device

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(tapAction)
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (device == null) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(40.dp)
                        .cornerRadius(20.dp)
                        .background(GlanceTheme.colors.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_devices),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimaryContainer),
                        modifier = GlanceModifier.size(22.dp),
                    )
                }
                Spacer(GlanceModifier.height(8.dp))
                Text(
                    text = if (snapshot.isDeletedBinding) {
                        "端末が削除されました"
                    } else {
                        "タップして端末を選択"
                    },
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.height(2.dp))
                Text(
                    text = "表示する機種を選べます",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp,
                    ),
                    maxLines = 1,
                )
            }
            return@Box
        }

        when (layout) {
            DeviceMiniWidgetLayout.COMPACT -> {
                CompactDeviceMiniLayout(snapshot = snapshot, category = device.categoryEnum)
            }
            DeviceMiniWidgetLayout.WIDE -> {
                WideDeviceMiniLayout(snapshot = snapshot, category = device.categoryEnum)
            }
            DeviceMiniWidgetLayout.LARGE -> {
                LargeDeviceMiniLayout(snapshot = snapshot, category = device.categoryEnum)
            }
        }
    }
}

@Composable
private fun CompactDeviceMiniLayout(
    snapshot: DeviceMiniWidgetSnapshot,
    category: DeviceCategory,
) {
    val device = snapshot.device ?: return
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WidgetArtworkFrame(
                bitmap = snapshot.artworkBitmap,
                category = category,
                sizeDp = 44,
            )
            Spacer(GlanceModifier.width(8.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = device.name,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 2,
                )
                if (snapshot.osLine.isNotEmpty()) {
                    Text(
                        text = snapshot.osLine,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 10.sp,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }

        val topTiles = snapshot.specTiles.take(2)
        if (topTiles.isNotEmpty()) {
            Spacer(GlanceModifier.height(8.dp))
            Column(modifier = GlanceModifier.fillMaxWidth()) {
                topTiles.forEachIndexed { idx, tile ->
                    if (idx > 0) Spacer(GlanceModifier.height(5.dp))
                    WidgetCompactSpecPill(tile = tile)
                }
            }
        }
    }
}

@Composable
private fun WideDeviceMiniLayout(
    snapshot: DeviceMiniWidgetSnapshot,
    category: DeviceCategory,
) {
    val device = snapshot.device ?: return
    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WidgetArtworkFrame(
            bitmap = snapshot.artworkBitmap,
            category = category,
            sizeDp = 80,
            fillHeight = true,
        )
        Spacer(GlanceModifier.width(10.dp))
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = device.name,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight(),
                )
                snapshot.roleBadge?.let { badge ->
                    Spacer(GlanceModifier.width(6.dp))
                    WidgetRolePill(text = badge)
                }
            }
            if (snapshot.osLine.isNotEmpty()) {
                Spacer(GlanceModifier.height(2.dp))
                Text(
                    text = snapshot.osLine,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 10.sp,
                    ),
                    maxLines = 1,
                )
            }
            val gridTiles = snapshot.specTiles.take(4)
            if (gridTiles.isNotEmpty()) {
                Spacer(GlanceModifier.height(8.dp))
                WidgetBentoSpecGrid(tiles = gridTiles)
            }
        }
    }
}

@Composable
private fun LargeDeviceMiniLayout(
    snapshot: DeviceMiniWidgetSnapshot,
    category: DeviceCategory,
) {
    val device = snapshot.device ?: return
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WidgetArtworkFrame(
                bitmap = snapshot.artworkBitmap,
                category = category,
                sizeDp = 64,
            )
            Spacer(GlanceModifier.width(12.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = device.name,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight(),
                    )
                    snapshot.roleBadge?.let { badge ->
                        Spacer(GlanceModifier.width(6.dp))
                        WidgetRolePill(text = badge)
                    }
                }
                if (snapshot.osLine.isNotEmpty()) {
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = snapshot.osLine,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 11.sp,
                        ),
                        maxLines = 1,
                    )
                }
                snapshot.monthlyCostLine?.let { cost ->
                    Spacer(GlanceModifier.height(4.dp))
                    Box(
                        modifier = GlanceModifier
                            .cornerRadius(10.dp)
                            .background(GlanceTheme.colors.tertiaryContainer)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = cost,
                            style = TextStyle(
                                color = GlanceTheme.colors.onTertiaryContainer,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        val largeTiles = snapshot.specTiles
            .filterNot { it.iconType == DeviceMiniSpecIconType.COST }
            .take(4)
        if (largeTiles.isNotEmpty()) {
            Spacer(GlanceModifier.height(10.dp))
            WidgetBentoSpecGrid(tiles = largeTiles, showLabels = true)
        }
    }
}

@Composable
private fun WidgetArtworkFrame(
    bitmap: android.graphics.Bitmap?,
    category: DeviceCategory,
    sizeDp: Int,
    fillHeight: Boolean = false,
) {
    val frameModifier = if (fillHeight) {
        GlanceModifier
            .width(sizeDp.dp)
            .fillMaxHeight()
    } else {
        GlanceModifier.size(sizeDp.dp)
    }
    Box(
        modifier = frameModifier
            .cornerRadius(18.dp)
            .background(GlanceTheme.colors.surfaceVariant)
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier.fillMaxSize(),
            )
        } else {
            val fallbackRes = when (category) {
                DeviceCategory.TABLET -> R.drawable.ic_widget_tablet
                DeviceCategory.EARPHONES -> R.drawable.ic_widget_headphones
                DeviceCategory.SMARTWATCH -> R.drawable.ic_widget_watch
                DeviceCategory.PC -> R.drawable.ic_widget_laptop
                else -> R.drawable.ic_widget_smartphone
            }
            Image(
                provider = ImageProvider(fallbackRes),
                contentDescription = null,
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
                modifier = GlanceModifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun WidgetRolePill(text: String) {
    Box(
        modifier = GlanceModifier
            .cornerRadius(10.dp)
            .background(GlanceTheme.colors.primaryContainer)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            style = TextStyle(
                color = GlanceTheme.colors.onPrimaryContainer,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun WidgetCompactSpecPill(tile: DeviceMiniSpecTile) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(12.dp)
            .background(GlanceTheme.colors.surfaceVariant)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            provider = ImageProvider(specIconRes(tile.iconType)),
            contentDescription = null,
            colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
            modifier = GlanceModifier.size(13.dp),
        )
        Spacer(GlanceModifier.width(5.dp))
        Text(
            text = tile.value,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight(),
        )
    }
}

@Composable
private fun WidgetBentoSpecGrid(
    tiles: List<DeviceMiniSpecTile>,
    showLabels: Boolean = false,
) {
    val rows = tiles.chunked(2)
    Column(modifier = GlanceModifier.fillMaxWidth()) {
        rows.forEachIndexed { rowIndex, rowTiles ->
            if (rowIndex > 0) Spacer(GlanceModifier.height(6.dp))
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                rowTiles.forEachIndexed { colIndex, tile ->
                    if (colIndex > 0) Spacer(GlanceModifier.width(6.dp))
                    val usePrimaryTint = rowIndex == 0 && colIndex == 0
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .cornerRadius(14.dp)
                            .background(
                                if (usePrimaryTint) {
                                    GlanceTheme.colors.secondaryContainer
                                } else {
                                    GlanceTheme.colors.surfaceVariant
                                },
                            )
                            .padding(horizontal = 8.dp, vertical = if (showLabels) 7.dp else 6.dp),
                    ) {
                        val fg = if (usePrimaryTint) {
                            GlanceTheme.colors.onSecondaryContainer
                        } else {
                            GlanceTheme.colors.onSurface
                        }
                        if (showLabels) {
                            Column(modifier = GlanceModifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        provider = ImageProvider(specIconRes(tile.iconType)),
                                        contentDescription = null,
                                        colorFilter = ColorFilter.tint(
                                            if (usePrimaryTint) {
                                                GlanceTheme.colors.onSecondaryContainer
                                            } else {
                                                GlanceTheme.colors.primary
                                            },
                                        ),
                                        modifier = GlanceModifier.size(12.dp),
                                    )
                                    Spacer(GlanceModifier.width(4.dp))
                                    Text(
                                        text = tile.label,
                                        style = TextStyle(
                                            color = GlanceTheme.colors.onSurfaceVariant,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        maxLines = 1,
                                    )
                                }
                                Spacer(GlanceModifier.height(2.dp))
                                Text(
                                    text = tile.value,
                                    style = TextStyle(
                                        color = fg,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    maxLines = 1,
                                )
                            }
                        } else {
                            Row(
                                modifier = GlanceModifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Image(
                                    provider = ImageProvider(specIconRes(tile.iconType)),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(
                                        if (usePrimaryTint) {
                                            GlanceTheme.colors.onSecondaryContainer
                                        } else {
                                            GlanceTheme.colors.primary
                                        },
                                    ),
                                    modifier = GlanceModifier.size(13.dp),
                                )
                                Spacer(GlanceModifier.width(5.dp))
                                Text(
                                    text = tile.value,
                                    style = TextStyle(
                                        color = fg,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    maxLines = 1,
                                    modifier = GlanceModifier.defaultWeight(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun specIconRes(type: DeviceMiniSpecIconType): Int = when (type) {
    DeviceMiniSpecIconType.MEMORY -> R.drawable.ic_widget_memory
    DeviceMiniSpecIconType.STORAGE -> R.drawable.ic_widget_storage
    DeviceMiniSpecIconType.BATTERY -> R.drawable.ic_widget_battery
    DeviceMiniSpecIconType.CAMERA -> R.drawable.ic_widget_star
    DeviceMiniSpecIconType.SCALE -> R.drawable.ic_widget_smartphone
    DeviceMiniSpecIconType.COST -> R.drawable.ic_widget_event
    DeviceMiniSpecIconType.HEADPHONES -> R.drawable.ic_widget_headphones
    DeviceMiniSpecIconType.BLUETOOTH -> R.drawable.ic_widget_bluetooth
    DeviceMiniSpecIconType.GRAPHIC_EQ -> R.drawable.ic_widget_graphic_eq
    DeviceMiniSpecIconType.NOISE_CONTROL -> R.drawable.ic_widget_noise_control
    DeviceMiniSpecIconType.WATER_DROP -> R.drawable.ic_widget_water_drop
    DeviceMiniSpecIconType.WATCH -> R.drawable.ic_widget_watch
    DeviceMiniSpecIconType.LOCATION -> R.drawable.ic_widget_location
    DeviceMiniSpecIconType.CONTACTLESS -> R.drawable.ic_widget_contactless
    DeviceMiniSpecIconType.HEART -> R.drawable.ic_widget_heart
    DeviceMiniSpecIconType.DISPLAY -> R.drawable.ic_widget_display
    DeviceMiniSpecIconType.LAPTOP -> R.drawable.ic_widget_laptop
    DeviceMiniSpecIconType.COMPUTER -> R.drawable.ic_widget_computer
    DeviceMiniSpecIconType.USB -> R.drawable.ic_widget_usb
    DeviceMiniSpecIconType.LAN -> R.drawable.ic_widget_lan
}

class DeviceMiniSpecWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DeviceMiniSpecWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { id ->
            WidgetPreferencesStore.removeWidgetBinding(context, id)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        // GlanceAppWidgetReceiver.onAppWidgetOptionsChanged already invokes goAsync();
        // calling goAsync() a second time returns null and would crash on finish().
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val glanceId = GlanceAppWidgetManager(appContext).getGlanceIdBy(appWidgetId)
                val boundDeviceId = WidgetPreferencesStore.getSelectedDeviceId(appContext, appWidgetId)
                updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        if (boundDeviceId != null) {
                            this[DeviceMiniSpecWidget.KEY_SELECTED_DEVICE_ID] = boundDeviceId
                        }
                        this[DeviceMiniSpecWidget.KEY_REFRESH_NONCE] = System.currentTimeMillis()
                    }
                }
                DeviceMiniSpecWidget().update(appContext, glanceId)
            } catch (_: Exception) {
                // Ignore transient widget ID removal races
            }
        }
    }
}
