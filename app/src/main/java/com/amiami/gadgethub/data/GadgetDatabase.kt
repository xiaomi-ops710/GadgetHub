package com.amiami.gadgethub.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DeviceEntity::class,
        NewsArticleEntity::class,
        OwnershipHistoryEntity::class,
        AiChatThreadEntity::class,
        AiChatMessageEntity::class,
        DeviceCompanionLinkEntity::class,
    ],
    version = 12,
    exportSchema = false,
)
abstract class GadgetDatabase : RoomDatabase() {
    abstract fun deviceDao(): DeviceDao
    abstract fun newsArticleDao(): NewsArticleDao
    abstract fun ownershipHistoryDao(): OwnershipHistoryDao
    abstract fun aiChatDao(): AiChatDao
    abstract fun companionLinkDao(): DeviceCompanionLinkDao

    companion object {
        @Volatile
        private var instance: GadgetDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN imagePath TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE news_articles ADD COLUMN imageUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE devices ADD COLUMN isAiDraft INTEGER NOT NULL DEFAULT 0")
            }
        }

        internal val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN ownershipStatus TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE devices ADD COLUMN disposalDate TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE devices ADD COLUMN disposalMethod TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE devices ADD COLUMN salePriceMemo TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "UPDATE devices SET ownershipStatus = CASE WHEN isOwned = 1 THEN 'OWNED' ELSE 'WISHLIST' END WHERE ownershipStatus = ''",
                )
            }
        }

        internal val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN purchaseDate TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE devices ADD COLUMN purchasePriceYen INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE devices ADD COLUMN resalePriceYen INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE devices ADD COLUMN usageMonthsManual INTEGER DEFAULT NULL")
            }
        }

        internal val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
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
            }
        }

        internal val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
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
            }
        }

        internal val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN detailStyleOverride TEXT NOT NULL DEFAULT ''")
            }
        }

        internal val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN cameraRear TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE devices ADD COLUMN cameraFront TEXT NOT NULL DEFAULT ''")
            }
        }

        internal val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN categorySpecsJson TEXT DEFAULT NULL")
            }
        }

        internal val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `device_companion_links` (
                        `deviceId` INTEGER NOT NULL,
                        `macAddress` TEXT NOT NULL,
                        `bluetoothName` TEXT NOT NULL,
                        `isConnected` INTEGER NOT NULL,
                        `batteryLevel` INTEGER,
                        `batteryUpdatedAt` INTEGER NOT NULL,
                        `lastConnectedAt` INTEGER NOT NULL,
                        `connectionCount` INTEGER NOT NULL,
                        `lastEventAt` INTEGER NOT NULL,
                        `lowBatteryAlertArmed` INTEGER NOT NULL,
                        PRIMARY KEY(`deviceId`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_device_companion_links_macAddress` ON `device_companion_links` (`macAddress`)",
                )
            }
        }

        fun getInstance(context: Context): GadgetDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GadgetDatabase::class.java,
                    "my_gadget_hub.db",
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                    )
                    .build()
                    .also { instance = it }
            }
        }
    }
}
