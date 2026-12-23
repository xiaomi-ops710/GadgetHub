package com.amiami.gadgethub.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.amiami.gadgethub.data.ApkInstallerHelper
import com.amiami.gadgethub.data.AppUpdateService
import com.amiami.gadgethub.ui.AppUpdateCheckStatus
import com.amiami.gadgethub.ui.AppUpdateUiState
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppUpdateBottomSheet(
    state: AppUpdateUiState,
    onRetryCheck: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallNow: () -> Unit,
    onResumePermissionCheck: () -> Unit,
    onDismiss: () -> Unit,
    onNotifyMessage: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val haptics = rememberAppHaptics()

    // Auto-resume installation when returning from Android's unknown-sources settings screen
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (state.status == AppUpdateCheckStatus.NEEDS_INSTALL_PERMISSION) {
            onResumePermissionCheck()
        }
    }

    // Automatically launch install flow once a fresh download completes while sheet is visible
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("app_update_bottom_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Sheet header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "アプリの更新",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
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
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = state.currentVersionDisplay,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            when (state.status) {
                AppUpdateCheckStatus.IDLE,
                AppUpdateCheckStatus.CHECKING,
                AppUpdateCheckStatus.UPDATE_AVAILABLE,
                -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CircularWavyProgressIndicator(
                            modifier = Modifier
                                .size(64.dp)
                                .testTag("app_update_loading_indicator"),
                        )
                        Text(
                            text = "最新バージョンを確認しています...",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "現在のバージョン: ${state.currentVersionDisplay}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                AppUpdateCheckStatus.UP_TO_DATE -> {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = AppIcons.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                            }
                            Text(
                                text = "最新バージョンです（${state.currentVersionDisplay}）",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("app_update_up_to_date_text"),
                            )
                            Text(
                                text = "GitHub Releases に新しいバージョンはありません。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = {
                                haptics.selectionTick()
                                onRetryCheck()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("app_update_recheck_button"),
                        ) {
                            Text("再確認")
                        }
                        Button(
                            onClick = {
                                haptics.selectionTick()
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("閉じる")
                        }
                    }
                }

                AppUpdateCheckStatus.DOWNLOADING -> {
                    val release = state.latestRelease
                    val rawProgress = state.progressFraction
                    val animatedProgress by animateFloatAsState(
                        targetValue = rawProgress ?: 0f,
                        label = "apk_download_progress",
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (release != null) {
                            Text(
                                text = "${state.currentVersionDisplay}  →  ${release.displayVersion} をダウンロード中",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 4.dp),
                        ) {
                            if (rawProgress != null) {
                                CircularWavyProgressIndicator(
                                    progress = { animatedProgress },
                                    modifier = Modifier
                                        .size(80.dp)
                                        .testTag("app_update_download_progress_indicator"),
                                )
                                Text(
                                    text = "${state.progressPercent ?: 0}%",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("app_update_download_percent_text"),
                                )
                            } else {
                                CircularWavyProgressIndicator(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .testTag("app_update_download_progress_indicator"),
                                )
                            }
                        }

                        Text(
                            text = AppUpdateService.formatDownloadProgressMb(
                                downloadedBytes = state.downloadedBytes,
                                totalBytes = state.totalBytes,
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("app_update_download_size_text"),
                        )

                        release?.apkAsset?.name?.takeIf { it.isNotBlank() }?.let { assetName ->
                            Text(
                                text = assetName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (!release?.body.isNullOrBlank()) {
                        ReleaseNotesCard(body = release!!.body)
                    }

                    OutlinedButton(
                        onClick = {
                            haptics.selectionTick()
                            onCancelDownload()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_update_cancel_download_button"),
                    ) {
                        Text("キャンセル")
                    }
                }

                AppUpdateCheckStatus.READY_TO_INSTALL -> {
                    val release = state.latestRelease
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "ダウンロード完了",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = if (release != null) {
                                    "${state.currentVersionDisplay}  →  ${release.displayVersion}"
                                } else {
                                    "インストールの準備ができました"
                                },
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("app_update_ready_version_text"),
                            )
                            Text(
                                text = "システムインストーラーが開かない場合や途中でキャンセルした場合は、下の「インストール」から再開できます。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (!release?.body.isNullOrBlank()) {
                        ReleaseNotesCard(body = release!!.body)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                haptics.confirm()
                                onInstallNow()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("app_update_install_button"),
                        ) {
                            Text("インストール")
                        }
                        TextButton(
                            onClick = {
                                haptics.selectionTick()
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("閉じる")
                        }
                    }
                }

                AppUpdateCheckStatus.NEEDS_INSTALL_PERMISSION -> {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "インストールの許可が必要です",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "アプリを更新するには、Androidの設定で『この提供元のアプリを許可』をオンにしてください。許可してこの画面へ戻ると自動でインストールを開始します。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("app_update_permission_guide_text"),
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                .testTag("app_update_open_permission_settings_button"),
                        ) {
                            Text("設定を開く")
                        }
                        FilledTonalButton(
                            onClick = {
                                haptics.selectionTick()
                                onResumePermissionCheck()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("許可済み・インストールを再開")
                        }
                        TextButton(
                            onClick = {
                                haptics.selectionTick()
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("閉じる")
                        }
                    }
                }

                AppUpdateCheckStatus.ERROR -> {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "更新を完了できませんでした",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = state.errorMessage ?: "ネットワークに接続できませんでした",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("app_update_error_text"),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                haptics.selectionTick()
                                onRetryCheck()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("app_update_retry_button"),
                        ) {
                            Text("再試行")
                        }
                        FilledTonalButton(
                            onClick = {
                                haptics.selectionTick()
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("閉じる")
                        }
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
                        Text("リリースページをブラウザで開く")
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun ReleaseNotesCard(body: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 200.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "リリースノート",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
