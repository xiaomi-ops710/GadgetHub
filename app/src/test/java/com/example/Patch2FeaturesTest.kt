package com.example

import com.example.data.AppSettings
import com.example.data.DeviceCategory
import com.example.data.DeviceEntity
import com.example.data.DeviceOwnershipStatus
import com.example.data.DisposalMethod
import com.example.ui.DeviceListFilter
import com.example.ui.MainUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Patch2FeaturesTest {

    @Test
    fun ownershipStatus_backwardCompatibleFromLegacyIsOwned() {
        assertEquals(
            DeviceOwnershipStatus.OWNED,
            DeviceOwnershipStatus.fromRaw(raw = "", legacyIsOwned = true),
        )
        assertEquals(
            DeviceOwnershipStatus.WISHLIST,
            DeviceOwnershipStatus.fromRaw(raw = "", legacyIsOwned = false),
        )
        assertEquals(
            DeviceOwnershipStatus.PAST,
            DeviceOwnershipStatus.fromRaw(raw = "PAST", legacyIsOwned = false),
        )
        assertEquals(
            DeviceOwnershipStatus.WISHLIST,
            DeviceOwnershipStatus.fromRaw(raw = "WISHLIST", legacyIsOwned = true),
        )
    }

    @Test
    fun deviceEntity_disposalSummaryFormatting() {
        val pastDevice = DeviceEntity(
            name = "Pixel 8 Pro",
            category = DeviceCategory.SMARTPHONE.name,
            isOwned = false,
            ownershipStatus = DeviceOwnershipStatus.PAST.name,
            disposalMethod = DisposalMethod.SOLD.name,
            disposalDate = "2025-10",
            salePriceMemo = "65,000円",
        )
        assertEquals(DeviceOwnershipStatus.PAST, pastDevice.statusEnum)
        assertEquals(DisposalMethod.SOLD, pastDevice.disposalMethodEnum)
        assertEquals("2025-10 · 売却 · 65,000円", pastDevice.disposalSummary)

        val ownedDevice = DeviceEntity(
            name = "Sample Owned Phone",
            category = DeviceCategory.SMARTPHONE.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
        )
        assertNull(ownedDevice.disposalMethodEnum)
        assertEquals("", ownedDevice.disposalSummary)
    }

    @Test
    fun deviceListFilter_hasFourJapaneseTabsInExpectedOrder() {
        val labels = DeviceListFilter.entries.map { it.label }
        assertEquals(listOf("持ってる", "ほしい", "持ってた", "すべて"), labels)
    }

    @Test
    fun cleanInstallDefaults_startEmptyWithAiDisabledAndNoPersonalReturnTarget() {
        val settings = AppSettings()
        assertEquals(false, settings.aiEnabled)
        assertEquals("", settings.returnTargetLabel)
        assertEquals("", settings.returnTargetDateIso)
        assertTrue(settings.newsNgWords.isEmpty())
        assertTrue(settings.bookmarkedNews.isEmpty())
        assertEquals(2, settings.rssFeeds.size)
        assertNull(com.example.util.DateUtils.daysUntilIsoDate(settings.returnTargetDateIso))
        assertNull(com.example.util.DateUtils.isoDateToUtcMillis(settings.returnTargetDateIso))
        assertNull(com.example.data.OwnershipHistoryFormatter.computeAverageMonths(emptyList()))
    }

    @Test
    fun mainUiState_startsWithZeroData() {
        val state = MainUiState()
        assertTrue(state.allDevices.isEmpty())
        assertTrue(state.ownedDevices.isEmpty())
        assertTrue(state.comparisonSlots.isEmpty())
        assertTrue(state.ownershipHistory.isEmpty())
        assertTrue(state.allNews.isEmpty())
    }
}
