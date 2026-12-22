package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TradeDao {
    @Transaction
    @Query("SELECT * FROM trades ORDER BY entryTimeMillis DESC")
    fun observeAllTradesWithImages(): Flow<List<TradeWithImages>>

    @Transaction
    @Query("SELECT * FROM trades WHERE id = :id LIMIT 1")
    fun observeTradeWithImages(id: Long): Flow<TradeWithImages?>

    @Transaction
    @Query("SELECT * FROM trades WHERE id = :id LIMIT 1")
    suspend fun getTradeWithImagesById(id: Long): TradeWithImages?

    @Query("SELECT * FROM trades ORDER BY entryTimeMillis DESC")
    suspend fun getAllTradesSnapshot(): List<TradeEntity>

    @Query("SELECT ticketId FROM trades WHERE ticketId IS NOT NULL")
    suspend fun getAllTicketIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTrade(trade: TradeEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTradesIgnoreDuplicates(trades: List<TradeEntity>): List<Long>

    @Update
    suspend fun updateTrade(trade: TradeEntity)

    @Query("DELETE FROM trades WHERE id = :id")
    suspend fun deleteTradeById(id: Long)

    @Query("DELETE FROM trades")
    suspend fun deleteAllTrades()

    @Query("UPDATE trades SET accountName = :name WHERE accountId = :accountId")
    suspend fun updateAccountNameForTrades(accountId: Long, name: String)

    @Query("UPDATE trades SET accountId = NULL, accountName = '' WHERE accountId = :accountId")
    suspend fun clearAccountReferenceForTrades(accountId: Long)

    @Query("SELECT * FROM trade_images WHERE tradeId = :tradeId ORDER BY displayOrder ASC")
    suspend fun getImagesForTrade(tradeId: Long): List<TradeImageEntity>

    @Query("SELECT * FROM trade_images")
    suspend fun getAllImagesSnapshot(): List<TradeImageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImage(image: TradeImageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImages(images: List<TradeImageEntity>)

    @Query("DELETE FROM trade_images WHERE id = :imageId")
    suspend fun deleteImageById(imageId: Long)

    @Query("DELETE FROM trade_images WHERE tradeId = :tradeId")
    suspend fun deleteImagesByTradeId(tradeId: Long)
}

@Dao
interface PlaybookDao {
    @Query("SELECT * FROM playbooks ORDER BY name ASC")
    fun observeAll(): Flow<List<PlaybookEntity>>

    @Query("SELECT * FROM playbooks ORDER BY name ASC")
    suspend fun getAllSnapshot(): List<PlaybookEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(playbook: PlaybookEntity): Long

    @Update
    suspend fun update(playbook: PlaybookEntity)

    @Delete
    suspend fun delete(playbook: PlaybookEntity)

    @Query("DELETE FROM playbooks")
    suspend fun deleteAll()
}

@Dao
interface MistakeTagDao {
    @Query("SELECT * FROM mistake_tags ORDER BY label ASC")
    fun observeAll(): Flow<List<MistakeTagEntity>>

    @Query("SELECT * FROM mistake_tags ORDER BY label ASC")
    suspend fun getAllSnapshot(): List<MistakeTagEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tag: MistakeTagEntity): Long

    @Delete
    suspend fun delete(tag: MistakeTagEntity)

    @Query("DELETE FROM mistake_tags")
    suspend fun deleteAll()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY type ASC, hour ASC, minute ASC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE enabled = 1")
    suspend fun getEnabledSnapshot(): List<ReminderEntity>

    @Query("SELECT * FROM reminders")
    suspend fun getAllSnapshot(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: ReminderEntity): Long

    @Update
    suspend fun update(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM reminders")
    suspend fun deleteAll()
}

@Dao
interface CoachDao {
    @Query("SELECT * FROM coach_threads ORDER BY updatedAtMillis DESC")
    fun observeThreads(): Flow<List<CoachThreadEntity>>

    @Query("SELECT * FROM coach_messages WHERE threadId = :threadId ORDER BY createdAtMillis ASC")
    fun observeMessages(threadId: Long): Flow<List<CoachMessageEntity>>

    @Query("SELECT * FROM coach_messages WHERE threadId = :threadId ORDER BY createdAtMillis ASC")
    suspend fun getMessagesSnapshot(threadId: Long): List<CoachMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThread(thread: CoachThreadEntity): Long

    @Query("UPDATE coach_threads SET updatedAtMillis = :ts, provider = :provider, modelId = :modelId WHERE id = :threadId")
    suspend fun touchThread(threadId: Long, ts: Long, provider: String, modelId: String)

    @Query("DELETE FROM coach_threads WHERE id = :threadId")
    suspend fun deleteThread(threadId: Long)

    @Query("DELETE FROM coach_threads")
    suspend fun deleteAllThreads()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(msg: CoachMessageEntity): Long

    @Query("SELECT * FROM cached_models WHERE provider = :provider ORDER BY isFree DESC, displayName ASC")
    fun observeCachedModels(provider: String): Flow<List<CachedModelEntity>>

    @Query("SELECT * FROM cached_models WHERE provider = :provider ORDER BY isFree DESC, displayName ASC")
    suspend fun getCachedModelsSnapshot(provider: String): List<CachedModelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedModels(models: List<CachedModelEntity>)

    @Query("DELETE FROM cached_models WHERE provider = :provider")
    suspend fun clearCachedModels(provider: String)
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY isArchived ASC, isDefault DESC, createdAtMillis ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY isArchived ASC, isDefault DESC, createdAtMillis ASC")
    suspend fun getAllSnapshot(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: AccountEntity): Long

    @Update
    suspend fun update(account: AccountEntity)

    @Query("UPDATE accounts SET isDefault = 0")
    suspend fun clearDefaultFlag()

    @Query("UPDATE accounts SET isDefault = 1 WHERE id = :id")
    suspend fun setDefaultById(id: Long)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()
}
