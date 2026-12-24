package com.amiami.gadgethub.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.amiami.gadgethub.BuildConfig
import com.amiami.gadgethub.data.AppSettings
import com.amiami.gadgethub.data.AppVersionComparator
import com.amiami.gadgethub.data.UpdateChannel
import com.amiami.gadgethub.data.UpdateChannelPolicy
import com.amiami.gadgethub.notification.AppNotificationChannels
import com.amiami.gadgethub.ui.components.ExpressiveConnectedButtonGroup
import com.amiami.gadgethub.ui.components.ExpressiveSectionLabel
import com.amiami.gadgethub.ui.components.ExpressiveSettingsRow
import com.amiami.gadgethub.ui.components.ExpressiveSwitch
import com.amiami.gadgethub.ui.components.SettingHeroIllustrationBanner
import com.amiami.gadgethub.ui.components.SettingIllustrationType
import com.amiami.gadgethub.ui.components.segmentedItemShape
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons

private enum class PendingNotificationToggle {
    APP_UPDATES,
    RETURN_REMINDERS,
    DEVICE_CONNECTION,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsNotificationsSection(
    settings: AppSettings,
    onToggleNotificationsMaster: (Boolean) -> Unit = {},
    onToggleNotifyAppUpdates: (Boolean) -> Unit,
    onToggleNotifyReturnReminders: (Boolean) -> Unit,
    onToggleNotifyDeviceConnection: (Boolean) -> Unit,
    onToggleNotifyLowBatteryAlert: (Boolean) -> Unit,
    onNotifyMessage: (String) -> Unit,
    showHeroBanner: Boolean = true,
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val motion = MaterialTheme.motionScheme

    var hasNotifPermission by remember {
        mutableStateOf(AppNotificationChannels.hasNotificationPermission(context))
    }
    var permissionDeniedExplicitly by remember { mutableStateOf(false) }
    var pendingToggle by remember { mutableStateOf<PendingNotificationToggle?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasNotifPermission = AppNotificationChannels.hasNotificationPermission(context)
        if (hasNotifPermission) {
            permissionDeniedExplicitly = false
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotifPermission = AppNotificationChannels.hasNotificationPermission(context)
        val target = pendingToggle
        pendingToggle = null
        if (granted) {
            permissionDeniedExplicitly = false
            AppNotificationChannels.ensureChannels(context)
            when (target) {
                PendingNotificationToggle.APP_UPDATES -> onToggleNotifyAppUpdates(true)
                PendingNotificationToggle.RETURN_REMINDERS -> onToggleNotifyReturnReminders(true)
                PendingNotificationToggle.DEVICE_CONNECTION -> onToggleNotifyDeviceConnection(true)
                null -> Unit
            }
        } else {
            permissionDeniedExplicitly = true
            onNotifyMessage("通知の権限がオフのため、システム設定から許可してください")
        }
    }

    fun requestEnableToggle(
        target: PendingNotificationToggle,
        enableAction: () -> Unit,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !AppNotificationChannels.hasRuntimePostNotificationsPermission(context)
        ) {
            pendingToggle = target
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        AppNotificationChannels.ensureChannels(context)
        hasNotifPermission = AppNotificationChannels.hasNotificationPermission(context)
        if (!hasNotifPermission) {
            permissionDeniedExplicitly = true
            onNotifyMessage("端末の通知設定がオフになっています")
            return
        }
        enableAction()
    }

    val masterEnabled = settings.notificationsMasterEnabled
    val anyNotificationEnabled = settings.effectiveNotifyAppUpdates ||
        settings.effectiveNotifyReturnReminders ||
        settings.effectiveNotifyDeviceConnection
    val showDeniedBanner = masterEnabled && (permissionDeniedExplicitly || (anyNotificationEnabled && !hasNotifPermission))
    val rowCount = if (settings.notifyDeviceConnection) 4 else 3
    val subRowAlpha = if (masterEnabled) 1f else 0.48f

    Column(
        modifier = Modifier.testTag("settings_notifications_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showHeroBanner) {
            SettingHeroIllustrationBanner(
                type = SettingIllustrationType.NOTIFICATIONS,
                title = if (masterEnabled) "通知をカスタマイズ" else "すべての通知がオフです",
                subtitle = if (masterEnabled) {
                    "更新・返却期限・ワイヤレス機器の接続と電池残量をお知らせします"
                } else {
                    "下のスイッチをオンにすると各通知設定が再び有効になります"
                },
                isActive = masterEnabled,
            )
        }

        // Android 16 / Pixel Settings prominent master switch pill
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = if (masterEnabled) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .clickable {
                    val next = !masterEnabled
                    haptics.toggle(next)
                    onToggleNotificationsMaster(next)
                }
                .testTag("settings_notifications_master_row"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "通知を受け取る",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (masterEnabled) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    Text(
                        text = if (masterEnabled) {
                            "アプリ内の通知機能を有効にしています"
                        } else {
                            "すべての通知を一括で一時停止中（個別設定は保持）"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (masterEnabled) {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.84f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                ExpressiveSwitch(
                    checked = masterEnabled,
                    onCheckedChange = onToggleNotificationsMaster,
                    modifier = Modifier.testTag("settings_notifications_master_switch"),
                )
            }
        }

        Column {
            ExpressiveSectionLabel("個別の通知")
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.alpha(subRowAlpha),
            ) {
                ExpressiveSettingsRow(
                    title = "アプリ更新通知",
                    subtitle = "更新チャンネル（${settings.updateChannel.label}）の新着を自動チェック",
                    leadingIcon = AppIcons.SystemUpdate,
                    iconContainerColor = if (settings.effectiveNotifyAppUpdates) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    iconTint = if (settings.effectiveNotifyAppUpdates) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    shape = segmentedItemShape(index = 0, count = rowCount),
                    onClick = if (masterEnabled) {
                        {
                            val next = !settings.notifyAppUpdates
                            haptics.toggle(next)
                            if (next) {
                                requestEnableToggle(PendingNotificationToggle.APP_UPDATES) {
                                    onToggleNotifyAppUpdates(true)
                                }
                            } else {
                                onToggleNotifyAppUpdates(false)
                            }
                        }
                    } else {
                        null
                    },
                    trailing = {
                        ExpressiveSwitch(
                            checked = settings.notifyAppUpdates,
                            enabled = masterEnabled,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    requestEnableToggle(PendingNotificationToggle.APP_UPDATES) {
                                        onToggleNotifyAppUpdates(true)
                                    }
                                } else {
                                    onToggleNotifyAppUpdates(false)
                                }
                            },
                            modifier = Modifier.testTag("settings_notify_app_updates_switch"),
                        )
                    },
                    modifier = Modifier.testTag("settings_notify_app_updates_row"),
                )

                ExpressiveSettingsRow(
                    title = "返却予定日リマインダー",
                    subtitle = "30日前・7日前・前日にお知らせ",
                    leadingIcon = AppIcons.Today,
                    iconContainerColor = if (settings.effectiveNotifyReturnReminders) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    iconTint = if (settings.effectiveNotifyReturnReminders) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    shape = segmentedItemShape(index = 1, count = rowCount),
                    onClick = if (masterEnabled) {
                        {
                            val next = !settings.notifyReturnReminders
                            haptics.toggle(next)
                            if (next) {
                                requestEnableToggle(PendingNotificationToggle.RETURN_REMINDERS) {
                                    onToggleNotifyReturnReminders(true)
                                }
                            } else {
                                onToggleNotifyReturnReminders(false)
                            }
                        }
                    } else {
                        null
                    },
                    trailing = {
                        ExpressiveSwitch(
                            checked = settings.notifyReturnReminders,
                            enabled = masterEnabled,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    requestEnableToggle(PendingNotificationToggle.RETURN_REMINDERS) {
                                        onToggleNotifyReturnReminders(true)
                                    }
                                } else {
                                    onToggleNotifyReturnReminders(false)
                                }
                            },
                            modifier = Modifier.testTag("settings_notify_return_reminders_switch"),
                        )
                    },
                    modifier = Modifier.testTag("settings_notify_return_reminders_row"),
                )

                ExpressiveSettingsRow(
                    title = "イヤホン・ウォッチ接続＆電池残量通知",
                    subtitle = "紐づけ済み機器の接続状態と全体の電池残量を控えめに表示",
                    leadingIcon = AppIcons.Bluetooth,
                    iconContainerColor = if (settings.effectiveNotifyDeviceConnection) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    iconTint = if (settings.effectiveNotifyDeviceConnection) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    shape = segmentedItemShape(index = 2, count = rowCount),
                    onClick = if (masterEnabled) {
                        {
                            val next = !settings.notifyDeviceConnection
                            haptics.toggle(next)
                            if (next) {
                                requestEnableToggle(PendingNotificationToggle.DEVICE_CONNECTION) {
                                    onToggleNotifyDeviceConnection(true)
                                }
                            } else {
                                onToggleNotifyDeviceConnection(false)
                            }
                        }
                    } else {
                        null
                    },
                    trailing = {
                        ExpressiveSwitch(
                            checked = settings.notifyDeviceConnection,
                            enabled = masterEnabled,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    requestEnableToggle(PendingNotificationToggle.DEVICE_CONNECTION) {
                                        onToggleNotifyDeviceConnection(true)
                                    }
                                } else {
                                    onToggleNotifyDeviceConnection(false)
                                }
                            },
                            modifier = Modifier.testTag("settings_notify_device_connection_switch"),
                        )
                    },
                    modifier = Modifier.testTag("settings_notify_device_connection_row"),
                )

                AnimatedVisibility(
                    visible = settings.notifyDeviceConnection,
                    enter = expandVertically(motion.defaultSpatialSpec()) +
                        fadeIn(motion.defaultEffectsSpec()),
                    exit = shrinkVertically(motion.fastSpatialSpec()) +
                        fadeOut(motion.fastEffectsSpec()),
                ) {
                    ExpressiveSettingsRow(
                        title = "電池残量 20% 以下でお知らせ",
                        subtitle = "1回の充電サイクルにつき1回だけ通知（対応機器のみ）",
                        leadingIcon = AppIcons.BatteryFull,
                        iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = segmentedItemShape(index = 3, count = 4),
                        onClick = if (masterEnabled) {
                            {
                                val next = !settings.notifyLowBatteryAlert
                                haptics.toggle(next)
                                onToggleNotifyLowBatteryAlert(next)
                            }
                        } else {
                            null
                        },
                        trailing = {
                            ExpressiveSwitch(
                                checked = settings.notifyLowBatteryAlert,
                                enabled = masterEnabled,
                                onCheckedChange = onToggleNotifyLowBatteryAlert,
                                modifier = Modifier.testTag("settings_notify_low_battery_switch"),
                            )
                        },
                        modifier = Modifier.testTag("settings_notify_low_battery_row"),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showDeniedBanner,
            enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .testTag("settings_notification_permission_banner"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = AppIcons.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "端末の通知がオフのため通知が届きません。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            haptics.selectionTick()
                            AppNotificationChannels.openAppNotificationSettings(context)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("settings_open_notification_system_settings"),
                    ) {
                        Text(
                            text = "システム設定を開く",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }
        }

        // Subtle Xiaomi HyperOS / OPPO ColorOS battery-saver notice + App Info shortcut
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 2.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "通知が遅れる・届かない場合は、端末設定でバッテリー制限を緩和してください",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = {
                    haptics.selectionTick()
                    AppNotificationChannels.openAppDetailsSettings(context)
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.testTag("settings_open_battery_app_details"),
            ) {
                Text(
                    text = "端末設定",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsUpdateChannelCard(
    selectedChannel: UpdateChannel,
    onSelectChannel: (UpdateChannel) -> Unit,
    onJumpToZipBackup: () -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberAppHaptics()
    val motion = MaterialTheme.motionScheme
    val currentVersionDisplay = remember {
        AppVersionComparator.formatDisplayVersion(BuildConfig.VERSION_NAME)
    }
    val isRunningBeta = remember {
        UpdateChannelPolicy.isRunningBetaVersion(BuildConfig.VERSION_NAME)
    }
    val showDowngradeGuidance = remember(selectedChannel) {
        UpdateChannelPolicy.shouldShowBetaDowngradeGuidance(
            currentVersionName = BuildConfig.VERSION_NAME,
            selectedChannel = selectedChannel,
        )
    }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_update_channel_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (selectedChannel == UpdateChannel.BETA) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.Tune,
                        contentDescription = null,
                        tint = if (selectedChannel == UpdateChannel.BETA) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "更新チャンネル",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Medium,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (isRunningBeta) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.testTag("settings_running_beta_badge"),
                            ) {
                                Text(
                                    text = "Beta",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    if (isRunningBeta) {
                        Text(
                            text = "現在ベータ版（$currentVersionDisplay）を使用中",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            ExpressiveConnectedButtonGroup(
                options = UpdateChannel.entries,
                selectedOption = selectedChannel,
                labelProvider = { it.label },
                onSelect = { chosen ->
                    if (chosen != selectedChannel) {
                        haptics.selectionTick()
                        onSelectChannel(chosen)
                    }
                },
                optionTestTag = { "settings_update_channel_${it.name.lowercase()}" },
                modifier = Modifier.testTag("settings_update_channel_group"),
            )

            AnimatedVisibility(
                visible = selectedChannel == UpdateChannel.BETA,
                enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
            ) {
                Text(
                    text = "テスト版（Pre-release）を受け取ります。更新前は ZIP バックアップの保存をおすすめします。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("settings_beta_channel_hint"),
                )
            }

            AnimatedVisibility(
                visible = showDowngradeGuidance,
                enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_beta_downgrade_guidance_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = AppIcons.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "正式版への復帰について",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        Text(
                            text = "Androidの仕様上、ベータ版から古い正式版へそのまま上書きダウングレードはできません。「正式版」のままにしておけば今後のベータ更新は受け取らず、次の正式版（例：v2.2）が公開された際にそのまま正式版へ合流できます。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = "今すぐ正式版へ戻したい場合は、先に「まるごとバックアップ（ZIP）」を保存したうえでアプリを削除し、正式版APKをインストールして復元してください。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(
                                onClick = {
                                    haptics.selectionTick()
                                    onJumpToZipBackup()
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("settings_beta_downgrade_zip_action"),
                            ) {
                                Icon(
                                    imageVector = AppIcons.FolderZip,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "まるごとバックアップ（ZIP）を保存",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
