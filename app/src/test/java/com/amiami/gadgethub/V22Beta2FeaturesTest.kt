package com.amiami.gadgethub

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.amiami.gadgethub.data.AppSettings
import com.amiami.gadgethub.data.AppUpdateService
import com.amiami.gadgethub.data.AppVersionComparator
import com.amiami.gadgethub.data.CompanionConnectionTracker
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceCompanionLinkEntity
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.GadgetBackupManager
import com.amiami.gadgethub.data.GadgetDatabase
import com.amiami.gadgethub.data.StringSetJsonCodec
import com.amiami.gadgethub.data.UpdateChannel
import com.amiami.gadgethub.data.UpdateChannelPolicy
import com.amiami.gadgethub.notification.NotificationDecisionLogic
import com.amiami.gadgethub.notification.ReturnReminderTarget
import com.amiami.gadgethub.util.AppDeepLinkDestination
import com.amiami.gadgethub.util.AppDeepLinks
import com.amiami.gadgethub.util.GadgetStatisticsCalculator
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class V22Beta2FeaturesTest {

    @Test
    fun versionAndUpdateChannelPolicy_workForBetaAndStable() {
        assertEquals("com.amiami.gadgethub", BuildConfig.APPLICATION_ID)
        assertEquals("2.2", BuildConfig.VERSION_NAME)
        assertEquals(12, BuildConfig.VERSION_CODE)
        assertFalse(UpdateChannelPolicy.isRunningBetaVersion(BuildConfig.VERSION_NAME))
        assertTrue(UpdateChannelPolicy.isRunningBetaVersion("2.2-beta4"))
        assertFalse(UpdateChannelPolicy.isRunningBetaVersion("2.2"))

        // Downgrade guidance shown ONLY when running Beta and user selects STABLE
        assertTrue(UpdateChannelPolicy.shouldShowBetaDowngradeGuidance("2.2-beta2", UpdateChannel.STABLE))
        assertFalse(UpdateChannelPolicy.shouldShowBetaDowngradeGuidance("2.2-beta2", UpdateChannel.BETA))
        assertFalse(UpdateChannelPolicy.shouldShowBetaDowngradeGuidance("2.2", UpdateChannel.STABLE))
        assertFalse(UpdateChannelPolicy.shouldShowBetaDowngradeGuidance("2.2", UpdateChannel.BETA))

        // Legacy boolean mapping preserves preference seamlessly
        assertEquals(UpdateChannel.STABLE, UpdateChannel.fromLegacyBetaFlag(false))
        assertEquals(UpdateChannel.BETA, UpdateChannel.fromLegacyBetaFlag(true))
        assertFalse(UpdateChannel.STABLE.receivesBetaUpdates)
        assertTrue(UpdateChannel.BETA.receivesBetaUpdates)

        // SemVer progression: 2.2-beta1 < 2.2-beta2 < 2.2
        assertTrue(AppVersionComparator.compare("2.2-beta1", "2.2-beta2") < 0)
        assertTrue(AppVersionComparator.compare("2.2-beta2", "2.2") < 0)
    }

    @Test
    fun updateChannelFiltering_excludesPrereleasesInStableAndPicksLatestInBeta() {
        val releasesJson = """
            [
              {
                "tag_name": "v2.2-beta3",
                "name": "v2.2-beta3",
                "draft": false,
                "prerelease": true,
                "body": "Beta 3",
                "html_url": "https://github.com/xiaomi-ops710/GadgetHub/releases/tag/v2.2-beta3",
                "published_at": "2026-12-24T00:00:00Z",
                "assets": [
                  {
                    "name": "app-release.apk",
                    "browser_download_url": "https://github.com/xiaomi-ops710/GadgetHub/releases/download/v2.2-beta3/app-release.apk",
                    "size": 12000000
                  }
                ]
              },
              {
                "tag_name": "v2.1",
                "name": "v2.1",
                "draft": false,
                "prerelease": false,
                "body": "Stable 2.1",
                "html_url": "https://github.com/xiaomi-ops710/GadgetHub/releases/tag/v2.1",
                "published_at": "2026-12-01T00:00:00Z",
                "assets": [
                  {
                    "name": "app-release.apk",
                    "browser_download_url": "https://github.com/xiaomi-ops710/GadgetHub/releases/download/v2.1/app-release.apk",
                    "size": 11500000
                  }
                ]
              }
            ]
        """.trimIndent()

        val stablePick = AppUpdateService.parseReleaseListJson(
            rawJson = releasesJson,
            includePrereleases = UpdateChannel.STABLE.receivesBetaUpdates,
        )
        assertNotNull(stablePick)
        assertEquals("v2.1", stablePick!!.tagName)
        assertFalse(stablePick.isPrerelease)

        val betaPick = AppUpdateService.parseReleaseListJson(
            rawJson = releasesJson,
            includePrereleases = UpdateChannel.BETA.receivesBetaUpdates,
        )
        assertNotNull(betaPick)
        assertEquals("v2.2-beta3", betaPick!!.tagName)
        assertTrue(betaPick.isPrerelease)
    }

    @Test
    fun appUpdateNotification_dedupesSameAndOlderVersions() {
        assertTrue(
            NotificationDecisionLogic.shouldNotifyAppUpdate(
                candidateTag = "v2.2-beta3",
                currentVersion = "2.2-beta2",
                lastNotifiedVersion = "",
            ),
        )
        assertFalse(
            NotificationDecisionLogic.shouldNotifyAppUpdate(
                candidateTag = "v2.2-beta3",
                currentVersion = "2.2-beta2",
                lastNotifiedVersion = "v2.2-beta3",
            ),
        )
        assertFalse(
            NotificationDecisionLogic.shouldNotifyAppUpdate(
                candidateTag = "v2.2-beta2",
                currentVersion = "2.2-beta2",
                lastNotifiedVersion = "",
            ),
        )
        assertTrue(
            NotificationDecisionLogic.shouldNotifyAppUpdate(
                candidateTag = "v2.2",
                currentVersion = "2.2-beta2",
                lastNotifiedVersion = "v2.2-beta3",
            ),
        )
    }

    @Test
    fun returnReminderMilestones_fireOnlyAt30_7_1DaysAndResetWhenDateChanges() {
        val today = NotificationDecisionLogic.parseIsoDateToEpochDay("2026-06-01")!!
        val targets = listOf(
            ReturnReminderTarget("global", "Pixel 9 Pro", "2026-07-01"),     // +30 days
            ReturnReminderTarget("device:1", "Galaxy S25", "2026-06-08"),    // +7 days
            ReturnReminderTarget("device:2", "iPhone 16 Pro", "2026-06-02"), // +1 day
            ReturnReminderTarget("device:3", "Xperia 1 VI", "2026-06-05"),   // +4 days (skip)
            ReturnReminderTarget("device:4", "Past Phone", "2026-05-20"),    // past (skip)
            ReturnReminderTarget("device:5", "Unset Phone", ""),             // unset (skip)
        )

        val firstRun = NotificationDecisionLogic.evaluateReturnMilestones(
            targets = targets,
            todayEpochDay = today,
            alreadyNotifiedKeys = emptySet(),
        )
        assertEquals(3, firstRun.size)
        assertEquals(listOf(30, 7, 1), firstRun.map { it.daysBefore })

        // Duplicate prevention on second evaluation same day
        val notifiedKeys = firstRun.map { it.dedupeKey }.toSet()
        val secondRun = NotificationDecisionLogic.evaluateReturnMilestones(
            targets = targets,
            todayEpochDay = today,
            alreadyNotifiedKeys = notifiedKeys,
        )
        assertTrue(secondRun.isEmpty())

        // Changing due date prunes old target keys while preserving others
        val pruned = NotificationDecisionLogic.pruneNotifiedReturnKeys(
            existingKeys = notifiedKeys,
            targetKey = "device:1",
            newDateIso = "2026-07-01",
        )
        assertEquals(2, pruned.size)
        assertTrue(pruned.none { it.startsWith("device:1|") })
        assertTrue(pruned.any { it.startsWith("global|") })

        // StringSetJsonCodec round-trip
        val encoded = StringSetJsonCodec.serialize(pruned)
        assertEquals(pruned, StringSetJsonCodec.deserialize(encoded))
    }

    @Test
    fun lowBatteryHysteresis_andConnectionStatusFormatting_neverShowPlaceholderPercent() {
        // <= 20% fires once, then disarms for 19% and 18%, re-arms at >= 30%
        assertTrue(NotificationDecisionLogic.shouldEmitLowBatteryAlert(20, alertArmed = true))
        val after20 = NotificationDecisionLogic.nextLowBatteryAlertArmed(20, currentlyArmed = true)
        assertFalse(after20)
        assertFalse(NotificationDecisionLogic.shouldEmitLowBatteryAlert(19, alertArmed = after20))
        val after25 = NotificationDecisionLogic.nextLowBatteryAlertArmed(25, currentlyArmed = after20)
        assertFalse(after25)
        val after30 = NotificationDecisionLogic.nextLowBatteryAlertArmed(30, currentlyArmed = after25)
        assertTrue(after30)
        assertTrue(NotificationDecisionLogic.shouldEmitLowBatteryAlert(15, alertArmed = after30))

        // Unknown / negative battery never fires and never renders "--%"
        assertFalse(NotificationDecisionLogic.shouldEmitLowBatteryAlert(null, alertArmed = true))
        assertFalse(NotificationDecisionLogic.shouldEmitLowBatteryAlert(-1, alertArmed = true))

        assertEquals(
            "接続中 • 80%",
            NotificationDecisionLogic.formatConnectionStatusPill(isConnected = true, batteryLevel = 80, lastConnectedAt = 0L),
        )
        val unknownPill = NotificationDecisionLogic.formatConnectionStatusPill(
            isConnected = true,
            batteryLevel = null,
            lastConnectedAt = 0L,
        )
        assertEquals("接続中", unknownPill)
        assertFalse(unknownPill.contains("--%"))
        assertEquals("接続中", NotificationDecisionLogic.formatConnectionNotificationBody(null))
        assertEquals("接続中 • バッテリー 65%", NotificationDecisionLogic.formatConnectionNotificationBody(65))
    }

    @Test
    fun companionConnectionTracker_debounces30SecondsAndTracksBattery() {
        val base = DeviceCompanionLinkEntity(
            deviceId = 42L,
            macAddress = "aa:bb:cc:dd:ee:ff",
            bluetoothName = "WF-1000XM5",
        )
        assertEquals("AA:BB:CC:DD:EE:FF", base.normalizedMac)

        val t0 = 1_700_000_000_000L
        val (connected1, inc1) = CompanionConnectionTracker.applyConnectionEvent(base, nowMillis = t0)
        assertTrue(inc1)
        assertTrue(connected1.isConnected)
        assertEquals(1, connected1.connectionCount)

        // Duplicate connect while already connected -> no increment
        val (connectedDup, incDup) = CompanionConnectionTracker.applyConnectionEvent(connected1, nowMillis = t0 + 5_000L)
        assertFalse(incDup)
        assertEquals(1, connectedDup.connectionCount)

        // Disconnect + rapid reconnect within 30s -> debounced (still 1)
        val disconnected1 = CompanionConnectionTracker.applyDisconnectionEvent(connectedDup, nowMillis = t0 + 10_000L)
        assertFalse(disconnected1.isConnected)
        assertTrue(disconnected1.lowBatteryAlertArmed)

        val (reconnectedQuick, incQuick) = CompanionConnectionTracker.applyConnectionEvent(disconnected1, nowMillis = t0 + 20_000L)
        assertFalse(incQuick)
        assertTrue(reconnectedQuick.isConnected)
        assertEquals(1, reconnectedQuick.connectionCount)

        // Disconnect + reconnect after >= 30s -> increments to 2
        val disconnected2 = CompanionConnectionTracker.applyDisconnectionEvent(reconnectedQuick, nowMillis = t0 + 35_000L)
        val (reconnectedLater, incLater) = CompanionConnectionTracker.applyConnectionEvent(disconnected2, nowMillis = t0 + 40_000L)
        assertTrue(incLater)
        assertEquals(2, reconnectedLater.connectionCount)

        // Battery updates: 20% triggers once, 18% suppressed, 45% re-arms, -1 stored as null
        val b20 = CompanionConnectionTracker.applyBatteryUpdate(reconnectedLater, rawBatteryLevel = 20, nowMillis = t0 + 41_000L)
        assertTrue(b20.shouldTriggerLowBatteryAlert)
        assertEquals(20, b20.updated.batteryLevel)
        assertFalse(b20.updated.lowBatteryAlertArmed)

        val b18 = CompanionConnectionTracker.applyBatteryUpdate(b20.updated, rawBatteryLevel = 18, nowMillis = t0 + 42_000L)
        assertFalse(b18.shouldTriggerLowBatteryAlert)

        val b45 = CompanionConnectionTracker.applyBatteryUpdate(b18.updated, rawBatteryLevel = 45, nowMillis = t0 + 43_000L)
        assertFalse(b45.shouldTriggerLowBatteryAlert)
        assertTrue(b45.updated.lowBatteryAlertArmed)

        val bUnknown = CompanionConnectionTracker.applyBatteryUpdate(b45.updated, rawBatteryLevel = -1, nowMillis = t0 + 44_000L)
        assertNull(bUnknown.updated.batteryLevel)
    }

    @Test
    fun roomMigration11To12_preservesExistingDataAndCreatesCompanionLinksTable() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_11_12_${System.nanoTime()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        try {
            // Seed a real v11 SQLite database matching GadgetDatabase v11 schema
            val helper = FrameworkSQLiteOpenHelperFactory().create(
                SupportSQLiteOpenHelper.Configuration.builder(context)
                    .name(dbName)
                    .callback(object : SupportSQLiteOpenHelper.Callback(11) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS `devices` (
                                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    `name` TEXT NOT NULL,
                                    `category` TEXT NOT NULL,
                                    `manufacturer` TEXT NOT NULL,
                                    `modelNumber` TEXT NOT NULL,
                                    `osRom` TEXT NOT NULL,
                                    `displaySpec` TEXT NOT NULL,
                                    `soc` TEXT NOT NULL,
                                    `memoryStorage` TEXT NOT NULL,
                                    `battery` TEXT NOT NULL,
                                    `charging` TEXT NOT NULL,
                                    `weight` TEXT NOT NULL,
                                    `simInfo` TEXT NOT NULL,
                                    `felicaSupport` TEXT NOT NULL,
                                    `speaker` TEXT NOT NULL,
                                    `waterResistance` TEXT NOT NULL,
                                    `referencePrice` TEXT NOT NULL,
                                    `role` TEXT NOT NULL,
                                    `colorName` TEXT NOT NULL,
                                    `colorHex` INTEGER NOT NULL,
                                    `imagePath` TEXT NOT NULL,
                                    `returnDueDate` TEXT NOT NULL,
                                    `chargingLimitMemo` TEXT NOT NULL,
                                    `customRomMemo` TEXT NOT NULL,
                                    `freeMemo` TEXT NOT NULL,
                                    `needsVerification` INTEGER NOT NULL,
                                    `isOwned` INTEGER NOT NULL,
                                    `ownershipStatus` TEXT NOT NULL,
                                    `disposalDate` TEXT NOT NULL,
                                    `disposalMethod` TEXT NOT NULL,
                                    `salePriceMemo` TEXT NOT NULL,
                                    `purchaseDate` TEXT NOT NULL,
                                    `purchasePriceYen` INTEGER,
                                    `resalePriceYen` INTEGER,
                                    `usageMonthsManual` INTEGER,
                                    `isArchived` INTEGER NOT NULL,
                                    `isAiDraft` INTEGER NOT NULL,
                                    `detailStyleOverride` TEXT NOT NULL,
                                    `cameraRear` TEXT NOT NULL,
                                    `cameraFront` TEXT NOT NULL,
                                    `categorySpecsJson` TEXT,
                                    `updatedAt` INTEGER NOT NULL
                                )
                                """.trimIndent(),
                            )
                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS `news_articles` (
                                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    `title` TEXT NOT NULL,
                                    `summary` TEXT NOT NULL,
                                    `category` TEXT NOT NULL,
                                    `sourceName` TEXT NOT NULL,
                                    `sourceType` TEXT NOT NULL,
                                    `sourceUrl` TEXT NOT NULL,
                                    `publishedAt` TEXT NOT NULL,
                                    `imageUrl` TEXT NOT NULL
                                )
                                """.trimIndent(),
                            )
                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS `ownership_history` (
                                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    `linkedDeviceId` INTEGER,
                                    `deviceName` TEXT NOT NULL,
                                    `startDate` TEXT NOT NULL,
                                    `endDate` TEXT NOT NULL,
                                    `isCurrent` INTEGER NOT NULL,
                                    `eventType` TEXT NOT NULL,
                                    `memo` TEXT NOT NULL,
                                    `colorHex` INTEGER NOT NULL,
                                    `category` TEXT NOT NULL,
                                    `updatedAt` INTEGER NOT NULL
                                )
                                """.trimIndent(),
                            )
                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS `ai_chat_threads` (
                                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    `title` TEXT NOT NULL,
                                    `createdAt` INTEGER NOT NULL,
                                    `updatedAt` INTEGER NOT NULL
                                )
                                """.trimIndent(),
                            )
                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS `ai_chat_messages` (
                                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    `threadId` INTEGER NOT NULL,
                                    `role` TEXT NOT NULL,
                                    `text` TEXT NOT NULL,
                                    `thoughtText` TEXT NOT NULL,
                                    `imagePathsJson` TEXT NOT NULL,
                                    `sourcesJson` TEXT NOT NULL,
                                    `isError` INTEGER NOT NULL,
                                    `createdAt` INTEGER NOT NULL
                                )
                                """.trimIndent(),
                            )
                            db.execSQL(
                                "CREATE INDEX IF NOT EXISTS `index_ai_chat_messages_threadId` ON `ai_chat_messages` (`threadId`)",
                            )
                            db.execSQL(
                                """
                                INSERT INTO `devices` (
                                    `id`, `name`, `category`, `manufacturer`, `modelNumber`, `osRom`, `displaySpec`,
                                    `soc`, `memoryStorage`, `battery`, `charging`, `weight`, `simInfo`, `felicaSupport`,
                                    `speaker`, `waterResistance`, `referencePrice`, `role`, `colorName`, `colorHex`,
                                    `imagePath`, `returnDueDate`, `chargingLimitMemo`, `customRomMemo`, `freeMemo`,
                                    `needsVerification`, `isOwned`, `ownershipStatus`, `disposalDate`, `disposalMethod`,
                                    `salePriceMemo`, `purchaseDate`, `purchasePriceYen`, `resalePriceYen`, `usageMonthsManual`,
                                    `isArchived`, `isAiDraft`, `detailStyleOverride`, `cameraRear`, `cameraFront`,
                                    `categorySpecsJson`, `updatedAt`
                                ) VALUES (
                                    7, 'WF-1000XM5', 'EARPHONES', 'Sony', '', '', '', '', '', '', '', '', '', '',
                                    '', 'IPX4', '', 'メイン', '', 4280391411, '', '', '', '', '', 0, 1, 'OWNED', '', '',
                                    '', '2025-01-10', 36000, NULL, NULL, 0, 0, '', '', '', NULL, 1700000000000
                                )
                                """.trimIndent(),
                            )
                        }

                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    })
                    .build(),
            )
            helper.writableDatabase.close()
            helper.close()

            // Open with Room v12 + MIGRATION_11_12 (strict schema validation, NO fallbackToDestructiveMigration)
            val migratedDb = Room.databaseBuilder(context, GadgetDatabase::class.java, dbName)
                .addMigrations(GadgetDatabase.MIGRATION_11_12)
                .allowMainThreadQueries()
                .build()
            try {
                val existing = migratedDb.deviceDao().getDeviceById(7L)
                assertNotNull(existing)
                assertEquals("WF-1000XM5", existing!!.name)
                assertEquals(36000, existing.purchasePriceYen)

                val link = DeviceCompanionLinkEntity(
                    deviceId = 7L,
                    macAddress = "11:22:33:44:55:66",
                    bluetoothName = "WF-1000XM5",
                    isConnected = true,
                    batteryLevel = 85,
                    connectionCount = 4,
                    lastConnectedAt = 1_700_000_000_000L,
                )
                migratedDb.companionLinkDao().upsertLink(link)
                val loaded = migratedDb.companionLinkDao().getByMacAddress("11:22:33:44:55:66")
                assertNotNull(loaded)
                assertEquals(7L, loaded!!.deviceId)
                assertEquals(85, loaded.batteryLevel)
                assertEquals(4, loaded.connectionCount)

                // Verify JSON backup intentionally excludes local MAC addresses and parses cleanly
                val exportedJson = GadgetBackupManager.exportToJson(
                    devices = listOf(existing),
                    compareSlots = emptyList(),
                    settings = AppSettings(),
                )
                assertFalse(exportedJson.contains("11:22:33:44:55:66"))
                assertFalse(exportedJson.contains("device_companion_links"))
                val parsed = GadgetBackupManager.parseBackupJson(exportedJson).getOrThrow()
                assertEquals(1, parsed.devices.size)
                assertEquals("WF-1000XM5", parsed.devices.first().entity.name)
            } finally {
                migratedDb.close()
            }
        } finally {
            SQLiteDatabase.deleteDatabase(dbFile)
            File(dbFile.path + "-shm").delete()
            File(dbFile.path + "-wal").delete()
        }
    }

    @Test
    fun statisticsAndDeepLinks_rankFrequentBluetoothAndParseUpdateRoute() {
        val earbuds = DeviceEntity(id = 1L, name = "WF-1000XM5", category = DeviceCategory.EARPHONES.name)
        val watch = DeviceEntity(id = 2L, name = "Pixel Watch 3", category = DeviceCategory.SMARTWATCH.name)
        val phone = DeviceEntity(id = 3L, name = "Pixel 9 Pro", category = DeviceCategory.SMARTPHONE.name)

        val links = mapOf(
            1L to DeviceCompanionLinkEntity(deviceId = 1L, macAddress = "AA:01", connectionCount = 5, lastConnectedAt = 200L),
            2L to DeviceCompanionLinkEntity(deviceId = 2L, macAddress = "AA:02", connectionCount = 12, lastConnectedAt = 100L),
            // Smartphone link (even if ever present) is ignored by earphones/watch ranking
            3L to DeviceCompanionLinkEntity(deviceId = 3L, macAddress = "AA:03", connectionCount = 99, lastConnectedAt = 300L),
        )

        val stats = GadgetStatisticsCalculator.computeStatistics(
            devices = listOf(earbuds, watch, phone),
            companionLinks = links,
        )
        assertEquals(2, stats.frequentBluetoothDevices.size)
        assertEquals("Pixel Watch 3", stats.frequentBluetoothDevices[0].device.name)
        assertEquals(12, stats.frequentBluetoothDevices[0].link.connectionCount)
        assertEquals("WF-1000XM5", stats.frequentBluetoothDevices[1].device.name)
        assertEquals(5, stats.frequentBluetoothDevices[1].link.connectionCount)

        // Deep links for update notification & home
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(
            AppDeepLinkDestination.UpdateCheck,
            AppDeepLinks.parseIntent(AppDeepLinks.createIntent(context, AppDeepLinkDestination.UpdateCheck)),
        )
        assertEquals(
            AppDeepLinkDestination.Home,
            AppDeepLinks.parseIntent(AppDeepLinks.createIntent(context, AppDeepLinkDestination.Home)),
        )
    }
}
