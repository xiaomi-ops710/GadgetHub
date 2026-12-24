package com.amiami.gadgethub.data

import kotlinx.coroutines.flow.Flow

class GadgetRepository(
    private val deviceDao: DeviceDao,
    private val newsArticleDao: NewsArticleDao,
    private val ownershipHistoryDao: OwnershipHistoryDao,
    private val aiChatDao: AiChatDao,
    private val preferencesRepository: AppPreferencesRepository,
    private val companionLinkDao: DeviceCompanionLinkDao? = null,
    private val specDraftProvider: SpecDraftProvider = LocalPresetSpecDraftProvider(),
) {
    val allDevices: Flow<List<DeviceEntity>> = deviceDao.observeAllDevices()
    val ownedDevices: Flow<List<DeviceEntity>> = deviceDao.observeOwnedDevices()
    val candidateDevices: Flow<List<DeviceEntity>> = deviceDao.observeCandidateDevices()
    val newsArticles: Flow<List<NewsArticleEntity>> = newsArticleDao.observeAllArticles()
    val historyEntries: Flow<List<OwnershipHistoryEntity>> = ownershipHistoryDao.observeAllHistory()
    val aiChatThreads: Flow<List<AiChatThreadEntity>> = aiChatDao.observeAllThreads()
    val companionLinks: Flow<List<DeviceCompanionLinkEntity>> =
        companionLinkDao?.observeAllLinks() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    val settings: Flow<AppSettings> = preferencesRepository.settingsFlow

    suspend fun ensureSeeded() {
        if (!preferencesRepository.isInitialSeedDone()) {
            preferencesRepository.markInitialSeedDone()
        }
    }

    suspend fun replaceNewsArticles(articles: List<NewsArticleEntity>) {
        newsArticleDao.deleteAllArticles()
        if (articles.isNotEmpty()) {
            newsArticleDao.insertArticles(articles)
        }
    }

    suspend fun updateNewsArticleImageUrl(sourceUrl: String, imageUrl: String) {
        newsArticleDao.updateImageUrlBySourceUrl(sourceUrl, imageUrl)
    }

    suspend fun countCachedNews(): Int = newsArticleDao.countArticles()

    suspend fun saveDevice(device: DeviceEntity): Long {
        val resolvedStatus = device.statusEnum
        val stamped = device.copy(
            ownershipStatus = resolvedStatus.name,
            isOwned = resolvedStatus == DeviceOwnershipStatus.OWNED,
            updatedAt = System.currentTimeMillis(),
        )
        return if (stamped.id == 0L) {
            deviceDao.insertDevice(stamped)
        } else {
            deviceDao.updateDevice(stamped)
            stamped.id
        }
    }

    suspend fun deleteDevice(device: DeviceEntity) {
        deviceDao.deleteDevice(device)
        companionLinkDao?.deleteByDeviceId(device.id)
    }

    suspend fun getCompanionLink(deviceId: Long): DeviceCompanionLinkEntity? =
        companionLinkDao?.getByDeviceId(deviceId)

    suspend fun linkCompanionDevice(
        deviceId: Long,
        macAddress: String,
        bluetoothName: String,
    ): DeviceCompanionLinkEntity {
        val normalized = CompanionConnectionTracker.normalizeMacAddress(macAddress)
        val existing = companionLinkDao?.getByDeviceId(deviceId)
        val entity = if (existing != null && existing.normalizedMac == normalized) {
            existing.copy(bluetoothName = bluetoothName.trim().ifBlank { existing.bluetoothName })
        } else {
            DeviceCompanionLinkEntity(
                deviceId = deviceId,
                macAddress = normalized,
                bluetoothName = bluetoothName.trim(),
            )
        }
        companionLinkDao?.deleteOtherLinksWithMac(normalized, deviceId)
        companionLinkDao?.upsertLink(entity)
        return entity
    }

    suspend fun unlinkCompanionDevice(deviceId: Long): DeviceCompanionLinkEntity? {
        val existing = companionLinkDao?.getByDeviceId(deviceId)
        companionLinkDao?.deleteByDeviceId(deviceId)
        return existing
    }

    suspend fun resolveSpecDraft(modelName: String): SpecDraftResult {
        val localDevices = deviceDao.getAllDevicesOnce()
        return specDraftProvider.resolveByModelName(modelName, localDevices)
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        preferencesRepository.setDynamicColorEnabled(enabled)
    }

    suspend fun setAccentPreset(preset: AccentColorPreset) {
        preferencesRepository.setAccentPreset(preset)
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        preferencesRepository.setThemeMode(mode)
    }

    suspend fun setDarkBackgroundStyle(style: DarkBackgroundStyle) {
        preferencesRepository.setDarkBackgroundStyle(style)
    }

    suspend fun setDeviceDetailStyle(style: DeviceDetailStyle) {
        preferencesRepository.setDeviceDetailStyle(style)
    }

    suspend fun setColorOsHeroBgPath(path: String) {
        preferencesRepository.setColorOsHeroBgPath(path)
    }

    suspend fun setColorOsHeroBgScrimAlpha(alpha: Float) {
        preferencesRepository.setColorOsHeroBgScrimAlpha(alpha)
    }

    suspend fun resetColorOsHeroBackground() {
        preferencesRepository.resetColorOsHeroBackground()
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        preferencesRepository.setHapticsEnabled(enabled)
    }

    suspend fun setExpressiveMotionEnabled(enabled: Boolean) {
        preferencesRepository.setExpressiveMotionEnabled(enabled)
    }

    suspend fun setAiEnabled(enabled: Boolean) {
        preferencesRepository.setAiEnabled(enabled)
    }

    suspend fun setNeuralGlowEnabled(enabled: Boolean) {
        preferencesRepository.setNeuralGlowEnabled(enabled)
    }

    suspend fun setGeminiModelId(modelId: String) {
        preferencesRepository.setGeminiModelId(modelId)
    }

    suspend fun setGeminiGroundingEnabled(enabled: Boolean) {
        preferencesRepository.setGeminiGroundingEnabled(enabled)
    }

    suspend fun setGeminiThinkingLevel(level: GeminiThinkingLevel) {
        preferencesRepository.setGeminiThinkingLevel(level)
    }

    suspend fun togglePinnedAiChatThread(threadId: Long) {
        preferencesRepository.togglePinnedAiChatThread(threadId)
    }

    suspend fun unpinAiChatThread(threadId: Long) {
        preferencesRepository.unpinAiChatThread(threadId)
    }

    suspend fun setAiAutoFallbackPersistModel(persist: Boolean) {
        preferencesRepository.setAiAutoFallbackPersistModel(persist)
    }

    suspend fun saveCachedGeminiModels(models: List<GeminiModelOption>) {
        preferencesRepository.saveCachedGeminiModels(models)
    }

    suspend fun saveRssFeeds(feeds: List<RssFeedSource>) {
        preferencesRepository.saveRssFeeds(feeds)
    }

    suspend fun saveNewsNgWords(words: List<String>) {
        preferencesRepository.saveNewsNgWords(words)
    }

    suspend fun saveBookmarkedNews(articles: List<BookmarkedNewsArticle>) {
        preferencesRepository.saveBookmarkedNews(articles)
    }

    suspend fun setShowReturnCountdown(enabled: Boolean) {
        preferencesRepository.setShowReturnCountdown(enabled)
    }

    suspend fun setReturnTarget(label: String, dateIso: String) {
        preferencesRepository.setReturnTarget(label, dateIso)
    }

    suspend fun setReceiveBetaUpdates(enabled: Boolean) {
        preferencesRepository.setReceiveBetaUpdates(enabled)
    }

    suspend fun setNotificationsMasterEnabled(enabled: Boolean) {
        preferencesRepository.setNotificationsMasterEnabled(enabled)
    }

    suspend fun setNotifyAppUpdates(enabled: Boolean) {
        preferencesRepository.setNotifyAppUpdates(enabled)
    }

    suspend fun setNotifyReturnReminders(enabled: Boolean) {
        preferencesRepository.setNotifyReturnReminders(enabled)
    }

    suspend fun setNotifyDeviceConnection(enabled: Boolean) {
        preferencesRepository.setNotifyDeviceConnection(enabled)
    }

    suspend fun setNotifyLowBatteryAlert(enabled: Boolean) {
        preferencesRepository.setNotifyLowBatteryAlert(enabled)
    }

    suspend fun setLastNotifiedUpdateVersion(versionTag: String) {
        preferencesRepository.setLastNotifiedUpdateVersion(versionTag)
    }

    suspend fun pruneNotifiedReturnMilestonesForTarget(targetKey: String, newDateIso: String) {
        preferencesRepository.pruneNotifiedReturnMilestonesForTarget(targetKey, newDateIso)
    }

    suspend fun resetAppearanceDefaults() {
        preferencesRepository.resetAppearanceDefaults()
    }

    suspend fun getAllDevicesOnce(): List<DeviceEntity> = deviceDao.getAllDevicesOnce()

    suspend fun deleteAllDevices() {
        deviceDao.deleteAllDevices()
        companionLinkDao?.deleteAllLinks()
    }

    suspend fun getSavedCompareSlots(): List<PersistedCompareSlot> =
        preferencesRepository.getSavedCompareSlots()

    suspend fun saveCompareSlots(slots: List<PersistedCompareSlot>) {
        preferencesRepository.saveCompareSlots(slots)
    }

    suspend fun applySettingsSnapshot(settings: AppSettings) {
        preferencesRepository.applySettingsSnapshot(settings)
    }

    suspend fun getAllHistoryOnce(): List<OwnershipHistoryEntity> =
        ownershipHistoryDao.getAllHistoryOnce()

    suspend fun saveHistoryEntry(entry: OwnershipHistoryEntity): Long {
        val stamped = entry.copy(updatedAt = System.currentTimeMillis())
        return if (stamped.id == 0L) {
            ownershipHistoryDao.insertHistory(stamped)
        } else {
            ownershipHistoryDao.updateHistory(stamped)
            stamped.id
        }
    }

    suspend fun insertHistoryEntries(entries: List<OwnershipHistoryEntity>) {
        if (entries.isNotEmpty()) {
            ownershipHistoryDao.insertHistoryEntries(entries)
        }
    }

    suspend fun deleteHistoryEntry(entry: OwnershipHistoryEntity) {
        ownershipHistoryDao.deleteHistory(entry)
    }

    suspend fun deleteAllHistory() {
        ownershipHistoryDao.deleteAllHistory()
    }

    fun observeAiChatMessages(threadId: Long): Flow<List<AiChatMessageEntity>> =
        aiChatDao.observeMessagesForThread(threadId)

    suspend fun getAiChatMessagesOnce(threadId: Long): List<AiChatMessageEntity> =
        aiChatDao.getMessagesForThreadOnce(threadId)

    suspend fun createAiChatThread(title: String): Long {
        val now = System.currentTimeMillis()
        return aiChatDao.insertThread(
            AiChatThreadEntity(
                title = title,
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    suspend fun appendAiChatMessage(message: AiChatMessageEntity): Long {
        val id = aiChatDao.insertMessage(message)
        aiChatDao.touchThread(message.threadId, message.createdAt)
        return id
    }

    suspend fun deleteAiChatMessage(messageId: Long) {
        aiChatDao.deleteMessageById(messageId)
    }

    suspend fun deleteAiChatThread(threadId: Long): List<String> {
        val messages = aiChatDao.getMessagesForThreadOnce(threadId)
        val imagePaths = messages.flatMap { it.imagePaths }
        aiChatDao.deleteMessagesForThread(threadId)
        aiChatDao.deleteThreadById(threadId)
        return imagePaths
    }

    suspend fun getAllAiChatThreadsWithMessagesOnce(): List<Pair<AiChatThreadEntity, List<AiChatMessageEntity>>> {
        val threads = aiChatDao.getAllThreadsOnce()
        return threads.map { thread ->
            thread to aiChatDao.getMessagesForThreadOnce(thread.id)
        }
    }

    suspend fun insertAiChatThreadRaw(thread: AiChatThreadEntity): Long =
        aiChatDao.insertThread(thread)

    suspend fun deleteAllAiChatData(): List<String> {
        val threads = aiChatDao.getAllThreadsOnce()
        val imagePaths = threads.flatMap { thread ->
            aiChatDao.getMessagesForThreadOnce(thread.id).flatMap { it.imagePaths }
        }
        aiChatDao.deleteAllMessages()
        aiChatDao.deleteAllThreads()
        return imagePaths
    }
}
