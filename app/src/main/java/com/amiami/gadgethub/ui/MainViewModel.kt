package com.amiami.gadgethub.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.amiami.gadgethub.BuildConfig
import com.amiami.gadgethub.data.AccentColorPreset
import com.amiami.gadgethub.data.AiChatCodec
import com.amiami.gadgethub.data.AiChatMessageEntity
import com.amiami.gadgethub.data.AiChatThreadEntity
import com.amiami.gadgethub.data.AiDeviceSpecDraft
import com.amiami.gadgethub.data.AiGroundingFallbackPolicy
import com.amiami.gadgethub.data.ApkDownloadResult
import com.amiami.gadgethub.data.ApkInstallerHelper
import com.amiami.gadgethub.data.AppPreferencesRepository
import com.amiami.gadgethub.data.AppSettings
import com.amiami.gadgethub.data.AppThemeMode
import com.amiami.gadgethub.data.AppUpdateFetchResult
import com.amiami.gadgethub.data.AppUpdateService
import com.amiami.gadgethub.data.AppVersionComparator
import com.amiami.gadgethub.data.BackupArchiveFormat
import com.amiami.gadgethub.data.BackupRestoreMode
import com.amiami.gadgethub.data.CategorySpecsCodec
import com.amiami.gadgethub.data.CompareSpecDraft
import com.amiami.gadgethub.data.DarkBackgroundStyle
import com.amiami.gadgethub.data.DefaultRssFeeds
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceDetailStyle
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.data.GadgetBackupManager
import com.amiami.gadgethub.data.GadgetBackupPayload
import com.amiami.gadgethub.data.GadgetDatabase
import com.amiami.gadgethub.data.GadgetRepository
import com.amiami.gadgethub.data.GadgetZipBackupManager
import com.amiami.gadgethub.data.GeminiChatInlineImage
import com.amiami.gadgethub.data.GeminiChatService
import com.amiami.gadgethub.data.GeminiChatTurn
import com.amiami.gadgethub.data.GeminiConnectionTestResult
import com.amiami.gadgethub.data.GeminiModelOption
import com.amiami.gadgethub.data.GeminiModelPolicy
import com.amiami.gadgethub.data.GeminiSpecService
import com.amiami.gadgethub.data.GitHubApkAsset
import com.amiami.gadgethub.data.GitHubReleaseInfo
import com.amiami.gadgethub.data.InspectedBackupBundle
import com.amiami.gadgethub.data.NewsArticleEntity
import com.amiami.gadgethub.data.NewsCategories
import com.amiami.gadgethub.data.OwnershipHistoryEntity
import com.amiami.gadgethub.data.OwnershipHistoryFormatter
import com.amiami.gadgethub.data.PersistedCompareSlot
import com.amiami.gadgethub.data.RssFeedSource
import com.amiami.gadgethub.data.RssNewsRepository
import com.amiami.gadgethub.data.SecureApiKeyStore
import com.amiami.gadgethub.data.SpecDraftResult
import com.amiami.gadgethub.data.toBookmarkedNewsArticle
import com.amiami.gadgethub.data.toCompareSpecDraft
import com.amiami.gadgethub.ui.components.DeviceImageMemoryCache
import com.amiami.gadgethub.util.AiChatImageHelper
import com.amiami.gadgethub.util.AiErrorFormatter
import com.amiami.gadgethub.util.AppDeepLinkDestination
import com.amiami.gadgethub.util.AppShortcutManager
import com.amiami.gadgethub.util.CompareWeights
import com.amiami.gadgethub.util.DeviceFeatureTag
import com.amiami.gadgethub.util.NewsImageCache
import com.amiami.gadgethub.util.NewsSearchFilter
import com.amiami.gadgethub.util.PendingChatImage
import com.amiami.gadgethub.util.ScoreAxis
import com.amiami.gadgethub.util.SharedGadgetPayload
import com.amiami.gadgethub.bluetooth.CompanionBluetoothManager
import com.amiami.gadgethub.data.DeviceCompanionLinkEntity
import com.amiami.gadgethub.data.UpdateChannel
import com.amiami.gadgethub.notification.AppNotificationChannels
import com.amiami.gadgethub.notification.GadgetWorkScheduler
import com.amiami.gadgethub.notification.ProgressNotificationHelper
import com.amiami.gadgethub.notification.ReturnReminderWorker
import com.amiami.gadgethub.widget.GadgetWidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

enum class AppTab(val label: String) {
    HOME("ホーム"),
    DEVICES("一覧"),
    COMPARE("比較"),
}

enum class DedicatedRoute {
    NONE,
    SETTINGS,
    APP_UPDATE,
    ABOUT,
    HISTORY,
    NEWS,
    AI_CHAT,
    STATISTICS,
}

sealed interface AppNavigationEvent {
    data class OpenNewDeviceEditor(val defaultCategory: DeviceCategory = DeviceCategory.SMARTPHONE) : AppNavigationEvent
    data object OpenReturnDateDialog : AppNavigationEvent
    data object OpenAppUpdateCheck : AppNavigationEvent
    data class OpenSharedAiQuickAdd(val payload: SharedGadgetPayload) : AppNavigationEvent
    data class OpenSharedAiDisabledPrompt(val payload: SharedGadgetPayload) : AppNavigationEvent
}

enum class DeviceListFilter(val label: String) {
    OWNED("持ってる"),
    WISHLIST("ほしい"),
    PAST("持ってた"),
    ALL("すべて"),
}

enum class CompareSlotMode(val label: String) {
    OWNED_PICKER("一覧から選ぶ"),
    MODEL_INPUT("機種名を入力"),
}

enum class CompareDraftSource(val label: String) {
    OWNED("持ってる"),
    PRESET_MATCH("一覧から追加"),
    AI_DRAFT("AI下書き"),
    MANUAL_ENTRY("手入力"),
    EMPTY("未選択"),
}

data class CompareSlotState(
    val slotIndex: Int,
    val mode: CompareSlotMode = CompareSlotMode.OWNED_PICKER,
    val selectedDeviceId: Long? = null,
    val modelInputText: String = "",
    val spec: CompareSpecDraft = CompareSpecDraft(),
    val source: CompareDraftSource = CompareDraftSource.EMPTY,
)

internal fun CompareSlotState.toPersisted(): PersistedCompareSlot = PersistedCompareSlot(
    selectedDeviceId = selectedDeviceId,
    mode = mode.name,
    modelInputText = modelInputText,
    source = source.name,
    spec = spec,
)

internal fun resolvePersistedCompareSlots(
    saved: List<PersistedCompareSlot>,
    allDevices: List<DeviceEntity>,
): List<CompareSlotState> {
    val deviceById = allDevices.associateBy { it.id }
    val restored = mutableListOf<CompareSlotState>()
    for (entry in saved) {
        if (restored.size >= 3) break
        if (entry.selectedDeviceId != null) {
            val device = deviceById[entry.selectedDeviceId] ?: continue
            restored += CompareSlotState(
                slotIndex = restored.size,
                mode = CompareSlotMode.OWNED_PICKER,
                selectedDeviceId = device.id,
                modelInputText = device.name,
                spec = device.toCompareSpecDraft(),
                source = if (device.statusEnum == DeviceOwnershipStatus.OWNED) {
                    CompareDraftSource.OWNED
                } else {
                    CompareDraftSource.PRESET_MATCH
                },
            )
        } else if (entry.spec.name.isNotBlank()) {
            val mode = CompareSlotMode.entries.firstOrNull {
                it.name.equals(entry.mode, ignoreCase = true)
            } ?: CompareSlotMode.MODEL_INPUT
            val source = CompareDraftSource.entries.firstOrNull {
                it.name.equals(entry.source, ignoreCase = true)
            } ?: CompareDraftSource.MANUAL_ENTRY
            restored += CompareSlotState(
                slotIndex = restored.size,
                mode = mode,
                selectedDeviceId = null,
                modelInputText = entry.modelInputText.ifBlank { entry.spec.name },
                spec = entry.spec,
                source = source,
            )
        }
    }
    return restored
}

sealed interface SnackbarActionEvent {
    data class Plain(val message: String) : SnackbarActionEvent
    data class WithUndo(
        val message: String,
        val actionLabel: String = "元に戻す",
        val onUndo: () -> Unit,
    ) : SnackbarActionEvent
}

private data class LocalUiOverrides(
    val selectedTab: AppTab = AppTab.HOME,
    val detailDeviceId: Long? = null,
    val dedicatedRoute: DedicatedRoute = DedicatedRoute.NONE,
    val selectedNewsCategory: String = NewsCategories.ALL,
    val newsSearchQuery: String = "",
    val newsSelectedSource: String? = null,
    val deviceListFilter: DeviceListFilter = DeviceListFilter.OWNED,
    val deviceCategoryFilter: DeviceCategory? = null,
    val selectedFeatureTags: Set<DeviceFeatureTag> = emptySet(),
    val deviceSearchQuery: String = "",
    val compareDiffOnly: Boolean = false,
    val compareWeights: CompareWeights = CompareWeights(),
    val comparisonSlots: List<CompareSlotState> = emptyList(),
    val hasGeminiApiKey: Boolean = false,
    val isRefreshingNews: Boolean = false,
    val newsErrorMessage: String? = null,
    val availableGeminiModels: List<GeminiModelOption> = emptyList(),
    val isLoadingGeminiModels: Boolean = false,
    val geminiConnectionTest: GeminiConnectionTestResult? = null,
    val isTestingGeminiConnection: Boolean = false,
    val aiStatusMessage: String? = null,
    val aiFetchingCompareSlot: Int? = null,
    val isAiAddingCompareSlot: Boolean = false,
    val isAiCompletingDetail: Boolean = false,
    val pendingSharedPayload: SharedGadgetPayload? = null,
)

data class MainUiState(
    val isLoading: Boolean = true,
    val selectedTab: AppTab = AppTab.HOME,
    val detailDevice: DeviceEntity? = null,
    val dedicatedRoute: DedicatedRoute = DedicatedRoute.NONE,
    val isSettingsOpen: Boolean = false,
    val ownedDevices: List<DeviceEntity> = emptyList(),
    val wishlistDevices: List<DeviceEntity> = emptyList(),
    val pastDevices: List<DeviceEntity> = emptyList(),
    val archivedCount: Int = 0,
    val allDevices: List<DeviceEntity> = emptyList(),
    val filteredDevices: List<DeviceEntity> = emptyList(),
    val ownershipHistory: List<OwnershipHistoryEntity> = emptyList(),
    val deviceListFilter: DeviceListFilter = DeviceListFilter.OWNED,
    val deviceCategoryFilter: DeviceCategory? = null,
    val selectedFeatureTags: Set<DeviceFeatureTag> = emptySet(),
    val deviceSearchQuery: String = "",
    val allNews: List<NewsArticleEntity> = emptyList(),
    val filteredNews: List<NewsArticleEntity> = emptyList(),
    val bookmarkedNewsUrls: Set<String> = emptySet(),
    val bookmarkedNewsArticles: List<NewsArticleEntity> = emptyList(),
    val selectedNewsCategory: String = NewsCategories.ALL,
    val newsSearchQuery: String = "",
    val newsSelectedSource: String? = null,
    val settings: AppSettings = AppSettings(),
    val compareDiffOnly: Boolean = false,
    val compareWeights: CompareWeights = CompareWeights(),
    val comparisonSlots: List<CompareSlotState> = emptyList(),
    val hasGeminiApiKey: Boolean = false,
    val isRefreshingNews: Boolean = false,
    val newsErrorMessage: String? = null,
    val availableGeminiModels: List<GeminiModelOption> = emptyList(),
    val isLoadingGeminiModels: Boolean = false,
    val geminiConnectionTest: GeminiConnectionTestResult? = null,
    val isTestingGeminiConnection: Boolean = false,
    val aiStatusMessage: String? = null,
    val aiFetchingCompareSlot: Int? = null,
    val isAiAddingCompareSlot: Boolean = false,
    val isAiCompletingDetail: Boolean = false,
    val companionLinksByDeviceId: Map<Long, DeviceCompanionLinkEntity> = emptyMap(),
    val pendingSharedPayload: SharedGadgetPayload? = null,
)

data class AiChatUiState(
    val threads: List<AiChatThreadEntity> = emptyList(),
    val activeThreadId: Long? = null,
    val messages: List<AiChatMessageEntity> = emptyList(),
    val isGenerating: Boolean = false,
    val statusStageText: String? = null,
    val includeOwnedDevicesContext: Boolean = false,
)

enum class AppUpdateCheckStatus {
    IDLE,
    CHECKING,
    UP_TO_DATE,
    UPDATE_AVAILABLE,
    DOWNLOADING,
    READY_TO_INSTALL,
    NEEDS_INSTALL_PERMISSION,
    ERROR,
}

data class AppUpdateUiState(
    val currentVersionDisplay: String = AppVersionComparator.formatDisplayVersion(BuildConfig.VERSION_NAME),
    val status: AppUpdateCheckStatus = AppUpdateCheckStatus.IDLE,
    val latestRelease: GitHubReleaseInfo? = null,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long? = null,
    val downloadedApkPath: String? = null,
    val pendingAutoInstallTrigger: Long = 0L,
    val errorMessage: String? = null,
    val hasSilentUpdateAvailable: Boolean = false,
) {
    val progressFraction: Float?
        get() = totalBytes?.takeIf { it > 0L }?.let { total ->
            (downloadedBytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }

    val progressPercent: Int?
        get() = progressFraction?.let { (it * 100f).toInt().coerceIn(0, 100) }
}

private data class AiChatLocalState(
    val activeThreadId: Long? = null,
    val isGenerating: Boolean = false,
    val statusStageText: String? = null,
    val includeOwnedDevicesContext: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val preferencesRepository = AppPreferencesRepository(application)
    private val database = GadgetDatabase.getInstance(application)
    private val repository: GadgetRepository = GadgetRepository(
        deviceDao = database.deviceDao(),
        newsArticleDao = database.newsArticleDao(),
        ownershipHistoryDao = database.ownershipHistoryDao(),
        aiChatDao = database.aiChatDao(),
        preferencesRepository = preferencesRepository,
        companionLinkDao = database.companionLinkDao(),
    )
    private val apiKeyStore = SecureApiKeyStore(application)

    private val localOverrides = MutableStateFlow(
        LocalUiOverrides(hasGeminiApiKey = apiKeyStore.hasApiKey()),
    )
    private val aiChatLocalState = MutableStateFlow(AiChatLocalState())
    private val _snackbarEvents = MutableSharedFlow<SnackbarActionEvent>(extraBufferCapacity = 6)
    val snackbarEvents: SharedFlow<SnackbarActionEvent> = _snackbarEvents.asSharedFlow()

    private val _navigationEvents = MutableSharedFlow<AppNavigationEvent>(extraBufferCapacity = 4)
    val navigationEvents: SharedFlow<AppNavigationEvent> = _navigationEvents.asSharedFlow()

    private val _appUpdateState = MutableStateFlow(AppUpdateUiState())
    val appUpdateState: StateFlow<AppUpdateUiState> = _appUpdateState.asStateFlow()
    private var appUpdateCheckJob: Job? = null
    private val appUpdateCheckRequestId = AtomicLong(0L)

    private var compareSlotAiJob: Job? = null
    private val compareSlotAiRequestId = AtomicLong(0L)
    private var compareAddAiJob: Job? = null
    private val compareAddAiRequestId = AtomicLong(0L)
    private var detailAiJob: Job? = null
    private val detailAiRequestId = AtomicLong(0L)
    private var editorAiJob: Job? = null
    private val editorAiRequestId = AtomicLong(0L)
    private var isEditorAiFetchInFlight = false
    private var lastEditorAiQueryKey: String? = null
    private var lastEditorAiRequestTimeMs: Long = 0L
    private var aiChatJob: Job? = null
    private val aiChatRequestId = AtomicLong(0L)

    private val activeAiChatMessagesFlow = aiChatLocalState
        .map { it.activeThreadId }
        .distinctUntilChanged()
        .flatMapLatest { threadId ->
            if (threadId == null) flowOf(emptyList()) else repository.observeAiChatMessages(threadId)
        }

    val aiChatState: StateFlow<AiChatUiState> = combine(
        repository.aiChatThreads,
        activeAiChatMessagesFlow,
        aiChatLocalState,
    ) { threads, messages, local ->
        AiChatUiState(
            threads = threads,
            activeThreadId = local.activeThreadId,
            messages = messages,
            isGenerating = local.isGenerating,
            statusStageText = local.statusStageText,
            includeOwnedDevicesContext = local.includeOwnedDevicesContext,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AiChatUiState(),
    )

    private val devicesWithCompanionFlow = combine(
        repository.allDevices,
        repository.companionLinks,
    ) { allDevices, links ->
        allDevices to links.associateBy { it.deviceId }
    }

    val uiState: StateFlow<MainUiState> = combine(
        devicesWithCompanionFlow,
        repository.newsArticles,
        repository.historyEntries,
        repository.settings,
        localOverrides,
    ) { (allDevices, companionLinksByDeviceId), news, historyEntries, settings, overrides ->
        val activeOwned = allDevices.filter {
            it.statusEnum == DeviceOwnershipStatus.OWNED && !it.isArchived
        }
        val activeWishlist = allDevices.filter {
            it.statusEnum == DeviceOwnershipStatus.WISHLIST && !it.isArchived
        }
        val activePast = allDevices.filter {
            it.statusEnum == DeviceOwnershipStatus.PAST && !it.isArchived
        }
        val archivedCount = allDevices.count { it.isArchived }

        val includeArchived = DeviceFeatureTag.STORED in overrides.selectedFeatureTags
        val baseList = when (overrides.deviceListFilter) {
            DeviceListFilter.OWNED -> if (includeArchived) {
                allDevices.filter { it.statusEnum == DeviceOwnershipStatus.OWNED }
            } else {
                activeOwned
            }

            DeviceListFilter.WISHLIST -> if (includeArchived) {
                allDevices.filter { it.statusEnum == DeviceOwnershipStatus.WISHLIST }
            } else {
                activeWishlist
            }

            DeviceListFilter.PAST -> if (includeArchived) {
                allDevices.filter { it.statusEnum == DeviceOwnershipStatus.PAST }
            } else {
                activePast
            }

            DeviceListFilter.ALL -> if (includeArchived) {
                allDevices
            } else {
                allDevices.filter { !it.isArchived }
            }
        }

        val categoryFiltered = when (val catFilter = overrides.deviceCategoryFilter) {
            null -> baseList
            DeviceCategory.SMARTPHONE -> baseList.filter {
                it.categoryEnum == DeviceCategory.SMARTPHONE || it.categoryEnum == DeviceCategory.CANDIDATE
            }
            else -> baseList.filter { it.categoryEnum == catFilter }
        }

        val tagFiltered = if (overrides.selectedFeatureTags.isEmpty()) {
            categoryFiltered
        } else {
            categoryFiltered.filter { device ->
                overrides.selectedFeatureTags.all { tag -> tag.matches(device) }
            }
        }

        val query = overrides.deviceSearchQuery.trim().lowercase()
        val filteredDevices = if (query.isEmpty()) {
            tagFiltered
        } else {
            tagFiltered.filter { device ->
                val audioSearchBlob = if (device.isEarphones) {
                    val a = device.audioSpecs
                    "${a.subtypeLabel} ${a.fitTypeLabel} ${a.driverConfig} ${a.formatCodecsSummary()} ${a.formatAncSummary()} ${a.bluetoothVersion}".lowercase()
                } else {
                    ""
                }
                val watchSearchBlob = if (device.isSmartwatch) {
                    val w = device.watchSpecs
                    "${w.subtypeLabel} ${w.caseShapeLabel} ${w.caseSizeMm} ${w.watchOsLabel} ${w.nfcPaymentLabel} ${w.gpsTypeLabel} ${w.formatSensorsSummary()} ${w.waterDurability}".lowercase()
                } else {
                    ""
                }
                val pcSearchBlob = if (device.isPc) {
                    val p = device.pcSpecs
                    "${p.subtypeLabel} ${p.skuModelNumber} ${p.cpuModel} ${p.gpuModel} ${p.memoryCapacityGb} ${p.memoryType} ${p.storageSummary} ${p.osLabel} ${p.formatPortsSummary()} ${p.motherboardChipset}".lowercase()
                } else {
                    ""
                }
                device.name.lowercase().contains(query) ||
                    device.manufacturer.lowercase().contains(query) ||
                    device.categoryEnum.label.lowercase().contains(query) ||
                    device.role.lowercase().contains(query) ||
                    device.osRom.lowercase().contains(query) ||
                    device.modelNumber.lowercase().contains(query) ||
                    device.simInfo.lowercase().contains(query) ||
                    device.soc.lowercase().contains(query) ||
                    audioSearchBlob.contains(query) ||
                    watchSearchBlob.contains(query) ||
                    pcSearchBlob.contains(query)
            }
        }

        val visibleNews = NewsSearchFilter.excludeNgWords(news, settings.newsNgWords)
        val filteredNews = if (overrides.selectedNewsCategory == NewsCategories.ALL) {
            visibleNews
        } else {
            visibleNews.filter { it.category == overrides.selectedNewsCategory }
        }
        val bookmarkedUrls = settings.bookmarkedNews.map { it.sourceUrl }.toSet()
        val bookmarkedArticles = settings.bookmarkedNews
            .sortedByDescending { it.savedAt }
            .map { it.toNewsArticleEntity() }

        val resolvedSlots = overrides.comparisonSlots.mapIndexed { idx, slot ->
            val indexed = if (slot.slotIndex == idx) slot else slot.copy(slotIndex = idx)
            if (indexed.selectedDeviceId != null) {
                val latest = allDevices.firstOrNull { it.id == indexed.selectedDeviceId }
                if (latest != null) {
                    indexed.copy(
                        spec = latest.toCompareSpecDraft(),
                        source = if (latest.statusEnum == DeviceOwnershipStatus.OWNED) {
                            CompareDraftSource.OWNED
                        } else {
                            CompareDraftSource.PRESET_MATCH
                        },
                    )
                } else {
                    indexed
                }
            } else {
                indexed
            }
        }

        MainUiState(
            isLoading = false,
            selectedTab = overrides.selectedTab,
            detailDevice = overrides.detailDeviceId?.let { id -> allDevices.firstOrNull { it.id == id } },
            dedicatedRoute = overrides.dedicatedRoute,
            isSettingsOpen = overrides.dedicatedRoute == DedicatedRoute.SETTINGS,
            ownedDevices = activeOwned,
            wishlistDevices = activeWishlist,
            pastDevices = activePast,
            archivedCount = archivedCount,
            allDevices = allDevices,
            filteredDevices = filteredDevices,
            ownershipHistory = historyEntries,
            deviceListFilter = overrides.deviceListFilter,
            deviceCategoryFilter = overrides.deviceCategoryFilter,
            selectedFeatureTags = overrides.selectedFeatureTags,
            deviceSearchQuery = overrides.deviceSearchQuery,
            allNews = visibleNews,
            filteredNews = filteredNews,
            bookmarkedNewsUrls = bookmarkedUrls,
            bookmarkedNewsArticles = bookmarkedArticles,
            selectedNewsCategory = overrides.selectedNewsCategory,
            newsSearchQuery = overrides.newsSearchQuery,
            newsSelectedSource = overrides.newsSelectedSource,
            settings = settings,
            compareDiffOnly = overrides.compareDiffOnly,
            compareWeights = overrides.compareWeights,
            comparisonSlots = resolvedSlots,
            hasGeminiApiKey = overrides.hasGeminiApiKey,
            isRefreshingNews = overrides.isRefreshingNews,
            newsErrorMessage = overrides.newsErrorMessage,
            availableGeminiModels = overrides.availableGeminiModels.ifEmpty { settings.cachedGeminiModels },
            isLoadingGeminiModels = overrides.isLoadingGeminiModels,
            geminiConnectionTest = overrides.geminiConnectionTest,
            isTestingGeminiConnection = overrides.isTestingGeminiConnection,
            aiStatusMessage = overrides.aiStatusMessage,
            aiFetchingCompareSlot = overrides.aiFetchingCompareSlot,
            isAiAddingCompareSlot = overrides.isAiAddingCompareSlot,
            isAiCompletingDetail = overrides.isAiCompletingDetail,
            companionLinksByDeviceId = companionLinksByDeviceId,
            pendingSharedPayload = overrides.pendingSharedPayload,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MainUiState(),
    )

    init {
        AppNotificationChannels.ensureChannels(getApplication())
        viewModelScope.launch {
            repository.ensureSeeded()
            restoreSavedCompareSlots()
            refreshNews(manual = false)
        }
        viewModelScope.launch {
            repository.settings
                .map { it.aiEnabled }
                .distinctUntilChanged()
                .collect { aiEnabled ->
                    AppShortcutManager.syncShortcuts(getApplication(), aiEnabled)
                }
        }
        viewModelScope.launch {
            repository.settings
                .map { it.effectiveNotifyAppUpdates to it.effectiveNotifyReturnReminders }
                .distinctUntilChanged()
                .collect { (notifyUpdates, notifyReturns) ->
                    val appContext = getApplication<Application>()
                    GadgetWorkScheduler.syncAppUpdateWork(appContext, notifyUpdates)
                    GadgetWorkScheduler.syncReturnReminderWork(appContext, notifyReturns)
                }
        }
        viewModelScope.launch {
            CompanionBluetoothManager.reRegisterAllObservers(getApplication())
        }
        viewModelScope.launch {
            AppUpdateService.cleanupOldUpdates(getApplication<Application>().cacheDir)
            checkForAppUpdate(silent = true)
        }
    }

    private fun refreshWidgetsAsync() {
        viewModelScope.launch {
            GadgetWidgetUpdater.refreshAll(getApplication())
        }
    }

    private suspend fun restoreSavedCompareSlots() {
        val saved = repository.getSavedCompareSlots()
        if (saved.isEmpty()) return
        val devices = repository.getAllDevicesOnce()
        val restored = resolvePersistedCompareSlots(saved, devices)
        localOverrides.update { current ->
            if (current.comparisonSlots.isEmpty()) {
                current.copy(comparisonSlots = restored)
            } else {
                current
            }
        }
        if (restored.size != saved.size) {
            repository.saveCompareSlots(restored.map { it.toPersisted() })
        }
    }

    private fun persistCurrentCompareSlots() {
        val snapshot = localOverrides.value.comparisonSlots.map { it.toPersisted() }
        viewModelScope.launch {
            repository.saveCompareSlots(snapshot)
        }
    }

    fun selectTab(tab: AppTab) {
        cancelDetailAiComplete()
        if (tab != AppTab.COMPARE) {
            cancelCompareSlotAiFetch()
            cancelCompareAddAiFetch()
        }
        localOverrides.update {
            it.copy(
                selectedTab = tab,
                detailDeviceId = null,
                dedicatedRoute = DedicatedRoute.NONE,
            )
        }
    }

    fun openDeviceDetail(deviceId: Long) {
        if (localOverrides.value.detailDeviceId != deviceId) {
            cancelDetailAiComplete()
        }
        localOverrides.update { it.copy(detailDeviceId = deviceId, dedicatedRoute = DedicatedRoute.NONE) }
    }

    fun closeDeviceDetail() {
        cancelDetailAiComplete()
        localOverrides.update { it.copy(detailDeviceId = null) }
    }

    fun openSettings() {
        localOverrides.update { it.copy(dedicatedRoute = DedicatedRoute.SETTINGS) }
    }

    fun closeSettings() {
        localOverrides.update { it.copy(dedicatedRoute = DedicatedRoute.NONE) }
    }

    fun openAbout() {
        localOverrides.update { it.copy(dedicatedRoute = DedicatedRoute.ABOUT) }
    }

    fun closeAbout() {
        localOverrides.update { it.copy(dedicatedRoute = DedicatedRoute.SETTINGS) }
    }

    fun openAppUpdate() {
        localOverrides.update { it.copy(dedicatedRoute = DedicatedRoute.APP_UPDATE) }
    }

    fun closeAppUpdate() {
        localOverrides.update { it.copy(dedicatedRoute = DedicatedRoute.SETTINGS) }
    }

    fun openHistory() {
        localOverrides.update { it.copy(dedicatedRoute = DedicatedRoute.HISTORY, detailDeviceId = null) }
    }

    fun openNews() {
        localOverrides.update { it.copy(dedicatedRoute = DedicatedRoute.NEWS, detailDeviceId = null) }
    }

    fun openAiChat() {
        localOverrides.update { it.copy(dedicatedRoute = DedicatedRoute.AI_CHAT, detailDeviceId = null) }
    }

    fun openStatistics() {
        localOverrides.update { it.copy(dedicatedRoute = DedicatedRoute.STATISTICS, detailDeviceId = null) }
    }

    fun handleDeepLink(destination: AppDeepLinkDestination) {
        viewModelScope.launch {
            when (destination) {
                AppDeepLinkDestination.News -> openNews()
                AppDeepLinkDestination.Compare -> selectTab(AppTab.COMPARE)
                AppDeepLinkDestination.Statistics -> openStatistics()
                is AppDeepLinkDestination.AddDevice -> {
                    selectTab(AppTab.DEVICES)
                    _navigationEvents.tryEmit(AppNavigationEvent.OpenNewDeviceEditor(destination.defaultCategory))
                }
                AppDeepLinkDestination.AiChat -> {
                    val aiEnabled = repository.settings.first().aiEnabled
                    if (aiEnabled) {
                        openAiChat()
                    } else {
                        openSettings()
                        _snackbarEvents.tryEmit(
                            SnackbarActionEvent.Plain("AI機能がOFFのため設定から有効にしてください"),
                        )
                    }
                }
                AppDeepLinkDestination.SettingsAiGuide -> {
                    openSettings()
                    _snackbarEvents.tryEmit(
                        SnackbarActionEvent.Plain("AI機能がOFFのため設定から有効にしてください"),
                    )
                }
                is AppDeepLinkDestination.DeviceDetail -> {
                    val exists = repository.getAllDevicesOnce().any { it.id == destination.deviceId }
                    if (exists) {
                        openDeviceDetail(destination.deviceId)
                    } else {
                        selectTab(AppTab.DEVICES)
                        _snackbarEvents.tryEmit(
                            SnackbarActionEvent.Plain("指定された端末が見つかりませんでした"),
                        )
                    }
                }
                AppDeepLinkDestination.ReturnSettings -> {
                    openSettings()
                    _navigationEvents.tryEmit(AppNavigationEvent.OpenReturnDateDialog)
                }
                AppDeepLinkDestination.Home -> {
                    selectTab(AppTab.HOME)
                }
                AppDeepLinkDestination.UpdateCheck -> {
                    openAppUpdate()
                    _navigationEvents.tryEmit(AppNavigationEvent.OpenAppUpdateCheck)
                }
                is AppDeepLinkDestination.SharedContent -> {
                    cancelEditorAiFetch()
                    localOverrides.update { it.copy(pendingSharedPayload = destination.payload) }
                }
            }
        }
    }

    fun clearPendingSharedPayload() {
        cancelEditorAiFetch()
        localOverrides.update { it.copy(pendingSharedPayload = null) }
    }

    fun closeDedicatedRoute() {
        if (localOverrides.value.dedicatedRoute == DedicatedRoute.AI_CHAT) {
            cancelAiChatGeneration()
        }
        localOverrides.update { it.copy(dedicatedRoute = DedicatedRoute.NONE) }
    }

    fun selectNewsCategory(category: String) {
        localOverrides.update { it.copy(selectedNewsCategory = category) }
    }

    fun updateNewsSearchQuery(query: String) {
        localOverrides.update { it.copy(newsSearchQuery = query) }
    }

    fun selectNewsSource(source: String?) {
        localOverrides.update { it.copy(newsSelectedSource = source) }
    }

    fun resetNewsSearchFilters() {
        localOverrides.update {
            it.copy(
                selectedNewsCategory = NewsCategories.ALL,
                newsSearchQuery = "",
                newsSelectedSource = null,
            )
        }
    }

    fun selectDeviceListFilter(filter: DeviceListFilter) {
        localOverrides.update { it.copy(deviceListFilter = filter) }
    }

    fun selectDeviceCategoryFilter(category: DeviceCategory?) {
        localOverrides.update { it.copy(deviceCategoryFilter = category) }
    }

    fun toggleFeatureTag(tag: DeviceFeatureTag) {
        localOverrides.update { current ->
            val next = if (tag in current.selectedFeatureTags) {
                current.selectedFeatureTags - tag
            } else {
                current.selectedFeatureTags + tag
            }
            current.copy(selectedFeatureTags = next)
        }
    }

    fun clearFeatureTags() {
        localOverrides.update { it.copy(selectedFeatureTags = emptySet()) }
    }

    fun updateDeviceSearchQuery(query: String) {
        localOverrides.update { it.copy(deviceSearchQuery = query) }
    }

    fun saveDevice(device: DeviceEntity) {
        viewModelScope.launch {
            val isNew = device.id == 0L
            val savedId = repository.saveDevice(device)
            repository.pruneNotifiedReturnMilestonesForTarget(
                targetKey = ReturnReminderWorker.deviceReturnTargetKey(savedId),
                newDateIso = device.returnDueDate,
            )
            if (device.imagePath.isNotBlank()) {
                DeviceImageMemoryCache.invalidatePath(device.imagePath)
            }
            refreshWidgetsAsync()
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.Plain(
                    if (isNew) "「${device.name}」を追加しました" else "「${device.name}」を更新しました",
                ),
            )
        }
    }

    fun updateDeviceImage(device: DeviceEntity, newImagePath: String) {
        val oldPath = device.imagePath
        val oldWasLocalFile = oldPath.isNotBlank() && !com.amiami.gadgethub.data.DeviceIllustrationPreset.isPresetUri(oldPath)
        val newIsPreset = com.amiami.gadgethub.data.DeviceIllustrationPreset.isPresetUri(newImagePath)
        viewModelScope.launch {
            repository.saveDevice(
                device.copy(
                    imagePath = newImagePath,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
            if (oldWasLocalFile) {
                DeviceImageMemoryCache.invalidatePath(oldPath)
            }
            if (newImagePath.isNotBlank() && !newIsPreset) {
                DeviceImageMemoryCache.invalidatePath(newImagePath)
            }
            if (oldWasLocalFile && oldPath != newImagePath) {
                com.amiami.gadgethub.util.DeviceImageProcessor.deleteManagedImageIfExists(
                    getApplication(),
                    oldPath,
                )
            }
            refreshWidgetsAsync()
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.Plain(
                    when {
                        newImagePath.isBlank() -> "「${device.name}」の画像を削除しました"
                        newIsPreset -> "「${device.name}」の端末イラストを保存しました"
                        else -> "「${device.name}」の画像を保存しました"
                    },
                ),
            )
        }
    }

    fun duplicateDevice(device: DeviceEntity) {
        viewModelScope.launch {
            val copyEntity = device.copy(
                id = 0L,
                name = "${device.name}（コピー）",
                isArchived = false,
                updatedAt = System.currentTimeMillis(),
            )
            repository.saveDevice(copyEntity)
            refreshWidgetsAsync()
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.Plain("「${device.name}」を複製しました"),
            )
        }
    }

    fun toggleArchiveDevice(device: DeviceEntity) {
        val previous = device
        val nextArchived = !device.isArchived
        val updated = device.copy(
            isArchived = nextArchived,
            role = if (nextArchived && !device.role.contains("保管")) {
                if (device.role.isBlank()) "保管中" else "${device.role}・保管中"
            } else if (!nextArchived) {
                device.role.replace("・保管中", "").replace("保管中", "").trim()
            } else {
                device.role
            },
            updatedAt = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            repository.saveDevice(updated)
            refreshWidgetsAsync()
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.WithUndo(
                    message = if (nextArchived) {
                        "「${device.name}」を保管中へ移動しました"
                    } else {
                        "「${device.name}」を一覧へ戻しました"
                    },
                    onUndo = {
                        viewModelScope.launch {
                            repository.saveDevice(previous)
                            refreshWidgetsAsync()
                        }
                    },
                ),
            )
        }
    }

    fun setDeviceStatus(device: DeviceEntity, newStatus: DeviceOwnershipStatus) {
        if (device.statusEnum == newStatus && !device.isArchived) return
        val previous = device
        val updated = device.copy(
            ownershipStatus = newStatus.name,
            isOwned = newStatus == DeviceOwnershipStatus.OWNED,
            isArchived = false,
            category = if (newStatus == DeviceOwnershipStatus.WISHLIST &&
                device.categoryEnum == DeviceCategory.CANDIDATE
            ) {
                DeviceCategory.CANDIDATE.name
            } else if (newStatus != DeviceOwnershipStatus.WISHLIST &&
                device.categoryEnum == DeviceCategory.CANDIDATE
            ) {
                DeviceCategory.SMARTPHONE.name
            } else {
                device.category
            },
            updatedAt = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            repository.saveDevice(updated)
            refreshWidgetsAsync()
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.WithUndo(
                    message = "「${device.name}」を「${newStatus.label}」へ変更しました",
                    onUndo = {
                        viewModelScope.launch {
                            repository.saveDevice(previous)
                            refreshWidgetsAsync()
                        }
                    },
                ),
            )
        }
    }

    fun cycleDeviceStatus(device: DeviceEntity) {
        val next = when (device.statusEnum) {
            DeviceOwnershipStatus.OWNED -> DeviceOwnershipStatus.WISHLIST
            DeviceOwnershipStatus.WISHLIST -> DeviceOwnershipStatus.PAST
            DeviceOwnershipStatus.PAST -> DeviceOwnershipStatus.OWNED
        }
        setDeviceStatus(device, next)
    }

    fun deleteDevice(device: DeviceEntity) {
        val deletedBackup = device
        viewModelScope.launch {
            repository.deleteDevice(device)
            localOverrides.update { current ->
                val clearedDetail = if (current.detailDeviceId == device.id) null else current.detailDeviceId
                val updatedSlots = current.comparisonSlots
                    .filterNot { it.selectedDeviceId == device.id }
                    .mapIndexed { idx, slot -> slot.copy(slotIndex = idx) }
                current.copy(detailDeviceId = clearedDetail, comparisonSlots = updatedSlots)
            }
            persistCurrentCompareSlots()
            refreshWidgetsAsync()
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.WithUndo(
                    message = "「${device.name}」を削除しました",
                    onUndo = {
                        viewModelScope.launch {
                            repository.saveDevice(deletedBackup.copy(id = 0L))
                            refreshWidgetsAsync()
                        }
                    },
                ),
            )
        }
    }

    fun addDeviceToCompare(device: DeviceEntity, switchToCompareTab: Boolean = false) {
        var replaced = false
        localOverrides.update { current ->
            val slots = current.comparisonSlots.toMutableList()
            val existingIdx = slots.indexOfFirst { it.selectedDeviceId == device.id }
            val newSource = if (device.statusEnum == DeviceOwnershipStatus.OWNED) {
                CompareDraftSource.OWNED
            } else {
                CompareDraftSource.PRESET_MATCH
            }
            val newSlot = CompareSlotState(
                slotIndex = if (existingIdx >= 0) existingIdx else slots.size.coerceAtMost(2),
                mode = CompareSlotMode.OWNED_PICKER,
                selectedDeviceId = device.id,
                modelInputText = device.name,
                spec = device.toCompareSpecDraft(),
                source = newSource,
            )
            when {
                existingIdx >= 0 -> slots[existingIdx] = newSlot
                slots.size < 3 -> slots.add(newSlot)
                else -> {
                    slots[2] = newSlot.copy(slotIndex = 2)
                    replaced = true
                }
            }
            current.copy(
                selectedTab = if (switchToCompareTab) AppTab.COMPARE else current.selectedTab,
                detailDeviceId = if (switchToCompareTab) null else current.detailDeviceId,
                comparisonSlots = slots.mapIndexed { idx, slot -> slot.copy(slotIndex = idx) },
            )
        }
        persistCurrentCompareSlots()
        val msg = if (replaced) {
            "「${device.name}」を比較 3 に入れ替えました"
        } else {
            "「${device.name}」を比較に追加しました"
        }
        _snackbarEvents.tryEmit(SnackbarActionEvent.Plain(msg))
    }

    fun sendDeviceToCompare(device: DeviceEntity) {
        addDeviceToCompare(device = device, switchToCompareTab = true)
    }

    fun removeCompareSlot(slotIndex: Int) {
        val fetching = localOverrides.value.aiFetchingCompareSlot
        if (fetching != null && fetching >= slotIndex) {
            cancelCompareSlotAiFetch()
        }
        localOverrides.update { current ->
            if (slotIndex !in current.comparisonSlots.indices) return@update current
            val remaining = current.comparisonSlots
                .filterIndexed { idx, _ -> idx != slotIndex }
                .mapIndexed { idx, slot -> slot.copy(slotIndex = idx) }
            current.copy(comparisonSlots = remaining)
        }
        persistCurrentCompareSlots()
    }

    fun setCompareSlotMode(slotIndex: Int, mode: CompareSlotMode) {
        if (localOverrides.value.aiFetchingCompareSlot == slotIndex && mode != CompareSlotMode.MODEL_INPUT) {
            cancelCompareSlotAiFetch()
        }
        localOverrides.update { current ->
            val updated = current.comparisonSlots.mapIndexed { idx, slot ->
                if (idx == slotIndex) slot.copy(mode = mode) else slot
            }
            current.copy(comparisonSlots = updated)
        }
        persistCurrentCompareSlots()
    }

    fun selectOwnedDeviceForSlot(slotIndex: Int, device: DeviceEntity) {
        if (localOverrides.value.aiFetchingCompareSlot == slotIndex) {
            cancelCompareSlotAiFetch()
        }
        localOverrides.update { current ->
            val updated = current.comparisonSlots.mapIndexed { idx, slot ->
                if (idx == slotIndex) {
                    slot.copy(
                        mode = CompareSlotMode.OWNED_PICKER,
                        selectedDeviceId = device.id,
                        modelInputText = device.name,
                        spec = device.toCompareSpecDraft(),
                        source = if (device.statusEnum == DeviceOwnershipStatus.OWNED) {
                            CompareDraftSource.OWNED
                        } else {
                            CompareDraftSource.PRESET_MATCH
                        },
                    )
                } else {
                    slot
                }
            }
            current.copy(comparisonSlots = updated)
        }
        persistCurrentCompareSlots()
    }

    fun updateSlotModelInputText(slotIndex: Int, text: String) {
        localOverrides.update { current ->
            val updated = current.comparisonSlots.mapIndexed { idx, slot ->
                if (idx == slotIndex) slot.copy(modelInputText = text) else slot
            }
            current.copy(comparisonSlots = updated)
        }
    }

    fun applyModelNameToSlot(slotIndex: Int, rawName: String) {
        val trimmed = rawName.trim()
        if (trimmed.isEmpty()) return
        if (localOverrides.value.aiFetchingCompareSlot == slotIndex) {
            cancelCompareSlotAiFetch()
        }
        viewModelScope.launch {
            val result = repository.resolveSpecDraft(trimmed)
            localOverrides.update { current ->
                val updated = current.comparisonSlots.mapIndexed { idx, slot ->
                    if (idx != slotIndex) {
                        slot
                    } else {
                        when (result) {
                            is SpecDraftResult.MatchedLocal -> slot.copy(
                                mode = CompareSlotMode.MODEL_INPUT,
                                selectedDeviceId = null,
                                modelInputText = result.matchedName,
                                spec = result.draft,
                                source = if (result.isOwnedDevice) {
                                    CompareDraftSource.OWNED
                                } else {
                                    CompareDraftSource.PRESET_MATCH
                                },
                            )

                            is SpecDraftResult.ManualScaffold -> slot.copy(
                                mode = CompareSlotMode.MODEL_INPUT,
                                selectedDeviceId = null,
                                modelInputText = result.modelName,
                                spec = result.draft,
                                source = CompareDraftSource.MANUAL_ENTRY,
                            )
                        }
                    }
                }
                current.copy(comparisonSlots = updated)
            }
            persistCurrentCompareSlots()
            when (result) {
                is SpecDraftResult.MatchedLocal ->
                    _snackbarEvents.tryEmit(
                        SnackbarActionEvent.Plain("プリセット「${result.matchedName}」を自動反映しました"),
                    )
                is SpecDraftResult.ManualScaffold ->
                    _snackbarEvents.tryEmit(
                        SnackbarActionEvent.Plain("「${result.modelName}」の手入力枠を作成しました"),
                    )
            }
        }
    }

    fun updateSlotManualSpec(slotIndex: Int, spec: CompareSpecDraft) {
        if (localOverrides.value.aiFetchingCompareSlot == slotIndex) {
            cancelCompareSlotAiFetch()
        }
        localOverrides.update { current ->
            val updated = current.comparisonSlots.mapIndexed { idx, slot ->
                if (idx == slotIndex) {
                    slot.copy(
                        selectedDeviceId = null,
                        modelInputText = spec.name,
                        spec = spec,
                        source = CompareDraftSource.MANUAL_ENTRY,
                    )
                } else {
                    slot
                }
            }
            current.copy(comparisonSlots = updated)
        }
        persistCurrentCompareSlots()
    }

    fun saveSlotDraftAsCandidate(slotIndex: Int) {
        val slot = uiState.value.comparisonSlots.getOrNull(slotIndex) ?: return
        val draft = slot.spec
        if (draft.name.isBlank()) return
        viewModelScope.launch {
            val savedCategory = when {
                draft.isEarphones -> DeviceCategory.EARPHONES
                draft.isSmartwatch -> DeviceCategory.SMARTWATCH
                draft.isPc -> DeviceCategory.PC
                else -> draft.category
            }
            val newEntity = DeviceEntity(
                name = draft.name.trim(),
                category = savedCategory.name,
                isOwned = false,
                ownershipStatus = DeviceOwnershipStatus.WISHLIST.name,
                role = "ほしい",
                manufacturer = draft.manufacturer,
                osRom = draft.osRom,
                displaySpec = draft.displaySpec,
                soc = draft.soc,
                memoryStorage = draft.memoryStorage,
                battery = draft.battery,
                charging = draft.charging,
                weight = draft.weight,
                simInfo = draft.simInfo,
                felicaSupport = draft.felicaSupport,
                speaker = draft.speaker,
                waterResistance = draft.waterResistance,
                cameraRear = draft.cameraRear,
                cameraFront = draft.cameraFront,
                referencePrice = draft.referencePrice,
                freeMemo = draft.notes,
                colorName = "グレー",
                colorHex = 0xFF5D6670L,
                isAiDraft = slot.source == CompareDraftSource.AI_DRAFT,
                categorySpecsJson = when (savedCategory) {
                    DeviceCategory.EARPHONES -> CategorySpecsCodec.encodeAudioSpecs(draft.audioSpecs)
                    DeviceCategory.SMARTWATCH -> CategorySpecsCodec.encodeWatchSpecs(draft.watchSpecs)
                    DeviceCategory.PC -> CategorySpecsCodec.encodePcSpecs(draft.pcSpecs)
                    else -> null
                },
            )
            repository.saveDevice(newEntity)
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.Plain("「${newEntity.name}」を「ほしい」に保存しました"),
            )
        }
    }

    fun setCompareDiffOnly(diffOnly: Boolean) {
        localOverrides.update { it.copy(compareDiffOnly = diffOnly) }
    }

    fun updateCompareWeight(axis: ScoreAxis, value: Float) {
        localOverrides.update { current ->
            current.copy(compareWeights = current.compareWeights.updated(axis, value))
        }
    }

    fun applyCompareWeights(weights: CompareWeights) {
        localOverrides.update { current ->
            current.copy(compareWeights = weights)
        }
    }

    fun addNewsNgWord(rawWord: String) {
        val word = rawWord.trim()
        if (word.isEmpty()) return
        viewModelScope.launch {
            val current = repository.settings.first().newsNgWords
            if (current.any { it.equals(word, ignoreCase = true) }) {
                _snackbarEvents.tryEmit(SnackbarActionEvent.Plain("「$word」はすでに登録済みです"))
                return@launch
            }
            repository.saveNewsNgWords(current + word)
            _snackbarEvents.tryEmit(SnackbarActionEvent.Plain("NGワードに「$word」を追加しました"))
        }
    }

    fun removeNewsNgWord(word: String) {
        viewModelScope.launch {
            val current = repository.settings.first().newsNgWords
            val updated = current.filterNot { it.equals(word, ignoreCase = true) }
            repository.saveNewsNgWords(updated)
            _snackbarEvents.tryEmit(SnackbarActionEvent.Plain("NGワード「$word」を削除しました"))
        }
    }

    fun toggleNewsBookmark(article: NewsArticleEntity) {
        val url = article.sourceUrl.trim()
        if (url.isEmpty()) return
        viewModelScope.launch {
            val current = repository.settings.first().bookmarkedNews
            val exists = current.any { it.sourceUrl == url }
            val updated = if (exists) {
                current.filterNot { it.sourceUrl == url }
            } else {
                listOf(article.toBookmarkedNewsArticle()) + current
            }
            repository.saveBookmarkedNews(updated)
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.Plain(
                    if (exists) "保存済みから外しました" else "記事を「保存済み」に追加しました",
                ),
            )
        }
    }

    fun resetCompareConditions() {
        localOverrides.update { current ->
            current.copy(
                compareDiffOnly = false,
                compareWeights = CompareWeights(),
            )
        }
        _snackbarEvents.tryEmit(SnackbarActionEvent.Plain("重視度を初期値に戻しました"))
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDynamicColorEnabled(enabled)
            refreshWidgetsAsync()
        }
    }

    fun setAccentPreset(preset: AccentColorPreset) {
        viewModelScope.launch {
            repository.setAccentPreset(preset)
            refreshWidgetsAsync()
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
            refreshWidgetsAsync()
        }
    }

    fun setDarkBackgroundStyle(style: DarkBackgroundStyle) {
        viewModelScope.launch {
            repository.setDarkBackgroundStyle(style)
            refreshWidgetsAsync()
        }
    }

    fun setDeviceDetailStyle(style: DeviceDetailStyle) {
        viewModelScope.launch {
            repository.setDeviceDetailStyle(style)
        }
    }

    fun setDeviceDetailStyleOverride(device: DeviceEntity, style: DeviceDetailStyle?) {
        val nextRaw = style?.name ?: ""
        if (device.detailStyleOverride == nextRaw) return
        viewModelScope.launch {
            repository.saveDevice(
                device.copy(
                    detailStyleOverride = nextRaw,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
            val label = style?.label ?: "標準設定に従う"
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.Plain("「${device.name}」のスタイルを「$label」に設定しました"),
            )
        }
    }

    fun updateColorOsHeroBgPath(newPath: String) {
        val oldPath = uiState.value.settings.colorOsHeroBgPath
        viewModelScope.launch {
            repository.setColorOsHeroBgPath(newPath)
            if (oldPath.isNotBlank() && oldPath != newPath) {
                com.amiami.gadgethub.util.DeviceImageProcessor.deleteColorOsHeroBgIfExists(getApplication(), oldPath)
            }
            if (newPath.isNotBlank()) {
                _snackbarEvents.tryEmit(SnackbarActionEvent.Plain("ColorOSヒーロー背景を更新しました"))
            }
        }
    }

    fun setColorOsHeroBgScrimAlpha(alpha: Float) {
        viewModelScope.launch {
            repository.setColorOsHeroBgScrimAlpha(alpha)
        }
    }

    fun resetColorOsHeroBackground() {
        val oldPath = uiState.value.settings.colorOsHeroBgPath
        viewModelScope.launch {
            repository.resetColorOsHeroBackground()
            if (oldPath.isNotBlank()) {
                com.amiami.gadgethub.util.DeviceImageProcessor.deleteColorOsHeroBgIfExists(getApplication(), oldPath)
            }
            _snackbarEvents.tryEmit(SnackbarActionEvent.Plain("ColorOSヒーロー背景をデフォルトに戻しました"))
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHapticsEnabled(enabled)
        }
    }

    fun setExpressiveMotionEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setExpressiveMotionEnabled(enabled)
        }
    }

    fun setAiEnabled(enabled: Boolean) {
        if (!enabled) {
            cancelCompareSlotAiFetch()
            cancelCompareAddAiFetch()
            cancelDetailAiComplete()
            cancelEditorAiFetch()
            cancelAiChatGeneration()
            if (localOverrides.value.dedicatedRoute == DedicatedRoute.AI_CHAT) {
                localOverrides.update { it.copy(dedicatedRoute = DedicatedRoute.NONE) }
            }
        }
        AppShortcutManager.syncShortcuts(getApplication(), enabled)
        viewModelScope.launch {
            repository.setAiEnabled(enabled)
        }
    }

    fun setNeuralGlowEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNeuralGlowEnabled(enabled)
        }
    }

    fun saveGeminiApiKey(rawKey: String) {
        apiKeyStore.saveApiKey(rawKey)
        val configured = apiKeyStore.hasApiKey()
        localOverrides.update {
            it.copy(
                hasGeminiApiKey = configured,
                geminiConnectionTest = null,
            )
        }
        _snackbarEvents.tryEmit(
            SnackbarActionEvent.Plain(
                if (configured) "Gemini APIキーを端末内に暗号化保存しました" else "APIキーをクリアしました",
            ),
        )
    }

    fun clearGeminiApiKey() {
        apiKeyStore.clearApiKey()
        localOverrides.update {
            it.copy(
                hasGeminiApiKey = false,
                geminiConnectionTest = null,
                availableGeminiModels = emptyList(),
            )
        }
        viewModelScope.launch {
            repository.saveCachedGeminiModels(emptyList())
        }
        _snackbarEvents.tryEmit(SnackbarActionEvent.Plain("Gemini APIキーを削除しました"))
    }

    fun setGeminiModelId(modelId: String) {
        val cleaned = modelId.trim().removePrefix("models/")
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            repository.setGeminiModelId(cleaned)
            localOverrides.update { it.copy(geminiConnectionTest = null) }
            _snackbarEvents.tryEmit(SnackbarActionEvent.Plain("モデルを「$cleaned」に設定しました"))
        }
    }

    fun setGeminiGroundingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setGeminiGroundingEnabled(enabled)
        }
    }

    fun setGeminiThinkingLevel(level: com.amiami.gadgethub.data.GeminiThinkingLevel) {
        viewModelScope.launch {
            repository.setGeminiThinkingLevel(level)
        }
    }

    fun togglePinnedAiChatThread(threadId: Long) {
        viewModelScope.launch {
            repository.togglePinnedAiChatThread(threadId)
        }
    }

    fun setAiAutoFallbackPersistModel(persist: Boolean) {
        viewModelScope.launch {
            repository.setAiAutoFallbackPersistModel(persist)
        }
    }

    private fun resolveFlashLiteFallbackModelId(): String {
        val known = localOverrides.value.availableGeminiModels
            .ifEmpty { uiState.value.settings.cachedGeminiModels }
        return GeminiModelPolicy.resolveFlashLiteFallbackModelId(known)
    }

    private fun persistFallbackModelIfEnabled(
        didFallback: Boolean,
        resolvedModelId: String,
        persistEnabled: Boolean,
    ) {
        if (didFallback && persistEnabled && resolvedModelId.isNotBlank()) {
            viewModelScope.launch {
                repository.setGeminiModelId(resolvedModelId)
            }
        }
    }

    fun fetchAvailableGeminiModels() {
        if (localOverrides.value.isLoadingGeminiModels) return
        val key = apiKeyStore.getApiKey()
        if (key.isBlank()) {
            _snackbarEvents.tryEmit(SnackbarActionEvent.Plain("先にGemini APIキーを保存してください"))
            return
        }
        viewModelScope.launch {
            localOverrides.update { it.copy(isLoadingGeminiModels = true) }
            val result = GeminiSpecService.listAvailableModels(key)
            result.onSuccess { models ->
                repository.saveCachedGeminiModels(models)
                localOverrides.update {
                    it.copy(
                        isLoadingGeminiModels = false,
                        availableGeminiModels = models,
                    )
                }
            }.onFailure { err ->
                localOverrides.update { it.copy(isLoadingGeminiModels = false) }
                _snackbarEvents.tryEmit(
                    SnackbarActionEvent.Plain(err.message ?: "モデル一覧を取得できませんでした"),
                )
            }
        }
    }

    fun testGeminiConnection() {
        if (localOverrides.value.isTestingGeminiConnection) return
        val key = apiKeyStore.getApiKey()
        val settings = uiState.value.settings
        val modelId = settings.geminiModelId
        if (key.isBlank()) {
            localOverrides.update {
                it.copy(geminiConnectionTest = GeminiConnectionTestResult(false, "APIキーが未設定です"))
            }
            return
        }
        viewModelScope.launch {
            localOverrides.update {
                it.copy(
                    isTestingGeminiConnection = true,
                    geminiConnectionTest = null,
                )
            }
            val result = GeminiSpecService.testConnection(
                apiKey = key,
                modelId = modelId,
                useGrounding = settings.geminiGroundingEnabled,
            )
            localOverrides.update {
                it.copy(
                    isTestingGeminiConnection = false,
                    geminiConnectionTest = result,
                )
            }
        }
    }

    fun cancelCompareAddAiFetch() {
        compareAddAiRequestId.incrementAndGet()
        compareAddAiJob?.cancel()
        compareAddAiJob = null
        localOverrides.update { current ->
            if (!current.isAiAddingCompareSlot) {
                current
            } else {
                current.copy(
                    isAiAddingCompareSlot = false,
                    aiStatusMessage = if (current.aiFetchingCompareSlot == null && !current.isAiCompletingDetail) {
                        null
                    } else {
                        current.aiStatusMessage
                    },
                )
            }
        }
    }

    fun cancelCompareSlotAiFetch() {
        compareSlotAiRequestId.incrementAndGet()
        compareSlotAiJob?.cancel()
        compareSlotAiJob = null
        localOverrides.update { current ->
            if (current.aiFetchingCompareSlot == null) {
                current
            } else {
                current.copy(
                    aiFetchingCompareSlot = null,
                    aiStatusMessage = if (!current.isAiAddingCompareSlot && !current.isAiCompletingDetail) {
                        null
                    } else {
                        current.aiStatusMessage
                    },
                )
            }
        }
    }

    fun cancelDetailAiComplete() {
        detailAiRequestId.incrementAndGet()
        detailAiJob?.cancel()
        detailAiJob = null
        localOverrides.update { current ->
            if (!current.isAiCompletingDetail) {
                current
            } else {
                current.copy(
                    isAiCompletingDetail = false,
                    aiStatusMessage = if (current.aiFetchingCompareSlot == null && !current.isAiAddingCompareSlot) {
                        null
                    } else {
                        current.aiStatusMessage
                    },
                )
            }
        }
    }

    fun cancelEditorAiFetch() {
        editorAiRequestId.incrementAndGet()
        editorAiJob?.cancel()
        editorAiJob = null
        isEditorAiFetchInFlight = false
    }

    fun fetchAiSpecAndAddCompareSlot(
        rawName: String,
        onAdded: () -> Unit = {},
    ) {
        if (localOverrides.value.comparisonSlots.size >= 3) return
        val query = rawName.trim()
        if (query.isEmpty()) return
        val key = apiKeyStore.getApiKey()
        if (key.isBlank()) {
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.Plain("設定画面でGemini APIキーを入力するとAIで追加できます"),
            )
            return
        }
        val settings = uiState.value.settings
        compareAddAiJob?.cancel()
        val requestId = compareAddAiRequestId.incrementAndGet()
        compareAddAiJob = viewModelScope.launch {
            localOverrides.update {
                it.copy(
                    isAiAddingCompareSlot = true,
                    aiStatusMessage = "スペックを取得しています…",
                )
            }
            try {
                val existingSlots = localOverrides.value.comparisonSlots
                val inferredCategory: DeviceCategory? = when {
                    existingSlots.isNotEmpty() && existingSlots.all { it.spec.category == DeviceCategory.EARPHONES } ->
                        DeviceCategory.EARPHONES
                    existingSlots.isNotEmpty() && existingSlots.all { it.spec.category == DeviceCategory.SMARTWATCH } ->
                        DeviceCategory.SMARTWATCH
                    existingSlots.isNotEmpty() && existingSlots.all { it.spec.category == DeviceCategory.PC } ->
                        DeviceCategory.PC
                    else -> null
                }
                val result = GeminiSpecService.fetchDeviceSpec(
                    apiKey = key,
                    modelId = settings.geminiModelId,
                    deviceName = query,
                    useGrounding = settings.geminiGroundingEnabled,
                    targetCategory = inferredCategory,
                    fallbackModelId = resolveFlashLiteFallbackModelId(),
                    onStageChange = { stage ->
                        if (compareAddAiRequestId.get() == requestId) {
                            localOverrides.update { it.copy(aiStatusMessage = stage) }
                        }
                    },
                )
                if (compareAddAiRequestId.get() != requestId) return@launch
                result.onSuccess { draft ->
                    persistFallbackModelIfEnabled(
                        didFallback = draft.didFallbackToFlashLite,
                        resolvedModelId = draft.resolvedModelId,
                        persistEnabled = settings.aiAutoFallbackPersistModel,
                    )
                    var added = false
                    localOverrides.update { current ->
                        val currentSlots = current.comparisonSlots
                        val nextSlots = if (currentSlots.size < 3) {
                            added = true
                            currentSlots + CompareSlotState(
                                slotIndex = currentSlots.size,
                                mode = CompareSlotMode.MODEL_INPUT,
                                selectedDeviceId = null,
                                modelInputText = draft.name,
                                spec = draft.toCompareSpecDraft(),
                                source = CompareDraftSource.AI_DRAFT,
                            )
                        } else {
                            currentSlots
                        }
                        current.copy(
                            comparisonSlots = nextSlots.mapIndexed { idx, slot -> slot.copy(slotIndex = idx) },
                            isAiAddingCompareSlot = false,
                            aiStatusMessage = null,
                        )
                    }
                    if (added) {
                        persistCurrentCompareSlots()
                        val message = if (draft.fallbackNotice != null) {
                            "「${draft.name}」を比較に追加（${draft.fallbackNotice}）"
                        } else {
                            "「${draft.name}」を比較に追加しました"
                        }
                        _snackbarEvents.tryEmit(SnackbarActionEvent.Plain(message))
                        onAdded()
                    }
                }.onFailure { err ->
                    localOverrides.update {
                        it.copy(
                            isAiAddingCompareSlot = false,
                            aiStatusMessage = null,
                        )
                    }
                    val formatted = AiErrorFormatter.format(
                        err,
                        usedGrounding = settings.geminiGroundingEnabled,
                    )
                    _snackbarEvents.tryEmit(
                        SnackbarActionEvent.Plain("${formatted.title}：${formatted.cause}"),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                if (compareAddAiRequestId.get() == requestId) {
                    localOverrides.update {
                        it.copy(
                            isAiAddingCompareSlot = false,
                            aiStatusMessage = null,
                        )
                    }
                }
            }
        }
    }

    fun addCompareSlotFromAiDraft(draft: AiDeviceSpecDraft) {
        if (localOverrides.value.comparisonSlots.size >= 3) return
        var added = false
        localOverrides.update { current ->
            val currentSlots = current.comparisonSlots
            val nextSlots = if (currentSlots.size < 3) {
                added = true
                currentSlots + CompareSlotState(
                    slotIndex = currentSlots.size,
                    mode = CompareSlotMode.MODEL_INPUT,
                    selectedDeviceId = null,
                    modelInputText = draft.name,
                    spec = draft.toCompareSpecDraft(),
                    source = CompareDraftSource.AI_DRAFT,
                )
            } else {
                currentSlots
            }
            current.copy(
                comparisonSlots = nextSlots.mapIndexed { idx, slot -> slot.copy(slotIndex = idx) },
            )
        }
        if (added) {
            persistCurrentCompareSlots()
            val message = if (draft.fallbackNotice != null) {
                "「${draft.name}」を比較に追加（${draft.fallbackNotice}）"
            } else {
                "「${draft.name}」を比較に追加しました"
            }
            _snackbarEvents.tryEmit(SnackbarActionEvent.Plain(message))
        }
    }

    fun fetchAiSpecForCompareSlot(slotIndex: Int, rawName: String) {
        val query = rawName.trim()
        if (query.isEmpty()) return
        if (slotIndex !in localOverrides.value.comparisonSlots.indices) return
        val key = apiKeyStore.getApiKey()
        if (key.isBlank()) {
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.Plain("設定画面でGemini APIキーを入力するとAIスペック取得が使えます"),
            )
            return
        }
        val settings = uiState.value.settings
        compareSlotAiJob?.cancel()
        val requestId = compareSlotAiRequestId.incrementAndGet()
        compareSlotAiJob = viewModelScope.launch {
            localOverrides.update {
                it.copy(
                    aiFetchingCompareSlot = slotIndex,
                    aiStatusMessage = "スペックを取得しています…",
                )
            }
            try {
                val currentSlot = localOverrides.value.comparisonSlots.getOrNull(slotIndex)
                val otherSlots = localOverrides.value.comparisonSlots.filterIndexed { idx, _ -> idx != slotIndex }
                val inferredCategory: DeviceCategory? = when {
                    currentSlot?.spec?.category == DeviceCategory.EARPHONES -> DeviceCategory.EARPHONES
                    currentSlot?.spec?.category == DeviceCategory.SMARTWATCH -> DeviceCategory.SMARTWATCH
                    currentSlot?.spec?.category == DeviceCategory.PC -> DeviceCategory.PC
                    otherSlots.isNotEmpty() && otherSlots.all { it.spec.category == DeviceCategory.EARPHONES } -> DeviceCategory.EARPHONES
                    otherSlots.isNotEmpty() && otherSlots.all { it.spec.category == DeviceCategory.SMARTWATCH } -> DeviceCategory.SMARTWATCH
                    otherSlots.isNotEmpty() && otherSlots.all { it.spec.category == DeviceCategory.PC } -> DeviceCategory.PC
                    else -> null
                }
                val result = GeminiSpecService.fetchDeviceSpec(
                    apiKey = key,
                    modelId = settings.geminiModelId,
                    deviceName = query,
                    useGrounding = settings.geminiGroundingEnabled,
                    targetCategory = inferredCategory,
                    fallbackModelId = resolveFlashLiteFallbackModelId(),
                    onStageChange = { stage ->
                        if (compareSlotAiRequestId.get() == requestId) {
                            localOverrides.update { it.copy(aiStatusMessage = stage) }
                        }
                    },
                )
                if (compareSlotAiRequestId.get() != requestId) return@launch
                result.onSuccess { draft ->
                    persistFallbackModelIfEnabled(
                        didFallback = draft.didFallbackToFlashLite,
                        resolvedModelId = draft.resolvedModelId,
                        persistEnabled = settings.aiAutoFallbackPersistModel,
                    )
                    var applied = false
                    localOverrides.update { current ->
                        if (slotIndex !in current.comparisonSlots.indices) {
                            current.copy(
                                aiFetchingCompareSlot = null,
                                aiStatusMessage = null,
                            )
                        } else {
                            applied = true
                            val updatedSlots = current.comparisonSlots.mapIndexed { idx, slot ->
                                if (idx == slotIndex) {
                                    slot.copy(
                                        mode = CompareSlotMode.MODEL_INPUT,
                                        selectedDeviceId = null,
                                        modelInputText = draft.name,
                                        spec = draft.toCompareSpecDraft(),
                                        source = CompareDraftSource.AI_DRAFT,
                                    )
                                } else {
                                    slot
                                }
                            }
                            current.copy(
                                comparisonSlots = updatedSlots,
                                aiFetchingCompareSlot = null,
                                aiStatusMessage = null,
                            )
                        }
                    }
                    if (applied) {
                        persistCurrentCompareSlots()
                        val message = if (draft.fallbackNotice != null) {
                            "「${draft.name}」を反映（${draft.fallbackNotice}）"
                        } else {
                            "「${draft.name}」のAIスペック下書きを反映しました"
                        }
                        _snackbarEvents.tryEmit(SnackbarActionEvent.Plain(message))
                    }
                }.onFailure { err ->
                    localOverrides.update {
                        it.copy(
                            aiFetchingCompareSlot = null,
                            aiStatusMessage = null,
                        )
                    }
                    val formatted = AiErrorFormatter.format(
                        err,
                        usedGrounding = settings.geminiGroundingEnabled,
                    )
                    _snackbarEvents.tryEmit(
                        SnackbarActionEvent.Plain("${formatted.title}：${formatted.cause}"),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                if (compareSlotAiRequestId.get() == requestId) {
                    localOverrides.update {
                        it.copy(
                            aiFetchingCompareSlot = null,
                            aiStatusMessage = null,
                        )
                    }
                }
            }
        }
    }

    fun completeMissingSpecsForDevice(device: DeviceEntity) {
        val key = apiKeyStore.getApiKey()
        if (key.isBlank()) {
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.Plain("設定画面でGemini APIキーを入力すると不足項目を補完できます"),
            )
            return
        }
        val settings = uiState.value.settings
        detailAiJob?.cancel()
        val requestId = detailAiRequestId.incrementAndGet()
        val targetDeviceId = device.id
        detailAiJob = viewModelScope.launch {
            localOverrides.update {
                it.copy(
                    isAiCompletingDetail = true,
                    aiStatusMessage = "不足スペックを取得しています…",
                )
            }
            try {
                val existingConstraints = if (device.isPc) {
                    GeminiSpecService.buildExistingPcConstraints(device)
                } else {
                    ""
                }
                val result = GeminiSpecService.fetchDeviceSpec(
                    apiKey = key,
                    modelId = settings.geminiModelId,
                    deviceName = device.name,
                    useGrounding = settings.geminiGroundingEnabled,
                    targetCategory = device.categoryEnum,
                    existingConstraints = existingConstraints,
                    fallbackModelId = resolveFlashLiteFallbackModelId(),
                    onStageChange = { stage ->
                        if (detailAiRequestId.get() == requestId) {
                            localOverrides.update { it.copy(aiStatusMessage = stage) }
                        }
                    },
                )
                if (detailAiRequestId.get() != requestId) return@launch
                result.onSuccess { draft ->
                    persistFallbackModelIfEnabled(
                        didFallback = draft.didFallbackToFlashLite,
                        resolvedModelId = draft.resolvedModelId,
                        persistEnabled = settings.aiAutoFallbackPersistModel,
                    )
                    val latestBase = uiState.value.allDevices.firstOrNull { it.id == targetDeviceId } ?: device
                    val merged = draft.mergeIntoDevice(base = latestBase, overwriteAll = false)
                        .copy(isAiDraft = false)
                    repository.saveDevice(merged)
                    preferencesRepository.markAiSpecCompleted(targetDeviceId)
                    localOverrides.update {
                        it.copy(
                            isAiCompletingDetail = false,
                            aiStatusMessage = null,
                        )
                    }
                    val message = if (draft.fallbackNotice != null) {
                        "空欄項目を補完しました（${draft.fallbackNotice}）"
                    } else {
                        "「${device.name}」の空欄項目をAIで補完しました"
                    }
                    _snackbarEvents.tryEmit(SnackbarActionEvent.Plain(message))
                }.onFailure { err ->
                    localOverrides.update {
                        it.copy(
                            isAiCompletingDetail = false,
                            aiStatusMessage = null,
                        )
                    }
                    val formatted = AiErrorFormatter.format(
                        err,
                        usedGrounding = settings.geminiGroundingEnabled,
                    )
                    _snackbarEvents.tryEmit(
                        SnackbarActionEvent.Plain("${formatted.title}：${formatted.cause}"),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                if (detailAiRequestId.get() == requestId) {
                    localOverrides.update {
                        it.copy(
                            isAiCompletingDetail = false,
                            aiStatusMessage = null,
                        )
                    }
                }
            }
        }
    }

    fun confirmAiDraftDevice(device: DeviceEntity) {
        viewModelScope.launch {
            repository.saveDevice(device.copy(isAiDraft = false))
            preferencesRepository.markAiSpecCompleted(device.id)
            _snackbarEvents.tryEmit(SnackbarActionEvent.Plain("「${device.name}」の内容を確認済みにしました"))
        }
    }

    fun fetchAiSpecDraftForEditor(
        deviceName: String,
        targetCategory: DeviceCategory? = null,
        onStage: (String) -> Unit,
        onComplete: (Result<AiDeviceSpecDraft>) -> Unit,
    ) {
        fetchAiSpecDraftWithHints(
            deviceName = deviceName,
            targetCategory = targetCategory,
            variantHint = "",
            existingConstraints = "",
            onStage = onStage,
            onComplete = onComplete,
        )
    }

    fun fetchAiSpecDraftWithHints(
        deviceName: String,
        targetCategory: DeviceCategory? = null,
        variantHint: String = "",
        existingConstraints: String = "",
        pageContextText: String = "",
        overrideUseGrounding: Boolean? = null,
        onStage: (String) -> Unit,
        onComplete: (Result<AiDeviceSpecDraft>) -> Unit,
    ) {
        val key = apiKeyStore.getApiKey()
        if (key.isBlank()) {
            onComplete(Result.failure(IllegalStateException("設定画面でGemini APIキーを入力してください")))
            return
        }
        val settings = uiState.value.settings
        val effectiveGrounding = overrideUseGrounding ?: settings.geminiGroundingEnabled
        val queryKey = "${deviceName.trim().lowercase()}|${targetCategory?.name}|${variantHint.trim().lowercase()}|${pageContextText.length}|$effectiveGrounding"
        val nowMs = System.currentTimeMillis()
        if (isEditorAiFetchInFlight &&
            AiGroundingFallbackPolicy.isWithinDuplicateCooldown(
                lastQueryKey = lastEditorAiQueryKey.orEmpty(),
                newQueryKey = queryKey,
                lastRequestElapsedMs = lastEditorAiRequestTimeMs,
                nowElapsedMs = nowMs,
            )
        ) {
            return
        }
        lastEditorAiQueryKey = queryKey
        lastEditorAiRequestTimeMs = nowMs

        editorAiJob?.cancel()
        val requestId = editorAiRequestId.incrementAndGet()
        isEditorAiFetchInFlight = true
        editorAiJob = viewModelScope.launch {
            try {
                val result = GeminiSpecService.fetchDeviceSpec(
                    apiKey = key,
                    modelId = settings.geminiModelId,
                    deviceName = deviceName,
                    useGrounding = effectiveGrounding,
                    targetCategory = targetCategory,
                    variantHint = variantHint,
                    existingConstraints = existingConstraints,
                    pageContextText = pageContextText,
                    fallbackModelId = resolveFlashLiteFallbackModelId(),
                    onStageChange = { stage ->
                        if (editorAiRequestId.get() == requestId) {
                            onStage(stage)
                        }
                    },
                )
                if (editorAiRequestId.get() == requestId) {
                    result.onSuccess { draft ->
                        persistFallbackModelIfEnabled(
                            didFallback = draft.didFallbackToFlashLite,
                            resolvedModelId = draft.resolvedModelId,
                            persistEnabled = settings.aiAutoFallbackPersistModel,
                        )
                        if (draft.didFallbackToFlashLite) {
                            draft.fallbackNotice?.let { notice ->
                                _snackbarEvents.tryEmit(SnackbarActionEvent.Plain(notice))
                            }
                        }
                    }
                    onComplete(result)
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                if (editorAiRequestId.get() == requestId) {
                    isEditorAiFetchInFlight = false
                }
            }
        }
    }

    fun refreshNews(manual: Boolean = true) {
        if (localOverrides.value.isRefreshingNews) return
        viewModelScope.launch {
            localOverrides.update { it.copy(isRefreshingNews = true, newsErrorMessage = null) }
            val feeds = repository.settings.first().rssFeeds
            val result = RssNewsRepository.fetchFeeds(feeds)
            if (result.articles.isNotEmpty()) {
                repository.replaceNewsArticles(result.articles)
                localOverrides.update {
                    it.copy(
                        isRefreshingNews = false,
                        newsErrorMessage = null,
                    )
                }
                if (manual) {
                    _snackbarEvents.tryEmit(
                        SnackbarActionEvent.Plain("ニュースを更新しました（${result.articles.size}件）"),
                    )
                }
                // Stage 2: enrich missing thumbnails via OGP in background without blocking UI
                viewModelScope.launch {
                    RssNewsRepository.enrichMissingOgpImages(result.articles) { sourceUrl, ogUrl ->
                        repository.updateNewsArticleImageUrl(sourceUrl, ogUrl)
                    }
                }
            } else {
                val hasCached = repository.countCachedNews() > 0
                localOverrides.update {
                    it.copy(
                        isRefreshingNews = false,
                        newsErrorMessage = if (hasCached) null else result.errorSummary,
                    )
                }
                if (manual && result.errorSummary != null) {
                    _snackbarEvents.tryEmit(SnackbarActionEvent.Plain(result.errorSummary))
                }
            }
        }
    }

    fun toggleRssFeed(feedId: String, enabled: Boolean) {
        viewModelScope.launch {
            val updated = uiState.value.settings.rssFeeds.map { feed ->
                if (feed.id == feedId) feed.copy(enabled = enabled) else feed
            }
            repository.saveRssFeeds(updated)
            refreshNews(manual = false)
        }
    }

    fun addRssFeed(name: String, url: String, category: String = "") {
        viewModelScope.launch {
            val current = uiState.value.settings.rssFeeds
            val newFeed = RssFeedSource(
                id = "custom_${UUID.randomUUID().toString().take(8)}",
                name = name.trim(),
                url = url.trim(),
                enabled = true,
                category = category.trim(),
            )
            repository.saveRssFeeds(current + newFeed)
            _snackbarEvents.tryEmit(SnackbarActionEvent.Plain("RSS「${newFeed.name}」を追加しました"))
            refreshNews(manual = false)
        }
    }

    fun updateRssFeed(feedId: String, name: String, url: String, category: String) {
        viewModelScope.launch {
            val trimmedName = name.trim()
            val trimmedUrl = url.trim()
            val trimmedCategory = category.trim()
            if (trimmedName.isEmpty() || trimmedUrl.isEmpty()) return@launch
            val updated = uiState.value.settings.rssFeeds.map { feed ->
                if (feed.id == feedId) {
                    feed.copy(name = trimmedName, url = trimmedUrl, category = trimmedCategory)
                } else {
                    feed
                }
            }
            repository.saveRssFeeds(updated)
            _snackbarEvents.tryEmit(SnackbarActionEvent.Plain("RSS「$trimmedName」を更新しました"))
            refreshNews(manual = false)
        }
    }

    fun removeRssFeed(feedId: String) {
        viewModelScope.launch {
            val current = uiState.value.settings.rssFeeds
            if (current.size <= 1) return@launch
            val removed = current.firstOrNull { it.id == feedId }
            repository.saveRssFeeds(current.filterNot { it.id == feedId })
            removed?.let {
                _snackbarEvents.tryEmit(SnackbarActionEvent.Plain("RSS「${it.name}」を削除しました"))
            }
            refreshNews(manual = false)
        }
    }

    fun moveRssFeed(feedId: String, moveUp: Boolean) {
        viewModelScope.launch {
            val current = uiState.value.settings.rssFeeds.toMutableList()
            val idx = current.indexOfFirst { it.id == feedId }
            if (idx < 0) return@launch
            val targetIdx = if (moveUp) idx - 1 else idx + 1
            if (targetIdx !in current.indices) return@launch
            val moved = current.removeAt(idx)
            current.add(targetIdx, moved)
            repository.saveRssFeeds(current)
        }
    }

    fun resetDefaultRssFeeds() {
        viewModelScope.launch {
            repository.saveRssFeeds(DefaultRssFeeds.initial)
            _snackbarEvents.tryEmit(SnackbarActionEvent.Plain("RSSソースを初期設定に戻しました"))
            refreshNews(manual = false)
        }
    }

    fun clearNewsImageCache() {
        viewModelScope.launch {
            val count = NewsImageCache.clearCache(getApplication())
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.Plain("ニュース画像キャッシュを削除しました（${count}件）"),
            )
        }
    }

    fun resetAppearanceDefaults() {
        viewModelScope.launch {
            repository.resetAppearanceDefaults()
            refreshWidgetsAsync()
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.Plain("外観と操作設定を標準に戻しました"),
            )
        }
    }

    fun setShowReturnCountdown(enabled: Boolean) {
        viewModelScope.launch {
            repository.setShowReturnCountdown(enabled)
            refreshWidgetsAsync()
        }
    }

    fun setReceiveBetaUpdates(enabled: Boolean) {
        setUpdateChannel(UpdateChannel.fromLegacyBetaFlag(enabled))
    }

    fun setUpdateChannel(channel: UpdateChannel) {
        viewModelScope.launch {
            val enabled = channel.receivesBetaUpdates
            repository.setReceiveBetaUpdates(enabled)
            repository.setLastNotifiedUpdateVersion("")
            _appUpdateState.update { state ->
                if (state.status == AppUpdateCheckStatus.DOWNLOADING) {
                    state
                } else {
                    state.copy(
                        status = AppUpdateCheckStatus.IDLE,
                        hasSilentUpdateAvailable = false,
                        latestRelease = null,
                        errorMessage = null,
                    )
                }
            }
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.Plain(
                    if (enabled) {
                        "更新チャンネルを「ベータ版」に切り替えました"
                    } else {
                        "更新チャンネルを「正式版」に切り替えました"
                    },
                ),
            )
        }
    }

    fun setNotificationsMasterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotificationsMasterEnabled(enabled)
            val latest = repository.settings.first()
            GadgetWorkScheduler.syncAppUpdateWork(getApplication(), enabled && latest.notifyAppUpdates)
            GadgetWorkScheduler.syncReturnReminderWork(getApplication(), enabled && latest.notifyReturnReminders)
        }
    }

    fun setNotifyAppUpdates(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotifyAppUpdates(enabled)
            val master = repository.settings.first().notificationsMasterEnabled
            GadgetWorkScheduler.syncAppUpdateWork(getApplication(), master && enabled)
        }
    }

    fun setNotifyReturnReminders(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotifyReturnReminders(enabled)
            val master = repository.settings.first().notificationsMasterEnabled
            GadgetWorkScheduler.syncReturnReminderWork(getApplication(), master && enabled)
        }
    }

    fun setNotifyDeviceConnection(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotifyDeviceConnection(enabled)
        }
    }

    fun setNotifyLowBatteryAlert(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotifyLowBatteryAlert(enabled)
        }
    }

    fun linkBluetoothDevice(
        deviceId: Long,
        macAddress: String,
        bluetoothName: String,
    ) {
        if (deviceId <= 0L || macAddress.isBlank()) return
        viewModelScope.launch {
            val link = repository.linkCompanionDevice(
                deviceId = deviceId,
                macAddress = macAddress,
                bluetoothName = bluetoothName,
            )
            CompanionBluetoothManager.startObservingPresence(getApplication(), link.macAddress)
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.Plain("「${link.bluetoothName.ifBlank { link.macAddress }}」を紐づけました"),
            )
        }
    }

    fun unlinkBluetoothDevice(deviceId: Long) {
        if (deviceId <= 0L) return
        viewModelScope.launch {
            val removed = repository.unlinkCompanionDevice(deviceId)
            if (removed != null) {
                CompanionBluetoothManager.stopObservingPresence(getApplication(), removed.macAddress)
                _snackbarEvents.tryEmit(
                    SnackbarActionEvent.Plain("Bluetooth 機器の紐づけを解除しました"),
                )
            }
        }
    }

    fun updateReturnTarget(label: String, dateIso: String) {
        viewModelScope.launch {
            val cleanDate = dateIso.trim()
            repository.setReturnTarget(label, cleanDate)
            repository.pruneNotifiedReturnMilestonesForTarget(
                targetKey = ReturnReminderWorker.GLOBAL_RETURN_TARGET_KEY,
                newDateIso = cleanDate,
            )
            refreshWidgetsAsync()
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.Plain(
                    if (cleanDate.isBlank()) {
                        "返却予定を未設定にしました"
                    } else {
                        "返却予定を $cleanDate に更新しました"
                    },
                ),
            )
        }
    }

    fun showPlainMessage(message: String) {
        _snackbarEvents.tryEmit(SnackbarActionEvent.Plain(message))
    }

    fun saveHistoryEntry(entry: OwnershipHistoryEntity) {
        viewModelScope.launch {
            val isNew = entry.id == 0L
            repository.saveHistoryEntry(entry)
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.Plain(
                    if (isNew) "「${entry.deviceName}」を年表に追加しました" else "「${entry.deviceName}」の履歴を更新しました",
                ),
            )
        }
    }

    fun deleteHistoryEntry(entry: OwnershipHistoryEntity) {
        val backup = entry
        viewModelScope.launch {
            repository.deleteHistoryEntry(entry)
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.WithUndo(
                    message = "「${entry.deviceName}」を履歴から削除しました",
                    onUndo = {
                        viewModelScope.launch {
                            repository.saveHistoryEntry(backup.copy(id = 0L))
                        }
                    },
                ),
            )
        }
    }

    fun importDevicesToHistory() {
        viewModelScope.launch {
            val allDevices = repository.getAllDevicesOnce()
            val candidates = allDevices.filter {
                it.statusEnum == DeviceOwnershipStatus.OWNED || it.statusEnum == DeviceOwnershipStatus.PAST
            }
            if (candidates.isEmpty()) {
                _snackbarEvents.tryEmit(
                    SnackbarActionEvent.Plain("取り込める「持ってる / 持ってた」端末がありません"),
                )
                return@launch
            }
            val existing = repository.getAllHistoryOnce()
            val existingLinkedIds = existing.mapNotNull { it.linkedDeviceId }.toSet()
            val existingNameKeys = existing.map {
                "${it.deviceName.trim().lowercase()}|${it.isCurrent}"
            }.toSet()

            val toInsert = candidates.mapNotNull { device ->
                val isCurrent = device.statusEnum == DeviceOwnershipStatus.OWNED
                val nameKey = "${device.name.trim().lowercase()}|$isCurrent"
                if (device.id in existingLinkedIds || nameKey in existingNameKeys) {
                    null
                } else {
                    OwnershipHistoryFormatter.fromDevice(device)
                }
            }

            if (toInsert.isEmpty()) {
                _snackbarEvents.tryEmit(
                    SnackbarActionEvent.Plain("一覧の端末はすべて年表に取り込み済みです"),
                )
            } else {
                repository.insertHistoryEntries(toInsert)
                _snackbarEvents.tryEmit(
                    SnackbarActionEvent.Plain("一覧から${toInsert.size}台を年表に取り込みました"),
                )
            }
        }
    }

    suspend fun buildBackupJson(): String {
        val devices = repository.getAllDevicesOnce()
        val history = repository.getAllHistoryOnce()
        val settings = repository.settings.first()
        val compareSlots = localOverrides.value.comparisonSlots.map { it.toPersisted() }
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            GadgetBackupManager.exportToJson(
                devices = devices,
                compareSlots = compareSlots,
                settings = settings,
                ownershipHistory = history,
            )
        }
    }

    suspend fun exportFullBackupZip(outputStream: OutputStream): Result<Int> {
        val appContext = getApplication<Application>()
        val devices = repository.getAllDevicesOnce()
        val history = repository.getAllHistoryOnce()
        val settings = repository.settings.first()
        val compareSlots = localOverrides.value.comparisonSlots.map { it.toPersisted() }
        val chatThreads = repository.getAllAiChatThreadsWithMessagesOnce()
        var lastNotifMs = 0L

        ProgressNotificationHelper.postProgress(
            context = appContext,
            kind = ProgressNotificationHelper.TaskKind.ZIP_EXPORT,
            title = "まるごとバックアップを作成中",
            contentText = "データを準備しています…",
            percent = 5,
            shortChipLabel = "5%",
        )

        val result = GadgetZipBackupManager.exportFullBackupZip(
            devices = devices,
            compareSlots = compareSlots,
            settings = settings,
            ownershipHistory = history,
            chatThreads = chatThreads,
            outputStream = outputStream,
            onProgress = { phaseLabel, percent ->
                val now = System.currentTimeMillis()
                if (percent >= 100 || now - lastNotifMs >= 400L) {
                    lastNotifMs = now
                    ProgressNotificationHelper.postProgress(
                        context = appContext,
                        kind = ProgressNotificationHelper.TaskKind.ZIP_EXPORT,
                        title = "まるごとバックアップを作成中",
                        contentText = "$phaseLabel（$percent%）",
                        percent = percent,
                        shortChipLabel = "${percent}%",
                    )
                }
            },
        )

        result.onSuccess { imgCount ->
            val summary = if (imgCount > 0) {
                "端末 ${devices.size}件・画像 ${imgCount}枚を含む ZIP バックアップを保存しました。"
            } else {
                "端末 ${devices.size}件を含む ZIP バックアップを保存しました。"
            }
            ProgressNotificationHelper.postSuccess(
                context = appContext,
                kind = ProgressNotificationHelper.TaskKind.ZIP_EXPORT,
                title = "ZIPバックアップが完了しました",
                contentText = summary,
            )
        }.onFailure { err ->
            ProgressNotificationHelper.postFailure(
                context = appContext,
                kind = ProgressNotificationHelper.TaskKind.ZIP_EXPORT,
                title = "ZIPバックアップに失敗しました",
                errorText = err.message ?: "書き出し中にエラーが発生しました。",
            )
        }
        return result
    }

    fun restoreBackupBundle(
        bundle: InspectedBackupBundle,
        mode: BackupRestoreMode,
        onComplete: (Result<String>) -> Unit = {},
    ) {
        if (bundle.format == BackupArchiveFormat.JSON) {
            restoreBackup(bundle.payload, mode) { res ->
                bundle.cleanupStaging()
                onComplete(res)
            }
            return
        }

        viewModelScope.launch {
            val appContext = getApplication<Application>()
            ProgressNotificationHelper.postProgress(
                context = appContext,
                kind = ProgressNotificationHelper.TaskKind.ZIP_RESTORE,
                title = "バックアップを復元中",
                contentText = "端末データと画像を復元しています…",
                percent = 15,
                shortChipLabel = "15%",
            )
            val result = try {
                runCatching {
                    val payload = bundle.payload
                    val deviceImagesDir = GadgetZipBackupManager.getDeviceImagesDir(appContext)
                    val heroBgDir = GadgetZipBackupManager.getColorOsHeroBgDir(appContext)
                    val chatImagesDir = GadgetZipBackupManager.getAiChatImagesDir(appContext)
                    var restoredImagesCount = 0

                    fun resolveRestoredDeviceVisual(record: com.amiami.gadgethub.data.BackupDeviceRecord): String {
                        val presetUri = com.amiami.gadgethub.data.DeviceIllustrationPreset
                            .parse(record.entity.imagePath)
                            ?.toUriString()
                        if (presetUri != null) return presetUri
                        val zipEntry = bundle.deviceImageEntries[record.legacyId]
                        if (zipEntry != null) {
                            val copied = GadgetZipBackupManager.copyStagedImageToInternalDir(
                                stagingRoot = bundle.extractedImagesDir,
                                entryRelativePath = zipEntry,
                                targetDir = deviceImagesDir,
                                filePrefix = "dev_restore",
                            )
                            if (copied != null) {
                                restoredImagesCount++
                                DeviceImageMemoryCache.invalidatePath(copied)
                                return copied
                            }
                        }
                        return ""
                    }

                    val message = when (mode) {
                        BackupRestoreMode.OVERWRITE -> {
                            cancelCompareSlotAiFetch()
                            cancelCompareAddAiFetch()
                            cancelDetailAiComplete()
                            cancelEditorAiFetch()
                            cancelAiChatGeneration()

                            repository.deleteAllDevices()
                            val idMap = mutableMapOf<Long, Long>()
                            var insertedCount = 0
                            for (record in payload.devices) {
                                val visualPath = resolveRestoredDeviceVisual(record)
                                val newId = repository.saveDevice(
                                    record.entity.copy(id = 0L, imagePath = visualPath),
                                )
                                if (record.legacyId > 0L) {
                                    idMap[record.legacyId] = newId
                                }
                                insertedCount++
                            }

                            repository.deleteAllHistory()
                            val remappedHistory = payload.ownershipHistory.map { entry ->
                                entry.copy(
                                    id = 0L,
                                    linkedDeviceId = entry.linkedDeviceId?.let { idMap[it] },
                                )
                            }
                            if (remappedHistory.isNotEmpty()) {
                                repository.insertHistoryEntries(remappedHistory)
                            }

                            val remappedPersistedSlots = payload.compareSlots.mapNotNull { slot ->
                                if (slot.selectedDeviceId != null) {
                                    val mappedId = idMap[slot.selectedDeviceId] ?: return@mapNotNull null
                                    slot.copy(selectedDeviceId = mappedId)
                                } else {
                                    slot
                                }
                            }.take(3)

                            val freshDevices = repository.getAllDevicesOnce()
                            val resolvedSlots = resolvePersistedCompareSlots(remappedPersistedSlots, freshDevices)
                            repository.saveCompareSlots(resolvedSlots.map { it.toPersisted() })
                            localOverrides.update {
                                it.copy(
                                    detailDeviceId = null,
                                    comparisonSlots = resolvedSlots,
                                )
                            }

                            // Restore settings (never touches Gemini API key)
                            if (payload.settings != null) {
                                repository.applySettingsSnapshot(payload.settings)
                            } else if (payload.rssFeeds.isNotEmpty()) {
                                repository.saveRssFeeds(payload.rssFeeds)
                            }

                            // Restore ColorOS hero BG image if bundled
                            bundle.colorOsHeroBgEntry?.let { entry ->
                                val copiedHero = GadgetZipBackupManager.copyStagedImageToInternalDir(
                                    stagingRoot = bundle.extractedImagesDir,
                                    entryRelativePath = entry,
                                    targetDir = heroBgDir,
                                    filePrefix = "coloros_bg_restore",
                                )
                                if (copiedHero != null) {
                                    restoredImagesCount++
                                    repository.setColorOsHeroBgPath(copiedHero)
                                }
                            }
                            bundle.colorOsHeroBgScrimAlpha?.let { scrim ->
                                repository.setColorOsHeroBgScrimAlpha(scrim)
                            }

                            // Restore AI chat threads & images if bundled
                            var restoredChatThreads = 0
                            if (bundle.chatThreads.isNotEmpty()) {
                                val oldChatImgs = repository.deleteAllAiChatData()
                                if (oldChatImgs.isNotEmpty()) {
                                    AiChatImageHelper.deleteManagedImages(appContext, oldChatImgs)
                                }
                                aiChatLocalState.update { it.copy(activeThreadId = null) }
                                bundle.chatThreads.forEach { threadRec ->
                                    val newThreadId = repository.insertAiChatThreadRaw(
                                        AiChatThreadEntity(
                                            title = threadRec.title,
                                            createdAt = threadRec.createdAt,
                                            updatedAt = threadRec.updatedAt,
                                        ),
                                    )
                                    threadRec.messages.forEach { msgRec ->
                                        val remappedPaths = msgRec.imageEntryKeys.mapNotNull { key ->
                                            GadgetZipBackupManager.copyStagedImageToInternalDir(
                                                stagingRoot = bundle.extractedImagesDir,
                                                entryRelativePath = key,
                                                targetDir = chatImagesDir,
                                                filePrefix = "chat_restore",
                                            )?.also { restoredImagesCount++ }
                                        }
                                        repository.appendAiChatMessage(
                                            AiChatMessageEntity(
                                                threadId = newThreadId,
                                                role = msgRec.role,
                                                text = msgRec.text,
                                                thoughtText = msgRec.thoughtText,
                                                imagePathsJson = AiChatCodec.encodeStringList(remappedPaths),
                                                sourcesJson = msgRec.sourcesJson,
                                                isError = msgRec.isError,
                                                createdAt = msgRec.createdAt,
                                            ),
                                        )
                                    }
                                    restoredChatThreads++
                                }
                            }

                            buildString {
                                append("ZIPから上書き復元しました（端末 ${insertedCount}件")
                                if (remappedHistory.isNotEmpty()) append("・履歴 ${remappedHistory.size}件")
                                if (restoredImagesCount > 0) append("・画像 ${restoredImagesCount}枚")
                                if (restoredChatThreads > 0) append("・AI履歴 ${restoredChatThreads}件")
                                append("）")
                            }
                        }

                        BackupRestoreMode.MERGE -> {
                            val existingDevices = repository.getAllDevicesOnce()
                            val existingByKey = existingDevices.associateBy { deviceDedupKey(it) }
                            val idMap = mutableMapOf<Long, Long>()
                            var addedCount = 0
                            var skippedCount = 0

                            for (record in payload.devices) {
                                val key = deviceDedupKey(record.entity)
                                val existing = existingByKey[key]
                                if (existing != null) {
                                    if (record.legacyId > 0L) {
                                        idMap[record.legacyId] = existing.id
                                    }
                                    skippedCount++
                                } else {
                                    val visualPath = resolveRestoredDeviceVisual(record)
                                    val newId = repository.saveDevice(
                                        record.entity.copy(id = 0L, imagePath = visualPath),
                                    )
                                    if (record.legacyId > 0L) {
                                        idMap[record.legacyId] = newId
                                    }
                                    addedCount++
                                }
                            }

                            var addedHistoryCount = 0
                            if (payload.ownershipHistory.isNotEmpty()) {
                                val existingHistory = repository.getAllHistoryOnce()
                                val existingHistoryKeys = existingHistory.map { historyDedupKey(it) }.toSet()
                                val toAddHistory = payload.ownershipHistory
                                    .filter { historyDedupKey(it) !in existingHistoryKeys }
                                    .map { entry ->
                                        entry.copy(
                                            id = 0L,
                                            linkedDeviceId = entry.linkedDeviceId?.let { idMap[it] },
                                        )
                                    }
                                if (toAddHistory.isNotEmpty()) {
                                    repository.insertHistoryEntries(toAddHistory)
                                    addedHistoryCount = toAddHistory.size
                                }
                            }

                            if (payload.rssFeeds.isNotEmpty()) {
                                val currentFeeds = repository.settings.first().rssFeeds
                                val existingUrls = currentFeeds.map { it.url.trim().lowercase() }.toSet()
                                val extraFeeds = payload.rssFeeds.filter {
                                    it.url.trim().lowercase() !in existingUrls
                                }
                                if (extraFeeds.isNotEmpty()) {
                                    repository.saveRssFeeds(currentFeeds + extraFeeds)
                                }
                            }

                            val importedNgWords = payload.settings?.newsNgWords.orEmpty()
                            if (importedNgWords.isNotEmpty()) {
                                val currentNg = repository.settings.first().newsNgWords
                                val existingNgLower = currentNg.map { it.trim().lowercase() }.toSet()
                                val extraNg = importedNgWords.filter {
                                    it.trim().lowercase() !in existingNgLower
                                }
                                if (extraNg.isNotEmpty()) {
                                    repository.saveNewsNgWords(currentNg + extraNg)
                                }
                            }

                            if (payload.bookmarkedNews.isNotEmpty()) {
                                val currentBookmarks = repository.settings.first().bookmarkedNews
                                val existingBookmarkUrls = currentBookmarks.map { it.sourceUrl }.toSet()
                                val extraBookmarks = payload.bookmarkedNews.filter {
                                    it.sourceUrl !in existingBookmarkUrls
                                }
                                if (extraBookmarks.isNotEmpty()) {
                                    repository.saveBookmarkedNews(currentBookmarks + extraBookmarks)
                                }
                            }

                            if (repository.settings.first().colorOsHeroBgPath.isBlank() && bundle.colorOsHeroBgEntry != null) {
                                val copiedHero = GadgetZipBackupManager.copyStagedImageToInternalDir(
                                    stagingRoot = bundle.extractedImagesDir,
                                    entryRelativePath = bundle.colorOsHeroBgEntry,
                                    targetDir = heroBgDir,
                                    filePrefix = "coloros_bg_restore",
                                )
                                if (copiedHero != null) {
                                    restoredImagesCount++
                                    repository.setColorOsHeroBgPath(copiedHero)
                                }
                            }

                            var addedChatThreads = 0
                            if (bundle.chatThreads.isNotEmpty()) {
                                val existingThreads = repository.getAllAiChatThreadsWithMessagesOnce()
                                val existingThreadKeys = existingThreads.map { (t, _) -> "${t.title.trim()}|${t.createdAt}" }.toSet()
                                bundle.chatThreads.forEach { threadRec ->
                                    val tKey = "${threadRec.title.trim()}|${threadRec.createdAt}"
                                    if (tKey !in existingThreadKeys) {
                                        val newThreadId = repository.insertAiChatThreadRaw(
                                            AiChatThreadEntity(
                                                title = threadRec.title,
                                                createdAt = threadRec.createdAt,
                                                updatedAt = threadRec.updatedAt,
                                            ),
                                        )
                                        threadRec.messages.forEach { msgRec ->
                                            val remappedPaths = msgRec.imageEntryKeys.mapNotNull { key ->
                                                GadgetZipBackupManager.copyStagedImageToInternalDir(
                                                    stagingRoot = bundle.extractedImagesDir,
                                                    entryRelativePath = key,
                                                    targetDir = chatImagesDir,
                                                    filePrefix = "chat_restore",
                                                )?.also { restoredImagesCount++ }
                                            }
                                            repository.appendAiChatMessage(
                                                AiChatMessageEntity(
                                                    threadId = newThreadId,
                                                    role = msgRec.role,
                                                    text = msgRec.text,
                                                    thoughtText = msgRec.thoughtText,
                                                    imagePathsJson = AiChatCodec.encodeStringList(remappedPaths),
                                                    sourcesJson = msgRec.sourcesJson,
                                                    isError = msgRec.isError,
                                                    createdAt = msgRec.createdAt,
                                                ),
                                            )
                                        }
                                        addedChatThreads++
                                    }
                                }
                            }

                            buildString {
                                append("ZIPから追加マージしました（端末 +${addedCount}件")
                                if (addedHistoryCount > 0) append("・履歴 +${addedHistoryCount}件")
                                if (restoredImagesCount > 0) append("・画像 +${restoredImagesCount}枚")
                                if (addedChatThreads > 0) append("・AI履歴 +${addedChatThreads}件")
                                if (skippedCount > 0) append("・重複スキップ ${skippedCount}件")
                                append("）")
                            }
                        }
                    }

                    ProgressNotificationHelper.postProgress(
                        context = appContext,
                        kind = ProgressNotificationHelper.TaskKind.ZIP_RESTORE,
                        title = "バックアップを復元中",
                        contentText = "設定とウィジェットを更新しています…",
                        percent = 95,
                        shortChipLabel = "95%",
                    )
                    val latestSettings = repository.settings.first()
                    AppShortcutManager.syncShortcuts(appContext, latestSettings.aiEnabled)
                    GadgetWidgetUpdater.refreshAll(appContext)
                    message
                }
            } finally {
                bundle.cleanupStaging()
            }
            result.onSuccess { msg ->
                ProgressNotificationHelper.postSuccess(
                    context = appContext,
                    kind = ProgressNotificationHelper.TaskKind.ZIP_RESTORE,
                    title = "バックアップの復元が完了しました",
                    contentText = msg,
                )
            }.onFailure { err ->
                ProgressNotificationHelper.postFailure(
                    context = appContext,
                    kind = ProgressNotificationHelper.TaskKind.ZIP_RESTORE,
                    title = "バックアップの復元に失敗しました",
                    errorText = err.message ?: "復元中にエラーが発生しました。",
                )
            }

            result.onSuccess { msg ->
                _snackbarEvents.tryEmit(SnackbarActionEvent.Plain(msg))
            }.onFailure { err ->
                _snackbarEvents.tryEmit(
                    SnackbarActionEvent.Plain(err.message ?: "ZIPバックアップの復元に失敗しました"),
                )
            }
            onComplete(result)
        }
    }

    fun restoreBackup(
        payload: GadgetBackupPayload,
        mode: BackupRestoreMode,
        onComplete: (Result<String>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val result = runCatching {
                when (mode) {
                    BackupRestoreMode.OVERWRITE -> {
                        cancelCompareSlotAiFetch()
                        cancelCompareAddAiFetch()
                        cancelDetailAiComplete()
                        cancelEditorAiFetch()

                        repository.deleteAllDevices()
                        val idMap = mutableMapOf<Long, Long>()
                        var insertedCount = 0
                        for (record in payload.devices) {
                            val safeVisualPath = com.amiami.gadgethub.data.DeviceIllustrationPreset
                                .parse(record.entity.imagePath)
                                ?.toUriString()
                                .orEmpty()
                            val newId = repository.saveDevice(
                                record.entity.copy(id = 0L, imagePath = safeVisualPath),
                            )
                            if (record.legacyId > 0L) {
                                idMap[record.legacyId] = newId
                            }
                            insertedCount++
                        }

                        repository.deleteAllHistory()
                        val remappedHistory = payload.ownershipHistory.map { entry ->
                            entry.copy(
                                id = 0L,
                                linkedDeviceId = entry.linkedDeviceId?.let { idMap[it] },
                            )
                        }
                        if (remappedHistory.isNotEmpty()) {
                            repository.insertHistoryEntries(remappedHistory)
                        }

                        val remappedPersistedSlots = payload.compareSlots.mapNotNull { slot ->
                            if (slot.selectedDeviceId != null) {
                                val mappedId = idMap[slot.selectedDeviceId] ?: return@mapNotNull null
                                slot.copy(selectedDeviceId = mappedId)
                            } else {
                                slot
                            }
                        }.take(3)

                        val freshDevices = repository.getAllDevicesOnce()
                        val resolvedSlots = resolvePersistedCompareSlots(remappedPersistedSlots, freshDevices)
                        repository.saveCompareSlots(resolvedSlots.map { it.toPersisted() })
                        localOverrides.update {
                            it.copy(
                                detailDeviceId = null,
                                comparisonSlots = resolvedSlots,
                            )
                        }

                        if (payload.settings != null) {
                            repository.applySettingsSnapshot(payload.settings)
                        } else if (payload.rssFeeds.isNotEmpty()) {
                            repository.saveRssFeeds(payload.rssFeeds)
                        }

                        if (remappedHistory.isNotEmpty()) {
                            "バックアップから上書き復元しました（端末 ${insertedCount}件・履歴 ${remappedHistory.size}件）"
                        } else {
                            "バックアップから上書き復元しました（端末 ${insertedCount}件）"
                        }
                    }

                    BackupRestoreMode.MERGE -> {
                        val existingDevices = repository.getAllDevicesOnce()
                        val existingByKey = existingDevices.associateBy { deviceDedupKey(it) }
                        val idMap = mutableMapOf<Long, Long>()
                        var addedCount = 0
                        var skippedCount = 0

                        for (record in payload.devices) {
                            val key = deviceDedupKey(record.entity)
                            val existing = existingByKey[key]
                            if (existing != null) {
                                if (record.legacyId > 0L) {
                                    idMap[record.legacyId] = existing.id
                                }
                                skippedCount++
                            } else {
                                val safeVisualPath = com.amiami.gadgethub.data.DeviceIllustrationPreset
                                    .parse(record.entity.imagePath)
                                    ?.toUriString()
                                    .orEmpty()
                                val newId = repository.saveDevice(
                                    record.entity.copy(id = 0L, imagePath = safeVisualPath),
                                )
                                if (record.legacyId > 0L) {
                                    idMap[record.legacyId] = newId
                                }
                                addedCount++
                            }
                        }

                        var addedHistoryCount = 0
                        if (payload.ownershipHistory.isNotEmpty()) {
                            val existingHistory = repository.getAllHistoryOnce()
                            val existingHistoryKeys = existingHistory.map { historyDedupKey(it) }.toSet()
                            val toAddHistory = payload.ownershipHistory
                                .filter { historyDedupKey(it) !in existingHistoryKeys }
                                .map { entry ->
                                    entry.copy(
                                        id = 0L,
                                        linkedDeviceId = entry.linkedDeviceId?.let { idMap[it] },
                                    )
                                }
                            if (toAddHistory.isNotEmpty()) {
                                repository.insertHistoryEntries(toAddHistory)
                                addedHistoryCount = toAddHistory.size
                            }
                        }

                        if (payload.rssFeeds.isNotEmpty()) {
                            val currentFeeds = repository.settings.first().rssFeeds
                            val existingUrls = currentFeeds.map { it.url.trim().lowercase() }.toSet()
                            val extraFeeds = payload.rssFeeds.filter {
                                it.url.trim().lowercase() !in existingUrls
                            }
                            if (extraFeeds.isNotEmpty()) {
                                repository.saveRssFeeds(currentFeeds + extraFeeds)
                            }
                        }

                        val importedNgWords = payload.settings?.newsNgWords.orEmpty()
                        if (importedNgWords.isNotEmpty()) {
                            val currentNg = repository.settings.first().newsNgWords
                            val existingNgLower = currentNg.map { it.trim().lowercase() }.toSet()
                            val extraNg = importedNgWords.filter {
                                it.trim().lowercase() !in existingNgLower
                            }
                            if (extraNg.isNotEmpty()) {
                                repository.saveNewsNgWords(currentNg + extraNg)
                            }
                        }

                        if (payload.bookmarkedNews.isNotEmpty()) {
                            val currentBookmarks = repository.settings.first().bookmarkedNews
                            val existingBookmarkUrls = currentBookmarks.map { it.sourceUrl }.toSet()
                            val extraBookmarks = payload.bookmarkedNews.filter {
                                it.sourceUrl !in existingBookmarkUrls
                            }
                            if (extraBookmarks.isNotEmpty()) {
                                repository.saveBookmarkedNews(currentBookmarks + extraBookmarks)
                            }
                        }

                        if (localOverrides.value.comparisonSlots.isEmpty() && payload.compareSlots.isNotEmpty()) {
                            val remappedSlots = payload.compareSlots.mapNotNull { slot ->
                                if (slot.selectedDeviceId != null) {
                                    val mappedId = idMap[slot.selectedDeviceId] ?: return@mapNotNull null
                                    slot.copy(selectedDeviceId = mappedId)
                                } else {
                                    slot
                                }
                            }.take(3)
                            val freshDevices = repository.getAllDevicesOnce()
                            val resolvedSlots = resolvePersistedCompareSlots(remappedSlots, freshDevices)
                            if (resolvedSlots.isNotEmpty()) {
                                repository.saveCompareSlots(resolvedSlots.map { it.toPersisted() })
                                localOverrides.update { it.copy(comparisonSlots = resolvedSlots) }
                            }
                        }

                        buildString {
                            append("バックアップを追加マージしました（端末 +${addedCount}件")
                            if (addedHistoryCount > 0) append("・履歴 +${addedHistoryCount}件")
                            if (skippedCount > 0) append("・重複スキップ ${skippedCount}件")
                            append("）")
                        }
                    }
                }
            }
            result.onSuccess { message ->
                viewModelScope.launch {
                    val latestSettings = repository.settings.first()
                    AppShortcutManager.syncShortcuts(getApplication(), latestSettings.aiEnabled)
                    GadgetWidgetUpdater.refreshAll(getApplication())
                }
                _snackbarEvents.tryEmit(SnackbarActionEvent.Plain(message))
            }.onFailure { err ->
                _snackbarEvents.tryEmit(
                    SnackbarActionEvent.Plain(err.message ?: "バックアップの復元に失敗しました"),
                )
            }
            onComplete(result)
        }
    }

    private fun deviceDedupKey(device: DeviceEntity): String =
        "${device.name.trim().lowercase()}|${device.statusEnum.name}|${device.modelNumber.trim().lowercase()}"

    private fun historyDedupKey(entry: OwnershipHistoryEntity): String =
        "${entry.deviceName.trim().lowercase()}|${entry.startDate.trim()}|${entry.endDate.trim()}|${entry.eventType}"

    // ===== AI Chat Actions =====

    fun startNewAiChat() {
        cancelAiChatGeneration()
        aiChatLocalState.update {
            it.copy(
                activeThreadId = null,
                isGenerating = false,
                statusStageText = null,
            )
        }
    }

    fun selectAiChatThread(threadId: Long) {
        cancelAiChatGeneration()
        aiChatLocalState.update {
            it.copy(
                activeThreadId = threadId,
                isGenerating = false,
                statusStageText = null,
            )
        }
    }

    fun toggleAiChatOwnedDevicesContext(enabled: Boolean) {
        aiChatLocalState.update { it.copy(includeOwnedDevicesContext = enabled) }
    }

    fun deleteAiChatThread(threadId: Long) {
        if (aiChatLocalState.value.activeThreadId == threadId) {
            cancelAiChatGeneration()
            aiChatLocalState.update { it.copy(activeThreadId = null) }
        }
        viewModelScope.launch {
            val imagePaths = repository.deleteAiChatThread(threadId)
            repository.unpinAiChatThread(threadId)
            if (imagePaths.isNotEmpty()) {
                AiChatImageHelper.deleteManagedImages(getApplication(), imagePaths)
            }
            _snackbarEvents.tryEmit(SnackbarActionEvent.Plain("履歴を削除しました"))
        }
    }

    fun cancelAiChatGeneration() {
        aiChatRequestId.incrementAndGet()
        aiChatJob?.cancel()
        aiChatJob = null
        aiChatLocalState.update { current ->
            if (!current.isGenerating && current.statusStageText == null) {
                current
            } else {
                current.copy(isGenerating = false, statusStageText = null)
            }
        }
    }

    fun sendAiChatMessage(
        rawText: String,
        pendingImages: List<PendingChatImage>,
    ) {
        if (aiChatLocalState.value.isGenerating) return
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() && pendingImages.isEmpty()) return

        val key = apiKeyStore.getApiKey()
        if (key.isBlank()) {
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.Plain("設定画面でGemini APIキーを入力してください"),
            )
            return
        }

        val settings = uiState.value.settings
        val includeDevices = aiChatLocalState.value.includeOwnedDevicesContext
        val devicesSnapshot = if (includeDevices) uiState.value.allDevices else emptyList()
        val requestId = aiChatRequestId.incrementAndGet()

        aiChatJob?.cancel()
        aiChatJob = viewModelScope.launch {
            aiChatLocalState.update {
                it.copy(isGenerating = true, statusStageText = null)
            }
            try {
                val savedPaths = AiChatImageHelper.saveManagedChatImages(
                    context = getApplication(),
                    images = pendingImages,
                )
                val threadId = aiChatLocalState.value.activeThreadId ?: run {
                    val title = AiChatCodec.deriveThreadTitle(trimmed, savedPaths.size)
                    val newId = repository.createAiChatThread(title)
                    aiChatLocalState.update { it.copy(activeThreadId = newId) }
                    newId
                }

                val userMsg = AiChatMessageEntity(
                    threadId = threadId,
                    role = AiChatMessageEntity.ROLE_USER,
                    text = trimmed,
                    imagePathsJson = AiChatCodec.encodeStringList(savedPaths),
                    createdAt = System.currentTimeMillis(),
                )
                repository.appendAiChatMessage(userMsg)

                val historyMessages = repository.getAiChatMessagesOnce(threadId)
                val inlineImagesForLatest = pendingImages.map {
                    GeminiChatInlineImage(mimeType = it.mimeType, base64Data = it.toBase64())
                }
                val turns = buildTurnsForApi(
                    messages = historyMessages,
                    latestInlineImagesOverride = inlineImagesForLatest,
                )

                val ownedContext = if (includeDevices) {
                    AiChatCodec.buildOwnedDevicesContext(devicesSnapshot)
                } else {
                    ""
                }

                val result = GeminiChatService.sendChat(
                    apiKey = key,
                    modelId = settings.geminiModelId,
                    turns = turns,
                    useGrounding = settings.geminiGroundingEnabled,
                    ownedDevicesContext = ownedContext,
                    thinkingLevel = settings.geminiThinkingLevel,
                    fallbackModelId = resolveFlashLiteFallbackModelId(),
                    onStatusStage = { stage ->
                        if (aiChatRequestId.get() == requestId) {
                            aiChatLocalState.update { it.copy(statusStageText = stage) }
                        }
                    },
                )

                if (aiChatRequestId.get() != requestId) return@launch

                result.onSuccess { reply ->
                    persistFallbackModelIfEnabled(
                        didFallback = reply.didFallbackToFlashLite,
                        resolvedModelId = reply.resolvedModelId,
                        persistEnabled = settings.aiAutoFallbackPersistModel,
                    )
                    repository.appendAiChatMessage(
                        AiChatMessageEntity(
                            threadId = threadId,
                            role = AiChatMessageEntity.ROLE_MODEL,
                            text = reply.answerText,
                            thoughtText = reply.thoughtText,
                            sourcesJson = AiChatCodec.encodeSources(reply.sources),
                            isError = false,
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                    reply.fallbackNotice?.let { notice ->
                        _snackbarEvents.tryEmit(SnackbarActionEvent.Plain(notice))
                    }
                }.onFailure { err ->
                    val errText = err.message?.takeIf { it.isNotBlank() } ?: "回答を取得できませんでした"
                    repository.appendAiChatMessage(
                        AiChatMessageEntity(
                            threadId = threadId,
                            role = AiChatMessageEntity.ROLE_MODEL,
                            text = errText,
                            isError = true,
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                if (aiChatRequestId.get() == requestId) {
                    aiChatLocalState.update { it.copy(isGenerating = false, statusStageText = null) }
                }
            }
        }
    }

    fun regenerateLastAiChatReply() {
        if (aiChatLocalState.value.isGenerating) return
        val threadId = aiChatLocalState.value.activeThreadId ?: return
        val key = apiKeyStore.getApiKey()
        if (key.isBlank()) {
            _snackbarEvents.tryEmit(
                SnackbarActionEvent.Plain("設定画面でGemini APIキーを入力してください"),
            )
            return
        }

        val settings = uiState.value.settings
        val includeDevices = aiChatLocalState.value.includeOwnedDevicesContext
        val devicesSnapshot = if (includeDevices) uiState.value.allDevices else emptyList()
        val requestId = aiChatRequestId.incrementAndGet()

        aiChatJob?.cancel()
        aiChatJob = viewModelScope.launch {
            aiChatLocalState.update { it.copy(isGenerating = true, statusStageText = null) }
            try {
                val existing = repository.getAiChatMessagesOnce(threadId)
                if (existing.isEmpty()) return@launch
                val lastMsg = existing.last()
                if (!lastMsg.isUser) {
                    repository.deleteAiChatMessage(lastMsg.id)
                }

                val refreshed = repository.getAiChatMessagesOnce(threadId)
                if (refreshed.isEmpty() || !refreshed.last().isUser) return@launch

                val turns = buildTurnsForApi(
                    messages = refreshed,
                    latestInlineImagesOverride = null,
                )
                val ownedContext = if (includeDevices) {
                    AiChatCodec.buildOwnedDevicesContext(devicesSnapshot)
                } else {
                    ""
                }

                val result = GeminiChatService.sendChat(
                    apiKey = key,
                    modelId = settings.geminiModelId,
                    turns = turns,
                    useGrounding = settings.geminiGroundingEnabled,
                    ownedDevicesContext = ownedContext,
                    thinkingLevel = settings.geminiThinkingLevel,
                    fallbackModelId = resolveFlashLiteFallbackModelId(),
                    onStatusStage = { stage ->
                        if (aiChatRequestId.get() == requestId) {
                            aiChatLocalState.update { it.copy(statusStageText = stage) }
                        }
                    },
                )

                if (aiChatRequestId.get() != requestId) return@launch

                result.onSuccess { reply ->
                    persistFallbackModelIfEnabled(
                        didFallback = reply.didFallbackToFlashLite,
                        resolvedModelId = reply.resolvedModelId,
                        persistEnabled = settings.aiAutoFallbackPersistModel,
                    )
                    repository.appendAiChatMessage(
                        AiChatMessageEntity(
                            threadId = threadId,
                            role = AiChatMessageEntity.ROLE_MODEL,
                            text = reply.answerText,
                            thoughtText = reply.thoughtText,
                            sourcesJson = AiChatCodec.encodeSources(reply.sources),
                            isError = false,
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                    reply.fallbackNotice?.let { notice ->
                        _snackbarEvents.tryEmit(SnackbarActionEvent.Plain(notice))
                    }
                }.onFailure { err ->
                    val errText = err.message?.takeIf { it.isNotBlank() } ?: "回答を再生成できませんでした"
                    repository.appendAiChatMessage(
                        AiChatMessageEntity(
                            threadId = threadId,
                            role = AiChatMessageEntity.ROLE_MODEL,
                            text = errText,
                            isError = true,
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                if (aiChatRequestId.get() == requestId) {
                    aiChatLocalState.update { it.copy(isGenerating = false, statusStageText = null) }
                }
            }
        }
    }

    private suspend fun buildTurnsForApi(
        messages: List<AiChatMessageEntity>,
        latestInlineImagesOverride: List<GeminiChatInlineImage>?,
    ): List<GeminiChatTurn> {
        val valid = messages
            .filterNot { it.isError }
            .takeLast(GeminiChatService.MAX_HISTORY_TURNS)
        val lastIdx = valid.lastIndex
        return valid.mapIndexed { idx, msg ->
            val images: List<GeminiChatInlineImage> = when {
                idx == lastIdx && msg.isUser && latestInlineImagesOverride != null -> latestInlineImagesOverride
                idx >= lastIdx - 2 && msg.isUser && msg.imagePaths.isNotEmpty() -> {
                    msg.imagePaths.take(3).mapNotNull { path ->
                        AiChatImageHelper.readFileAsBase64(path)?.let { b64 ->
                            GeminiChatInlineImage(mimeType = "image/jpeg", base64Data = b64)
                        }
                    }
                }
                else -> emptyList()
            }
            val text = if (msg.text.isBlank() && images.isEmpty() && msg.imagePaths.isNotEmpty()) {
                "[添付画像${msg.imagePaths.size}枚]"
            } else {
                msg.text
            }
            GeminiChatTurn(
                role = msg.role,
                text = text,
                inlineImages = images,
            )
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = getApplication<Application>()
            .getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun checkForAppUpdate(silent: Boolean = false, forceRecheck: Boolean = false) {
        if (silent && !isNetworkAvailable()) return

        val currentState = _appUpdateState.value
        if (!silent && !forceRecheck) {
            if (currentState.status == AppUpdateCheckStatus.DOWNLOADING) {
                return
            }
            val existingApk = currentState.downloadedApkPath?.let { File(it) }
            if ((currentState.status == AppUpdateCheckStatus.READY_TO_INSTALL ||
                    currentState.status == AppUpdateCheckStatus.NEEDS_INSTALL_PERMISSION) &&
                existingApk != null &&
                existingApk.exists() &&
                existingApk.length() > 0L
            ) {
                return
            }
        }

        appUpdateCheckJob?.cancel()
        val requestId = appUpdateCheckRequestId.incrementAndGet()
        val currentVersionRaw = BuildConfig.VERSION_NAME
        val currentDisplay = AppVersionComparator.formatDisplayVersion(currentVersionRaw)

        if (!silent) {
            _appUpdateState.update {
                it.copy(
                    currentVersionDisplay = currentDisplay,
                    status = AppUpdateCheckStatus.CHECKING,
                    downloadedBytes = 0L,
                    totalBytes = null,
                    errorMessage = null,
                )
            }
        }

        appUpdateCheckJob = viewModelScope.launch {
            val includeBeta = repository.settings.first().receiveBetaUpdates
            val result = AppUpdateService.fetchLatestRelease(includeBeta = includeBeta)
            if (appUpdateCheckRequestId.get() != requestId) return@launch

            when (result) {
                is AppUpdateFetchResult.Success -> {
                    val release = result.release
                    val isNewer = AppVersionComparator.isNewer(
                        candidateTag = release.tagName,
                        currentVersion = currentVersionRaw,
                    )
                    if (isNewer) {
                        if (silent) {
                            _appUpdateState.update {
                                it.copy(
                                    currentVersionDisplay = currentDisplay,
                                    status = AppUpdateCheckStatus.UPDATE_AVAILABLE,
                                    latestRelease = release,
                                    errorMessage = null,
                                    hasSilentUpdateAvailable = true,
                                )
                            }
                        } else {
                            val apkAsset = release.apkAsset
                            if (apkAsset == null) {
                                _appUpdateState.update {
                                    it.copy(
                                        currentVersionDisplay = currentDisplay,
                                        status = AppUpdateCheckStatus.ERROR,
                                        latestRelease = release,
                                        errorMessage = "このリリースにAPKファイルが添付されていません",
                                        hasSilentUpdateAvailable = true,
                                    )
                                }
                            } else {
                                startApkDownloadInternal(
                                    requestId = requestId,
                                    currentDisplay = currentDisplay,
                                    release = release,
                                    asset = apkAsset,
                                )
                            }
                        }
                    } else if (!silent) {
                        _appUpdateState.update {
                            it.copy(
                                currentVersionDisplay = currentDisplay,
                                status = AppUpdateCheckStatus.UP_TO_DATE,
                                latestRelease = release,
                                downloadedBytes = 0L,
                                totalBytes = null,
                                downloadedApkPath = null,
                                errorMessage = null,
                                hasSilentUpdateAvailable = false,
                            )
                        }
                    }
                }

                is AppUpdateFetchResult.Failure -> {
                    if (!silent) {
                        _appUpdateState.update {
                            it.copy(
                                currentVersionDisplay = currentDisplay,
                                status = AppUpdateCheckStatus.ERROR,
                                errorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    private suspend fun startApkDownloadInternal(
        requestId: Long,
        currentDisplay: String,
        release: GitHubReleaseInfo,
        asset: GitHubApkAsset,
    ) {
        val appContext = getApplication<Application>()
        _appUpdateState.update {
            it.copy(
                currentVersionDisplay = currentDisplay,
                status = AppUpdateCheckStatus.DOWNLOADING,
                latestRelease = release,
                downloadedBytes = 0L,
                totalBytes = asset.sizeBytes.takeIf { size -> size > 0L },
                downloadedApkPath = null,
                errorMessage = null,
                hasSilentUpdateAvailable = true,
            )
        }

        val notifTitle = "ガジェットハブ ${release.displayVersion} をダウンロード中"
        ProgressNotificationHelper.postProgress(
            context = appContext,
            kind = ProgressNotificationHelper.TaskKind.APK_DOWNLOAD,
            title = notifTitle,
            contentText = "ダウンロードを開始しています…",
            percent = 0,
            shortChipLabel = "0%",
        )
        var lastNotifMs = 0L

        val downloadResult = try {
            AppUpdateService.downloadApk(
                asset = asset,
                cacheDir = appContext.cacheDir,
                onProgress = { downloaded, total ->
                    if (appUpdateCheckRequestId.get() == requestId) {
                        _appUpdateState.update { state ->
                            if (state.status == AppUpdateCheckStatus.DOWNLOADING) {
                                state.copy(
                                    downloadedBytes = downloaded,
                                    totalBytes = total ?: state.totalBytes,
                                )
                            } else {
                                state
                            }
                        }
                        val now = System.currentTimeMillis()
                        if (now - lastNotifMs >= 500L) {
                            lastNotifMs = now
                            val pct = total?.takeIf { it > 0L }?.let {
                                ((downloaded * 100L) / it).toInt().coerceIn(0, 100)
                            }
                            val mbText = AppUpdateService.formatDownloadProgressMb(downloaded, total)
                            val detail = if (pct != null) "$pct% • $mbText" else mbText
                            ProgressNotificationHelper.postProgress(
                                context = appContext,
                                kind = ProgressNotificationHelper.TaskKind.APK_DOWNLOAD,
                                title = notifTitle,
                                contentText = detail,
                                percent = pct,
                                shortChipLabel = pct?.let { "${it}%" } ?: "DL中",
                            )
                        }
                    }
                },
            )
        } catch (ce: CancellationException) {
            ProgressNotificationHelper.cancel(appContext, ProgressNotificationHelper.TaskKind.APK_DOWNLOAD)
            throw ce
        }
        if (appUpdateCheckRequestId.get() != requestId) return

        when (downloadResult) {
            is ApkDownloadResult.Success -> {
                val canInstall = ApkInstallerHelper.canInstallPackages(appContext)
                val installPendingIntent = ProgressNotificationHelper.buildApkInstallPendingIntent(
                    context = appContext,
                    apkFile = downloadResult.apkFile,
                )
                ProgressNotificationHelper.postSuccess(
                    context = appContext,
                    kind = ProgressNotificationHelper.TaskKind.APK_DOWNLOAD,
                    title = "${release.displayVersion} のダウンロードが完了しました",
                    contentText = "タップしてアップデートをインストールできます。",
                    contentIntent = installPendingIntent,
                )
                _appUpdateState.update {
                    it.copy(
                        status = if (canInstall) {
                            AppUpdateCheckStatus.READY_TO_INSTALL
                        } else {
                            AppUpdateCheckStatus.NEEDS_INSTALL_PERMISSION
                        },
                        downloadedBytes = downloadResult.totalBytes,
                        totalBytes = downloadResult.totalBytes,
                        downloadedApkPath = downloadResult.apkFile.absolutePath,
                        pendingAutoInstallTrigger = if (canInstall) it.pendingAutoInstallTrigger + 1L else it.pendingAutoInstallTrigger,
                        errorMessage = null,
                    )
                }
            }

            is ApkDownloadResult.Failure -> {
                ProgressNotificationHelper.postFailure(
                    context = appContext,
                    kind = ProgressNotificationHelper.TaskKind.APK_DOWNLOAD,
                    title = "アップデートのダウンロードに失敗しました",
                    errorText = downloadResult.message,
                )
                _appUpdateState.update {
                    it.copy(
                        status = AppUpdateCheckStatus.ERROR,
                        downloadedBytes = 0L,
                        downloadedApkPath = null,
                        errorMessage = downloadResult.message,
                    )
                }
            }
        }
    }

    fun cancelAppUpdateCheck() {
        appUpdateCheckRequestId.incrementAndGet()
        appUpdateCheckJob?.cancel()
        appUpdateCheckJob = null
        val appContext = getApplication<Application>()
        ProgressNotificationHelper.cancel(appContext, ProgressNotificationHelper.TaskKind.APK_DOWNLOAD)
        AppUpdateService.cleanupOldUpdates(appContext.cacheDir)
        _appUpdateState.update { state ->
            if (state.status == AppUpdateCheckStatus.DOWNLOADING || state.status == AppUpdateCheckStatus.CHECKING) {
                state.copy(
                    status = if (state.hasSilentUpdateAvailable && state.latestRelease != null) {
                        AppUpdateCheckStatus.UPDATE_AVAILABLE
                    } else {
                        AppUpdateCheckStatus.IDLE
                    },
                    downloadedBytes = 0L,
                    totalBytes = null,
                    downloadedApkPath = null,
                    errorMessage = null,
                )
            } else {
                state
            }
        }
    }

    fun installDownloadedApk(context: Context = getApplication()) {
        val state = _appUpdateState.value
        val apkFile = state.downloadedApkPath?.let { File(it) }
        if (apkFile == null || !apkFile.exists() || apkFile.length() <= 0L) {
            _appUpdateState.update {
                it.copy(
                    status = AppUpdateCheckStatus.ERROR,
                    downloadedApkPath = null,
                    errorMessage = "インストール用のAPKファイルが見つかりませんでした。再試行してください",
                )
            }
            return
        }

        if (!ApkInstallerHelper.canInstallPackages(context)) {
            _appUpdateState.update {
                it.copy(status = AppUpdateCheckStatus.NEEDS_INSTALL_PERMISSION)
            }
            return
        }

        ApkInstallerHelper.launchApkInstaller(context, apkFile)
            .onFailure { err ->
                _appUpdateState.update {
                    it.copy(
                        status = AppUpdateCheckStatus.ERROR,
                        errorMessage = err.message?.takeIf { msg -> msg.isNotBlank() }
                            ?: "インストーラーを起動できませんでした",
                    )
                }
            }
    }

    fun onResumeCheckInstallPermission(context: Context = getApplication()) {
        val state = _appUpdateState.value
        if (state.status != AppUpdateCheckStatus.NEEDS_INSTALL_PERMISSION) return
        if (!ApkInstallerHelper.canInstallPackages(context)) return

        _appUpdateState.update {
            it.copy(status = AppUpdateCheckStatus.READY_TO_INSTALL)
        }
        installDownloadedApk(context)
    }

    override fun onCleared() {
        cancelAppUpdateCheck()
        cancelAiChatGeneration()
        super.onCleared()
    }
}
