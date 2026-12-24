package com.amiami.gadgethub.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amiami.gadgethub.data.DarkBackgroundStyle
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.ui.components.AddDeviceFabMenu
import com.amiami.gadgethub.ui.components.CrashReportDialog
import com.amiami.gadgethub.ui.components.ExpressiveLoadingBox
import com.amiami.gadgethub.ui.components.FloatingFabButtonSize
import com.amiami.gadgethub.ui.components.FloatingNavBarBottomGap
import com.amiami.gadgethub.ui.components.FloatingNavScrollBottomClearance
import com.amiami.gadgethub.ui.components.FloatingPillTabBar
import com.amiami.gadgethub.ui.components.ReturnTargetEditorDialog
import com.amiami.gadgethub.ui.components.appTabIcon
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.screens.AboutScreen
import com.amiami.gadgethub.ui.screens.AiChatScreen
import com.amiami.gadgethub.ui.screens.AiQuickAddSheet
import com.amiami.gadgethub.ui.screens.AppUpdateScreen
import com.amiami.gadgethub.ui.screens.CompareScreen
import com.amiami.gadgethub.ui.screens.DeviceDetailScreen
import com.amiami.gadgethub.ui.screens.DeviceEditorSheet
import com.amiami.gadgethub.ui.screens.DevicesScreen
import com.amiami.gadgethub.ui.screens.HomeScreen
import com.amiami.gadgethub.ui.screens.NewsScreen
import com.amiami.gadgethub.ui.screens.OwnershipHistoryScreen
import com.amiami.gadgethub.ui.screens.SettingsScreen
import com.amiami.gadgethub.ui.screens.SettingsSubPage
import com.amiami.gadgethub.ui.screens.SharedGadgetImportSheet
import com.amiami.gadgethub.ui.screens.StatisticsScreen
import com.amiami.gadgethub.util.CrashReportRecord
import com.amiami.gadgethub.util.CrashReportStore
import kotlinx.coroutines.launch

private sealed interface ActiveSurfaceRoute {
    data object MainTabs : ActiveSurfaceRoute
    data class DeviceDetail(val device: DeviceEntity) : ActiveSurfaceRoute
    data object Settings : ActiveSurfaceRoute
    data object AppUpdate : ActiveSurfaceRoute
    data object About : ActiveSurfaceRoute
    data object History : ActiveSurfaceRoute
    data object News : ActiveSurfaceRoute
    data object AiChat : ActiveSurfaceRoute
    data object Statistics : ActiveSurfaceRoute
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GadgetHubApp(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val aiChatState by viewModel.aiChatState.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = rememberAppHaptics()

    var pendingCrashReport by remember { mutableStateOf<CrashReportRecord?>(null) }
    var showReturnDateDialog by remember { mutableStateOf(false) }
    var showAiQuickAddSheet by remember { mutableStateOf(false) }
    var showDeviceEditor by remember { mutableStateOf(false) }
    var editingDevice by remember { mutableStateOf<DeviceEntity?>(null) }
    var newDeviceCategory by remember { mutableStateOf(DeviceCategory.SMARTPHONE) }
    var newDeviceStatus by remember { mutableStateOf(DeviceOwnershipStatus.OWNED) }
    var editorStartInAiMode by remember { mutableStateOf(false) }
    var fabMenuExpanded by remember { mutableStateOf(false) }
    var measuredCapsuleWidth by remember { mutableStateOf(216.dp) }
    var autoOpenUpdateSheetTrigger by remember { mutableStateOf(0L) }
    var requestedSettingsSubPage by remember { mutableStateOf<SettingsSubPage?>(null) }
    var requestedSettingsSubPageTrigger by remember { mutableStateOf(0L) }

    LaunchedEffect(Unit) {
        pendingCrashReport = CrashReportStore.loadPending(context)
    }

    LaunchedEffect(uiState.selectedTab, uiState.detailDevice, uiState.dedicatedRoute) {
        fabMenuExpanded = false
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            when (event) {
                is SnackbarActionEvent.Plain -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = SnackbarDuration.Short,
                    )
                }

                is SnackbarActionEvent.WithUndo -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = event.actionLabel,
                        withDismissAction = true,
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        haptics.confirm()
                        event.onUndo()
                    }
                }
            }
        }
    }

    val openNewDeviceEditor: (DeviceCategory, DeviceOwnershipStatus, Boolean) -> Unit =
        { category, status, startInAi ->
            editingDevice = null
            newDeviceCategory = category
            newDeviceStatus = status
            editorStartInAiMode = startInAi
            showDeviceEditor = true
        }

    val openEditDeviceEditor: (DeviceEntity) -> Unit = { device ->
        editingDevice = device
        newDeviceCategory = device.categoryEnum
        newDeviceStatus = device.statusEnum
        editorStartInAiMode = false
        showDeviceEditor = true
    }

    LaunchedEffect(Unit) {
        viewModel.navigationEvents.collect { navEvent ->
            when (navEvent) {
                is AppNavigationEvent.OpenNewDeviceEditor -> {
                    openNewDeviceEditor(
                        navEvent.defaultCategory,
                        DeviceOwnershipStatus.OWNED,
                        false,
                    )
                }

                AppNavigationEvent.OpenReturnDateDialog -> {
                    showReturnDateDialog = true
                }

                is AppNavigationEvent.OpenSharedAiQuickAdd,
                is AppNavigationEvent.OpenSharedAiDisabledPrompt,
                -> Unit

                AppNavigationEvent.OpenAppUpdateCheck -> {
                    autoOpenUpdateSheetTrigger++
                }
            }
        }
    }

    val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val motionScheme = MaterialTheme.motionScheme

    val activeRoute: ActiveSurfaceRoute = when {
        uiState.dedicatedRoute == DedicatedRoute.SETTINGS -> ActiveSurfaceRoute.Settings
        uiState.dedicatedRoute == DedicatedRoute.APP_UPDATE -> ActiveSurfaceRoute.AppUpdate
        uiState.dedicatedRoute == DedicatedRoute.ABOUT -> ActiveSurfaceRoute.About
        uiState.dedicatedRoute == DedicatedRoute.HISTORY -> ActiveSurfaceRoute.History
        uiState.dedicatedRoute == DedicatedRoute.NEWS -> ActiveSurfaceRoute.News
        uiState.dedicatedRoute == DedicatedRoute.AI_CHAT -> ActiveSurfaceRoute.AiChat
        uiState.dedicatedRoute == DedicatedRoute.STATISTICS -> ActiveSurfaceRoute.Statistics
        uiState.detailDevice != null -> ActiveSurfaceRoute.DeviceDetail(uiState.detailDevice!!)
        else -> ActiveSurfaceRoute.MainTabs
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenWidth = maxWidth
        val useWideRail = screenWidth >= 600.dp
        val isNarrowCompact = screenWidth < 312.dp
        val isTopLevel = activeRoute is ActiveSurfaceRoute.MainTabs
        val showFloatingDock = !useWideRail && isTopLevel
        val showDevicesFab = uiState.selectedTab == AppTab.DEVICES && isTopLevel

        val scrollBottomPadding: Dp = when {
            useWideRail -> navBarBottomInset + if (showDevicesFab) 104.dp else 40.dp
            showDevicesFab && isNarrowCompact -> navBarBottomInset + 196.dp
            else -> navBarBottomInset + FloatingNavScrollBottomClearance
        }

        val mainContent: @Composable (Modifier) -> Unit = { contentModifier ->
            if (uiState.isLoading) {
                ExpressiveLoadingBox(modifier = contentModifier)
            } else {
                // Smooth expressive transition between main tabs and full-screen secondary routes
                AnimatedContent(
                    targetState = activeRoute,
                    contentKey = { route ->
                        when (route) {
                            is ActiveSurfaceRoute.MainTabs -> "main_tabs"
                            is ActiveSurfaceRoute.DeviceDetail -> "detail_${route.device.id}"
                            is ActiveSurfaceRoute.Settings -> "settings"
                            is ActiveSurfaceRoute.AppUpdate -> "app_update"
                            is ActiveSurfaceRoute.About -> "about"
                            is ActiveSurfaceRoute.History -> "history"
                            is ActiveSurfaceRoute.News -> "news"
                            is ActiveSurfaceRoute.AiChat -> "ai_chat"
                            is ActiveSurfaceRoute.Statistics -> "statistics"
                        }
                    },
                    transitionSpec = {
                        val enteringSecondary =
                            (targetState !is ActiveSurfaceRoute.MainTabs && initialState is ActiveSurfaceRoute.MainTabs) ||
                                ((targetState is ActiveSurfaceRoute.About || targetState is ActiveSurfaceRoute.AppUpdate) &&
                                    initialState is ActiveSurfaceRoute.Settings)
                        val returningToMain =
                            (targetState is ActiveSurfaceRoute.MainTabs && initialState !is ActiveSurfaceRoute.MainTabs) ||
                                (targetState is ActiveSurfaceRoute.Settings &&
                                    (initialState is ActiveSurfaceRoute.About || initialState is ActiveSurfaceRoute.AppUpdate))
                        when {
                            enteringSecondary -> {
                                (slideInHorizontally(motionScheme.defaultSpatialSpec()) { it / 6 } +
                                    fadeIn(motionScheme.defaultEffectsSpec()))
                                    .togetherWith(
                                        fadeOut(motionScheme.fastEffectsSpec()) +
                                            scaleOut(motionScheme.defaultSpatialSpec(), targetScale = 0.97f),
                                    )
                            }

                            returningToMain -> {
                                (fadeIn(motionScheme.defaultEffectsSpec()) +
                                    scaleIn(motionScheme.defaultSpatialSpec(), initialScale = 0.97f))
                                    .togetherWith(
                                        slideOutHorizontally(motionScheme.defaultSpatialSpec()) { it / 6 } +
                                            fadeOut(motionScheme.fastEffectsSpec()),
                                    )
                            }

                            else -> {
                                fadeIn(motionScheme.defaultEffectsSpec())
                                    .togetherWith(fadeOut(motionScheme.fastEffectsSpec()))
                            }
                        }
                    },
                    label = "root_screen_transition",
                    modifier = contentModifier,
                ) { route ->
                    when (route) {
                        is ActiveSurfaceRoute.Settings -> {
                            SettingsScreen(
                                settings = uiState.settings,
                                hasGeminiApiKey = uiState.hasGeminiApiKey,
                                availableGeminiModels = uiState.availableGeminiModels,
                                isLoadingGeminiModels = uiState.isLoadingGeminiModels,
                                geminiConnectionTest = uiState.geminiConnectionTest,
                                isTestingGeminiConnection = uiState.isTestingGeminiConnection,
                                isRefreshingNews = uiState.isRefreshingNews,
                                initialSubPage = requestedSettingsSubPage,
                                initialSubPageTrigger = requestedSettingsSubPageTrigger,
                                onBack = {
                                    requestedSettingsSubPage = null
                                    viewModel.closeSettings()
                                },
                                onToggleDynamicColor = viewModel::setDynamicColorEnabled,
                                onSelectAccentPreset = viewModel::setAccentPreset,
                                onSelectThemeMode = viewModel::setThemeMode,
                                onSelectDarkBackgroundStyle = viewModel::setDarkBackgroundStyle,
                                onSelectDeviceDetailStyle = viewModel::setDeviceDetailStyle,
                                onToggleHaptics = viewModel::setHapticsEnabled,
                                onToggleExpressiveMotion = viewModel::setExpressiveMotionEnabled,
                                onToggleAiEnabled = viewModel::setAiEnabled,
                                onToggleNeuralGlow = viewModel::setNeuralGlowEnabled,
                                onSaveGeminiApiKey = viewModel::saveGeminiApiKey,
                                onClearGeminiApiKey = viewModel::clearGeminiApiKey,
                                onSetGeminiModelId = viewModel::setGeminiModelId,
                                onSelectGeminiThinkingLevel = viewModel::setGeminiThinkingLevel,
                                onToggleGeminiGrounding = viewModel::setGeminiGroundingEnabled,
                                onToggleAiAutoFallbackPersist = viewModel::setAiAutoFallbackPersistModel,
                                onFetchGeminiModels = viewModel::fetchAvailableGeminiModels,
                                onTestGeminiConnection = viewModel::testGeminiConnection,
                                onToggleRssFeed = viewModel::toggleRssFeed,
                                onAddRssFeed = viewModel::addRssFeed,
                                onUpdateRssFeed = viewModel::updateRssFeed,
                                onRemoveRssFeed = viewModel::removeRssFeed,
                                onMoveRssFeed = viewModel::moveRssFeed,
                                onResetDefaultRssFeeds = viewModel::resetDefaultRssFeeds,
                                onRefreshNews = { viewModel.refreshNews(manual = true) },
                                onClearNewsImageCache = viewModel::clearNewsImageCache,
                                onAddNewsNgWord = viewModel::addNewsNgWord,
                                onRemoveNewsNgWord = viewModel::removeNewsNgWord,
                                onToggleShowReturnCountdown = viewModel::setShowReturnCountdown,
                                onOpenReturnDateEditor = { showReturnDateDialog = true },
                                onOpenAbout = viewModel::openAbout,
                                onOpenAppUpdateScreen = viewModel::openAppUpdate,
                                appUpdateState = appUpdateState,
                                autoOpenAppUpdateSheetTrigger = autoOpenUpdateSheetTrigger,
                                onSelectUpdateChannel = viewModel::setUpdateChannel,
                                onToggleNotificationsMaster = viewModel::setNotificationsMasterEnabled,
                                onToggleNotifyAppUpdates = viewModel::setNotifyAppUpdates,
                                onToggleNotifyReturnReminders = viewModel::setNotifyReturnReminders,
                                onToggleNotifyDeviceConnection = viewModel::setNotifyDeviceConnection,
                                onToggleNotifyLowBatteryAlert = viewModel::setNotifyLowBatteryAlert,
                                onCheckAppUpdate = { viewModel.checkForAppUpdate(silent = false, forceRecheck = false) },
                                onRetryAppUpdate = { viewModel.checkForAppUpdate(silent = false, forceRecheck = true) },
                                onCancelAppUpdateDownload = viewModel::cancelAppUpdateCheck,
                                onInstallDownloadedApk = { viewModel.installDownloadedApk() },
                                onResumeInstallPermission = { viewModel.onResumeCheckInstallPermission() },
                                onResetAppearance = viewModel::resetAppearanceDefaults,
                                onBuildBackupJson = viewModel::buildBackupJson,
                                onExportFullBackupZip = viewModel::exportFullBackupZip,
                                onRestoreBackup = viewModel::restoreBackup,
                                onRestoreBackupBundle = viewModel::restoreBackupBundle,
                                onNotifyMessage = viewModel::showPlainMessage,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        is ActiveSurfaceRoute.AppUpdate -> {
                            AppUpdateScreen(
                                state = appUpdateState,
                                selectedChannel = uiState.settings.updateChannel,
                                autoCheckTrigger = autoOpenUpdateSheetTrigger,
                                onBack = viewModel::closeAppUpdate,
                                onSelectChannel = viewModel::setUpdateChannel,
                                onCheckUpdate = { viewModel.checkForAppUpdate(silent = false, forceRecheck = true) },
                                onCancelDownload = viewModel::cancelAppUpdateCheck,
                                onInstallNow = { viewModel.installDownloadedApk() },
                                onResumePermissionCheck = { viewModel.onResumeCheckInstallPermission() },
                                onJumpToZipBackup = {
                                    requestedSettingsSubPage = SettingsSubPage.DATA_BACKUP
                                    requestedSettingsSubPageTrigger++
                                    viewModel.closeAppUpdate()
                                },
                                onNotifyMessage = viewModel::showPlainMessage,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        is ActiveSurfaceRoute.About -> {
                            AboutScreen(
                                updateChannel = uiState.settings.updateChannel,
                                onBack = viewModel::closeAbout,
                                onNotifyMessage = viewModel::showPlainMessage,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        is ActiveSurfaceRoute.History -> {
                            OwnershipHistoryScreen(
                                entries = uiState.ownershipHistory,
                                allDevices = uiState.allDevices,
                                onBack = viewModel::closeDedicatedRoute,
                                onSaveEntry = viewModel::saveHistoryEntry,
                                onDeleteEntry = viewModel::deleteHistoryEntry,
                                onImportFromDevices = viewModel::importDevicesToHistory,
                                onOpenStatistics = viewModel::openStatistics,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        is ActiveSurfaceRoute.News -> {
                            NewsScreen(
                                allArticles = uiState.allNews,
                                bookmarkedArticles = uiState.bookmarkedNewsArticles,
                                bookmarkedUrls = uiState.bookmarkedNewsUrls,
                                rssFeeds = uiState.settings.rssFeeds,
                                searchQuery = uiState.newsSearchQuery,
                                selectedCategory = uiState.selectedNewsCategory,
                                selectedSource = uiState.newsSelectedSource,
                                isRefreshingNews = uiState.isRefreshingNews,
                                newsErrorMessage = uiState.newsErrorMessage,
                                onBack = viewModel::closeDedicatedRoute,
                                onSearchQueryChange = viewModel::updateNewsSearchQuery,
                                onSelectCategory = viewModel::selectNewsCategory,
                                onSelectSource = viewModel::selectNewsSource,
                                onResetFilters = viewModel::resetNewsSearchFilters,
                                onRefreshNews = { viewModel.refreshNews(manual = true) },
                                onToggleBookmark = viewModel::toggleNewsBookmark,
                                onToggleRssFeed = viewModel::toggleRssFeed,
                                onAddRssFeed = viewModel::addRssFeed,
                                onUpdateRssFeed = viewModel::updateRssFeed,
                                onRemoveRssFeed = viewModel::removeRssFeed,
                                onMoveRssFeed = viewModel::moveRssFeed,
                                onResetDefaultRssFeeds = viewModel::resetDefaultRssFeeds,
                                onNotifyMessage = viewModel::showPlainMessage,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        is ActiveSurfaceRoute.AiChat -> {
                            AiChatScreen(
                                chatState = aiChatState,
                                hasGeminiApiKey = uiState.hasGeminiApiKey,
                                useGrounding = uiState.settings.geminiGroundingEnabled,
                                currentModelId = uiState.settings.geminiModelId,
                                availableModels = uiState.availableGeminiModels,
                                thinkingLevel = uiState.settings.geminiThinkingLevel,
                                pinnedThreadIds = uiState.settings.pinnedAiChatThreadIds,
                                isLoadingModels = uiState.isLoadingGeminiModels,
                                ownedDeviceCount = uiState.allDevices.count { !it.isArchived },
                                onBack = viewModel::closeDedicatedRoute,
                                onOpenSettings = {
                                    requestedSettingsSubPage = SettingsSubPage.AI
                                    requestedSettingsSubPageTrigger++
                                    viewModel.openSettings()
                                },
                                onSelectThread = viewModel::selectAiChatThread,
                                onStartNewChat = viewModel::startNewAiChat,
                                onDeleteThread = viewModel::deleteAiChatThread,
                                onTogglePinThread = viewModel::togglePinnedAiChatThread,
                                onToggleOwnedDevicesContext = viewModel::toggleAiChatOwnedDevicesContext,
                                onSelectModel = viewModel::setGeminiModelId,
                                onSelectThinkingLevel = viewModel::setGeminiThinkingLevel,
                                onToggleGrounding = viewModel::setGeminiGroundingEnabled,
                                onFetchModels = viewModel::fetchAvailableGeminiModels,
                                onSendMessage = viewModel::sendAiChatMessage,
                                onRegenerateLast = viewModel::regenerateLastAiChatReply,
                                onCancelGeneration = viewModel::cancelAiChatGeneration,
                                onNotifyMessage = viewModel::showPlainMessage,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        is ActiveSurfaceRoute.Statistics -> {
                            StatisticsScreen(
                                devices = uiState.allDevices,
                                historyEntries = uiState.ownershipHistory,
                                companionLinksByDeviceId = uiState.companionLinksByDeviceId,
                                expressiveMotionEnabled = uiState.settings.expressiveMotionEnabled,
                                bottomContentPadding = navBarBottomInset + 36.dp,
                                onBack = viewModel::closeDedicatedRoute,
                                onDeviceClick = viewModel::openDeviceDetail,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        is ActiveSurfaceRoute.DeviceDetail -> {
                            DeviceDetailScreen(
                                device = route.device,
                                defaultDetailStyle = uiState.settings.deviceDetailStyle,
                                pureBlackDark = uiState.settings.darkBackgroundStyle == DarkBackgroundStyle.PURE_BLACK,
                                colorOsHeroBgPath = uiState.settings.colorOsHeroBgPath,
                                colorOsHeroBgScrimAlpha = uiState.settings.colorOsHeroBgScrimAlpha,
                                companionLink = uiState.companionLinksByDeviceId[route.device.id],
                                allCompanionLinks = uiState.companionLinksByDeviceId,
                                aiEnabled = uiState.settings.aiEnabled,
                                hasGeminiApiKey = uiState.hasGeminiApiKey,
                                aiCompletedDeviceIds = uiState.settings.aiCompletedDeviceIds,
                                isAiCompleting = uiState.isAiCompletingDetail,
                                aiStatusMessage = uiState.aiStatusMessage,
                                bottomContentPadding = navBarBottomInset + 40.dp,
                                onBack = viewModel::closeDeviceDetail,
                                onEditClick = openEditDeviceEditor,
                                onDeleteConfirm = viewModel::deleteDevice,
                                onSendToCompare = viewModel::sendDeviceToCompare,
                                onDuplicateClick = viewModel::duplicateDevice,
                                onChangeStatus = viewModel::setDeviceStatus,
                                onUpdateDeviceImage = viewModel::updateDeviceImage,
                                onSelectStyleOverride = viewModel::setDeviceDetailStyleOverride,
                                onUpdateColorOsHeroBgPath = viewModel::updateColorOsHeroBgPath,
                                onUpdateColorOsHeroBgScrimAlpha = viewModel::setColorOsHeroBgScrimAlpha,
                                onResetColorOsHeroBackground = viewModel::resetColorOsHeroBackground,
                                onLinkBluetoothDevice = { mac, btName ->
                                    viewModel.linkBluetoothDevice(route.device.id, mac, btName)
                                },
                                onUnlinkBluetoothDevice = {
                                    viewModel.unlinkBluetoothDevice(route.device.id)
                                },
                                onCompleteMissingSpecs = viewModel::completeMissingSpecsForDevice,
                                onCancelAiComplete = viewModel::cancelDetailAiComplete,
                                onConfirmAiDraft = viewModel::confirmAiDraftDevice,
                                onOpenSettings = viewModel::openSettings,
                                onNotifyMessage = viewModel::showPlainMessage,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        is ActiveSurfaceRoute.MainTabs -> {
                            // Subtle M3E spring fade + micro-scale transition between top-level tabs
                            AnimatedContent(
                                targetState = uiState.selectedTab,
                                transitionSpec = {
                                    (fadeIn(motionScheme.defaultEffectsSpec()) +
                                        scaleIn(motionScheme.defaultSpatialSpec(), initialScale = 0.985f))
                                        .togetherWith(fadeOut(motionScheme.fastEffectsSpec()))
                                },
                                label = "tab_content_transition",
                                modifier = Modifier.fillMaxSize(),
                            ) { tab ->
                                when (tab) {
                                    AppTab.HOME -> HomeScreen(
                                        ownedDevices = uiState.ownedDevices,
                                        newsArticles = uiState.filteredNews,
                                        selectedNewsCategory = uiState.selectedNewsCategory,
                                        isRefreshingNews = uiState.isRefreshingNews,
                                        newsErrorMessage = uiState.newsErrorMessage,
                                        settings = uiState.settings,
                                        bottomContentPadding = scrollBottomPadding,
                                        onDeviceClick = { viewModel.openDeviceDetail(it.id) },
                                        onViewAllDevicesClick = { viewModel.selectTab(AppTab.DEVICES) },
                                        onAddDeviceClick = {
                                            openNewDeviceEditor(
                                                DeviceCategory.SMARTPHONE,
                                                DeviceOwnershipStatus.OWNED,
                                                false,
                                            )
                                        },
                                        onOpenAiChat = viewModel::openAiChat,
                                        onOpenHistory = viewModel::openHistory,
                                        onOpenStatistics = viewModel::openStatistics,
                                        onOpenNews = viewModel::openNews,
                                        onOpenCompare = { viewModel.selectTab(AppTab.COMPARE) },
                                        onSelectNewsCategory = viewModel::selectNewsCategory,
                                        onRefreshNews = { viewModel.refreshNews(manual = true) },
                                        bookmarkedNewsUrls = uiState.bookmarkedNewsUrls,
                                        onToggleNewsBookmark = viewModel::toggleNewsBookmark,
                                        onOpenReturnDateEditor = { showReturnDateDialog = true },
                                        onOpenSettings = viewModel::openSettings,
                                        onNotifyMessage = viewModel::showPlainMessage,
                                        modifier = Modifier.fillMaxSize(),
                                    )

                                    AppTab.DEVICES -> DevicesScreen(
                                        devices = uiState.filteredDevices,
                                        totalDeviceCount = uiState.allDevices.size,
                                        comparedDeviceIds = remember(uiState.comparisonSlots) {
                                            uiState.comparisonSlots.mapNotNull { it.selectedDeviceId }.toSet()
                                        },
                                        companionLinksByDeviceId = uiState.companionLinksByDeviceId,
                                        archivedCount = uiState.archivedCount,
                                        selectedFilter = uiState.deviceListFilter,
                                        selectedCategoryFilter = uiState.deviceCategoryFilter,
                                        selectedTags = uiState.selectedFeatureTags,
                                        searchQuery = uiState.deviceSearchQuery,
                                        bottomContentPadding = scrollBottomPadding,
                                        onFilterSelected = viewModel::selectDeviceListFilter,
                                        onCategoryFilterSelected = viewModel::selectDeviceCategoryFilter,
                                        onToggleTag = viewModel::toggleFeatureTag,
                                        onClearTags = viewModel::clearFeatureTags,
                                        onSearchQueryChange = viewModel::updateDeviceSearchQuery,
                                        onDeviceClick = { viewModel.openDeviceDetail(it.id) },
                                        onEditDevice = openEditDeviceEditor,
                                        onSendToCompare = viewModel::sendDeviceToCompare,
                                        onArchiveDevice = viewModel::toggleArchiveDevice,
                                        onDeleteDevice = viewModel::deleteDevice,
                                        onAddDevice = {
                                            openNewDeviceEditor(
                                                DeviceCategory.SMARTPHONE,
                                                DeviceOwnershipStatus.OWNED,
                                                false,
                                            )
                                        },
                                        onOpenSettings = viewModel::openSettings,
                                        modifier = Modifier.fillMaxSize(),
                                    )

                                    AppTab.COMPARE -> CompareScreen(
                                        slots = uiState.comparisonSlots,
                                        allDevices = uiState.allDevices,
                                        diffOnly = uiState.compareDiffOnly,
                                        weights = uiState.compareWeights,
                                        aiEnabled = uiState.settings.aiEnabled,
                                        hasGeminiApiKey = uiState.hasGeminiApiKey,
                                        geminiGroundingEnabled = uiState.settings.geminiGroundingEnabled,
                                        aiFetchingSlot = uiState.aiFetchingCompareSlot,
                                        isAiAddingSlot = uiState.isAiAddingCompareSlot,
                                        aiStatusMessage = uiState.aiStatusMessage,
                                        bottomContentPadding = scrollBottomPadding,
                                        onAddDeviceFromList = viewModel::addDeviceToCompare,
                                        onAddDeviceWithAi = viewModel::fetchAiSpecAndAddCompareSlot,
                                        onFetchAiSpecDraft = { name, cat, hint, onStage, onComplete ->
                                            viewModel.fetchAiSpecDraftWithHints(
                                                deviceName = name,
                                                targetCategory = cat,
                                                variantHint = hint,
                                                existingConstraints = "",
                                                onStage = onStage,
                                                onComplete = onComplete,
                                            )
                                        },
                                        onAddSlotFromAiDraft = viewModel::addCompareSlotFromAiDraft,
                                        onCancelCompareAddAi = {
                                            viewModel.cancelCompareAddAiFetch()
                                            viewModel.cancelEditorAiFetch()
                                        },
                                        onRemoveSlot = viewModel::removeCompareSlot,
                                        onSelectSlotMode = viewModel::setCompareSlotMode,
                                        onSelectDeviceForSlot = viewModel::selectOwnedDeviceForSlot,
                                        onUpdateModelInputText = viewModel::updateSlotModelInputText,
                                        onApplyModelName = viewModel::applyModelNameToSlot,
                                        onFetchAiSpecForSlot = viewModel::fetchAiSpecForCompareSlot,
                                        onCancelCompareSlotAi = viewModel::cancelCompareSlotAiFetch,
                                        onUpdateManualSpec = viewModel::updateSlotManualSpec,
                                        onSaveSlotAsCandidate = viewModel::saveSlotDraftAsCandidate,
                                        onToggleDiffOnly = viewModel::setCompareDiffOnly,
                                        onUpdateWeight = viewModel::updateCompareWeight,
                                        onApplyWeights = viewModel::applyCompareWeights,
                                        onResetCompare = viewModel::resetCompareConditions,
                                        onOpenAddDevice = {
                                            openNewDeviceEditor(
                                                DeviceCategory.SMARTPHONE,
                                                DeviceOwnershipStatus.OWNED,
                                                false,
                                            )
                                        },
                                        onOpenSettings = viewModel::openSettings,
                                        onNotifyMessage = viewModel::showPlainMessage,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (useWideRail) {
            val railState = rememberWideNavigationRailState()
            Row(modifier = Modifier.fillMaxSize()) {
                WideNavigationRail(
                    state = railState,
                    header = {
                        IconButton(
                            modifier = Modifier
                                .padding(start = 24.dp)
                                .semantics {
                                    stateDescription =
                                        if (railState.currentValue == WideNavigationRailValue.Expanded) {
                                            "展開中"
                                        } else {
                                            "収納中"
                                        }
                                }
                                .testTag("wide_rail_toggle"),
                            onClick = {
                                haptics.selectionTick()
                                coroutineScope.launch {
                                    if (railState.targetValue == WideNavigationRailValue.Expanded) {
                                        railState.collapse()
                                    } else {
                                        railState.expand()
                                    }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = if (railState.targetValue == WideNavigationRailValue.Expanded) {
                                    AppIcons.MenuOpen
                                } else {
                                    AppIcons.Menu
                                },
                                contentDescription = if (railState.targetValue == WideNavigationRailValue.Expanded) {
                                    "ナビゲーションレールを閉じる"
                                } else {
                                    "ナビゲーションレールを開く"
                                },
                            )
                        }
                    },
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = uiState.selectedTab == tab && isTopLevel
                        WideNavigationRailItem(
                            railExpanded = railState.targetValue == WideNavigationRailValue.Expanded,
                            selected = selected,
                            onClick = {
                                haptics.tabSwitch()
                                viewModel.selectTab(tab)
                            },
                            icon = {
                                Icon(
                                    imageVector = appTabIcon(tab),
                                    contentDescription = tab.label,
                                )
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    mainContent(Modifier.fillMaxSize())

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showDevicesFab,
                        enter = scaleIn(motionScheme.defaultSpatialSpec(), initialScale = 0.8f) +
                            fadeIn(motionScheme.defaultEffectsSpec()),
                        exit = scaleOut(motionScheme.fastSpatialSpec(), targetScale = 0.8f) +
                            fadeOut(motionScheme.fastEffectsSpec()),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding(),
                    ) {
                        AddDeviceFabMenu(
                            expanded = fabMenuExpanded,
                            onExpandedChange = { fabMenuExpanded = it },
                            aiEnabled = uiState.settings.aiEnabled,
                            onAddWithAi = {
                                showAiQuickAddSheet = true
                            },
                            onAddDevice = { category, status ->
                                openNewDeviceEditor(category, status, false)
                            },
                        )
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        } else {
            val fabGap = 12.dp
            val pairClusterWidth = measuredCapsuleWidth + fabGap + FloatingFabButtonSize
            val pairHorizontalMargin = ((screenWidth - pairClusterWidth) / 2f).coerceAtLeast(16.dp)

            val capsuleOffsetX by animateDpAsState(
                targetValue = if (showDevicesFab && !isNarrowCompact) {
                    -((FloatingFabButtonSize + fabGap) / 2f)
                } else {
                    0.dp
                },
                animationSpec = motionScheme.defaultSpatialSpec(),
                label = "capsule_center_offset_x",
            )

            val fabExtraEndPadding by animateDpAsState(
                targetValue = if (!isNarrowCompact) {
                    (pairHorizontalMargin - 16.dp).coerceAtLeast(0.dp)
                } else {
                    0.dp
                },
                animationSpec = motionScheme.defaultSpatialSpec(),
                label = "fab_extra_end_padding",
            )

            Box(modifier = Modifier.fillMaxSize()) {
                mainContent(Modifier.fillMaxSize())

                // Pixel "Now Playing" compact floating capsule (centered; glides left smoothly on Devices tab)
                AnimatedVisibility(
                    visible = showFloatingDock,
                    enter = fadeIn(motionScheme.defaultEffectsSpec()) +
                        slideInVertically(motionScheme.defaultSpatialSpec()) { it / 2 },
                    exit = fadeOut(motionScheme.fastEffectsSpec()) +
                        slideOutVertically(motionScheme.fastSpatialSpec()) { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = FloatingNavBarBottomGap)
                        .offset(x = capsuleOffsetX),
                ) {
                    FloatingPillTabBar(
                        selectedTab = uiState.selectedTab,
                        onSelectTab = viewModel::selectTab,
                        modifier = Modifier.onSizeChanged { size ->
                            measuredCapsuleWidth = with(density) { size.width.toDp() }
                        },
                    )
                }

                // Independent circular "+" button aligned 12dp right of capsule & exact same vertical center (44dp)
                AnimatedVisibility(
                    visible = showDevicesFab,
                    enter = scaleIn(motionScheme.defaultSpatialSpec(), initialScale = 0.78f) +
                        fadeIn(motionScheme.defaultEffectsSpec()),
                    exit = scaleOut(motionScheme.fastSpatialSpec(), targetScale = 0.78f) +
                        fadeOut(motionScheme.fastEffectsSpec()),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(
                            end = fabExtraEndPadding,
                            bottom = if (isNarrowCompact) 72.dp else 0.dp,
                        ),
                ) {
                    AddDeviceFabMenu(
                        expanded = fabMenuExpanded,
                        onExpandedChange = { fabMenuExpanded = it },
                        aiEnabled = uiState.settings.aiEnabled,
                        onAddWithAi = {
                            showAiQuickAddSheet = true
                        },
                        onAddDevice = { category, status ->
                            openNewDeviceEditor(category, status, false)
                        },
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = if (showFloatingDock) 88.dp else 16.dp,
                        ),
                )
            }
        }
    }

    if (showReturnDateDialog) {
        ReturnTargetEditorDialog(
            currentLabel = uiState.settings.returnTargetLabel,
            currentDateIso = uiState.settings.returnTargetDateIso,
            onDismiss = { showReturnDateDialog = false },
            onConfirm = { label, dateIso ->
                viewModel.updateReturnTarget(label, dateIso)
                showReturnDateDialog = false
            },
        )
    }

    uiState.pendingSharedPayload?.let { sharedPayload ->
        SharedGadgetImportSheet(
            payload = sharedPayload,
            aiEnabled = uiState.settings.aiEnabled,
            hasGeminiApiKey = uiState.hasGeminiApiKey,
            geminiGroundingEnabled = uiState.settings.geminiGroundingEnabled,
            onFetchAiSpecDraft = { name, cat, hint, pageContextText, overrideGrounding, onStage, onComplete ->
                viewModel.fetchAiSpecDraftWithHints(
                    deviceName = name,
                    targetCategory = cat,
                    variantHint = hint,
                    existingConstraints = "",
                    pageContextText = pageContextText,
                    overrideUseGrounding = overrideGrounding,
                    onStage = onStage,
                    onComplete = onComplete,
                )
            },
            onCancelAiFetch = viewModel::cancelEditorAiFetch,
            onSaveDirect = { builtDevice ->
                viewModel.saveDevice(builtDevice)
                viewModel.clearPendingSharedPayload()
            },
            onEditBeforeSave = { builtDevice ->
                viewModel.clearPendingSharedPayload()
                editingDevice = builtDevice
                newDeviceCategory = builtDevice.categoryEnum
                newDeviceStatus = builtDevice.statusEnum
                editorStartInAiMode = false
                showDeviceEditor = true
            },
            onOpenSettings = {
                viewModel.clearPendingSharedPayload()
                viewModel.openSettings()
            },
            onDismiss = {
                viewModel.clearPendingSharedPayload()
            },
        )
    }

    if (showAiQuickAddSheet) {
        AiQuickAddSheet(
            hasGeminiApiKey = uiState.hasGeminiApiKey,
            geminiGroundingEnabled = uiState.settings.geminiGroundingEnabled,
            onFetchAiSpecDraft = { name, cat, hint, onStage, onComplete ->
                viewModel.fetchAiSpecDraftWithHints(
                    deviceName = name,
                    targetCategory = cat,
                    variantHint = hint,
                    existingConstraints = "",
                    onStage = onStage,
                    onComplete = onComplete,
                )
            },
            onFetchAiSpecDraftWithoutGrounding = { name, cat, hint, onStage, onComplete ->
                viewModel.fetchAiSpecDraftWithHints(
                    deviceName = name,
                    targetCategory = cat,
                    variantHint = hint,
                    existingConstraints = "",
                    overrideUseGrounding = false,
                    onStage = onStage,
                    onComplete = onComplete,
                )
            },
            onCancelAiFetch = viewModel::cancelEditorAiFetch,
            onOpenSettings = {
                viewModel.cancelEditorAiFetch()
                showAiQuickAddSheet = false
                viewModel.openSettings()
            },
            onSaveDirect = { builtDevice ->
                viewModel.cancelEditorAiFetch()
                viewModel.saveDevice(builtDevice)
                showAiQuickAddSheet = false
            },
            onEditBeforeSave = { builtDevice ->
                viewModel.cancelEditorAiFetch()
                showAiQuickAddSheet = false
                editingDevice = builtDevice
                newDeviceCategory = builtDevice.categoryEnum
                newDeviceStatus = builtDevice.statusEnum
                editorStartInAiMode = false
                showDeviceEditor = true
            },
            onDismiss = {
                viewModel.cancelEditorAiFetch()
                showAiQuickAddSheet = false
            },
        )
    }

    if (showDeviceEditor) {
        val editingDeviceId = editingDevice?.id?.takeIf { it > 0L }
        DeviceEditorSheet(
            initialDevice = editingDevice,
            defaultCategory = newDeviceCategory,
            defaultStatus = newDeviceStatus,
            startInAiMode = editorStartInAiMode,
            aiEnabled = uiState.settings.aiEnabled,
            hasGeminiApiKey = uiState.hasGeminiApiKey,
            companionLink = editingDeviceId?.let { uiState.companionLinksByDeviceId[it] },
            onLinkBluetoothDevice = viewModel::linkBluetoothDevice,
            onUnlinkBluetoothDevice = viewModel::unlinkBluetoothDevice,
            onFetchAiSpecDraft = { name, cat, variantHint, constraints, onStage, onComplete ->
                viewModel.fetchAiSpecDraftWithHints(
                    deviceName = name,
                    targetCategory = cat,
                    variantHint = variantHint,
                    existingConstraints = constraints,
                    onStage = onStage,
                    onComplete = onComplete,
                )
            },
            onCancelAiSpecDraft = viewModel::cancelEditorAiFetch,
            onOpenSettings = {
                viewModel.cancelEditorAiFetch()
                showDeviceEditor = false
                viewModel.openSettings()
            },
            onDuplicate = { device ->
                viewModel.cancelEditorAiFetch()
                viewModel.duplicateDevice(device)
                showDeviceEditor = false
            },
            onDelete = { device ->
                viewModel.cancelEditorAiFetch()
                viewModel.deleteDevice(device)
                showDeviceEditor = false
            },
            onDismiss = {
                viewModel.cancelEditorAiFetch()
                showDeviceEditor = false
            },
            onSave = { device ->
                viewModel.cancelEditorAiFetch()
                viewModel.saveDevice(device)
                showDeviceEditor = false
            },
        )
    }

    pendingCrashReport?.let { crashRecord ->
        CrashReportDialog(
            record = crashRecord,
            onCopyReport = {
                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                val reportText = CrashReportStore.buildPlainTextReport(crashRecord)
                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("GadgetHub Crash Report", reportText))
                viewModel.showPlainMessage("クラッシュログをコピーしました")
            },
            onOpenGitHubIssue = {
                val url = CrashReportStore.buildGitHubIssueUrl(crashRecord)
                runCatching {
                    val intent = android.content.Intent(
                        android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse(url),
                    ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }.onFailure {
                    viewModel.showPlainMessage("ブラウザを起動できませんでした")
                }
            },
            onDismissAndClear = {
                CrashReportStore.clearPending(context)
                pendingCrashReport = null
            },
        )
    }
}
