package com.amiami.gadgethub.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DeviceDao {
    @Query("SELECT * FROM devices ORDER BY isOwned DESC, updatedAt DESC, id ASC")
    fun observeAllDevices(): Flow<List<DeviceEntity>>

    @Query("SELECT * FROM devices WHERE isOwned = 1 ORDER BY id ASC")
    fun observeOwnedDevices(): Flow<List<DeviceEntity>>

    @Query("SELECT * FROM devices WHERE isOwned = 0 ORDER BY id ASC")
    fun observeCandidateDevices(): Flow<List<DeviceEntity>>

    @Query("SELECT * FROM devices WHERE id = :id LIMIT 1")
    suspend fun getDeviceById(id: Long): DeviceEntity?

    @Query("SELECT * FROM devices")
    suspend fun getAllDevicesOnce(): List<DeviceEntity>

    @Query("SELECT COUNT(*) FROM devices")
    suspend fun countDevices(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevice(device: DeviceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevices(devices: List<DeviceEntity>)

    @Update
    suspend fun updateDevice(device: DeviceEntity)

    @Delete
    suspend fun deleteDevice(device: DeviceEntity)

    @Query("DELETE FROM devices")
    suspend fun deleteAllDevices()
}

@Dao
interface NewsArticleDao {
    @Query("SELECT * FROM news_articles ORDER BY publishedAt DESC, id ASC")
    fun observeAllArticles(): Flow<List<NewsArticleEntity>>

    @Query("SELECT COUNT(*) FROM news_articles")
    suspend fun countArticles(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArticles(articles: List<NewsArticleEntity>)

    @Query("DELETE FROM news_articles")
    suspend fun deleteAllArticles()

    @Query("UPDATE news_articles SET imageUrl = :imageUrl WHERE sourceUrl = :sourceUrl")
    suspend fun updateImageUrlBySourceUrl(sourceUrl: String, imageUrl: String)
}

@Dao
interface OwnershipHistoryDao {
    @Query("SELECT * FROM ownership_history ORDER BY id DESC")
    fun observeAllHistory(): Flow<List<OwnershipHistoryEntity>>

    @Query("SELECT * FROM ownership_history ORDER BY id DESC")
    suspend fun getAllHistoryOnce(): List<OwnershipHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: OwnershipHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistoryEntries(entries: List<OwnershipHistoryEntity>)

    @Update
    suspend fun updateHistory(entry: OwnershipHistoryEntity)

    @Delete
    suspend fun deleteHistory(entry: OwnershipHistoryEntity)

    @Query("DELETE FROM ownership_history")
    suspend fun deleteAllHistory()
}

@Dao
interface AiChatDao {
    @Query("SELECT * FROM ai_chat_threads ORDER BY updatedAt DESC, id DESC")
    fun observeAllThreads(): Flow<List<AiChatThreadEntity>>

    @Query("SELECT * FROM ai_chat_threads ORDER BY updatedAt DESC, id DESC")
    suspend fun getAllThreadsOnce(): List<AiChatThreadEntity>

    @Query("SELECT * FROM ai_chat_messages WHERE threadId = :threadId ORDER BY createdAt ASC, id ASC")
    fun observeMessagesForThread(threadId: Long): Flow<List<AiChatMessageEntity>>

    @Query("SELECT * FROM ai_chat_messages WHERE threadId = :threadId ORDER BY createdAt ASC, id ASC")
    suspend fun getMessagesForThreadOnce(threadId: Long): List<AiChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThread(thread: AiChatThreadEntity): Long

    @Query("UPDATE ai_chat_threads SET updatedAt = :updatedAt WHERE id = :threadId")
    suspend fun touchThread(threadId: Long, updatedAt: Long)

    @Query("DELETE FROM ai_chat_threads WHERE id = :threadId")
    suspend fun deleteThreadById(threadId: Long)

    @Query("DELETE FROM ai_chat_threads")
    suspend fun deleteAllThreads()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: AiChatMessageEntity): Long

    @Query("DELETE FROM ai_chat_messages WHERE threadId = :threadId")
    suspend fun deleteMessagesForThread(threadId: Long)

    @Query("DELETE FROM ai_chat_messages")
    suspend fun deleteAllMessages()

    @Query("DELETE FROM ai_chat_messages WHERE id = :messageId")
    suspend fun deleteMessageById(messageId: Long)
}
