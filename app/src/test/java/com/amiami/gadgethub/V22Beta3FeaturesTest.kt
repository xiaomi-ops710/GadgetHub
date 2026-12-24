package com.amiami.gadgethub

import com.amiami.gadgethub.appfunctions.GadgetAppFunctionsUseCase
import com.amiami.gadgethub.data.AiGroundingFallbackPolicy
import com.amiami.gadgethub.data.AppVersionComparator
import com.amiami.gadgethub.data.AudioSpecs
import com.amiami.gadgethub.data.CategorySpecsCodec
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.data.PcSpecs
import com.amiami.gadgethub.data.UpdateChannel
import com.amiami.gadgethub.data.WatchSpecs
import com.amiami.gadgethub.ui.screens.AboutChangelogCatalog
import com.amiami.gadgethub.ui.screens.EditorDismissAction
import com.amiami.gadgethub.ui.screens.EditorDismissGuard
import com.amiami.gadgethub.ui.screens.EditorDismissUiState
import com.amiami.gadgethub.util.AiErrorFormatter
import com.amiami.gadgethub.util.AppDeepLinkDestination
import com.amiami.gadgethub.util.ShareReceiveHelper
import com.amiami.gadgethub.util.SharedGadgetPayload
import com.amiami.gadgethub.util.SharedMetadataFetchOutcome
import com.amiami.gadgethub.util.SharedPageMetadata
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class V22Beta3FeaturesTest {

    // 1. Version metadata & SemVer progression for v2.2-beta3
    @Test
    fun versionMetadata_isBumpedTo2_2Beta3AndOrdersCorrectly() {
        assertEquals("com.amiami.gadgethub", BuildConfig.APPLICATION_ID)
        assertEquals("2.2", BuildConfig.VERSION_NAME)
        assertEquals(12, BuildConfig.VERSION_CODE)
        assertFalse(AppVersionComparator.isPrereleaseVersion(BuildConfig.VERSION_NAME))
        assertTrue(AppVersionComparator.compare("2.2-beta2", "2.2-beta3") < 0)
        assertTrue(AppVersionComparator.compare("2.2-beta3", "2.2.0") < 0)
        assertTrue(AppVersionComparator.compare("2.2-beta3", "2.2") < 0)
    }

    // 2. Share Sheet metadata fetch timeout, failure, blocked URL, and manual draft fallback
    @Test
    fun shareReceiveHelper_handlesTimeoutFailureBlockedUrlAndManualDraft() = runBlocking {
        // Blocked localhost / non-public URL must skip immediately without network call
        val blocked = ShareReceiveHelper.fetchPageMetadataWithTimeout(
            rawUrl = "http://127.0.0.1/secret",
            timeoutMs = 200L,
            fetcher = { error("Should never be invoked for blocked URLs") },
        )
        assertEquals(SharedMetadataFetchOutcome.BLOCKED, blocked.outcome)
        assertNull(blocked.metadata)

        // Hanging fetcher must cleanly time out instead of freezing forever
        val timedOut = ShareReceiveHelper.fetchPageMetadataWithTimeout(
            rawUrl = "https://example.com/xiaomi-15-ultra",
            timeoutMs = 100L,
            fetcher = {
                delay(500L)
                SharedPageMetadata(title = "Late Title")
            },
        )
        assertEquals(SharedMetadataFetchOutcome.TIMED_OUT, timedOut.outcome)
        assertNull(timedOut.metadata)

        // Exception inside fetcher returns FAILED cleanly
        val failed = ShareReceiveHelper.fetchPageMetadataWithTimeout(
            rawUrl = "https://example.com/pixel-10",
            timeoutMs = 500L,
            fetcher = { throw RuntimeException("Connection reset") },
        )
        assertEquals(SharedMetadataFetchOutcome.FAILED, failed.outcome)
        assertNull(failed.metadata)

        // Successful fetcher returns metadata
        val succeeded = ShareReceiveHelper.fetchPageMetadataWithTimeout(
            rawUrl = "https://www.mi.com/jp/product/xiaomi-15/",
            timeoutMs = 500L,
            fetcher = { SharedPageMetadata(title = "Xiaomi 15 - Xiaomi Japan") },
        )
        assertEquals(SharedMetadataFetchOutcome.SUCCESS, succeeded.outcome)
        assertEquals("Xiaomi 15 - Xiaomi Japan", succeeded.metadata?.title)
        assertEquals("mi.com", ShareReceiveHelper.extractHostLabel("https://www.mi.com/jp/product/xiaomi-15/"))

        // Manual draft preserves refined candidate name, ownership status, and combinedMemo
        val payload = SharedGadgetPayload(
            subject = "Xiaomi 15",
            rawText = "Xiaomi 15 チェック https://www.mi.com/jp/product/xiaomi-15/",
            url = "https://www.mi.com/jp/product/xiaomi-15/",
            suggestedQuery = "Xiaomi 15",
            combinedMemo = "Xiaomi 15 チェック https://www.mi.com/jp/product/xiaomi-15/",
        )
        val draftDevice = ShareReceiveHelper.buildManualDraftDevice(
            payload = payload,
            metadata = succeeded.metadata,
            ownershipStatus = DeviceOwnershipStatus.WISHLIST,
        )
        assertEquals(0L, draftDevice.id)
        assertTrue(draftDevice.name.contains("Xiaomi 15"))
        assertEquals(DeviceOwnershipStatus.WISHLIST, draftDevice.statusEnum)
        assertTrue(draftDevice.freeMemo.contains("https://www.mi.com/jp/product/xiaomi-15/"))
    }

    // 3. AI Search Grounding 429 / RESOURCE_EXHAUSTED single fallback & AiErrorFormatter classification
    @Test
    fun groundingFallbackPolicyAndErrorFormatter_distinguishSearchQuotaFromApiKeyQuota() {
        // Policy triggers single fallback on 429 / RESOURCE_EXHAUSTED / 400 / 403 when grounding was enabled
        assertTrue(AiGroundingFallbackPolicy.shouldFallbackWithoutGrounding(true, 429, "RESOURCE_EXHAUSTED"))
        assertTrue(AiGroundingFallbackPolicy.shouldFallbackWithoutGrounding(true, 400, "Tool google_search not supported"))
        assertTrue(AiGroundingFallbackPolicy.shouldFallbackWithoutGrounding(true, 403, "Search tool permission denied"))
        assertFalse(AiGroundingFallbackPolicy.shouldFallbackWithoutGrounding(false, 429, "RESOURCE_EXHAUSTED"))
        assertFalse(AiGroundingFallbackPolicy.shouldFallbackWithoutGrounding(true, 503, "UNAVAILABLE"))

        // Critical regression guard: once grounding was dropped on primary model, NEVER re-enable on Flash-Lite fallback
        assertFalse(
            AiGroundingFallbackPolicy.allowGroundingOnModelFallback(
                initialGroundingRequested = true,
                groundingAlreadyFailed = true,
            ),
        )
        assertTrue(
            AiGroundingFallbackPolicy.allowGroundingOnModelFallback(
                initialGroundingRequested = true,
                groundingAlreadyFailed = false,
            ),
        )
        assertFalse(
            AiGroundingFallbackPolicy.allowGroundingOnModelFallback(
                initialGroundingRequested = false,
                groundingAlreadyFailed = false,
            ),
        )

        // Cooldown prevents accidental rapid double taps on the same query
        assertTrue(
            AiGroundingFallbackPolicy.isWithinDuplicateCooldown(
                lastQueryKey = "xiaomi 15|true",
                newQueryKey = "xiaomi 15|true",
                lastRequestElapsedMs = 10_000L,
                nowElapsedMs = 10_500L,
            ),
        )
        assertFalse(
            AiGroundingFallbackPolicy.isWithinDuplicateCooldown(
                lastQueryKey = "xiaomi 15|true",
                newQueryKey = "xiaomi 15|true",
                lastRequestElapsedMs = 10_000L,
                nowElapsedMs = 12_000L,
            ),
        )
        assertFalse(
            AiGroundingFallbackPolicy.isWithinDuplicateCooldown(
                lastQueryKey = "xiaomi 15|true",
                newQueryKey = "pixel 10|true",
                lastRequestElapsedMs = 10_000L,
                nowElapsedMs = 10_200L,
            ),
        )

        // Compose notice mentions grounding drop honestly
        val notice = AiGroundingFallbackPolicy.composeFallbackNotice(
            groundingDropped = true,
            switchedToFlashLite = true,
            fallbackModelId = "gemini-3.5-flash-lite",
        )
        assertNotNull(notice)
        assertTrue(notice!!.contains("検索なし"))

        // Error formatter: 429 with grounding enabled -> distinguishes Web search quota and suggests retry without grounding
        val grounding429 = AiErrorFormatter.format(
            rawMessage = "HTTP 429 RESOURCE_EXHAUSTED: Quota exceeded for google_search",
            usedGrounding = true,
        )
        assertEquals(429, grounding429.httpCode)
        assertTrue(grounding429.isGroundingRelated)
        assertTrue(grounding429.suggestRetryWithoutGrounding)
        assertTrue(grounding429.title.contains("Web検索"))

        // Error formatter: 429 WITHOUT grounding -> regular API key rate limit (no retry-without-grounding button)
        val plain429 = AiErrorFormatter.format(
            rawMessage = "HTTP 429 RESOURCE_EXHAUSTED: Too Many Requests",
            usedGrounding = false,
        )
        assertEquals(429, plain429.httpCode)
        assertFalse(plain429.isGroundingRelated)
        assertFalse(plain429.suggestRetryWithoutGrounding)

        // Error formatter: 401/403 API key invalid -> suggests opening AI settings
        val invalidKey = AiErrorFormatter.format(
            rawMessage = "HTTP 401 UNAUTHENTICATED: API key not valid",
            usedGrounding = true,
        )
        assertEquals(401, invalidKey.httpCode)
        assertTrue(invalidKey.suggestOpenAiSettings)
        assertFalse(invalidKey.suggestRetryWithoutGrounding)
    }

    // 4. Channel-aware Changelog filtering in AboutScreen
    @Test
    fun aboutChangelogCatalog_filtersPrereleasesByUpdateChannel() {
        val betaEntries = AboutChangelogCatalog.filterForChannel(UpdateChannel.BETA)
        val stableEntries = AboutChangelogCatalog.filterForChannel(UpdateChannel.STABLE)

        // Beta channel includes v2.2 at the top and preserves v2.2-beta4..2 history
        assertTrue(betaEntries.isNotEmpty())
        assertEquals("v2.2", betaEntries.first().versionTag)
        assertFalse(betaEntries.first().isPrerelease)
        assertTrue(betaEntries.first().isLatest)
        assertEquals(1, betaEntries.count { it.isLatest })
        assertTrue(betaEntries.any { it.versionTag == "v2.2-beta4" && it.isPrerelease })
        assertTrue(betaEntries.any { it.versionTag == "v2.2-beta3" && it.isPrerelease })
        assertTrue(betaEntries.any { it.versionTag == "v2.2-beta2" && it.isPrerelease })
        assertTrue(betaEntries.any { it.versionTag == "v2.1" && !it.isPrerelease })

        // Stable channel hides ALL prerelease versions and marks v2.2 as latest
        assertTrue(stableEntries.isNotEmpty())
        assertTrue(stableEntries.none { it.isPrerelease })
        assertTrue(stableEntries.none { it.versionTag.contains("beta", ignoreCase = true) })
        assertEquals("v2.2", stableEntries.first().versionTag)
        assertTrue(stableEntries.first().isLatest)
        assertEquals(1, stableEntries.count { it.isLatest })
    }

    // 5. DeviceEditorSheet "編集を続ける" / discard guard state transitions
    @Test
    fun editorDismissGuard_keepsEditorOpenAndRestoresSheetOnContinueEditing() {
        // Dirty form: swipe/back requests dismiss -> opens discard confirm, blocks sheet hide
        assertFalse(
            EditorDismissGuard.allowSheetStateTransitionToHidden(
                hasUnsavedChanges = true,
                isClosingConfirmed = false,
            ),
        )
        assertEquals(
            EditorDismissAction.SHOW_DISCARD_CONFIRM,
            EditorDismissGuard.onDismissRequested(hasUnsavedChanges = true),
        )

        // User taps "編集を続ける" when sheet was already hidden -> closes dialog, keeps open, triggers reopen
        val continueWhenHidden = EditorDismissGuard.onContinueEditing(sheetCurrentlyVisible = false)
        assertFalse(continueWhenHidden.showDiscardConfirm)
        assertFalse(continueWhenHidden.dismissed)
        assertTrue(continueWhenHidden.shouldReopenSheet)

        // User taps "編集を続ける" when sheet is still visible -> closes dialog without redundant reopen
        val continueWhenVisible = EditorDismissGuard.onContinueEditing(sheetCurrentlyVisible = true)
        assertFalse(continueWhenVisible.showDiscardConfirm)
        assertFalse(continueWhenVisible.dismissed)
        assertFalse(continueWhenVisible.shouldReopenSheet)

        // User taps "破棄する" -> confirms closing and allows sheet hide
        val afterDiscard = EditorDismissGuard.onConfirmDiscard()
        assertFalse(afterDiscard.showDiscardConfirm)
        assertFalse(afterDiscard.shouldReopenSheet)
        assertTrue(afterDiscard.dismissed)
        assertTrue(
            EditorDismissGuard.allowSheetStateTransitionToHidden(
                hasUnsavedChanges = true,
                isClosingConfirmed = true,
            ),
        )

        // Clean form: dismisses immediately without showing confirmation
        assertEquals(
            EditorDismissAction.DISMISS_IMMEDIATELY,
            EditorDismissGuard.onDismissRequested(hasUnsavedChanges = false),
        )
        assertTrue(
            EditorDismissGuard.allowSheetStateTransitionToHidden(
                hasUnsavedChanges = false,
                isClosingConfirmed = false,
            ),
        )
    }

    // 6. AppFunctions UseCase (search, 5-category key specs, screen allowlist, strict privacy boundary)
    @Test
    fun appFunctionsUseCase_searchesAll5CategoriesAndNeverLeaksSensitiveFields() {
        val sampleDevices = listOf(
            DeviceEntity(
                id = 1L,
                name = "Xiaomi 15 Ultra",
                manufacturer = "Xiaomi",
                category = DeviceCategory.SMARTPHONE.name,
                ownershipStatus = DeviceOwnershipStatus.OWNED.name,
                role = "メイン機",
                soc = "Snapdragon 8 Elite",
                memoryStorage = "16GB / 512GB",
                battery = "5410mAh",
                purchasePriceYen = 199800,
                resalePriceYen = 135000,
                returnDueDate = "2027-03-31",
                freeMemo = "SECRET_API_KEY_12345 個人メモ",
                imagePath = "/data/user/0/com.amiami.gadgethub/files/private_photo.jpg",
                updatedAt = 500L,
            ),
            DeviceEntity(
                id = 2L,
                name = "AirPods Pro 2",
                manufacturer = "Apple",
                category = DeviceCategory.EARPHONES.name,
                ownershipStatus = DeviceOwnershipStatus.OWNED.name,
                categorySpecsJson = CategorySpecsCodec.encodeAudioSpecs(
                    AudioSpecs(
                        subtype = "TWS",
                        ancType = "ADAPTIVE",
                        codecs = listOf("AAC"),
                        batteryUnitAncOn = "6時間",
                        batteryTotalAncOn = "30時間",
                    ),
                ),
                updatedAt = 400L,
            ),
            DeviceEntity(
                id = 3L,
                name = "Apple Watch Series 10",
                manufacturer = "Apple",
                category = DeviceCategory.SMARTWATCH.name,
                ownershipStatus = DeviceOwnershipStatus.OWNED.name,
                categorySpecsJson = CategorySpecsCodec.encodeWatchSpecs(
                    WatchSpecs(
                        watchOs = "WATCHOS",
                        caseSizeMm = "46mm",
                        nfcPayment = "FELICA_SUICA",
                    ),
                ),
                updatedAt = 300L,
            ),
            DeviceEntity(
                id = 4L,
                name = "MacBook Air 13 M4",
                manufacturer = "Apple",
                category = DeviceCategory.PC.name,
                ownershipStatus = DeviceOwnershipStatus.WISHLIST.name,
                categorySpecsJson = CategorySpecsCodec.encodePcSpecs(
                    PcSpecs(
                        subtype = "LAPTOP",
                        cpuModel = "Apple M4",
                        memoryCapacityGb = "16GB",
                        storageSummary = "512GB SSD",
                    ),
                ),
                updatedAt = 200L,
            ),
            DeviceEntity(
                id = 5L,
                name = "iPad Pro 13 M4",
                manufacturer = "Apple",
                category = DeviceCategory.TABLET.name,
                ownershipStatus = DeviceOwnershipStatus.OWNED.name,
                soc = "Apple M4",
                displaySpec = "13インチ Tandem OLED",
                updatedAt = 100L,
            ),
            DeviceEntity(
                id = 6L,
                name = "Archived Old Phone",
                category = DeviceCategory.SMARTPHONE.name,
                ownershipStatus = DeviceOwnershipStatus.PAST.name,
                isArchived = true,
            ),
        )

        // Search excludes archived devices and filters accurately by category/status/query
        val allActive = GadgetAppFunctionsUseCase.searchDevices(sampleDevices)
        assertEquals(5, allActive.totalMatchedCount)
        assertTrue(allActive.items.none { it.id == 6L })

        val ownedOnly = GadgetAppFunctionsUseCase.searchDevices(sampleDevices, status = "owned")
        assertEquals(4, ownedOnly.totalMatchedCount)

        val pcWishlist = GadgetAppFunctionsUseCase.searchDevices(
            devices = sampleDevices,
            query = "M4",
            category = "pc",
            status = "wishlist",
        )
        assertEquals(1, pcWishlist.totalMatchedCount)
        assertEquals("MacBook Air 13 M4", pcWishlist.items.first().name)

        // Key specs work for all 5 categories and strictly exclude sensitive fields
        val phoneSpecs = GadgetAppFunctionsUseCase.getDeviceKeySpecs(sampleDevices, deviceId = 1L)
        assertEquals("Xiaomi 15 Ultra", phoneSpecs.name)
        assertTrue(phoneSpecs.specs.any { it.label == "SoC" && it.value == "Snapdragon 8 Elite" })
        val serializedLeakCheck = "${phoneSpecs.summary} ${phoneSpecs.specs}"
        assertFalse(serializedLeakCheck.contains("199800"))
        assertFalse(serializedLeakCheck.contains("135000"))
        assertFalse(serializedLeakCheck.contains("SECRET_API_KEY"))
        assertFalse(serializedLeakCheck.contains("private_photo.jpg"))
        assertFalse(serializedLeakCheck.contains("2027-03-31"))

        val audioSpecs = GadgetAppFunctionsUseCase.getDeviceKeySpecs(sampleDevices, deviceName = "AirPods")
        assertTrue(audioSpecs.specs.any { it.label == "タイプ" })
        assertTrue(audioSpecs.specs.any { it.label == "対応コーデック" && it.value.contains("AAC") })

        val watchSpecs = GadgetAppFunctionsUseCase.getDeviceKeySpecs(sampleDevices, deviceId = 3L)
        assertTrue(watchSpecs.specs.any { it.label == "OS" })
        assertTrue(watchSpecs.specs.any { it.label == "NFC決済" })

        val pcSpecs = GadgetAppFunctionsUseCase.getDeviceKeySpecs(sampleDevices, deviceId = 4L)
        assertTrue(pcSpecs.specs.any { it.label == "CPU" && it.value == "Apple M4" })
        assertTrue(pcSpecs.specs.any { it.label == "ストレージ" && it.value == "512GB SSD" })

        val tabletSpecs = GadgetAppFunctionsUseCase.getDeviceKeySpecs(sampleDevices, deviceId = 5L)
        assertTrue(tabletSpecs.specs.any { it.label == "ディスプレイ" && it.value.contains("OLED") })

        // Missing device throws NoSuchElementException (mapped to AppFunctionElementNotFoundException in service)
        var threwNotFound = false
        try {
            GadgetAppFunctionsUseCase.getDeviceKeySpecs(sampleDevices, deviceId = 999L)
        } catch (_: NoSuchElementException) {
            threwNotFound = true
        }
        assertTrue(threwNotFound)

        // Screen navigation allowlist permits safe screens and rejects settings/private routes
        assertEquals(
            AppDeepLinkDestination.Compare,
            GadgetAppFunctionsUseCase.resolveOpenScreenDestination("compare").destination,
        )
        assertEquals(
            AppDeepLinkDestination.News,
            GadgetAppFunctionsUseCase.resolveOpenScreenDestination("news").destination,
        )
        assertEquals(
            AppDeepLinkDestination.AiChat,
            GadgetAppFunctionsUseCase.resolveOpenScreenDestination("ai_chat", aiEnabled = true).destination,
        )
        assertEquals(
            AppDeepLinkDestination.Home,
            GadgetAppFunctionsUseCase.resolveOpenScreenDestination("ai_chat", aiEnabled = false).destination,
        )
        assertEquals(
            AppDeepLinkDestination.DeviceDetail(1L),
            GadgetAppFunctionsUseCase.resolveOpenScreenDestination("device_detail", deviceId = 1L).destination,
        )

        var rejectedPrivateScreen = false
        try {
            GadgetAppFunctionsUseCase.resolveOpenScreenDestination("settings")
        } catch (_: IllegalArgumentException) {
            rejectedPrivateScreen = true
        }
        assertTrue(rejectedPrivateScreen)
    }
}
