package com.amiami.gadgethub.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.amiami.gadgethub.data.GeminiThinkingLevel
import com.amiami.gadgethub.data.InspectedBackupBundle
import com.amiami.gadgethub.data.UpdateChannel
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
import com.amiami.gadgethub.ui.components.M3EThemePreviewIllustration
import com.amiami.gadgethub.ui.components.SettingHeroIllustrationBanner
import com.amiami.gadgethub.ui.components.SettingIllustrationType
import com.amiami.gadgethub.ui.components.rememberPredictiveBackModifier
import com.amiami.gadgethub.ui.components.segmentedItemShape
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream

enum class SettingsSubPage(val title: String) {
    APPEARANCE("外観とスタイル"),
    HOME_AND_TILES("ホーム表示・クイック設定"),
    AI("AI・Gemini 連携"),
    NOTIFICATIONS("通知"),
    NEWS_RSS("ニュース・RSS"),
    DATA_BACKUP("データ管理・バックアップ"),
}

private enum class ColorSourceTab(val label: String) {
    WALLPAPER("壁紙カラー"),
    BASIC("基本カラー"),
}

private data class SettingsSearchEntry(
    val title: String,
    val subtitle: String,
    val keywords: String,
    val icon: ImageVector,
    val targetSubPage: SettingsSubPage? = null,
    val openUpdateScreen: Boolean = false,
    val openAboutScreen: Boolean = false,
)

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
    initialSubPage: SettingsSubPage? = null,
    initialSubPageTrigger: Long = 0L,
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
    onSelectGeminiThinkingLevel: (GeminiThinkingLevel) -> Unit = {},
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
    onOpenAppUpdateScreen: (() -> Unit)? = null,
    appUpdateState: AppUpdateUiState = AppUpdateUiState(),
    autoOpenAppUpdateSheetTrigger: Long = 0L,
    onSelectUpdateChannel: (UpdateChannel) -> Unit = {},
    onToggleNotificationsMaster: (Boolean) -> Unit = {},
    onToggleNotifyAppUpdates: (Boolean) -> Unit = {},
    onToggleNotifyReturnReminders: (Boolean) -> Unit = {},
    onToggleNotifyDeviceConnection: (Boolean) -> Unit = {},
    onToggleNotifyLowBatteryAlert: (Boolean) -> Unit = {},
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
    val haptics = rememberAppHaptics()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val effectiveDynamic = settings.dynamicColorEnabled && supportsDynamicColor
    val selectedColorTab = if (effectiveDynamic) ColorSourceTab.WALLPAPER else ColorSourceTab.BASIC

    var activeSubPage by remember { mutableStateOf(initialSubPage) }
    var searchQuery by remember { mutableStateOf("") }
    var isBackupBusy by remember { mutableStateOf(false) }
    var backupBusyLabel by remember { mutableStateOf("バックアップを処理しています…") }
    var pendingRestoreBundle by remember { mutableStateOf<InspectedBackupBundle?>(null) }
    var backupErrorMessage by remember { mutableStateOf<String?>(null) }
    var showDetailStylePicker by remember { mutableStateOf(false) }
    var showAppUpdateSheet by remember { mutableStateOf(false) }

    LaunchedEffect(initialSubPageTrigger) {
        if (initialSubPageTrigger > 0L && initialSubPage != null) {
            activeSubPage = initialSubPage
        }
    }

    LaunchedEffect(autoOpenAppUpdateSheetTrigger) {
        if (autoOpenAppUpdateSheetTrigger > 0L) {
            if (onOpenAppUpdateScreen != null) {
                onOpenAppUpdateScreen()
            } else {
                showAppUpdateSheet = true
                onCheckAppUpdate()
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (!showAppUpdateSheet && appUpdateState.status == AppUpdateCheckStatus.NEEDS_INSTALL_PERMISSION) {
            onResumeInstallPermission()
        }
    }

    val handleNavigateBack: () -> Unit = {
        if (activeSubPage != null) {
            activeSubPage = null
        } else {
            onBack()
        }
    }

    val predictiveBackModifier = rememberPredictiveBackModifier(
        enabled = !showDetailStylePicker &&
            !showAppUpdateSheet &&
            pendingRestoreBundle == null &&
            backupErrorMessage == null &&
            !isBackupBusy,
        onBack = handleNavigateBack,
    )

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

    val searchEntries = remember {
        listOf(
            SettingsSearchEntry(
                title = "壁紙カラー・アクセント色・テーマ",
                subtitle = "外観とスタイル",
                keywords = "テーマ ダーク ライト ピュア黒 壁紙 カラー 色 スタイル 触覚 モーション バイブ",
                icon = AppIcons.Palette,
                targetSubPage = SettingsSubPage.APPEARANCE,
            ),
            SettingsSearchEntry(
                title = "デバイス詳細のスタイル",
                subtitle = "外観とスタイル（Standard / Nothing / ColorOS / HyperOS）",
                keywords = "詳細 スタイル nothing coloros hyperos standard",
                icon = AppIcons.Style,
                targetSubPage = SettingsSubPage.APPEARANCE,
            ),
            SettingsSearchEntry(
                title = "返却予定日カウントダウン・クイック設定タイル",
                subtitle = "ホーム表示・クイック設定",
                keywords = "返却 期限 カウントダウン ホーム タイル クイック設定",
                icon = AppIcons.Today,
                targetSubPage = SettingsSubPage.HOME_AND_TILES,
            ),
            SettingsSearchEntry(
                title = "Gemini APIキー・モデル・思考レベル・Web検索",
                subtitle = "AI・Gemini 連携",
                keywords = "ai gemini api キー モデル 思考 レベル 検索 グラウンディング 発光 チャット",
                icon = AppIcons.GeminiSparkle,
                targetSubPage = SettingsSubPage.AI,
            ),
            SettingsSearchEntry(
                title = "通知のオン/オフ・更新・返却・Bluetooth接続通知",
                subtitle = "通知",
                keywords = "通知 リマインダー bluetooth イヤホン ウォッチ 電池 バッテリー",
                icon = AppIcons.Notifications,
                targetSubPage = SettingsSubPage.NOTIFICATIONS,
            ),
            SettingsSearchEntry(
                title = "RSS フィード・NGワード・画像キャッシュ",
                subtitle = "ニュース・RSS",
                keywords = "ニュース rss フィード ng ワード キャッシュ 記事",
                icon = AppIcons.RssFeed,
                targetSubPage = SettingsSubPage.NEWS_RSS,
            ),
            SettingsSearchEntry(
                title = "ZIP / JSON バックアップ・復元",
                subtitle = "データ管理・バックアップ",
                keywords = "バックアップ 復元 zip json 書き出し インポート エクスポート データ",
                icon = AppIcons.FolderZip,
                targetSubPage = SettingsSubPage.DATA_BACKUP,
            ),
            SettingsSearchEntry(
                title = "アプリのアップデート・更新チャンネル",
                subtitle = "アプリのアップデート",
                keywords = "アップデート 更新 バージョン beta ベータ 正式版 apk",
                icon = AppIcons.SystemUpdate,
                openUpdateScreen = true,
            ),
            SettingsSearchEntry(
                title = "このアプリについて・ライセンス・GitHub",
                subtitle = "アプリ情報",
                keywords = "アプリ バージョン github ライセンス 情報 about",
                icon = AppIcons.Info,
                openAboutScreen = true,
            ),
        )
    }

    val motion = MaterialTheme.motionScheme
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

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
                        onClick = {
                            haptics.selectionTick()
                            handleNavigateBack()
                        },
                        triggerHaptic = false,
                        modifier = Modifier.testTag("settings_back_button"),
                    )
                },
                title = {
                    Text(
                        text = activeSubPage?.title ?: "設定",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    if (activeSubPage == SettingsSubPage.APPEARANCE) {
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
            AnimatedContent(
                targetState = activeSubPage,
                transitionSpec = {
                    if (targetState != null && initialState == null) {
                        (slideInHorizontally(motion.defaultSpatialSpec()) { it / 5 } +
                            fadeIn(motion.defaultEffectsSpec()))
                            .togetherWith(fadeOut(motion.fastEffectsSpec()))
                    } else if (targetState == null && initialState != null) {
                        (slideInHorizontally(motion.defaultSpatialSpec()) { -it / 6 } +
                            fadeIn(motion.defaultEffectsSpec()))
                            .togetherWith(fadeOut(motion.fastEffectsSpec()))
                    } else {
                        fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                    }
                },
                label = "settings_subpage_transition",
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
            ) { page ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.navigationBars),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = 36.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    when (page) {
                        null -> {
                            // Android 16 / Pixel Settings Search Bar
                            item(key = "settings_search_bar") {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Box(
                                            modifier = Modifier.weight(1f),
                                            contentAlignment = Alignment.CenterStart,
                                        ) {
                                            if (searchQuery.isEmpty()) {
                                                Text(
                                                    text = "設定を検索",
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            BasicTextField(
                                                value = searchQuery,
                                                onValueChange = { searchQuery = it },
                                                singleLine = true,
                                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                ),
                                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("settings_search_input"),
                                            )
                                        }
                                        if (searchQuery.isNotEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .clickable { searchQuery = "" }
                                                    .testTag("settings_search_clear"),
                                                contentAlignment = Alignment.Center,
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

                            val trimmedQuery = searchQuery.trim()
                            if (trimmedQuery.isNotEmpty()) {
                                val matched = searchEntries.filter { entry ->
                                    entry.title.contains(trimmedQuery, ignoreCase = true) ||
                                        entry.subtitle.contains(trimmedQuery, ignoreCase = true) ||
                                        entry.keywords.contains(trimmedQuery, ignoreCase = true)
                                }
                                item(key = "settings_search_results") {
                                    if (matched.isEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(24.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = "「$trimmedQuery」に一致する設定は見つかりませんでした。",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(20.dp),
                                            )
                                        }
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            matched.forEachIndexed { idx, entry ->
                                                ExpressiveSettingsRow(
                                                    title = entry.title,
                                                    subtitle = entry.subtitle,
                                                    leadingIcon = entry.icon,
                                                    iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    shape = segmentedItemShape(index = idx, count = matched.size),
                                                    onClick = {
                                                        haptics.selectionTick()
                                                        searchQuery = ""
                                                        when {
                                                            entry.targetSubPage != null -> activeSubPage = entry.targetSubPage
                                                            entry.openUpdateScreen -> {
                                                                if (onOpenAppUpdateScreen != null) {
                                                                    onOpenAppUpdateScreen()
                                                                } else {
                                                                    showAppUpdateSheet = true
                                                                    onCheckAppUpdate()
                                                                }
                                                            }
                                                            entry.openAboutScreen -> onOpenAbout()
                                                        }
                                                    },
                                                    trailing = {
                                                        Icon(
                                                            imageVector = AppIcons.ChevronRight,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(20.dp),
                                                        )
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Hub Group 1: パーソナライズ (外観・ホーム)
                                item(key = "hub_personalize_group") {
                                    Column {
                                        ExpressiveSectionLabel("パーソナライズ")
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            val appearanceSummary = buildString {
                                                append(if (effectiveDynamic) "壁紙カラー" else settings.accentPreset.label)
                                                append(" · ")
                                                append(settings.themeMode.label)
                                                append(" · ")
                                                append(settings.deviceDetailStyle.label)
                                            }
                                            ExpressiveSettingsRow(
                                                title = "外観とスタイル",
                                                subtitle = appearanceSummary,
                                                leadingIcon = AppIcons.Palette,
                                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                shape = segmentedItemShape(index = 0, count = 2),
                                                onClick = {
                                                    haptics.selectionTick()
                                                    activeSubPage = SettingsSubPage.APPEARANCE
                                                },
                                                trailing = {
                                                    Icon(
                                                        imageVector = AppIcons.ChevronRight,
                                                        contentDescription = "外観とスタイルを開く",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                },
                                                modifier = Modifier.testTag("settings_hub_appearance_row"),
                                            )

                                            val homeSummary = if (settings.showReturnCountdown) {
                                                "返却カウントダウン表示中 · クイック設定タイル"
                                            } else {
                                                "返却カウントダウン・クイック設定タイル"
                                            }
                                            ExpressiveSettingsRow(
                                                title = "ホーム表示・クイック設定",
                                                subtitle = homeSummary,
                                                leadingIcon = AppIcons.Tune,
                                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                shape = segmentedItemShape(index = 1, count = 2),
                                                onClick = {
                                                    haptics.selectionTick()
                                                    activeSubPage = SettingsSubPage.HOME_AND_TILES
                                                },
                                                trailing = {
                                                    Icon(
                                                        imageVector = AppIcons.ChevronRight,
                                                        contentDescription = "ホーム表示・クイック設定を開く",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                },
                                                modifier = Modifier.testTag("settings_hub_home_row"),
                                            )
                                        }
                                    }
                                }

                                // Hub Group 2: スマート機能と通知
                                item(key = "hub_features_group") {
                                    Column {
                                        ExpressiveSectionLabel("AI・通知・ニュース")
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            val aiSummary = if (!settings.aiEnabled) {
                                                "オフ"
                                            } else {
                                                val shortModel = formatCompactGeminiModelLabel(
                                                    settings.geminiModelId,
                                                    availableGeminiModels,
                                                )
                                                val keyLabel = if (hasGeminiApiKey) shortModel else "APIキー未設定"
                                                "オン · $keyLabel · 思考:${settings.geminiThinkingLevel.label}"
                                            }
                                            ExpressiveSettingsRow(
                                                title = "AI・Gemini 連携",
                                                subtitle = aiSummary,
                                                leadingIcon = AppIcons.GeminiSparkle,
                                                iconContainerColor = if (settings.aiEnabled) {
                                                    MaterialTheme.colorScheme.tertiaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                                },
                                                iconTint = if (settings.aiEnabled) {
                                                    MaterialTheme.colorScheme.onTertiaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                shape = segmentedItemShape(index = 0, count = 3),
                                                onClick = {
                                                    haptics.selectionTick()
                                                    activeSubPage = SettingsSubPage.AI
                                                },
                                                trailing = {
                                                    Icon(
                                                        imageVector = AppIcons.ChevronRight,
                                                        contentDescription = "AI・Gemini 連携を開く",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                },
                                                modifier = Modifier.testTag("settings_hub_ai_row"),
                                            )

                                            val activeNotifCount = listOf(
                                                settings.effectiveNotifyAppUpdates,
                                                settings.effectiveNotifyReturnReminders,
                                                settings.effectiveNotifyDeviceConnection,
                                            ).count { it }
                                            val notifSummary = when {
                                                !settings.notificationsMasterEnabled -> "すべてオフ"
                                                activeNotifCount == 0 -> "有効な通知なし"
                                                else -> "${activeNotifCount}種類の通知がオン"
                                            }
                                            ExpressiveSettingsRow(
                                                title = "通知",
                                                subtitle = notifSummary,
                                                leadingIcon = AppIcons.Notifications,
                                                iconContainerColor = if (settings.notificationsMasterEnabled && activeNotifCount > 0) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                                },
                                                iconTint = if (settings.notificationsMasterEnabled && activeNotifCount > 0) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                shape = segmentedItemShape(index = 1, count = 3),
                                                onClick = {
                                                    haptics.selectionTick()
                                                    activeSubPage = SettingsSubPage.NOTIFICATIONS
                                                },
                                                trailing = {
                                                    Icon(
                                                        imageVector = AppIcons.ChevronRight,
                                                        contentDescription = "通知を開く",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                },
                                                modifier = Modifier.testTag("settings_hub_notifications_row"),
                                            )

                                            val enabledFeeds = settings.rssFeeds.count { it.enabled }
                                            ExpressiveSettingsRow(
                                                title = "ニュース・RSS",
                                                subtitle = "有効ソース ${enabledFeeds}件 · NGワード ${settings.newsNgWords.size}件",
                                                leadingIcon = AppIcons.RssFeed,
                                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                shape = segmentedItemShape(index = 2, count = 3),
                                                onClick = {
                                                    haptics.selectionTick()
                                                    activeSubPage = SettingsSubPage.NEWS_RSS
                                                },
                                                trailing = {
                                                    Icon(
                                                        imageVector = AppIcons.ChevronRight,
                                                        contentDescription = "ニュース・RSSを開く",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                },
                                                modifier = Modifier.testTag("settings_hub_rss_row"),
                                            )
                                        }
                                    }
                                }

                                // Hub Group 3: システムとデータ
                                item(key = "hub_system_group") {
                                    Column {
                                        ExpressiveSectionLabel("システムとデータ")
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            ExpressiveSettingsRow(
                                                title = "データ管理・バックアップ",
                                                subtitle = "ZIP / JSON バックアップ作成と復元",
                                                leadingIcon = AppIcons.FolderZip,
                                                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                shape = segmentedItemShape(index = 0, count = 3),
                                                onClick = {
                                                    haptics.selectionTick()
                                                    activeSubPage = SettingsSubPage.DATA_BACKUP
                                                },
                                                trailing = {
                                                    Icon(
                                                        imageVector = AppIcons.ChevronRight,
                                                        contentDescription = "データ管理・バックアップを開く",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                },
                                                modifier = Modifier.testTag("settings_hub_data_backup_row"),
                                            )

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
                                                    if (pct != null) "ダウンロード中... ${pct}%" else "ダウンロード中..."
                                                }
                                                isReadyToInstall -> {
                                                    val ver = appUpdateState.latestRelease?.displayVersion.orEmpty()
                                                    if (ver.isNotBlank()) "ダウンロード完了（$ver）· インストール準備完了"
                                                    else "ダウンロード完了 · インストール準備完了"
                                                }
                                                hasNewRelease -> {
                                                    "新着 ${appUpdateState.latestRelease!!.displayVersion} が利用可能"
                                                }
                                                isRunningBeta -> {
                                                    "${appUpdateState.currentVersionDisplay}（${settings.updateChannel.label}）"
                                                }
                                                else -> {
                                                    "現在 ${appUpdateState.currentVersionDisplay}（${settings.updateChannel.label}）"
                                                }
                                            }
                                            ExpressiveSettingsRow(
                                                title = "アプリのアップデート",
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
                                                shape = segmentedItemShape(index = 1, count = 3),
                                                onClick = {
                                                    haptics.selectionTick()
                                                    if (onOpenAppUpdateScreen != null) {
                                                        onOpenAppUpdateScreen()
                                                    } else {
                                                        showAppUpdateSheet = true
                                                        onCheckAppUpdate()
                                                    }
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
                                                                contentDescription = "アプリのアップデートを開く",
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(20.dp),
                                                            )
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.testTag("settings_app_update_row"),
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

                        SettingsSubPage.APPEARANCE -> {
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

                                    ExpressiveConnectedButtonGroup(
                                        options = ColorSourceTab.entries,
                                        selectedOption = selectedColorTab,
                                        labelProvider = { it.label },
                                        onSelect = { tab ->
                                            when (tab) {
                                                ColorSourceTab.WALLPAPER -> {
                                                    if (supportsDynamicColor) onToggleDynamicColor(true)
                                                }
                                                ColorSourceTab.BASIC -> onToggleDynamicColor(false)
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

                                    AnimatedContent(
                                        targetState = effectiveDynamic,
                                        transitionSpec = {
                                            fadeIn(motion.defaultEffectsSpec())
                                                .togetherWith(fadeOut(motion.fastEffectsSpec()))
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

                            item(key = "appearance_group") {
                                Column {
                                    ExpressiveSectionLabel("表示スタイル")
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
                                                            if (checked) DarkBackgroundStyle.PURE_BLACK else DarkBackgroundStyle.STANDARD,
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

                            item(key = "interaction_group") {
                                Column {
                                    ExpressiveSectionLabel("操作とモーション")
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
                        }

                        SettingsSubPage.HOME_AND_TILES -> {
                            item(key = "home_hero") {
                                SettingHeroIllustrationBanner(
                                    type = SettingIllustrationType.HOME_AND_TILES,
                                    title = "ホーム表示とショートカット",
                                    subtitle = "返却予定日カウントダウンの表示や通知パネルのタイルを管理できます",
                                )
                            }

                            item(key = "home_display_group") {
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
                                            enter = expandVertically(motion.defaultSpatialSpec()) +
                                                fadeIn(motion.defaultEffectsSpec()),
                                            exit = shrinkVertically(motion.fastSpatialSpec()) +
                                                fadeOut(motion.fastEffectsSpec()),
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
                        }

                        SettingsSubPage.AI -> {
                            item(key = "ai_hero") {
                                SettingHeroIllustrationBanner(
                                    type = SettingIllustrationType.AI_ASSISTANT,
                                    title = if (settings.aiEnabled) "Gemini AI アシスタント" else "AI機能はオフです",
                                    subtitle = if (settings.aiEnabled) {
                                        "スペック自動入力・URL解析・AIチャットでガジェット管理を快適に"
                                    } else {
                                        "オンにするとスペック自動補完とAIチャットが使えます"
                                    },
                                    isActive = settings.aiEnabled,
                                )
                            }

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

                            if (settings.aiEnabled) {
                                item(key = "gemini_thinking_level_group") {
                                    Column {
                                        ExpressiveSectionLabel("AIチャットの標準思考レベル")
                                        Surface(
                                            shape = RoundedCornerShape(24.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("settings_thinking_level_card"),
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                ExpressiveConnectedButtonGroup(
                                                    options = GeminiThinkingLevel.entries,
                                                    selectedOption = settings.geminiThinkingLevel,
                                                    labelProvider = { it.label },
                                                    onSelect = { level ->
                                                        haptics.selectionTick()
                                                        onSelectGeminiThinkingLevel(level)
                                                    },
                                                    optionTestTag = { "settings_thinking_${it.name.lowercase()}" },
                                                )
                                                Text(
                                                    text = "${settings.geminiThinkingLevel.label}：${settings.geminiThinkingLevel.subtitle}（チャット画面からもすぐ変更可能）",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SettingsSubPage.NOTIFICATIONS -> {
                            item(key = "notifications_group") {
                                SettingsNotificationsSection(
                                    settings = settings,
                                    onToggleNotificationsMaster = onToggleNotificationsMaster,
                                    onToggleNotifyAppUpdates = onToggleNotifyAppUpdates,
                                    onToggleNotifyReturnReminders = onToggleNotifyReturnReminders,
                                    onToggleNotifyDeviceConnection = onToggleNotifyDeviceConnection,
                                    onToggleNotifyLowBatteryAlert = onToggleNotifyLowBatteryAlert,
                                    onNotifyMessage = onNotifyMessage,
                                    showHeroBanner = true,
                                )
                            }
                        }

                        SettingsSubPage.NEWS_RSS -> {
                            item(key = "rss_hero") {
                                SettingHeroIllustrationBanner(
                                    type = SettingIllustrationType.NEWS_RSS,
                                    title = "ニュースと RSS ソース",
                                    subtitle = "購読メディアの並び替え・NGワード設定・画像キャッシュを管理します",
                                )
                            }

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
                        }

                        SettingsSubPage.DATA_BACKUP -> {
                            item(key = "backup_hero") {
                                SettingHeroIllustrationBanner(
                                    type = SettingIllustrationType.DATA_BACKUP,
                                    title = "データ管理とバックアップ",
                                    subtitle = "機種変更やベータ切替の前に ZIP / JSON で安全に保管できます",
                                )
                            }

                            item(key = "data_management_group") {
                                Column {
                                    ExpressiveSectionLabel("バックアップと復元")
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
                                                        arrayOf(
                                                            "application/zip",
                                                            "application/json",
                                                            "text/plain",
                                                            "application/octet-stream",
                                                            "*/*",
                                                        ),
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
