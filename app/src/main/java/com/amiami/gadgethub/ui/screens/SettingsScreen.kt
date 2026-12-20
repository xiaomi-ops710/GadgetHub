package com.amiami.gadgethub.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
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
import com.amiami.gadgethub.data.AccentColorPreset
import com.amiami.gadgethub.data.AppSettings
import com.amiami.gadgethub.data.AppThemeMode
import com.amiami.gadgethub.data.BackupRestoreMode
import com.amiami.gadgethub.data.DarkBackgroundStyle
import com.amiami.gadgethub.data.DeviceDetailStyle
import com.amiami.gadgethub.data.GadgetBackupManager
import com.amiami.gadgethub.data.GadgetBackupPayload
import com.amiami.gadgethub.data.GeminiConnectionTestResult
import com.amiami.gadgethub.data.GeminiModelOption
import com.amiami.gadgethub.ui.AppUpdateCheckStatus
import com.amiami.gadgethub.ui.AppUpdateUiState
import com.amiami.gadgethub.ui.components.AppUpdateBottomSheet
import com.amiami.gadgethub.ui.components.DeviceDetailStyleMiniPreview
import com.amiami.gadgethub.ui.components.DeviceDetailStylePickerSheet
import com.amiami.gadgethub.ui.components.ExpressiveConnectedButtonGroup
import com.amiami.gadgethub.ui.components.ExpressiveSectionLabel
import com.amiami.gadgethub.ui.components.ExpressiveSettingsRow
import com.amiami.gadgethub.ui.components.ExpressiveSwitch
import com.amiami.gadgethub.ui.components.expressivePressScale
import com.amiami.gadgethub.ui.components.segmentedItemShape
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.theme.LocalIsDarkTheme
import com.amiami.gadgethub.ui.theme.accentPaletteFor
import com.amiami.gadgethub.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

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
    onToggleGeminiGrounding: (Boolean) -> Unit,
    onFetchGeminiModels: () -> Unit,
    onTestGeminiConnection: () -> Unit,
    onToggleRssFeed: (String, Boolean) -> Unit,
    onAddRssFeed: (String, String) -> Unit,
    onRemoveRssFeed: (String) -> Unit,
    onRefreshNews: () -> Unit,
    onClearNewsImageCache: () -> Unit,
    onAddNewsNgWord: (String) -> Unit = {},
    onRemoveNewsNgWord: (String) -> Unit = {},
    onOpenReturnDateEditor: () -> Unit,
    appUpdateState: AppUpdateUiState = AppUpdateUiState(),
    onCheckAppUpdate: () -> Unit = {},
    onRetryAppUpdate: () -> Unit = onCheckAppUpdate,
    onCancelAppUpdateDownload: () -> Unit = {},
    onInstallDownloadedApk: () -> Unit = {},
    onResumeInstallPermission: () -> Unit = {},
    onResetAppearance: () -> Unit,
    onBuildBackupJson: suspend () -> String = { "" },
    onRestoreBackup: (GadgetBackupPayload, BackupRestoreMode, (Result<String>) -> Unit) -> Unit = { _, _, _ -> },
    onNotifyMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val haptics = rememberAppHaptics()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val effectiveDynamic = settings.dynamicColorEnabled && supportsDynamicColor
    val selectedColorTab = if (effectiveDynamic) ColorSourceTab.WALLPAPER else ColorSourceTab.BASIC
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var isBackupBusy by remember { mutableStateOf(false) }
    var pendingRestorePayload by remember { mutableStateOf<GadgetBackupPayload?>(null) }
    var backupErrorMessage by remember { mutableStateOf<String?>(null) }
    var showDetailStylePicker by remember { mutableStateOf(false) }
    var showAppUpdateSheet by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (!showAppUpdateSheet && appUpdateState.status == AppUpdateCheckStatus.NEEDS_INSTALL_PERMISSION) {
            onResumeInstallPermission()
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isBackupBusy = true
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
                onNotifyMessage("バックアップを書き出しました")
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
        scope.launch {
            val readResult = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val maxBytes = GadgetBackupManager.MAX_BACKUP_BYTES
                        val buffer = ByteArray(8192)
                        val out = ByteArrayOutputStream()
                        var total = 0
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            total += read
                            if (total > maxBytes) {
                                error("ファイルサイズが大きすぎます（10MB上限）。")
                            }
                            out.write(buffer, 0, read)
                        }
                        out.toByteArray().toString(Charsets.UTF_8)
                    } ?: error("選択したファイルを開けませんでした。")
                }
            }
            isBackupBusy = false
            readResult.onSuccess { rawJson ->
                GadgetBackupManager.parseBackupJson(rawJson)
                    .onSuccess { payload ->
                        haptics.selectionTick()
                        pendingRestorePayload = payload
                    }
                    .onFailure { err ->
                        haptics.reject()
                        backupErrorMessage = err.message ?: "バックアップファイルの形式が正しくありません。"
                    }
            }.onFailure { err ->
                haptics.reject()
                backupErrorMessage = err.message ?: "バックアップファイルを読み込めませんでした。"
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .testTag("settings_screen"),
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeFlexibleTopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = {
                            haptics.selectionTick()
                            onBack()
                        },
                        modifier = Modifier.testTag("settings_back_button"),
                    ) {
                        Icon(
                            imageVector = AppIcons.ArrowBack,
                            contentDescription = "戻る",
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
                title = {
                    Text(
                        text = "設定",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            haptics.reject()
                            onResetAppearance()
                        },
                        modifier = Modifier.testTag("settings_reset_action"),
                    ) {
                        Icon(
                            imageVector = AppIcons.RestartAlt,
                            contentDescription = "外観をリセット",
                            modifier = Modifier.size(22.dp),
                        )
                    }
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
                // 1. Pixel "Wallpaper & style" live mini preview + color source switcher + 3-tone swatches + Dark theme toggle
                item(key = "wallpaper_style_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MiniThemeLivePreviewCard(
                            isDark = isDark,
                            accentLabel = if (effectiveDynamic) {
                                "壁紙カラー"
                            } else {
                                settings.accentPreset.label
                            },
                            returnTargetDateIso = settings.returnTargetDateIso,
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

                // 4. AI連携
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
                        onToggleGrounding = onToggleGeminiGrounding,
                        onFetchModels = onFetchGeminiModels,
                        onTestConnection = onTestGeminiConnection,
                    )
                }

                // 5. ニュースソース（RSS）
                item(key = "rss_news_group") {
                    SettingsRssNewsSection(
                        feeds = settings.rssFeeds,
                        ngWords = settings.newsNgWords,
                        isRefreshingNews = isRefreshingNews,
                        onToggleFeed = onToggleRssFeed,
                        onAddFeed = onAddRssFeed,
                        onRemoveFeed = onRemoveRssFeed,
                        onAddNgWord = onAddNewsNgWord,
                        onRemoveNgWord = onRemoveNewsNgWord,
                        onRefreshNews = onRefreshNews,
                        onClearImageCache = onClearNewsImageCache,
                    )
                }

                // 6. アプリ (Return date + App updates + Local storage status)
                item(key = "app_group") {
                    Column {
                        ExpressiveSectionLabel("アプリ")
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            val returnRowSubtitle = if (settings.returnTargetDateIso.isBlank()) {
                                "未設定 · タップして目標日を設定"
                            } else {
                                val cleanReturnLabel = settings.returnTargetLabel
                                    .replace("返却目標", "")
                                    .trim()
                                    .ifBlank { "返却目標" }
                                "$cleanReturnLabel · ${settings.returnTargetDateIso.replace("-", "/")}"
                            }
                            ExpressiveSettingsRow(
                                title = "返却予定日",
                                subtitle = returnRowSubtitle,
                                leadingIcon = AppIcons.Today,
                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                shape = segmentedItemShape(index = 0, count = 3),
                                onClick = {
                                    haptics.selectionTick()
                                    onOpenReturnDateEditor()
                                },
                                trailing = {
                                    Icon(
                                        imageVector = AppIcons.EditCalendar,
                                        contentDescription = "返却予定日を変更",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                modifier = Modifier.testTag("settings_edit_return_date_button"),
                            )

                            val isDownloadingUpdate = appUpdateState.status == AppUpdateCheckStatus.DOWNLOADING
                            val isReadyToInstall = appUpdateState.status == AppUpdateCheckStatus.READY_TO_INSTALL ||
                                appUpdateState.status == AppUpdateCheckStatus.NEEDS_INSTALL_PERMISSION
                            val hasNewRelease = appUpdateState.hasSilentUpdateAvailable &&
                                appUpdateState.latestRelease != null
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
                                else -> {
                                    "現在のバージョン: ${appUpdateState.currentVersionDisplay}"
                                }
                            }
                            ExpressiveSettingsRow(
                                title = "アプリの更新",
                                subtitle = updateSubtitle,
                                leadingIcon = AppIcons.RestartAlt,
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
                                shape = segmentedItemShape(index = 1, count = 3),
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
                                                CircularProgressIndicator(
                                                    progress = { frac },
                                                    strokeWidth = 2.5.dp,
                                                    modifier = Modifier
                                                        .size(20.dp)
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
                                                CircularProgressIndicator(
                                                    strokeWidth = 2.5.dp,
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .testTag("settings_app_update_mini_progress"),
                                                )
                                            }
                                        } else {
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
                                                contentDescription = "アプリの更新を確認",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("settings_app_update_row"),
                            )

                            ExpressiveSettingsRow(
                                title = "データ保存",
                                subtitle = "端末内ローカル保存（APIキー暗号化）",
                                leadingIcon = AppIcons.CloudOff,
                                iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                shape = segmentedItemShape(index = 2, count = 3),
                            )
                        }
                    }
                }

                // 7. データ管理 (JSON Backup & Restore)
                item(key = "data_management_group") {
                    Column {
                        ExpressiveSectionLabel("データ管理")
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            ExpressiveSettingsRow(
                                title = "バックアップを書き出し",
                                subtitle = "端末・比較・設定をJSON保存（APIキー・画像除外）",
                                leadingIcon = AppIcons.Backup,
                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                shape = segmentedItemShape(index = 0, count = 2),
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
                                subtitle = "JSONファイルから追加マージまたは上書き復元",
                                leadingIcon = AppIcons.Restore,
                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                shape = segmentedItemShape(index = 1, count = 2),
                                onClick = {
                                    if (!isBackupBusy) {
                                        haptics.selectionTick()
                                        importBackupLauncher.launch(
                                            arrayOf("application/json", "text/plain", "*/*"),
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("settings_backup_import_row"),
                            )
                        }
                    }
                }
            }
        }
    }

    pendingRestorePayload?.let { payload ->
        AlertDialog(
            onDismissRequest = { if (!isBackupBusy) pendingRestorePayload = null },
            icon = {
                Icon(
                    imageVector = AppIcons.Restore,
                    contentDescription = null,
                )
            },
            title = { Text("バックアップから復元") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = buildString {
                            append("端末 ${payload.devices.size}件")
                            if (payload.ownershipHistory.isNotEmpty()) {
                                append(" · 履歴 ${payload.ownershipHistory.size}件")
                            }
                            if (payload.compareSlots.isNotEmpty()) {
                                append(" · 比較 ${payload.compareSlots.size}台")
                            }
                            if (payload.rssFeeds.isNotEmpty()) {
                                append(" · RSS ${payload.rssFeeds.size}件")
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
                        text = "「追加マージ」は既存データを残して未登録端末を追加します。「上書き復元」は現在の端末一覧と設定をバックアップ内容へ置き換えます（APIキーと端末画像は影響を受けません）。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                isBackupBusy = true
                                pendingRestorePayload = null
                                onRestoreBackup(payload, BackupRestoreMode.MERGE) { result ->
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
                                pendingRestorePayload = null
                                onRestoreBackup(payload, BackupRestoreMode.OVERWRITE) { result ->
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
                    onClick = { pendingRestorePayload = null },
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

/**
 * Live miniature preview card inspired by Pixel "Wallpaper & style".
 * Immediately reflects Light/Dark, Pure Black, Dynamic Color, and all 8 AccentColorPresets.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MiniThemeLivePreviewCard(
    isDark: Boolean,
    accentLabel: String,
    returnTargetDateIso: String,
) {
    val scheme = MaterialTheme.colorScheme
    val daysRemaining = remember(returnTargetDateIso) {
        DateUtils.daysUntilIsoDate(returnTargetDateIso)
    }
    val countdownText = when {
        daysRemaining == null -> "--日"
        daysRemaining > 0 -> "${daysRemaining}日"
        daysRemaining == 0L -> "本日"
        else -> "${-daysRemaining}日超過"
    }
    val countdownProgress = when {
        daysRemaining == null -> 0f
        daysRemaining <= 0 -> 1f
        else -> (1f - (daysRemaining.coerceIn(0L, 730L) / 730f)).coerceIn(0.08f, 1f)
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = scheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_live_preview_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Mini device frame surface showing live app background + card + switch + floating capsule
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = scheme.background,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Mini top bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "ガジェットハブ",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onBackground,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(scheme.primaryContainer)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = accentLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(scheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = AppIcons.Settings,
                                    contentDescription = null,
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                    }

                    // Mini countdown + toggle row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = scheme.surfaceContainer,
                            modifier = Modifier.weight(1.35f),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = countdownText,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = scheme.onSurface,
                                )
                                LinearWavyProgressIndicator(
                                    progress = { countdownProgress },
                                    color = scheme.primary,
                                    trackColor = scheme.surfaceContainerHighest,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = scheme.surfaceContainer,
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.Start,
                            ) {
                                // Mini M3E Switch visual
                                Box(
                                    modifier = Modifier
                                        .width(34.dp)
                                        .height(20.dp)
                                        .clip(CircleShape)
                                        .background(scheme.primary)
                                        .padding(2.dp),
                                    contentAlignment = Alignment.CenterEnd,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(scheme.onPrimary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Check,
                                            contentDescription = null,
                                            tint = scheme.primary,
                                            modifier = Modifier.size(10.dp),
                                        )
                                    }
                                }
                                // Mini primary pill CTA
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(20.dp)
                                        .clip(CircleShape)
                                        .background(scheme.secondaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "比較",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSecondaryContainer,
                                    )
                                }
                            }
                        }
                    }

                    // Mini Pixel "Now Playing" floating capsule preview
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest,
                            shadowElevation = 2.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(scheme.primary)
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Home,
                                        contentDescription = null,
                                        tint = scheme.onPrimary,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = "ホーム",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = scheme.onPrimary,
                                    )
                                }
                                Icon(
                                    imageVector = AppIcons.Devices,
                                    contentDescription = null,
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .size(12.dp),
                                )
                                Icon(
                                    imageVector = AppIcons.CompareArrows,
                                    contentDescription = null,
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .size(12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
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
