package com.example.security

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.example.data.local.AccountEntity
import com.example.data.local.AppDatabase
import com.example.data.local.MistakeTagEntity
import com.example.data.local.PlaybookEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TradeEntity
import com.example.data.local.TradeImageEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-protected AES-256-GCM encrypted backup archive (.tgvault)
 * plus plain CSV trade export via Storage Access Framework.
 */
object EncryptedBackupManager {

    private const val MAGIC = "GLV1"
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val ITERATIONS = 30_000
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128

    fun encryptBytes(plaintext: ByteArray, passphrase: String): ByteArray {
        val salt = ByteArray(SALT_LEN).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { SecureRandom().nextBytes(it) }
        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext)

        val header = MAGIC.toByteArray(Charsets.US_ASCII)
        val out = ByteArray(header.size + salt.size + iv.size + ciphertext.size)
        var pos = 0
        System.arraycopy(header, 0, out, pos, header.size); pos += header.size
        System.arraycopy(salt, 0, out, pos, salt.size); pos += salt.size
        System.arraycopy(iv, 0, out, pos, iv.size); pos += iv.size
        System.arraycopy(ciphertext, 0, out, pos, ciphertext.size)
        return out
    }

    fun decryptBytes(payload: ByteArray, passphrase: String): ByteArray {
        val header = MAGIC.toByteArray(Charsets.US_ASCII)
        require(payload.size > header.size + SALT_LEN + IV_LEN + 16) {
            "Backup file is corrupted or too short."
        }
        val actualHeader = payload.copyOfRange(0, header.size)
        require(actualHeader.contentEquals(header)) {
            "Unsupported backup format. Please select a valid Xtrade (.tgvault) backup file."
        }
        var pos = header.size
        val salt = payload.copyOfRange(pos, pos + SALT_LEN); pos += SALT_LEN
        val iv = payload.copyOfRange(pos, pos + IV_LEN); pos += IV_LEN
        val ciphertext = payload.copyOfRange(pos, payload.size)

        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    suspend fun exportEncryptedVault(
        context: Context,
        db: AppDatabase,
        destinationUri: Uri,
        passphrase: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(passphrase.length >= 6) { "Passphrase must be at least 6 characters." }
            val trades = db.tradeDao().getAllTradesSnapshot()
            val accounts = db.accountDao().getAllSnapshot()
            val images = db.tradeDao().getAllImagesSnapshot()
            val playbooks = db.playbookDao().getAllSnapshot()
            val mistakes = db.mistakeTagDao().getAllSnapshot()
            val reminders = db.reminderDao().getAllSnapshot()

            val root = JSONObject().apply {
                put("version", 2)
                put("exportedAt", System.currentTimeMillis())
                put("accounts", JSONArray().apply {
                    accounts.forEach { a ->
                        put(JSONObject().apply {
                            put("oldId", a.id)
                            put("name", a.name)
                            put("broker", a.broker)
                            put("accountType", a.accountType)
                            put("currency", a.currency)
                            put("startingBalance", a.startingBalance)
                            put("defaultRiskPercent", a.defaultRiskPercent)
                            put("maxDailyLossAmount", a.maxDailyLossAmount)
                            put("maxTradesPerDay", a.maxTradesPerDay)
                            put("maxConsecutiveLosses", a.maxConsecutiveLosses)
                            put("colorIndex", a.colorIndex)
                            put("isDefault", a.isDefault)
                            put("isArchived", a.isArchived)
                        })
                    }
                })
                put("trades", JSONArray().apply {
                    trades.forEach { t ->
                        put(JSONObject().apply {
                            put("oldId", t.id)
                            put("ticketId", t.ticketId ?: JSONObject.NULL)
                            put("instrument", t.instrument)
                            put("assetClass", t.assetClass)
                            put("direction", t.direction)
                            put("entryTimeMillis", t.entryTimeMillis)
                            put("exitTimeMillis", t.exitTimeMillis ?: JSONObject.NULL)
                            put("entryPrice", t.entryPrice)
                            put("stopLoss", t.stopLoss ?: JSONObject.NULL)
                            put("takeProfit", t.takeProfit ?: JSONObject.NULL)
                            put("exitPrice", t.exitPrice ?: JSONObject.NULL)
                            put("lotSize", t.lotSize)
                            put("grossPnl", t.grossPnl)
                            put("commission", t.commission)
                            put("swap", t.swap)
                            put("netPnl", t.netPnl)
                            put("riskAmount", t.riskAmount ?: JSONObject.NULL)
                            put("rMultiple", t.rMultiple ?: JSONObject.NULL)
                            put("pipsOrPoints", t.pipsOrPoints ?: JSONObject.NULL)
                            put("session", t.session)
                            put("timeframe", t.timeframe)
                            put("playbookName", t.playbookName)
                            put("accountId", t.accountId ?: JSONObject.NULL)
                            put("accountName", t.accountName)
                            put("preEmotion", t.preEmotion)
                            put("postEmotion", t.postEmotion)
                            put("mistakeTagsCsv", t.mistakeTagsCsv)
                            put("ruleAdherenceScore", t.ruleAdherenceScore)
                            put("checklistJson", t.checklistJson)
                            put("notes", t.notes)
                            put("preTradeAnalysis", t.preTradeAnalysis)
                            put("postTradeReview", t.postTradeReview)
                            put("lessonsLearned", t.lessonsLearned)
                            put("plannedRiskLeft", t.plannedRiskLeft)
                            put("plannedRiskRight", t.plannedRiskRight)
                            put("tradeRating", t.tradeRating.toDouble())
                            put("customTagsCsv", t.customTagsCsv)
                            put("isClosed", t.isClosed)
                        })
                    }
                })
                put("images", JSONArray().apply {
                    images.forEach { img ->
                        val file = File(img.localPath)
                        if (file.exists()) {
                            put(JSONObject().apply {
                                put("oldTradeId", img.tradeId)
                                put("phaseTag", img.phaseTag)
                                put("caption", img.caption)
                                put("displayOrder", img.displayOrder)
                                put("dataB64", Base64.encodeToString(file.readBytes(), Base64.NO_WRAP))
                            })
                        }
                    }
                })
                put("playbooks", JSONArray().apply {
                    playbooks.forEach { p ->
                        put(JSONObject().apply {
                            put("name", p.name)
                            put("description", p.description)
                            put("rulesCsv", p.rulesCsv)
                            put("preferredInstruments", p.preferredInstruments)
                            put("preferredSession", p.preferredSession)
                            put("active", p.active)
                        })
                    }
                })
                put("mistakes", JSONArray().apply {
                    mistakes.forEach { m ->
                        put(JSONObject().apply {
                            put("label", m.label)
                            put("category", m.category)
                        })
                    }
                })
                put("reminders", JSONArray().apply {
                    reminders.forEach { r ->
                        put(JSONObject().apply {
                            put("type", r.type)
                            put("title", r.title)
                            put("message", r.message)
                            put("instrument", r.instrument ?: JSONObject.NULL)
                            put("targetPrice", r.targetPrice ?: JSONObject.NULL)
                            put("directionHint", r.directionHint ?: JSONObject.NULL)
                            put("sessionKey", r.sessionKey ?: JSONObject.NULL)
                            put("offsetMinutes", r.offsetMinutes)
                            put("hour", r.hour)
                            put("minute", r.minute)
                            put("daysOfWeekCsv", r.daysOfWeekCsv)
                            put("checklistCsv", r.checklistCsv)
                            put("enabled", r.enabled)
                        })
                    }
                })
            }

            val encrypted = encryptBytes(root.toString().toByteArray(Charsets.UTF_8), passphrase)
            context.contentResolver.openOutputStream(destinationUri)?.use { os ->
                os.write(encrypted)
            } ?: error("Could not open output file.")
            trades.size
        }
    }

    suspend fun restoreEncryptedVault(
        context: Context,
        db: AppDatabase,
        sourceUri: Uri,
        passphrase: String,
        replaceExisting: Boolean
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: error("Could not read backup file.")
            val plainJson = String(decryptBytes(payload, passphrase), Charsets.UTF_8)
            val root = JSONObject(plainJson)

            val chartsDir = File(context.filesDir, "charts").apply { if (!exists()) mkdirs() }
            if (replaceExisting) {
                db.tradeDao().deleteAllTrades()
                db.accountDao().deleteAll()
                db.playbookDao().deleteAll()
                db.mistakeTagDao().deleteAll()
                db.reminderDao().deleteAll()
                chartsDir.listFiles()?.forEach { it.delete() }
            }

            val oldToNewAccountId = mutableMapOf<Long, Long>()
            val accountsArr = root.optJSONArray("accounts") ?: JSONArray()
            for (i in 0 until accountsArr.length()) {
                val obj = accountsArr.getJSONObject(i)
                val insertedAccId = db.accountDao().insert(
                    AccountEntity(
                        name = obj.getString("name"),
                        broker = obj.optString("broker", ""),
                        accountType = obj.optString("accountType", "LIVE"),
                        currency = obj.optString("currency", "USD"),
                        startingBalance = obj.optDouble("startingBalance", 10000.0),
                        defaultRiskPercent = obj.optDouble("defaultRiskPercent", 1.0),
                        maxDailyLossAmount = obj.optDouble("maxDailyLossAmount", 300.0),
                        maxTradesPerDay = obj.optInt("maxTradesPerDay", 4),
                        maxConsecutiveLosses = obj.optInt("maxConsecutiveLosses", 3),
                        colorIndex = obj.optInt("colorIndex", 0),
                        isDefault = obj.optBoolean("isDefault", false),
                        isArchived = obj.optBoolean("isArchived", false)
                    )
                )
                val oldAccId = obj.optLong("oldId", -1L)
                if (oldAccId > 0) oldToNewAccountId[oldAccId] = insertedAccId
            }

            val oldToNewTradeId = mutableMapOf<Long, Long>()
            val tradesArr = root.optJSONArray("trades") ?: JSONArray()
            var importedCount = 0
            for (i in 0 until tradesArr.length()) {
                val obj = tradesArr.getJSONObject(i)
                val mappedAccId = if (obj.isNull("accountId")) null else oldToNewAccountId[obj.optLong("accountId", -1L)]
                val entity = TradeEntity(
                    ticketId = if (obj.isNull("ticketId")) null else obj.optString("ticketId").ifBlank { null },
                    instrument = obj.getString("instrument"),
                    assetClass = obj.optString("assetClass", "FOREX"),
                    direction = obj.optString("direction", "LONG"),
                    entryTimeMillis = obj.getLong("entryTimeMillis"),
                    exitTimeMillis = if (obj.isNull("exitTimeMillis")) null else obj.optLong("exitTimeMillis"),
                    entryPrice = obj.getDouble("entryPrice"),
                    stopLoss = if (obj.isNull("stopLoss")) null else obj.optDouble("stopLoss"),
                    takeProfit = if (obj.isNull("takeProfit")) null else obj.optDouble("takeProfit"),
                    exitPrice = if (obj.isNull("exitPrice")) null else obj.optDouble("exitPrice"),
                    lotSize = obj.getDouble("lotSize"),
                    grossPnl = obj.optDouble("grossPnl", 0.0),
                    commission = obj.optDouble("commission", 0.0),
                    swap = obj.optDouble("swap", 0.0),
                    netPnl = obj.optDouble("netPnl", 0.0),
                    riskAmount = if (obj.isNull("riskAmount")) null else obj.optDouble("riskAmount"),
                    rMultiple = if (obj.isNull("rMultiple")) null else obj.optDouble("rMultiple"),
                    pipsOrPoints = if (obj.isNull("pipsOrPoints")) null else obj.optDouble("pipsOrPoints"),
                    session = obj.optString("session", "LONDON"),
                    timeframe = obj.optString("timeframe", "M15"),
                    playbookName = obj.optString("playbookName", ""),
                    accountId = mappedAccId,
                    accountName = obj.optString("accountName", ""),
                    preEmotion = obj.optString("preEmotion", "Calm"),
                    postEmotion = obj.optString("postEmotion", "Neutral"),
                    mistakeTagsCsv = obj.optString("mistakeTagsCsv", ""),
                    ruleAdherenceScore = obj.optInt("ruleAdherenceScore", 100),
                    checklistJson = obj.optString("checklistJson", ""),
                    notes = obj.optString("notes", ""),
                    preTradeAnalysis = obj.optString("preTradeAnalysis", ""),
                    postTradeReview = obj.optString("postTradeReview", ""),
                    lessonsLearned = obj.optString("lessonsLearned", ""),
                    plannedRiskLeft = obj.optDouble("plannedRiskLeft", 1.0),
                    plannedRiskRight = obj.optDouble("plannedRiskRight", 2.0),
                    tradeRating = obj.optDouble("tradeRating", 5.0).toFloat(),
                    customTagsCsv = obj.optString("customTagsCsv", ""),
                    isClosed = obj.optBoolean("isClosed", true)
                )
                val insertedId = try {
                    db.tradeDao().insertTrade(entity)
                } catch (_: Exception) {
                    -1L
                }
                if (insertedId > 0) {
                    oldToNewTradeId[obj.optLong("oldId", -1L)] = insertedId
                    importedCount++
                }
            }

            val imgsArr = root.optJSONArray("images") ?: JSONArray()
            for (i in 0 until imgsArr.length()) {
                val obj = imgsArr.getJSONObject(i)
                val newTradeId = oldToNewTradeId[obj.optLong("oldTradeId", -1L)] ?: continue
                val bytes = Base64.decode(obj.getString("dataB64"), Base64.NO_WRAP)
                val outFile = File(chartsDir, "chart_${UUID.randomUUID()}.jpg")
                FileOutputStream(outFile).use { it.write(bytes) }
                db.tradeDao().insertImage(
                    TradeImageEntity(
                        tradeId = newTradeId,
                        localPath = outFile.absolutePath,
                        phaseTag = obj.optString("phaseTag", "ENTRY"),
                        caption = obj.optString("caption", ""),
                        displayOrder = obj.optInt("displayOrder", 0)
                    )
                )
            }

            val playbooksArr = root.optJSONArray("playbooks") ?: JSONArray()
            for (i in 0 until playbooksArr.length()) {
                val obj = playbooksArr.getJSONObject(i)
                db.playbookDao().insert(
                    PlaybookEntity(
                        name = obj.getString("name"),
                        description = obj.optString("description", ""),
                        rulesCsv = obj.optString("rulesCsv", ""),
                        preferredInstruments = obj.optString("preferredInstruments", ""),
                        preferredSession = obj.optString("preferredSession", "LONDON"),
                        active = obj.optBoolean("active", true)
                    )
                )
            }

            val mistakesArr = root.optJSONArray("mistakes") ?: JSONArray()
            for (i in 0 until mistakesArr.length()) {
                val obj = mistakesArr.getJSONObject(i)
                db.mistakeTagDao().insert(
                    MistakeTagEntity(
                        label = obj.getString("label"),
                        category = obj.optString("category", "Execution")
                    )
                )
            }

            val remindersArr = root.optJSONArray("reminders") ?: JSONArray()
            for (i in 0 until remindersArr.length()) {
                val obj = remindersArr.getJSONObject(i)
                db.reminderDao().insert(
                    ReminderEntity(
                        type = obj.getString("type"),
                        title = obj.getString("title"),
                        message = obj.optString("message", ""),
                        instrument = if (obj.isNull("instrument")) null else obj.optString("instrument"),
                        targetPrice = if (obj.isNull("targetPrice")) null else obj.optDouble("targetPrice"),
                        directionHint = if (obj.isNull("directionHint")) null else obj.optString("directionHint"),
                        sessionKey = if (obj.isNull("sessionKey")) null else obj.optString("sessionKey"),
                        offsetMinutes = obj.optInt("offsetMinutes", 0),
                        hour = obj.optInt("hour", 8),
                        minute = obj.optInt("minute", 0),
                        daysOfWeekCsv = obj.optString("daysOfWeekCsv", "1,2,3,4,5"),
                        checklistCsv = obj.optString("checklistCsv", ""),
                        enabled = obj.optBoolean("enabled", false),
                        requestCode = ((System.currentTimeMillis() + i) and 0x7FFFFFFF).toInt()
                    )
                )
            }

            importedCount
        }
    }

    suspend fun exportPlainCsv(
        context: Context,
        trades: List<TradeEntity>,
        destinationUri: Uri
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            val sb = StringBuilder()
            sb.appendLine("Ticket,Account,Instrument,AssetClass,Direction,EntryTime,ExitTime,EntryPrice,StopLoss,TakeProfit,ExitPrice,Lots,GrossPnL,Commission,Swap,NetPnL,RiskAmount,RMultiple,PipsPoints,Session,Timeframe,Playbook,PreEmotion,PostEmotion,Mistakes,Adherence,Notes")
            trades.forEach { t ->
                val row = listOf(
                    t.ticketId.orEmpty(),
                    t.accountName,
                    t.instrument,
                    t.assetClass,
                    t.direction,
                    fmt.format(Date(t.entryTimeMillis)),
                    t.exitTimeMillis?.let { fmt.format(Date(it)) }.orEmpty(),
                    t.entryPrice.toString(),
                    t.stopLoss?.toString().orEmpty(),
                    t.takeProfit?.toString().orEmpty(),
                    t.exitPrice?.toString().orEmpty(),
                    t.lotSize.toString(),
                    t.grossPnl.toString(),
                    t.commission.toString(),
                    t.swap.toString(),
                    t.netPnl.toString(),
                    t.riskAmount?.toString().orEmpty(),
                    t.rMultiple?.toString().orEmpty(),
                    t.pipsOrPoints?.toString().orEmpty(),
                    t.session,
                    t.timeframe,
                    t.playbookName,
                    t.preEmotion,
                    t.postEmotion,
                    t.mistakeTagsCsv,
                    t.ruleAdherenceScore.toString(),
                    t.notes
                ).joinToString(",") { escapeCsv(it) }
                sb.appendLine(row)
            }
            context.contentResolver.openOutputStream(destinationUri)?.use { os ->
                os.write(sb.toString().toByteArray(Charsets.UTF_8))
            } ?: error("Could not open CSV output file.")
            trades.size
        }
    }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\r", " ").replace("\n", " ")
        return if (clean.contains(",") || clean.contains("\"")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else clean
    }
}
