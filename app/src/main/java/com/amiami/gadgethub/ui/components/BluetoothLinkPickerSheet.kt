package com.amiami.gadgethub.ui.components

import android.Manifest
import android.os.Build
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
import com.amiami.gadgethub.bluetooth.BondedBluetoothDeviceInfo
import com.amiami.gadgethub.bluetooth.CompanionBluetoothManager
import com.amiami.gadgethub.data.DeviceCompanionLinkEntity
import com.amiami.gadgethub.notification.AppNotificationChannels
import com.amiami.gadgethub.notification.NotificationDecisionLogic
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons

/**
 * Compact M3E status pill shown ONLY on linked earphones / smartwatches across
 * Detail (all 4 styles), Devices list cards, and Statistics.
 * Never shows `--%` when battery is unknown.
 */
@Composable
fun CompanionStatusPill(
    link: DeviceCompanionLinkEntity,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    contentColor: Color? = null,
    showConnectionCount: Boolean = false,
) {
    val label = remember(link.isConnected, link.batteryLevel, link.lastConnectedAt) {
        NotificationDecisionLogic.formatConnectionStatusPill(
            isConnected = link.isConnected,
            batteryLevel = link.batteryLevel,
            lastConnectedAt = link.lastConnectedAt,
        )
    }
    val displayText = if (showConnectionCount && link.connectionCount > 0) {
        "$label · ${link.connectionCount}回"
    } else {
        label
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
            Icon(
                imageVector = if (link.isConnected && link.validBatteryPercent != null) {
                    AppIcons.BatteryFull
                } else {
                    AppIcons.Bluetooth
                },
                contentDescription = null,
                tint = resolvedFg,
                modifier = Modifier.size(13.dp),
            )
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
 * M3E Bottom Sheet for linking / unlinking a paired Bluetooth earphone or smartwatch
 * to a GadgetHub device entry. Requests `BLUETOOTH_CONNECT` (API 31+) lazily only when needed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BluetoothLinkPickerSheet(
    deviceName: String,
    currentLink: DeviceCompanionLinkEntity?,
    onLinkSelected: (macAddress: String, bluetoothName: String) -> Unit,
    onUnlink: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var hasBtPermission by remember {
        mutableStateOf(CompanionBluetoothManager.hasBluetoothConnectPermission(context))
    }
    var bluetoothEnabled by remember {
        mutableStateOf(CompanionBluetoothManager.isBluetoothEnabled(context))
    }
    var bondedDevices by remember { mutableStateOf<List<BondedBluetoothDeviceInfo>>(emptyList()) }
    var pendingAssocTarget by remember { mutableStateOf<BondedBluetoothDeviceInfo?>(null) }

    fun reloadBondedDevices() {
        hasBtPermission = CompanionBluetoothManager.hasBluetoothConnectPermission(context)
        bluetoothEnabled = CompanionBluetoothManager.isBluetoothEnabled(context)
        bondedDevices = if (hasBtPermission) {
            CompanionBluetoothManager.listBondedDevices(context)
        } else {
            emptyList()
        }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasBtPermission = granted || CompanionBluetoothManager.hasBluetoothConnectPermission(context)
        reloadBondedDevices()
    }

    val companionAssociationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { _ ->
        val chosen = pendingAssocTarget
        pendingAssocTarget = null
        if (chosen != null) {
            CompanionBluetoothManager.startObservingPresence(context, chosen.macAddress)
            onLinkSelected(chosen.macAddress, chosen.name)
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasBtPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            reloadBondedDevices()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("bluetooth_link_picker_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.Bluetooth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bluetooth 機器を紐づける",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "「$deviceName」の接続ログと電池残量（対応機器のみ）を端末内に記録します",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (currentLink != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "現在の紐づけ：${currentLink.bluetoothName.ifBlank { currentLink.macAddress }}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            CompanionStatusPill(
                                link = currentLink,
                                showConnectionCount = true,
                            )
                        }
                        TextButton(
                            onClick = {
                                haptics.reject()
                                onUnlink()
                                onDismiss()
                            },
                            modifier = Modifier.testTag("bluetooth_unlink_button"),
                        ) {
                            Text("解除")
                        }
                    }
                }
            }

            when {
                !hasBtPermission -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "ペアリング済みの Bluetooth 機器一覧を取得するには「付近のデバイス」権限が必要です。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Button(
                                        onClick = {
                                            haptics.selectionTick()
                                            btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                        },
                                        modifier = Modifier.testTag("bluetooth_request_permission_button"),
                                    ) {
                                        Text("権限を許可")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptics.selectionTick()
                                        AppNotificationChannels.openAppDetailsSettings(context)
                                    },
                                ) {
                                    Text("アプリ設定")
                                }
                            }
                        }
                    }
                }

                !bluetoothEnabled -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Bluetooth がオフになっています。端末の Bluetooth をオンにしてから再読み込みしてください。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FilledTonalButton(
                                onClick = {
                                    haptics.selectionTick()
                                    reloadBondedDevices()
                                },
                            ) {
                                Icon(
                                    imageVector = AppIcons.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("再読み込み")
                            }
                        }
                    }
                }

                bondedDevices.isEmpty() -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "ペアリング済みの Bluetooth 機器が見つかりませんでした。先に Android の Bluetooth 設定でイヤホンやスマートウォッチをペアリングしてください。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FilledTonalButton(
                                onClick = {
                                    haptics.selectionTick()
                                    reloadBondedDevices()
                                },
                            ) {
                                Icon(
                                    imageVector = AppIcons.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("再読み込み")
                            }
                        }
                    }
                }

                else -> {
                    Text(
                        text = "ペアリング済み機器から選択",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        itemsIndexed(
                            items = bondedDevices,
                            key = { _, item -> item.macAddress },
                        ) { index, item ->
                            val isLinked = currentLink?.normalizedMac == item.macAddress
                            Surface(
                                shape = segmentedItemShape(index = index, count = bondedDevices.size),
                                color = if (isLinked) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                onClick = {
                                    haptics.confirm()
                                    pendingAssocTarget = item
                                    CompanionBluetoothManager.requestSystemCompanionAssociation(
                                        context = context,
                                        macAddress = item.macAddress,
                                        onIntentSenderReady = { sender ->
                                            runCatching {
                                                companionAssociationLauncher.launch(
                                                    IntentSenderRequest.Builder(sender).build(),
                                                )
                                            }.onFailure {
                                                pendingAssocTarget = null
                                                onLinkSelected(item.macAddress, item.name)
                                                onDismiss()
                                            }
                                        },
                                        onFallbackDirectLink = {
                                            pendingAssocTarget = null
                                            onLinkSelected(item.macAddress, item.name)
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
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isLinked) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (isLinked) AppIcons.Check else AppIcons.Bluetooth,
                                            contentDescription = null,
                                            tint = if (isLinked) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (isLinked) "紐づけ済み" else "タップして紐づける",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = "※ Bluetooth 紐づけ情報は端末内のみに保存され、バックアップには含まれません。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text("閉じる")
                }
            }
        }
    }
}
