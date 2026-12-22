package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class TradingRepository(
    private val context: Context,
    private val db: AppDatabase
) {
    private val chartsDir: File
        get() = File(context.filesDir, "charts").apply { if (!exists()) mkdirs() }

    val tradesWithImages: Flow<List<TradeWithImages>> = db.tradeDao().observeAllTradesWithImages()
    val accounts: Flow<List<AccountEntity>> = db.accountDao().observeAll()
    val playbooks: Flow<List<PlaybookEntity>> = db.playbookDao().observeAll()
    val mistakeTags: Flow<List<MistakeTagEntity>> = db.mistakeTagDao().observeAll()
    val reminders: Flow<List<ReminderEntity>> = db.reminderDao().observeAll()
    val coachThreads: Flow<List<CoachThreadEntity>> = db.coachDao().observeThreads()

    fun observeTrade(id: Long): Flow<TradeWithImages?> = db.tradeDao().observeTradeWithImages(id)
    fun observeMessages(threadId: Long): Flow<List<CoachMessageEntity>> = db.coachDao().observeMessages(threadId)
    fun observeCachedModels(provider: String): Flow<List<CachedModelEntity>> =
        db.coachDao().observeCachedModels(provider)

    suspend fun getAllTradesSnapshot(): List<TradeEntity> = db.tradeDao().getAllTradesSnapshot()
    suspend fun getAllAccountsSnapshot(): List<AccountEntity> = db.accountDao().getAllSnapshot()
    suspend fun getAllImagesSnapshot(): List<TradeImageEntity> = db.tradeDao().getAllImagesSnapshot()
    suspend fun getAllPlaybooksSnapshot(): List<PlaybookEntity> = db.playbookDao().getAllSnapshot()
    suspend fun getAllMistakesSnapshot(): List<MistakeTagEntity> = db.mistakeTagDao().getAllSnapshot()
    suspend fun getAllRemindersSnapshot(): List<ReminderEntity> = db.reminderDao().getAllSnapshot()
    suspend fun getEnabledRemindersSnapshot(): List<ReminderEntity> = db.reminderDao().getEnabledSnapshot()
    suspend fun getAllTicketIds(): Set<String> = db.tradeDao().getAllTicketIds().toSet()

    suspend fun saveTradeWithNewImages(
        trade: TradeEntity,
        newImageUris: List<Pair<Uri, String>>, // Uri to phaseTag
        existingImagesToKeep: List<TradeImageEntity>
    ): Long = withContext(Dispatchers.IO) {
        val tradeId = if (trade.id == 0L) {
            db.tradeDao().insertTrade(trade)
        } else {
            db.tradeDao().updateTrade(trade)
            val currentImgs = db.tradeDao().getImagesForTrade(trade.id)
            val keepIds = existingImagesToKeep.map { it.id }.toSet()
            currentImgs.filter { it.id !in keepIds }.forEach { removed ->
                File(removed.localPath).delete()
                db.tradeDao().deleteImageById(removed.id)
            }
            trade.id
        }

        val startOrder = existingImagesToKeep.size
        newImageUris.forEachIndexed { idx, (uri, phaseTag) ->
            val savedPath = copyAndCompressImage(uri)
            if (savedPath != null) {
                db.tradeDao().insertImage(
                    TradeImageEntity(
                        tradeId = tradeId,
                        localPath = savedPath,
                        phaseTag = phaseTag,
                        displayOrder = startOrder + idx
                    )
                )
            }
        }
        tradeId
    }

    suspend fun importTrades(trades: List<TradeEntity>): Int = withContext(Dispatchers.IO) {
        val ids = db.tradeDao().insertTradesIgnoreDuplicates(trades)
        ids.count { it != -1L }
    }

    suspend fun deleteTrade(tradeId: Long) = withContext(Dispatchers.IO) {
        val imgs = db.tradeDao().getImagesForTrade(tradeId)
        imgs.forEach { File(it.localPath).delete() }
        db.tradeDao().deleteTradeById(tradeId)
    }

    suspend fun saveAccount(account: AccountEntity): Long = withContext(Dispatchers.IO) {
        val existingList = db.accountDao().getAllSnapshot()
        val makeDefault = account.isDefault || existingList.isEmpty()
        if (makeDefault) {
            db.accountDao().clearDefaultFlag()
        }
        val toSave = account.copy(
            name = account.name.trim(),
            broker = account.broker.trim(),
            isDefault = makeDefault
        )
        val savedId = if (toSave.id == 0L) {
            db.accountDao().insert(toSave)
        } else {
            db.accountDao().update(toSave)
            db.tradeDao().updateAccountNameForTrades(toSave.id, toSave.name)
            toSave.id
        }
        savedId
    }

    suspend fun setDefaultAccount(accountId: Long) = withContext(Dispatchers.IO) {
        db.accountDao().clearDefaultFlag()
        db.accountDao().setDefaultById(accountId)
    }

    suspend fun deleteAccount(accountId: Long) = withContext(Dispatchers.IO) {
        val wasDefault = db.accountDao().getById(accountId)?.isDefault == true
        db.tradeDao().clearAccountReferenceForTrades(accountId)
        db.accountDao().deleteById(accountId)
        if (wasDefault) {
            val remaining = db.accountDao().getAllSnapshot().firstOrNull { !it.isArchived }
            if (remaining != null) {
                db.accountDao().setDefaultById(remaining.id)
            }
        }
    }

    suspend fun savePlaybook(playbook: PlaybookEntity): Long = db.playbookDao().insert(playbook)
    suspend fun deletePlaybook(playbook: PlaybookEntity) = db.playbookDao().delete(playbook)

    suspend fun addMistakeTag(label: String, category: String = "Execution") =
        db.mistakeTagDao().insert(MistakeTagEntity(label = label.trim(), category = category))

    suspend fun deleteMistakeTag(tag: MistakeTagEntity) = db.mistakeTagDao().delete(tag)

    suspend fun saveReminder(reminder: ReminderEntity): Long {
        val withReq = if (reminder.requestCode == 0) {
            reminder.copy(requestCode = (System.currentTimeMillis() and 0x7FFFFFFF).toInt())
        } else reminder
        return db.reminderDao().insert(withReq)
    }

    suspend fun updateReminder(reminder: ReminderEntity) = db.reminderDao().update(reminder)
    suspend fun deleteReminder(id: Long) = db.reminderDao().deleteById(id)

    suspend fun createCoachThread(title: String, provider: String, modelId: String): Long =
        db.coachDao().insertThread(
            CoachThreadEntity(title = title, provider = provider, modelId = modelId)
        )

    suspend fun addCoachMessage(msg: CoachMessageEntity): Long = db.coachDao().insertMessage(msg)

    suspend fun touchCoachThread(threadId: Long, provider: String, modelId: String) =
        db.coachDao().touchThread(threadId, System.currentTimeMillis(), provider, modelId)

    suspend fun deleteCoachThread(threadId: Long) = db.coachDao().deleteThread(threadId)

    suspend fun cacheModels(provider: String, models: List<CachedModelEntity>) =
        withContext(Dispatchers.IO) {
            db.coachDao().clearCachedModels(provider)
            db.coachDao().insertCachedModels(models)
        }

    suspend fun getCachedModelsSnapshot(provider: String): List<CachedModelEntity> =
        db.coachDao().getCachedModelsSnapshot(provider)

    suspend fun copyAndCompressImage(uri: Uri, maxDim: Int = 1440, quality: Int = 82): String? =
        withContext(Dispatchers.IO) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                inputStream.use { BitmapFactory.decodeStream(it, null, bounds) }

                var sample = 1
                while (bounds.outWidth / sample > maxDim * 1.5 || bounds.outHeight / sample > maxDim * 1.5) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                val rawBmp = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: return@withContext null

                val scale = minOf(1f, maxDim.toFloat() / maxOf(rawBmp.width, rawBmp.height).coerceAtLeast(1))
                val finalBmp = if (scale < 0.99f) {
                    Bitmap.createScaledBitmap(
                        rawBmp,
                        (rawBmp.width * scale).toInt().coerceAtLeast(1),
                        (rawBmp.height * scale).toInt().coerceAtLeast(1),
                        true
                    ).also { if (it !== rawBmp) rawBmp.recycle() }
                } else rawBmp

                val outFile = File(chartsDir, "chart_${UUID.randomUUID()}.jpg")
                FileOutputStream(outFile).use { fos ->
                    finalBmp.compress(Bitmap.CompressFormat.JPEG, quality, fos)
                }
                finalBmp.recycle()
                outFile.absolutePath
            } catch (_: Exception) {
                null
            }
        }

    suspend fun getStorageUsageBytes(): Pair<Long, Long> = withContext(Dispatchers.IO) {
        val dbFile = context.getDatabasePath("glass_ledger.db")
        val dbBytes = if (dbFile.exists()) dbFile.length() else 0L
        val imgBytes = chartsDir.listFiles()?.sumOf { it.length() } ?: 0L
        dbBytes to imgBytes
    }

    suspend fun wipeAllLocalData() = withContext(Dispatchers.IO) {
        db.tradeDao().deleteAllTrades()
        db.accountDao().deleteAll()
        db.playbookDao().deleteAll()
        db.mistakeTagDao().deleteAll()
        db.reminderDao().deleteAll()
        db.coachDao().deleteAllThreads()
        chartsDir.listFiles()?.forEach { it.delete() }
    }
}
