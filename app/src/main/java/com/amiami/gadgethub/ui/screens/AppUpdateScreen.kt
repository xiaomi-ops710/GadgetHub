package com.amiami.gadgethub.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.amiami.gadgethub.data.ApkInstallerHelper
import com.amiami.gadgethub.data.AppUpdateService
import com.amiami.gadgethub.data.UpdateChannel
import com.amiami.gadgethub.ui.AppUpdateCheckStatus
import com.amiami.gadgethub.ui.AppUpdateUiState
import com.amiami.gadgethub.ui.components.ExpressiveSectionLabel
import com.amiami.gadgethub.ui.components.ExpressiveTopBarIconButton
import com.amiami.gadgethub.ui.components.SettingHeroIllustrationBanner
import com.amiami.gadgethub.ui.components.SettingIllustrationType
import com.amiami.gadgethub.ui.components.rememberPredictiveBackModifier
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons

/**
 * Full-screen Android 16 / Pixel System Update style App Update screen.
 * Shows current version, check/download/install status with wavy M3E progress,
 * release notes, and Stable/Beta channel selector with downgrade guidance.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppUpdateScreen(
    state: AppUpdateUiState,
    selectedChannel: UpdateChannel,
    autoCheckTrigger: Long = 0L,
    onBack: () -> Unit,
    onSelectChannel: (UpdateChannel) -> Unit,
    onCheckUpdate: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallNow: () -> Unit,
    onResumePermissionCheck: () -> Unit,
    onJumpToZipBackup: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val predictiveBackModifier = rememberPredictiveBackModifier(onBack = onBack)

    // Auto-check on explicit trigger (e.g., from update notification deep-link)
    LaunchedEffect(autoCheckTrigger) {
        if (autoCheckTrigger > 0L) {
            onCheckUpdate()
        }
    }

    // Auto-resume installation when returning from Android unknown-sources settings
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (state.status == AppUpdateCheckStatus.NEEDS_INSTALL_PERMISSION) {
            onResumePermissionCheck()
        }
    }

    // Auto-launch system installer once fresh APK download finishes while screen is visible
    LaunchedEffect(state.pendingAutoInstallTrigger) {
        if (state.pendingAutoInstallTrigger > 0L &&
            state.status == AppUpdateCheckStatus.READY_TO_INSTALL
        ) {
            onInstallNow()
        }
    }

    val openReleaseInBrowser: () -> Unit = {
        val candidateUrl = state.latestRelease?.htmlUrl.orEmpty()
        val targetUrl = if (AppUpdateService.isSafeReleaseWebUrl(candidateUrl)) {
            candidateUrl
        } else {
            AppUpdateService.FALLBACK_RELEASES_WEB_URL
        }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            haptics.reject()
            onNotifyMessage("ブラウザを開けませんでした")
        }
    }

    val heroTitle = when (state.status) {
        AppUpdateCheckStatus.IDLE -> "アプリのアップデート"
        AppUpdateCheckStatus.CHECKING,
        AppUpdateCheckStatus.UPDATE_AVAILABLE,
        -> "最新バージョンを確認中…"
        AppUpdateCheckStatus.UP_TO_DATE -> "最新バージョンです"
        AppUpdateCheckStatus.DOWNLOADING -> "アップデートをダウンロード中"
        AppUpdateCheckStatus.READY_TO_INSTALL -> "インストールの準備完了"
        AppUpdateCheckStatus.NEEDS_INSTALL_PERMISSION -> "インストールの許可が必要"
        AppUpdateCheckStatus.ERROR -> "更新を確認できませんでした"
    }

    val heroSubtitle = when (state.status) {
        AppUpdateCheckStatus.IDLE ->
            "現在 ${state.currentVersionDisplay}（${selectedChannel.label}チャンネル）"
        AppUpdateCheckStatus.CHECKING,
        AppUpdateCheckStatus.UPDATE_AVAILABLE,
        -> "GitHub Releases（${selectedChannel.label}）を確認しています"
        AppUpdateCheckStatus.UP_TO_DATE ->
            "ガジェットハブ ${state.currentVersionDisplay} は最新の状態です"
        AppUpdateCheckStatus.DOWNLOADING -> {
            val targetVer = state.latestRelease?.displayVersion.orEmpty()
            if (targetVer.isNotBlank()) {
                "${state.currentVersionDisplay} → $targetVer"
            } else {
                "APK ファイルをダウンロードしています"
            }
        }
        AppUpdateCheckStatus.READY_TO_INSTALL -> {
            val targetVer = state.latestRelease?.displayVersion.orEmpty()
            if (targetVer.isNotBlank()) {
                "$targetVer のダウンロードが完了しました"
            } else {
                "今すぐインストールして更新を完了できます"
            }
        }
        AppUpdateCheckStatus.NEEDS_INSTALL_PERMISSION ->
            "この提供元からのアプリインストールを許可してください"
        AppUpdateCheckStatus.ERROR ->
            state.errorMessage ?: "ネットワーク接続を確認して再試行してください"
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .then(predictiveBackModifier)
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .testTag("app_update_screen"),
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeFlexibleTopAppBar(
                navigationIcon = {
                    ExpressiveTopBarIconButton(
                        icon = AppIcons.ArrowBack,
                        contentDescription = "戻る",
                        onClick = onBack,
                        modifier = Modifier.testTag("app_update_back_button"),
                    )
                },
                title = {
                    Text(
                        text = "アプリのアップデート",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = 36.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Hero M3E illustration banner
                item(key = "update_hero") {
                    SettingHeroIllustrationBanner(
                        type = SettingIllustrationType.APP_UPDATE,
                        title = heroTitle,
                        subtitle = heroSubtitle,
                        isActive = state.status != AppUpdateCheckStatus.ERROR,
                    )
                }

                // Primary status & action card
                item(key = "update_status_card") {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_update_status_card"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            // Version summary header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "現在のバージョン",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = state.currentVersionDisplay,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("app_update_current_version_text"),
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (state.latestRelease?.isPrerelease == true) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            modifier = Modifier.testTag("app_update_beta_badge"),
                                        ) {
                                            Text(
                                                text = "Beta",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Text(
                                            text = selectedChannel.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }

                            when (state.status) {
                                AppUpdateCheckStatus.IDLE -> {
                                    if (state.hasSilentUpdateAvailable && state.latestRelease != null) {
                                        Text(
                                            text = "新しいバージョン ${state.latestRelease.displayVersion} が公開されています。",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    } else {
                                        Text(
                                            text = "下のボタンから GitHub Releases の最新バージョンを確認できます。",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            haptics.selectionTick()
                                            onCheckUpdate()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("app_update_check_button"),
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (state.hasSilentUpdateAvailable) {
                                                "今すぐダウンロードして更新"
                                            } else {
                                                "アップデートを確認"
                                            },
                                        )
                                    }
                                }

                                AppUpdateCheckStatus.CHECKING,
                                AppUpdateCheckStatus.UPDATE_AVAILABLE,
                                -> {
                                    LinearWavyProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("app_update_loading_indicator"),
                                    )
                                    Text(
                                        text = "最新リリースを確認しています…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                AppUpdateCheckStatus.UP_TO_DATE -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = "最新バージョンです（${state.currentVersionDisplay}）",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Medium,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.testTag("app_update_up_to_date_text"),
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            haptics.selectionTick()
                                            onCheckUpdate()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("app_update_recheck_button"),
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("もう一度確認")
                                    }
                                }

                                AppUpdateCheckStatus.DOWNLOADING -> {
                                    val rawProgress = state.progressFraction
                                    val animatedProgress by animateFloatAsState(
                                        targetValue = rawProgress ?: 0f,
                                        label = "app_update_screen_progress",
                                    )
                                    if (rawProgress != null) {
                                        LinearWavyProgressIndicator(
                                            progress = { animatedProgress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("app_update_download_progress_indicator"),
                                        )
                                    } else {
                                        LinearWavyProgressIndicator(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("app_update_download_progress_indicator"),
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = AppUpdateService.formatDownloadProgressMb(
                                                downloadedBytes = state.downloadedBytes,
                                                totalBytes = state.totalBytes,
                                            ),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.testTag("app_update_download_size_text"),
                                        )
                                        state.progressPercent?.let { pct ->
                                            Text(
                                                text = "$pct%",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.testTag("app_update_download_percent_text"),
                                            )
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            haptics.selectionTick()
                                            onCancelDownload()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("app_update_cancel_download_button"),
                                    ) {
                                        Text("ダウンロードをキャンセル")
                                    }
                                }

                                AppUpdateCheckStatus.READY_TO_INSTALL -> {
                                    val release = state.latestRelease
                                    Text(
                                        text = if (release != null) {
                                            "${state.currentVersionDisplay} → ${release.displayVersion} の準備ができました。"
                                        } else {
                                            "APK の準備ができました。"
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("app_update_ready_version_text"),
                                    )
                                    Button(
                                        onClick = {
                                            haptics.confirm()
                                            onInstallNow()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("app_update_install_button"),
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.SystemUpdate,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("今すぐインストール")
                                    }
                                }

                                AppUpdateCheckStatus.NEEDS_INSTALL_PERMISSION -> {
                                    Text(
                                        text = "Android の設定で『この提供元のアプリを許可』をオンにして戻ると、自動的にインストールを開始します。",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.testTag("app_update_permission_guide_text"),
                                    )
                                    Button(
                                        onClick = {
                                            haptics.selectionTick()
                                            runCatching {
                                                context.startActivity(
                                                    ApkInstallerHelper.buildUnknownSourcesSettingsIntent(context),
                                                )
                                            }.onFailure {
                                                haptics.reject()
                                                onNotifyMessage("設定画面を開けませんでした")
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("app_update_open_permission_settings_button"),
                                    ) {
                                        Text("インストール許可の設定を開く")
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            haptics.selectionTick()
                                            onResumePermissionCheck()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp),
                                    ) {
                                        Text("許可済み・インストールを再開")
                                    }
                                }

                                AppUpdateCheckStatus.ERROR -> {
                                    Text(
                                        text = state.errorMessage ?: "ネットワークに接続できませんでした",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.testTag("app_update_error_text"),
                                    )
                                    Button(
                                        onClick = {
                                            haptics.selectionTick()
                                            onCheckUpdate()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("app_update_retry_button"),
                                    ) {
                                        Text("再試行")
                                    }
                                    TextButton(
                                        onClick = {
                                            haptics.selectionTick()
                                            openReleaseInBrowser()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("app_update_open_release_fallback_button"),
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("GitHub Releases をブラウザで開く")
                                    }
                                }
                            }
                        }
                    }
                }

                // Release notes card when release body is present
                val releaseBody = state.latestRelease?.body.orEmpty().trim()
                if (releaseBody.isNotEmpty()) {
                    item(key = "update_release_notes") {
                        Column {
                            ExpressiveSectionLabel("リリースノート")
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("app_update_release_notes_card"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    state.latestRelease?.displayVersion?.takeIf { it.isNotBlank() }?.let { ver ->
                                        Text(
                                            text = ver,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Text(
                                        text = releaseBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }

                // Channel switcher + Beta downgrade guidance
                item(key = "update_channel_section") {
                    Column {
                        ExpressiveSectionLabel("配信チャンネル")
                        SettingsUpdateChannelCard(
                            selectedChannel = selectedChannel,
                            onSelectChannel = onSelectChannel,
                            onJumpToZipBackup = onJumpToZipBackup,
                            shape = RoundedCornerShape(24.dp),
                        )
                    }
                }

                // Footer link to GitHub Releases
                item(key = "update_github_footer") {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        TextButton(
                            onClick = {
                                haptics.selectionTick()
                                openReleaseInBrowser()
                            },
                            modifier = Modifier.testTag("app_update_github_releases_link"),
                        ) {
                            Icon(
                                imageVector = AppIcons.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("GitHub Releases ページを開く")
                        }
                    }
                }
            }
        }
    }
}
