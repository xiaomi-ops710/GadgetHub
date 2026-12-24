package com.amiami.gadgethub.ui.components

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.amiami.gadgethub.bluetooth.BondedBluetoothDeviceInfo
import com.amiami.gadgethub.bluetooth.BondedBluetoothDeviceKind
import com.amiami.gadgethub.bluetooth.CompanionBluetoothManager
import com.amiami.gadgethub.data.DeviceCompanionLinkEntity
import com.amiami.gadgethub.notification.AppNotificationChannels
import com.amiami.gadgethub.notification.NotificationDecisionLogic
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons

/**
 * Formats the concise single-line label for the Bluetooth companion status bar across
 * all 4 Device Detail layouts (Standard / Nothing OS / ColorOS 17 / HyperOS).
 */
fun formatCompanionLinkBarLabel(
    link: DeviceCompanionLinkEntity?,
    showConnectionCount: Boolean = true,
): String {
    if (link == null) return "Bluetooth 機器を紐づける"
    val base = NotificationDecisionLogic.formatConnectionStatusPill(
        isConnected = link.isConnected,
        batteryLevel = link.batteryLevel,
        lastConnectedAt = link.lastConnectedAt,
    )
    return if (showConnectionCount && link.connectionCount > 0) {
        "$base · ${link.connectionCount}回"
    } else {
        base
    }
}

/**
 * Minimal, zero-duplication companion link status row for Device Detail layouts.
 * Shows a crisp status dot (or battery icon when connected with known battery) and clean text —
 * never stacking two Bluetooth icons side by side.
 */
@Composable
fun CompanionLinkStatusRow(
    link: DeviceCompanionLinkEntity?,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    secondaryColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    showConnectionCount: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val label = remember(link?.isConnected, link?.batteryLevel, link?.lastConnectedAt, link?.connectionCount, showConnectionCount) {
        formatCompanionLinkBarLabel(link = link, showConnectionCount = showConnectionCount)
    }
    val subName = link?.bluetoothName?.trim().orEmpty()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        if (link == null) {
            Icon(
                imageVector = AppIcons.Bluetooth,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(17.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        if (link.isConnected) accentColor else secondaryColor.copy(alpha = 0.45f),
                    ),
            )
        }
        Column(
            modifier = Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (link?.isConnected == true) FontWeight.SemiBold else FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                ),
                color = if (link?.isConnected == true) textColor else textColor.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (link != null && subName.isNotBlank()) {
                Text(
                    text = subName,
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Compact M3E status pill shown on linked earphones / smartwatches in Devices list cards,
 * Editor, and Statistics. Uses a minimal status dot (or battery icon when connected with
 * known battery) to eliminate redundant Bluetooth icons.
 */
@Composable
fun CompanionStatusPill(
    link: DeviceCompanionLinkEntity,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    contentColor: Color? = null,
    showConnectionCount: Boolean = false,
) {
    val displayText = remember(link.isConnected, link.batteryLevel, link.lastConnectedAt, link.connectionCount, showConnectionCount) {
        formatCompanionLinkBarLabel(link = link, showConnectionCount = showConnectionCount)
    }
    val resolvedBg = containerColor ?: if (link.isConnected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val resolvedFg = contentColor ?: if (link.isConnected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = CircleShape,
        color = resolvedBg,
        modifier = modifier.testTag("companion_status_pill_${link.deviceId}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (link.isConnected && link.validBatteryPercent != null) {
                Icon(
                    imageVector = AppIcons.BatteryFull,
                    contentDescription = null,
                    tint = resolvedFg,
                    modifier = Modifier.size(13.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (link.isConnected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                resolvedFg.copy(alpha = 0.55f)
                            },
                        ),
                )
            }
            Text(
                text = displayText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (link.isConnected) FontWeight.SemiBold else FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                ),
                color = resolvedFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Clean 4-block M3E Bottom Sheet for linking an Earphone / Smartwatch entry to a paired
 * Bluetooth device:
 * 1. Current Link Status Card (with unlink button)
 * 2. Context-aware Guidance Card (permission / Bluetooth OFF -> OS settings / empty paired)
 * 3. Paired Devices M3E Segmented List (device-type icons & status badges)
 * 4. 1-line Android battery API footnote
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BluetoothLinkPickerSheet(
    deviceName: String,
    currentLink: DeviceCompanionLinkEntity?,
    allCompanionLinks: Map<Long, DeviceCompanionLinkEntity> = emptyMap(),
    onLinkSelected: (macAddress: String, bluetoothName: String) -> Unit,
    onUnlink: () -> Unit,
    onDismiss: () -> Unit,
    onNotifyMessage: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val notify: (String) -> Unit = remember(context, onNotifyMessage) {
        { msg ->
            if (onNotifyMessage != null) {
                onNotifyMessage(msg)
            } else {
                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    var hasBtPermission by remember {
        mutableStateOf(CompanionBluetoothManager.hasBluetoothConnectPermission(context))
    }
    var permissionDenied by remember { mutableStateOf(false) }
    var isBtEnabled by remember {
        mutableStateOf(CompanionBluetoothManager.isBluetoothEnabled(context))
    }
    var bondedDevices by remember {
        mutableStateOf<List<BondedBluetoothDeviceInfo>>(emptyList())
    }
    var pendingAssociationDevice by remember { mutableStateOf<BondedBluetoothDeviceInfo?>(null) }

    fun refreshDevices() {
        hasBtPermission = CompanionBluetoothManager.hasBluetoothConnectPermission(context)
        isBtEnabled = CompanionBluetoothManager.isBluetoothEnabled(context)
        bondedDevices = if (hasBtPermission) {
            CompanionBluetoothManager.listBondedDevices(context)
        } else {
            emptyList()
        }
    }

    LaunchedEffect(Unit) {
        refreshDevices()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        refreshDevices()
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasBtPermission = CompanionBluetoothManager.hasBluetoothConnectPermission(context)
        permissionDenied = !granted && !hasBtPermission
        refreshDevices()
        if (!granted && !hasBtPermission) {
            notify("付近のデバイス権限が許可されていません")
        }
    }

    val cdmAssociationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { _ ->
        val chosen = pendingAssociationDevice
        pendingAssociationDevice = null
        if (chosen != null) {
            CompanionBluetoothManager.startObservingPresence(context, chosen.macAddress)
            onLinkSelected(chosen.macAddress, chosen.name)
            onDismiss()
        }
    }

    val linksByMac = remember(allCompanionLinks) {
        allCompanionLinks.values.associateBy { it.macAddress.uppercase() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("bluetooth_link_picker_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Sheet Header
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Bluetooth 機器の紐づけ",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "$deviceName とペアリング済み機器を連携します",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Block 1: Current Link Status Card
            if (currentLink != null) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bluetooth_current_link_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = currentLink.bluetoothName.ifBlank { currentLink.macAddress },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            CompanionStatusPill(
                                link = currentLink,
                                showConnectionCount = true,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                haptics.reject()
                                onUnlink()
                                onDismiss()
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("bluetooth_unlink_button"),
                        ) {
                            Text("解除", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Block 2 & 3: Context-aware Guidance Card OR Paired Devices Segmented List
            when {
                !hasBtPermission -> {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bluetooth_permission_required_card"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "付近のデバイスの権限が必要です",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "ペアリング済みのイヤホン・スマートウォッチ一覧を表示するため、Bluetooth 接続権限の許可をお願いします。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        haptics.selectionTick()
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                        } else {
                                            refreshDevices()
                                        }
                                    },
                                    modifier = Modifier.testTag("bluetooth_grant_permission_button"),
                                ) {
                                    Text("権限を許可")
                                }
                                if (permissionDenied) {
                                    TextButton(
                                        onClick = {
                                            haptics.selectionTick()
                                            AppNotificationChannels.openAppDetailsSettings(context)
                                        },
                                        modifier = Modifier.testTag("bluetooth_open_app_settings_button"),
                                    ) {
                                        Text("アプリ設定を開く")
                                    }
                                }
                            }
                        }
                    }
                }

                !isBtEnabled -> {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bluetooth_disabled_card"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Bluetooth がオフになっています",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "端末の Bluetooth をオンにしてから、もう一度一覧を更新してください。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = {
                                        haptics.selectionTick()
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                },
                                            )
                                        }.onFailure {
                                            notify("Bluetooth 設定を開けませんでした")
                                        }
                                    },
                                    modifier = Modifier.testTag("bluetooth_open_system_settings_button"),
                                ) {
                                    Text("Bluetooth 設定を開く")
                                }
                                TextButton(
                                    onClick = {
                                        haptics.selectionTick()
                                        refreshDevices()
                                    },
                                    modifier = Modifier.testTag("bluetooth_refresh_button"),
                                ) {
                                    Text("再読み込み")
                                }
                            }
                        }
                    }
                }

                bondedDevices.isEmpty() -> {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bluetooth_empty_bonded_card"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "ペアリング済みの機器がありません",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Android の Bluetooth 設定でイヤホンやスマートウォッチをペアリングすると、ここに表示されます。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FilledTonalButton(
                                onClick = {
                                    haptics.selectionTick()
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            },
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("bluetooth_empty_open_settings_button"),
                            ) {
                                Text("Bluetooth 設定を開く")
                            }
                        }
                    }
                }

                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "ペアリング済み機器（${bondedDevices.size}件）",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(
                                onClick = {
                                    haptics.selectionTick()
                                    refreshDevices()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("bluetooth_refresh_list_button"),
                            ) {
                                Text("更新", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                                .testTag("bluetooth_bonded_device_list"),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            itemsIndexed(
                                items = bondedDevices,
                                key = { _, item -> item.macAddress },
                            ) { index, info ->
                                val normalizedMac = info.macAddress.uppercase()
                                val isLinkedHere = currentLink?.macAddress.equals(info.macAddress, ignoreCase = true)
                                val otherLink = linksByMac[normalizedMac]?.takeUnless {
                                    currentLink != null && it.deviceId == currentLink.deviceId
                                }
                                val kindIcon = when (info.kind) {
                                    BondedBluetoothDeviceKind.EARPHONES -> AppIcons.Headphones
                                    BondedBluetoothDeviceKind.WATCH -> AppIcons.Watch
                                    BondedBluetoothDeviceKind.OTHER -> AppIcons.Devices
                                }
                                Surface(
                                    shape = segmentedItemShape(index = index, count = bondedDevices.size),
                                    color = if (isLinkedHere) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    onClick = {
                                        haptics.confirm()
                                        pendingAssociationDevice = info
                                        CompanionBluetoothManager.requestSystemCompanionAssociation(
                                            context = context,
                                            macAddress = info.macAddress,
                                            onIntentSenderReady = { sender ->
                                                runCatching {
                                                    cdmAssociationLauncher.launch(
                                                        IntentSenderRequest.Builder(sender).build(),
                                                    )
                                                }.onFailure {
                                                    pendingAssociationDevice = null
                                                    onLinkSelected(info.macAddress, info.name)
                                                    onDismiss()
                                                }
                                            },
                                            onFallbackDirectLink = {
                                                pendingAssociationDevice = null
                                                onLinkSelected(info.macAddress, info.name)
                                                onDismiss()
                                            },
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bluetooth_bonded_item_$index"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isLinkedHere || info.isCurrentlyConnected) {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                                    },
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = kindIcon,
                                                contentDescription = null,
                                                tint = if (isLinkedHere || info.isCurrentlyConnected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(
                                                text = info.name,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = if (isLinkedHere) FontWeight.SemiBold else FontWeight.Medium,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                if (info.isCurrentlyConnected) {
                                                    BluetoothDeviceMiniBadge(
                                                        label = "接続中",
                                                        containerColor = MaterialTheme.colorScheme.primary,
                                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                                    )
                                                }
                                                when {
                                                    isLinkedHere -> {
                                                        BluetoothDeviceMiniBadge(
                                                            label = "現在この端末に連携中",
                                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        )
                                                    }
                                                    otherLink != null -> {
                                                        BluetoothDeviceMiniBadge(
                                                            label = "他の登録端末に連携中",
                                                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                                        )
                                                    }
                                                    else -> {
                                                        Text(
                                                            text = info.macAddress,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontFeatureSettings = "tnum",
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (isLinkedHere) {
                                            Icon(
                                                imageVector = AppIcons.CheckCircle,
                                                contentDescription = "連携中",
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

            // Block 4: Concise 1-line Android battery API footnote
            Text(
                text = "※ 電池残量は Android 標準の Bluetooth 電池通知に対応する機器のみ表示されます。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("bluetooth_battery_footnote"),
            )
        }
    }
}

@Composable
private fun BluetoothDeviceMiniBadge(
    label: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}
