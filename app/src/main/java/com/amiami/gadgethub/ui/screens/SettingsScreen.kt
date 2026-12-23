package com.amiami.gadgethub.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.amiami.gadgethub.BuildConfig
import com.amiami.gadgethub.data.AccentColorPreset
import com.amiami.gadgethub.data.AppSettings
import com.amiami.gadgethub.data.AppThemeMode
import com.amiami.gadgethub.data.AppVersionComparator
import com.amiami.gadgethub.data.BackupArchiveFormat
import com.amiami.gadgethub.data.BackupRestoreMode
import com.amiami.gadgethub.data.DarkBackgroundStyle
import com.amiami.gadgethub.data.DeviceDetailStyle
import com.amiami.gadgethub.data.GadgetBackupManager
import com.amiami.gadgethub.data.GadgetBackupPayload
import com.amiami.gadgethub.data.GadgetZipBackupManager
import com.amiami.gadgethub.data.GeminiConnectionTestResult
import com.amiami.gadgethub.data.GeminiModelOption
import com.amiami.gadgethub.data.InspectedBackupBundle
import com.amiami.gadgethub.tile.GadgetQuickTileType
import com.amiami.gadgethub.tile.QuickSettingsTileAdder
import com.amiami.gadgethub.ui.AppUpdateCheckStatus
import com.amiami.gadgethub.ui.AppUpdateUiState
import com.amiami.gadgethub.ui.components.AppUpdateBottomSheet
import com.amiami.gadgethub.ui.components.DeviceDetailStyleMiniPreview
import com.amiami.gadgethub.ui.components.DeviceDetailStylePickerSheet
import com.amiami.gadgethub.ui.components.ExpressiveConnectedButtonGroup
import com.amiami.gadgethub.ui.components.ExpressiveSectionLabel
import com.amiami.gadgethub.ui.components.ExpressiveSettingsRow
import com.amiami.gadgethub.ui.components.ExpressiveSwitch
import com.amiami.gadgethub.ui.components.ExpressiveTopBarIconButton
import com.amiami.gadgethub.ui.components.rememberPredictiveBackModifier
import com.amiami.gadgethub.ui.components.M3EThemePreviewIllustration
import com.amiami.gadgethub.ui.components.expressivePressScale
import com.amiami.gadgethub.ui.components.segmentedItemShape
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.theme.LocalIsDarkTheme
import com.amiami.gadgethub.ui.theme.accentPaletteFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream

private enum class ColorSourceTab(val label: String) {
    WALLPAPER("壁紙カラー"),
    BASIC("基本カラー"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    hasGeminiApiKey: Boolean,
    availableGeminiModels: List<GeminiModelOption>,
    isLoadingGeminiModels: Boolean,
    geminiConnectionTest: GeminiConnectionTestResult?,
    isTestingGeminiConnection: Boolean,
    isRefreshingNews: Boolean,
    onBack: () -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectAccentPreset: (AccentColorPreset) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectDarkBackgroundStyle: (DarkBackgroundStyle) -> Unit,
    onSelectDeviceDetailStyle: (DeviceDetailStyle) -> Unit = {},
    onToggleHaptics: (Boolean) -> Unit,
    onToggleExpressiveMotion: (Boolean) -> Unit,
    onToggleAiEnabled: (Boolean) -> Unit,
    onToggleNeuralGlow: (Boolean) -> Unit,
    onSaveGeminiApiKey: (String) -> Unit,
    onClearGeminiApiKey: () -> Unit,
    onSetGeminiModelId: (String) -> Unit,
    onToggleAiAutoFallbackPersist: (Boolean) -> Unit = {},
    onToggleGeminiGrounding: (Boolean) -> Unit,
    onFetchGeminiModels: () -> Unit,
    onTestGeminiConnection: () -> Unit,
    onToggleRssFeed: (String, Boolean) -> Unit,
    onAddRssFeed: (String, String, String) -> Unit,
    onUpdateRssFeed: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onRemoveRssFeed: (String) -> Unit,
    onMoveRssFeed: (String, Boolean) -> Unit = { _, _ -> },
    onResetDefaultRssFeeds: () -> Unit = {},
    onRefreshNews: () -> Unit,
    onClearNewsImageCache: () -> Unit,
    onAddNewsNgWord: (String) -> Unit = {},
    onRemoveNewsNgWord: (String) -> Unit = {},
    onToggleShowReturnCountdown: (Boolean) -> Unit = {},
    onOpenReturnDateEditor: () -> Unit,
    onOpenAbout: () -> Unit = {},
    appUpdateState: AppUpdateUiState = AppUpdateUiState(),
    onToggleReceiveBetaUpdates: (Boolean) -> Unit = {},
    onCheckAppUpdate: () -> Unit = {},
    onRetryAppUpdate: () -> Unit = onCheckAppUpdate,
    onCancelAppUpdateDownload: () -> Unit = {},
    onInstallDownloadedApk: () -> Unit = {},
    onResumeInstallPermission: () -> Unit = {},
    onResetAppearance: () -> Unit,
    onBuildBackupJson: suspend () -> String = { "" },
    onExportFullBackupZip: suspend (OutputStream) -> Result<Int> = { Result.success(0) },
    onRestoreBackup: (GadgetBackupPayload, BackupRestoreMode, (Result<String>) -> Unit) -> Unit = { _, _, _ -> },
    onRestoreBackupBundle: (InspectedBackupBundle, BackupRestoreMode, (Result<String>) -> Unit) -> Unit = { bundle, mode, done ->
        onRestoreBackup(bundle.payload, mode) { res ->
            bundle.cleanupStaging()
            done(res)
        }
    },
    onNotifyMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val predictiveBackModifier = rememberPredictiveBackModifier(onBack = onBack)

    val haptics = rememberAppHaptics()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val effectiveDynamic = settings.dynamicColorEnabled && supportsDynamicColor
    val selectedColorTab = if (effectiveDynamic) ColorSourceTab.WALLPAPER else ColorSourceTab.BASIC
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var isBackupBusy by remember { mutableStateOf(false) }
    var backupBusyLabel by remember { mutableStateOf("バックアップを処理しています…") }
    var pendingRestoreBundle by remember { mutableStateOf<InspectedBackupBundle?>(null) }
    var backupErrorMessage by remember { mutableStateOf<String?>(null) }
    var showDetailStylePicker by remember { mutableStateOf(false) }
    var showAppUpdateSheet by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (!showAppUpdateSheet && appUpdateState.status == AppUpdateCheckStatus.NEEDS_INSTALL_PERMISSION) {
            onResumeInstallPermission()
        }
    }

    val exportZipBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isBackupBusy = true
        backupBusyLabel = "まるごとZIPバックアップを作成しています…"
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        onExportFullBackupZip(stream).getOrThrow()
                    } ?: error("保存先ファイルを開けませんでした")
                }
            }
            isBackupBusy = false
            result.onSuccess { imgCount ->
                haptics.confirm()
                val msg = if (imgCount > 0) {
                    "まるごとZIPバックアップを保存しました（画像 ${imgCount}枚含む）"
                } else {
                    "まるごとZIPバックアップを保存しました"
                }
                onNotifyMessage(msg)
            }.onFailure { err ->
                haptics.reject()
                backupErrorMessage = "ZIPバックアップの作成に失敗しました。\n${err.message.orEmpty()}"
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isBackupBusy = true
        backupBusyLabel = "軽量JSONバックアップを作成しています…"
        scope.launch {
            val result = runCatching {
                val json = onBuildBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("保存先ファイルを開けませんでした")
                }
            }
            isBackupBusy = false
            result.onSuccess {
                haptics.confirm()
                onNotifyMessage("軽量JSONバックアップを書き出しました")
            }.onFailure { err ->
                haptics.reject()
                backupErrorMessage = "バックアップの書き出しに失敗しました。\n${err.message.orEmpty()}"
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isBackupBusy = true
        backupBusyLabel = "バックアップファイルを検証しています…"
        scope.launch {
            val inspectedResult = GadgetZipBackupManager.inspectBackupUri(context, uri)
            isBackupBusy = false
            inspectedResult.onSuccess { bundle ->
                haptics.selectionTick()
                pendingRestoreBundle?.cleanupStaging()
                pendingRestoreBundle = bundle
            }.onFailure { err ->
                haptics.reject()
                backupErrorMessage = err.message ?: "バックアップファイルを読み込めませんでした。"
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .then(predictiveBackModifier)
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .testTag("settings_screen"),
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeFlexibleTopAppBar(
                navigationIcon = {
                    ExpressiveTopBarIconButton(
                        icon = AppIcons.ArrowBack,
                        contentDescription = "戻る",
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button"),
                    )
                },
                title = {
                    Text(
                        text = "設定",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    ExpressiveTopBarIconButton(
                        icon = AppIcons.RestartAlt,
                        contentDescription = "外観をリセット",
                        onClick = {
                            haptics.reject()
                            onResetAppearance()
                        },
                        triggerHaptic = false,
                        modifier = Modifier.testTag("settings_reset_action"),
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
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // 1. テーマ (M3E Theme Preview Illustration + 壁紙カラー / 基本カラー + パレット)
                item(key = "wallpaper_style_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        M3EThemePreviewIllustration(
                            isDark = isDark,
                            accentLabel = if (effectiveDynamic) {
                                "壁紙カラー"
                            } else {
                                settings.accentPreset.label
                            },
                        )

                        // 2-segment connected pill switcher: 壁紙カラー / 基本カラー
                        ExpressiveConnectedButtonGroup(
                            options = ColorSourceTab.entries,
                            selectedOption = selectedColorTab,
                            labelProvider = { it.label },
                            onSelect = { tab ->
                                when (tab) {
                                    ColorSourceTab.WALLPAPER -> {
                                        if (supportsDynamicColor) {
                                            onToggleDynamicColor(true)
                                        }
                                    }

                                    ColorSourceTab.BASIC -> {
                                        onToggleDynamicColor(false)
                                    }
                                }
                            },
                            enabledProvider = { tab ->
                                tab == ColorSourceTab.BASIC || supportsDynamicColor
                            },
                            optionTestTag = { "settings_color_source_${it.name.lowercase()}" },
                            modifier = Modifier.testTag("settings_color_source_group"),
                        )

                        if (!supportsDynamicColor) {
                            Text(
                                text = "壁紙カラーはAndroid 12以降で対応",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                        }

                        // 3-tone circular color swatch selector (HorizontalPager + subtle page dots)
                        val colorModeMotion = MaterialTheme.motionScheme
                        AnimatedContent(
                            targetState = effectiveDynamic,
                            transitionSpec = {
                                fadeIn(colorModeMotion.defaultEffectsSpec())
                                    .togetherWith(fadeOut(colorModeMotion.fastEffectsSpec()))
                            },
                            label = "color_palette_mode_transition",
                        ) { usingWallpaper ->
                            if (usingWallpaper) {
                                WallpaperColorSummaryCard(
                                    onSwitchToBasic = {
                                        haptics.selectionTick()
                                        onToggleDynamicColor(false)
                                    },
                                )
                            } else {
                                BasicAccentColorPager(
                                    selectedPreset = settings.accentPreset,
                                    onSelectPreset = { preset ->
                                        haptics.selectionTick()
                                        onSelectAccentPreset(preset)
                                    },
                                )
                            }
                        }
                    }
                }

                // 2. 外観 (Expressive Segmented List)
                item(key = "appearance_group") {
                    Column {
                        ExpressiveSectionLabel("外観")
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Surface(
                                shape = segmentedItemShape(index = 0, count = 3),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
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
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.secondaryContainer),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.Palette,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        Text(
                                            text = "テーマモード",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    ExpressiveConnectedButtonGroup(
                                        options = AppThemeMode.entries,
                                        selectedOption = settings.themeMode,
                                        labelProvider = { it.label },
                                        onSelect = onSelectThemeMode,
                                        optionTestTag = { "settings_theme_${it.name.lowercase()}" },
                                    )
                                }
                            }

                            val isPureBlack = settings.darkBackgroundStyle == DarkBackgroundStyle.PURE_BLACK
                            ExpressiveSettingsRow(
                                title = "ピュア黒",
                                subtitle = if (isPureBlack) "有機EL向け黒背景" else "標準ダーク背景",
                                leadingIcon = AppIcons.Contrast,
                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                shape = segmentedItemShape(index = 1, count = 3),
                                onClick = {
                                    val next = !isPureBlack
                                    haptics.toggle(next)
                                    onSelectDarkBackgroundStyle(
                                        if (next) DarkBackgroundStyle.PURE_BLACK else DarkBackgroundStyle.STANDARD,
                                    )
                                },
                                trailing = {
                                    ExpressiveSwitch(
                                        checked = isPureBlack,
                                        onCheckedChange = { checked ->
                                            onSelectDarkBackgroundStyle(
                                                if (checked) {
                                                    DarkBackgroundStyle.PURE_BLACK
                                                } else {
                                                    DarkBackgroundStyle.STANDARD
                                                },
                                            )
                                        },
                                        modifier = Modifier.testTag("settings_pure_black_switch"),
                                    )
                                },
                            )

                            ExpressiveSettingsRow(
                                title = "デバイス詳細のスタイル",
                                subtitle = "${settings.deviceDetailStyle.label} · ${settings.deviceDetailStyle.subtitle}",
                                leadingIcon = AppIcons.Style,
                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                shape = segmentedItemShape(index = 2, count = 3),
                                onClick = {
                                    haptics.selectionTick()
                                    showDetailStylePicker = true
                                },
                                trailing = {
                                    DeviceDetailStyleMiniPreview(
                                        style = settings.deviceDetailStyle,
                                        isDark = isDark,
                                        selected = false,
                                        modifier = Modifier.size(width = 30.dp, height = 40.dp),
                                    )
                                },
                                modifier = Modifier.testTag("settings_detail_style_row"),
                            )
                        }
                    }
                }

                // 3. 操作 (Haptics + Expressive Motion)
                item(key = "interaction_group") {
                    Column {
                        ExpressiveSectionLabel("操作")
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            ExpressiveSettingsRow(
                                title = "触覚フィードバック",
                                leadingIcon = AppIcons.Vibration,
                                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                shape = segmentedItemShape(index = 0, count = 2),
                                onClick = {
                                    val next = !settings.hapticsEnabled
                                    if (next) haptics.toggle(true)
                                    onToggleHaptics(next)
                                },
                                trailing = {
                                    ExpressiveSwitch(
                                        checked = settings.hapticsEnabled,
                                        onCheckedChange = onToggleHaptics,
                                        modifier = Modifier.testTag("settings_haptics_switch"),
                                    )
                                },
                            )

                            ExpressiveSettingsRow(
                                title = "エクスプレッシブモーション",
                                subtitle = if (settings.expressiveMotionEnabled) "バネ感あり" else "標準",
                                leadingIcon = AppIcons.Animation,
                                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                shape = segmentedItemShape(index = 1, count = 2),
                                onClick = {
                                    val next = !settings.expressiveMotionEnabled
                                    haptics.toggle(next)
                                    onToggleExpressiveMotion(next)
                                },
                                trailing = {
                                    ExpressiveSwitch(
                                        checked = settings.expressiveMotionEnabled,
                                        onCheckedChange = onToggleExpressiveMotion,
                                        modifier = Modifier.testTag("settings_motion_switch"),
                                    )
                                },
                            )
                        }
                    }
                }

                // 4. ホーム表示 (Return Countdown visibility toggle + animated target/date row)
                item(key = "home_display_group") {
                    val homeMotion = MaterialTheme.motionScheme
                    Column {
                        ExpressiveSectionLabel("ホーム表示")
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            ExpressiveSettingsRow(
                                title = "返却予定日を表示",
                                subtitle = if (settings.showReturnCountdown) {
                                    "ホーム上部にカウントダウンを表示"
                                } else {
                                    "ホームから非表示（設定内容は保持）"
                                },
                                leadingIcon = AppIcons.Today,
                                iconContainerColor = if (settings.showReturnCountdown) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                iconTint = if (settings.showReturnCountdown) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                shape = if (settings.showReturnCountdown) {
                                    segmentedItemShape(index = 0, count = 2)
                                } else {
                                    segmentedItemShape(index = 0, count = 1)
                                },
                                onClick = {
                                    val next = !settings.showReturnCountdown
                                    haptics.toggle(next)
                                    onToggleShowReturnCountdown(next)
                                },
                                trailing = {
                                    ExpressiveSwitch(
                                        checked = settings.showReturnCountdown,
                                        onCheckedChange = onToggleShowReturnCountdown,
                                        modifier = Modifier.testTag("settings_show_return_countdown_switch"),
                                    )
                                },
                                modifier = Modifier.testTag("settings_show_return_countdown_row"),
                            )

                            AnimatedVisibility(
                                visible = settings.showReturnCountdown,
                                enter = expandVertically(homeMotion.defaultSpatialSpec()) +
                                    fadeIn(homeMotion.defaultEffectsSpec()),
                                exit = shrinkVertically(homeMotion.fastSpatialSpec()) +
                                    fadeOut(homeMotion.fastEffectsSpec()),
                            ) {
                                val returnRowSubtitle = if (settings.returnTargetDateIso.isBlank()) {
                                    "未設定 · タップして対象と日付を設定"
                                } else {
                                    val cleanReturnLabel = settings.returnTargetLabel
                                        .replace("返却目標", "")
                                        .trim()
                                        .ifBlank { "返却目標" }
                                    "$cleanReturnLabel · ${settings.returnTargetDateIso.replace("-", "/")}"
                                }
                                ExpressiveSettingsRow(
                                    title = "対象・日付を設定",
                                    subtitle = returnRowSubtitle,
                                    leadingIcon = AppIcons.EditCalendar,
                                    iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    shape = segmentedItemShape(index = 1, count = 2),
                                    onClick = {
                                        haptics.selectionTick()
                                        onOpenReturnDateEditor()
                                    },
                                    trailing = {
                                        Icon(
                                            imageVector = AppIcons.ChevronRight,
                                            contentDescription = "返却予定日を変更",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    },
                                    modifier = Modifier.testTag("settings_edit_return_date_button"),
                                )
                            }
                        }
                    }
                }

                // 5. AI連携 (sub-items collapse via AnimatedVisibility when OFF)
                item(key = "gemini_ai_group") {
                    SettingsGeminiAiSection(
                        settings = settings,
                        hasApiKey = hasGeminiApiKey,
                        availableModels = availableGeminiModels,
                        isLoadingModels = isLoadingGeminiModels,
                        connectionTestResult = geminiConnectionTest,
                        isTestingConnection = isTestingGeminiConnection,
                        onToggleAiEnabled = onToggleAiEnabled,
                        onToggleNeuralGlow = onToggleNeuralGlow,
                        onSaveApiKey = onSaveGeminiApiKey,
                        onClearApiKey = onClearGeminiApiKey,
                        onSetModelId = onSetGeminiModelId,
                        onToggleAiAutoFallbackPersist = onToggleAiAutoFallbackPersist,
                        onToggleGrounding = onToggleGeminiGrounding,
                        onFetchModels = onFetchGeminiModels,
                        onTestConnection = onTestGeminiConnection,
                    )
                }

                // 6. ニュース（RSS）
                item(key = "rss_news_group") {
                    SettingsRssNewsSection(
                        feeds = settings.rssFeeds,
                        ngWords = settings.newsNgWords,
                        isRefreshingNews = isRefreshingNews,
                        onToggleFeed = onToggleRssFeed,
                        onAddFeed = onAddRssFeed,
                        onUpdateFeed = onUpdateRssFeed,
                        onRemoveFeed = onRemoveRssFeed,
                        onMoveFeed = onMoveRssFeed,
                        onResetDefaultFeeds = onResetDefaultRssFeeds,
                        onAddNgWord = onAddNewsNgWord,
                        onRemoveNgWord = onRemoveNewsNgWord,
                        onRefreshNews = onRefreshNews,
                        onClearImageCache = onClearNewsImageCache,
                    )
                }

                // 7. データ管理 (Full ZIP & Lightweight JSON Backup / Auto-Detect Restore)
                item(key = "data_management_group") {
                    Column {
                        ExpressiveSectionLabel("データ管理")
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            ExpressiveSettingsRow(
                                title = "まるごとバックアップ（ZIP）",
                                subtitle = "端末写真・背景・AI履歴も含めて保存（APIキー除外）",
                                leadingIcon = AppIcons.FolderZip,
                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                shape = segmentedItemShape(index = 0, count = 3),
                                onClick = {
                                    if (!isBackupBusy) {
                                        haptics.selectionTick()
                                        exportZipBackupLauncher.launch(
                                            GadgetZipBackupManager.defaultZipFileName(),
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("settings_backup_zip_export_row"),
                            )

                            ExpressiveSettingsRow(
                                title = "軽量バックアップ（JSONのみ）",
                                subtitle = "端末・比較・履歴・設定をテキスト保存（APIキー・画像除外）",
                                leadingIcon = AppIcons.DataObject,
                                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                shape = segmentedItemShape(index = 1, count = 3),
                                onClick = {
                                    if (!isBackupBusy) {
                                        haptics.selectionTick()
                                        exportBackupLauncher.launch(
                                            GadgetBackupManager.defaultBackupFileName(),
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("settings_backup_export_row"),
                            )

                            ExpressiveSettingsRow(
                                title = "バックアップから復元",
                                subtitle = "ZIP または JSON ファイルを自動判別して復元",
                                leadingIcon = AppIcons.Restore,
                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                shape = segmentedItemShape(index = 2, count = 3),
                                onClick = {
                                    if (!isBackupBusy) {
                                        haptics.selectionTick()
                                        importBackupLauncher.launch(
                                            arrayOf("application/zip", "application/json", "text/plain", "application/octet-stream", "*/*"),
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("settings_backup_import_row"),
                            )
                        }
                    }
                }

                // 8. クイック設定タイル
                item(key = "quick_settings_tiles_group") {
                    Column {
                        ExpressiveSectionLabel("クイック設定に追加")
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_quick_tiles_card"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = if (QuickSettingsTileAdder.supportsDirectAdd()) {
                                        "通知パネルのクイック設定へワンタップでタイルを追加できます。"
                                    } else {
                                        "通知パネルの編集から「ニュース」「比較」「AIに質問」タイルを追加できます。"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (QuickSettingsTileAdder.supportsDirectAdd()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        GadgetQuickTileType.entries.forEach { tileType ->
                                            val tileIcon = when (tileType) {
                                                GadgetQuickTileType.NEWS -> AppIcons.Newspaper
                                                GadgetQuickTileType.COMPARE -> AppIcons.CompareArrows
                                                GadgetQuickTileType.AI_CHAT -> AppIcons.EditSquare
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    haptics.selectionTick()
                                                    QuickSettingsTileAdder.requestAddTile(
                                                        context = context,
                                                        tileType = tileType,
                                                        onResultMessage = onNotifyMessage,
                                                    )
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                                shape = RoundedCornerShape(16.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("settings_add_tile_${tileType.name.lowercase()}"),
                                            ) {
                                                Icon(
                                                    imageVector = tileIcon,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = tileType.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 9. アプリ・その他 (Check for updates + Beta channel + About app at very bottom)
                item(key = "app_other_group") {
                    Column {
                        ExpressiveSectionLabel("アプリ・その他")
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            val isRunningBeta = remember {
                                AppVersionComparator.isPrereleaseVersion(BuildConfig.VERSION_NAME)
                            }
                            val isDownloadingUpdate = appUpdateState.status == AppUpdateCheckStatus.DOWNLOADING
                            val isReadyToInstall = appUpdateState.status == AppUpdateCheckStatus.READY_TO_INSTALL ||
                                appUpdateState.status == AppUpdateCheckStatus.NEEDS_INSTALL_PERMISSION
                            val hasNewRelease = appUpdateState.hasSilentUpdateAvailable &&
                                appUpdateState.latestRelease != null
                            val isCandidateBeta = appUpdateState.latestRelease?.isPrerelease == true
                            val updateSubtitle = when {
                                isDownloadingUpdate -> {
                                    val pct = appUpdateState.progressPercent
                                    if (pct != null) {
                                        "ダウンロード中... ${pct}%（タップして詳細を表示）"
                                    } else {
                                        "ダウンロード中...（タップして詳細を表示）"
                                    }
                                }
                                isReadyToInstall -> {
                                    val ver = appUpdateState.latestRelease?.displayVersion.orEmpty()
                                    if (ver.isNotBlank()) "ダウンロード完了（$ver）· タップしてインストール"
                                    else "ダウンロード完了 · タップしてインストール"
                                }
                                hasNewRelease -> {
                                    "新しいバージョン ${appUpdateState.latestRelease!!.displayVersion} があります（現在: ${appUpdateState.currentVersionDisplay}）"
                                }
                                isRunningBeta -> {
                                    "現在のバージョン: ${appUpdateState.currentVersionDisplay} · 現在ベータ版を使用中です"
                                }
                                else -> {
                                    "現在のバージョン: ${appUpdateState.currentVersionDisplay}"
                                }
                            }
                            ExpressiveSettingsRow(
                                title = "アップデートを確認",
                                subtitle = updateSubtitle,
                                leadingIcon = AppIcons.SystemUpdate,
                                iconContainerColor = if (hasNewRelease || isDownloadingUpdate || isReadyToInstall) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                                iconTint = if (hasNewRelease || isDownloadingUpdate || isReadyToInstall) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                shape = segmentedItemShape(index = 0, count = 3),
                                onClick = {
                                    haptics.selectionTick()
                                    showAppUpdateSheet = true
                                    onCheckAppUpdate()
                                },
                                trailing = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (isDownloadingUpdate) {
                                            val frac = appUpdateState.progressFraction
                                            if (frac != null) {
                                                CircularWavyProgressIndicator(
                                                    progress = { frac },
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .testTag("settings_app_update_mini_progress"),
                                                )
                                                Text(
                                                    text = "${appUpdateState.progressPercent ?: 0}%",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontFeatureSettings = "tnum",
                                                    ),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.testTag("settings_app_update_mini_percent"),
                                                )
                                            } else {
                                                LoadingIndicator(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .testTag("settings_app_update_mini_progress"),
                                                )
                                            }
                                        } else {
                                            if (hasNewRelease && isCandidateBeta) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                                    modifier = Modifier.testTag("settings_app_update_beta_badge"),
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
                                            if (hasNewRelease || isReadyToInstall) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary)
                                                        .testTag("settings_app_update_badge_dot"),
                                                )
                                            }
                                            Icon(
                                                imageVector = AppIcons.ChevronRight,
                                                contentDescription = "アップデートを確認",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("settings_app_update_row"),
                            )

                            ExpressiveSettingsRow(
                                title = "ベータ版アップデートを受け取る",
                                subtitle = if (isRunningBeta) {
                                    "現在ベータ版を使用中です · Beta / RC リリースも更新対象に含めます"
                                } else {
                                    "公開前のテスト版（Beta / RC）も更新対象に含めます"
                                },
                                leadingIcon = AppIcons.Tune,
                                iconContainerColor = if (settings.receiveBetaUpdates) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                iconTint = if (settings.receiveBetaUpdates) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                shape = segmentedItemShape(index = 1, count = 3),
                                onClick = {
                                    val next = !settings.receiveBetaUpdates
                                    haptics.toggle(next)
                                    onToggleReceiveBetaUpdates(next)
                                },
                                trailing = {
                                    ExpressiveSwitch(
                                        checked = settings.receiveBetaUpdates,
                                        onCheckedChange = { next ->
                                            haptics.toggle(next)
                                            onToggleReceiveBetaUpdates(next)
                                        },
                                        modifier = Modifier.testTag("settings_beta_updates_switch"),
                                    )
                                },
                                modifier = Modifier.testTag("settings_beta_updates_row"),
                            )

                            ExpressiveSettingsRow(
                                title = "このアプリについて",
                                subtitle = "バージョン・GitHub・データ保存・ライセンス",
                                leadingIcon = AppIcons.Info,
                                iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                shape = segmentedItemShape(index = 2, count = 3),
                                onClick = {
                                    haptics.selectionTick()
                                    onOpenAbout()
                                },
                                trailing = {
                                    Icon(
                                        imageVector = AppIcons.ChevronRight,
                                        contentDescription = "このアプリについてを開く",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                modifier = Modifier.testTag("settings_about_row"),
                            )
                        }
                    }
                }
            }
        }
    }

    if (isBackupBusy) {
        AlertDialog(
            onDismissRequest = {},
            icon = {
                CircularWavyProgressIndicator(
                    modifier = Modifier.size(36.dp),
                )
            },
            title = { Text("処理中") },
            text = {
                Text(
                    text = backupBusyLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {},
        )
    }

    pendingRestoreBundle?.let { bundle ->
        val payload = bundle.payload
        AlertDialog(
            onDismissRequest = {
                if (!isBackupBusy) {
                    bundle.cleanupStaging()
                    pendingRestoreBundle = null
                }
            },
            icon = {
                Icon(
                    imageVector = AppIcons.Restore,
                    contentDescription = null,
                )
            },
            title = { Text("バックアップから復元") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (bundle.format == BackupArchiveFormat.ZIP) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                    ) {
                        Text(
                            text = bundle.format.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (bundle.format == BackupArchiveFormat.ZIP) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = buildString {
                            append("端末 ${payload.devices.size}件")
                            if (payload.ownershipHistory.isNotEmpty()) {
                                append(" · 履歴 ${payload.ownershipHistory.size}件")
                            }
                            if (bundle.imageCount > 0) {
                                append(" · 画像 ${bundle.imageCount}枚")
                            }
                            if (bundle.chatThreads.isNotEmpty()) {
                                append(" · AI履歴 ${bundle.chatThreads.size}件")
                            }
                            if (payload.compareSlots.isNotEmpty()) {
                                append(" · 比較 ${payload.compareSlots.size}台")
                            }
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (payload.exportedAt.isNotBlank()) {
                        Text(
                            text = "作成日時: ${payload.exportedAt.replace("T", " ").removeSuffix("Z")}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = if (bundle.format == BackupArchiveFormat.ZIP) {
                            "「追加マージ」は既存データを残して未登録の端末・画像・履歴を追加します。「上書き復元」は現在の内容をバックアップで置き換えます。セキュリティのため Gemini APIキーは上書きされません。"
                        } else {
                            "「追加マージ」は既存データを残して未登録端末を追加します。「上書き復元」は現在の端末一覧と設定をバックアップ内容へ置き換えます（APIキーと端末画像は影響を受けません）。"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                isBackupBusy = true
                                backupBusyLabel = "追加マージ復元を実行しています…"
                                pendingRestoreBundle = null
                                onRestoreBackupBundle(bundle, BackupRestoreMode.MERGE) { result ->
                                    isBackupBusy = false
                                    if (result.isSuccess) haptics.confirm() else haptics.reject()
                                }
                            },
                            enabled = !isBackupBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_backup_restore_merge_button"),
                        ) {
                            Text("追加マージして復元")
                        }
                        FilledTonalButton(
                            onClick = {
                                isBackupBusy = true
                                backupBusyLabel = "上書き復元を実行しています…"
                                pendingRestoreBundle = null
                                onRestoreBackupBundle(bundle, BackupRestoreMode.OVERWRITE) { result ->
                                    isBackupBusy = false
                                    if (result.isSuccess) haptics.confirm() else haptics.reject()
                                }
                            },
                            enabled = !isBackupBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_backup_restore_overwrite_button"),
                        ) {
                            Text("上書きして復元")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = {
                        bundle.cleanupStaging()
                        pendingRestoreBundle = null
                    },
                    enabled = !isBackupBusy,
                ) {
                    Text("キャンセル")
                }
            },
        )
    }

    backupErrorMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { backupErrorMessage = null },
            title = { Text("バックアップを処理できませんでした") },
            text = {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { backupErrorMessage = null }) {
                    Text("閉じる")
                }
            },
        )
    }

    if (showDetailStylePicker) {
        DeviceDetailStylePickerSheet(
            title = "デバイス詳細のスタイル",
            selectedStyle = settings.deviceDetailStyle,
            globalDefaultStyle = settings.deviceDetailStyle,
            allowFollowDefault = false,
            onSelect = { chosen ->
                showDetailStylePicker = false
                if (chosen != null) {
                    onSelectDeviceDetailStyle(chosen)
                }
            },
            onDismiss = { showDetailStylePicker = false },
        )
    }

    if (showAppUpdateSheet) {
        AppUpdateBottomSheet(
            state = appUpdateState,
            onRetryCheck = onRetryAppUpdate,
            onCancelDownload = {
                onCancelAppUpdateDownload()
                showAppUpdateSheet = false
            },
            onInstallNow = onInstallDownloadedApk,
            onResumePermissionCheck = onResumeInstallPermission,
            onDismiss = { showAppUpdateSheet = false },
            onNotifyMessage = onNotifyMessage,
        )
    }
}



@Composable
private fun WallpaperColorSummaryCard(
    onSwitchToBasic: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = scheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSwitchToBasic)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TriToneCircleSwatch(
                topColor = scheme.primaryContainer,
                bottomLeftColor = scheme.tertiary,
                bottomRightColor = scheme.primary,
                selected = true,
                ringColor = scheme.primary,
                size = 48.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "壁紙から自動抽出",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.onSurface,
                )
                Text(
                    text = "端末のDynamic Colorを反映中",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Pixel "Wallpaper & style" 3-tone circular color swatch pager (4 tiles per page × 2 pages = 8 presets)
 * with subtle animated page indicator dots below.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BasicAccentColorPager(
    selectedPreset: AccentColorPreset,
    onSelectPreset: (AccentColorPreset) -> Unit,
) {
    val pages = remember { AccentColorPreset.entries.chunked(4) }
    val selectedPageIndex = remember(selectedPreset) {
        pages.indexOfFirst { selectedPreset in it }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(
        initialPage = selectedPageIndex,
        pageCount = { pages.size },
    )

    LaunchedEffect(selectedPageIndex) {
        if (pagerState.currentPage != selectedPageIndex) {
            pagerState.animateScrollToPage(selectedPageIndex)
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_basic_color_pager"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 12.dp),
                pageSpacing = 10.dp,
                modifier = Modifier.fillMaxWidth(),
            ) { pageIndex ->
                val items = pages[pageIndex]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items.forEach { preset ->
                        val palette = accentPaletteFor(preset)
                        val isSelected = preset == selectedPreset
                        AccentSwatchTile(
                            label = preset.label,
                            topColor = palette.swatchTop,
                            bottomLeftColor = palette.swatchBottomLeft,
                            bottomRightColor = palette.swatchBottomRight,
                            selected = isSelected,
                            onClick = { onSelectPreset(preset) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("accent_swatch_${preset.name.lowercase()}"),
                        )
                    }
                }
            }

            // Subtle Pixel-style page dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(pages.size) { idx ->
                    val isCurrent = pagerState.currentPage == idx
                    val dotWidth by animateDpAsState(
                        targetValue = if (isCurrent) 16.dp else 6.dp,
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "swatch_page_dot_w_$idx",
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "swatch_page_dot_c_$idx",
                    )
                    Box(
                        modifier = Modifier
                            .width(dotWidth)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AccentSwatchTile(
    label: String,
    topColor: Color,
    bottomLeftColor: Color,
    bottomRightColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val tileShape = RoundedCornerShape(20.dp)
    val tileBg by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "swatch_tile_bg",
    )

    Column(
        modifier = modifier
            .expressivePressScale(interactionSource, pressedScale = 0.94f)
            .minimumInteractiveComponentSize()
            .clip(tileShape)
            .background(tileBg)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
                contentDescription = label
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TriToneCircleSwatch(
            topColor = topColor,
            bottomLeftColor = bottomLeftColor,
            bottomRightColor = bottomRightColor,
            selected = selected,
            ringColor = MaterialTheme.colorScheme.primary,
            size = 48.dp,
        )
        Text(
            text = label.replace(" ", "\n").lines().first(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Pixel "Wallpaper & style" 3-tone circular swatch rendered on Canvas:
 * - Top half (180°): bright primaryContainer tone
 * - Bottom-left (90°): secondary/tertiary tone
 * - Bottom-right (90°): rich primary tone
 * With an outer accent ring + subtle check badge when selected.
 */
@Composable
private fun TriToneCircleSwatch(
    topColor: Color,
    bottomLeftColor: Color,
    bottomRightColor: Color,
    selected: Boolean,
    ringColor: Color,
    size: Dp,
) {
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (selected) {
                        Modifier.border(width = 2.5.dp, color = ringColor, shape = CircleShape)
                    } else {
                        Modifier
                    },
                )
                .padding(if (selected) 4.dp else 2.dp)
                .clip(CircleShape),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val diameter = this.size.minDimension
                val topLeft = Offset((this.size.width - diameter) / 2f, (this.size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)

                // Top half (180°) = bright primaryContainer tone
                drawArc(
                    color = topColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                )
                // Bottom-left (90°) = secondary / tertiary tone
                drawArc(
                    color = bottomLeftColor,
                    startAngle = 90f,
                    sweepAngle = 90f,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                )
                // Bottom-right (90°) = rich primary tone
                drawArc(
                    color = bottomRightColor,
                    startAngle = 0f,
                    sweepAngle = 90f,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                )
            }
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(ringColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}
