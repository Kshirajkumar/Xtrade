package com.example.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.data.local.CachedModelEntity
import com.example.data.local.CoachMessageEntity
import com.example.data.local.TradeEntity
import com.example.data.model.AiProvider
import com.example.data.model.AiSettings
import com.example.data.model.TradingDefaults
import com.example.domain.AnalyticsSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit

data class AiReplyResult(
    val text: String,
    val modelUsed: String,
    val contextSummary: String
)

object AiContextBuilder {

    fun buildSystemPrompt(
        analytics: AnalyticsSnapshot,
        trades: List<TradeEntity>,
        aiSettings: AiSettings,
        tradingDefaults: TradingDefaults
    ): Pair<String, String> {
        val cur = tradingDefaults.baseCurrency
        val parts = mutableListOf<String>()
        val summaryTags = mutableListOf<String>()

        parts.add(
            """
            You are GlassLedger Coach, an elite institutional trading performance psychologist and risk analyst specializing in Forex, Gold/Commodities (XAUUSD, USOIL), and Indices (NAS100, US30).
            Rules:
            - Be sharp, structured, data-driven, and brutally honest about execution leaks.
            - Reference exact metrics, instruments, sessions, and mistake tags from the trader's data below.
            - Never invent trades or prices that are not listed.
            - Provide concrete, actionable rules the trader can apply in their very next session.
            """.trimIndent()
        )

        if (aiSettings.includeKpiSummary && analytics.totalTrades > 0) {
            summaryTags.add("KPIs (${analytics.totalTrades}t)")
            parts.add(
                """
                [ACCOUNT PERFORMANCE SNAPSHOT]
                Base Currency: $cur | Starting Balance: ${"%.2f".format(tradingDefaults.startingBalance)}
                Total Trades: ${analytics.totalTrades} (Wins: ${analytics.winningTrades}, Losses: ${analytics.losingTrades}, BE: ${analytics.breakevenTrades})
                Net PnL: ${"%.2f".format(analytics.netPnl)} (${"%.2f".format(analytics.returnPercent)}%)
                Win Rate: ${"%.1f".format(analytics.winRate)}% | Profit Factor: ${"%.2f".format(analytics.profitFactor)}
                Expectancy: $cur ${"%.2f".format(analytics.expectancyAmount)} / trade | Avg R: ${"%.2f".format(analytics.avgR)}R | Total R: ${"%.2f".format(analytics.totalR)}R
                Avg Win: ${"%.2f".format(analytics.avgWin)} | Avg Loss: ${"%.2f".format(analytics.avgLoss)} | Payoff Ratio: ${"%.2f".format(analytics.payoffRatio)}
                Max Drawdown: $cur ${"%.2f".format(analytics.maxDrawdownAmount)} (${"%.2f".format(analytics.maxDrawdownPct)}%) | Recovery Factor: ${"%.2f".format(analytics.recoveryFactor)}
                Streaks: Current ${analytics.currentStreak}, Max Win ${analytics.maxWinStreak}, Max Loss ${analytics.maxLossStreak}
                Long: ${analytics.longTrades} trades (${"%.1f".format(analytics.longWinRate)}% WR, ${"%.2f".format(analytics.longNetPnl)})
                Short: ${analytics.shortTrades} trades (${"%.1f".format(analytics.shortWinRate)}% WR, ${"%.2f".format(analytics.shortNetPnl)})
                Avg Rule Adherence: ${"%.1f".format(analytics.avgAdherence)}%
                Risk Rules: Max Daily Loss ${tradingDefaults.maxDailyLossAmount}, Max Trades/Day ${tradingDefaults.maxTradesPerDay}, Max Consec Losses ${tradingDefaults.maxConsecutiveLosses}
                """.trimIndent()
            )
        } else if (analytics.totalTrades == 0) {
            parts.add("[NOTE] No closed trades logged yet in the journal. Offer practical setup advice and ask the user to log/import trades for quantitative coaching.")
        }

        if (aiSettings.includeSessionStats && analytics.bySession.isNotEmpty()) {
            summaryTags.add("Sessions")
            val sessLines = analytics.bySession.joinToString("\n") {
                "- ${it.label}: ${it.trades}t, ${"%.1f".format(it.winRate)}% WR, PF ${"%.2f".format(it.profitFactor)}, Net ${"%.2f".format(it.netPnl)}, AvgR ${"%.2f".format(it.avgR)}"
            }
            val instLines = analytics.byInstrument.take(10).joinToString("\n") {
                "- ${it.label}: ${it.trades}t, ${"%.1f".format(it.winRate)}% WR, Net ${"%.2f".format(it.netPnl)}"
            }
            val pbLines = analytics.byPlaybook.take(8).joinToString("\n") {
                "- ${it.label}: ${it.trades}t, ${"%.1f".format(it.winRate)}% WR, PF ${"%.2f".format(it.profitFactor)}, Net ${"%.2f".format(it.netPnl)}"
            }
            parts.add("[BREAKDOWN BY SESSION]\n$sessLines\n[BY INSTRUMENT]\n$instLines\n[BY PLAYBOOK]\n$pbLines")
        }

        if (aiSettings.includeMistakes && analytics.byMistake.isNotEmpty()) {
            summaryTags.add("Mistakes")
            val mLines = analytics.byMistake.joinToString("\n") {
                "- ${it.label}: ${it.trades}x, Net Impact ${"%.2f".format(it.netPnl)}, WR ${"%.1f".format(it.winRate)}%"
            }
            val eLines = analytics.byEmotion.joinToString("\n") {
                "- ${it.label}: ${it.trades}t, Net ${"%.2f".format(it.netPnl)}, WR ${"%.1f".format(it.winRate)}%"
            }
            parts.add("[MISTAKE COST ANALYSIS]\n$mLines\n[PRE-TRADE EMOTIONS]\n$eLines")
        }

        if (aiSettings.includeRecentTrades && trades.isNotEmpty()) {
            val recent = trades.sortedByDescending { it.entryTimeMillis }.take(20)
            summaryTags.add("Last ${recent.size}t")
            val lines = recent.joinToString("\n") { t ->
                val notePart = if (aiSettings.includeNotes && t.notes.isNotBlank()) " | Note: ${t.notes.take(140)}" else ""
                val errPart = if (aiSettings.includeMistakes && t.mistakeTagsCsv.isNotBlank()) " | Mistakes: ${t.mistakeTagsCsv}" else ""
                val rPart = t.rMultiple?.let { "${"%.2f".format(it)}R" } ?: "n/a"
                "- ${t.instrument} ${t.direction} ${t.lotSize}l | ${t.session} | PnL ${"%.2f".format(t.netPnl)} ($rPart) | Playbook: ${t.playbookName.ifBlank { "None" }} | Adherence ${t.ruleAdherenceScore}% | Pre:${t.preEmotion}$errPart$notePart"
            }
            parts.add("[RECENT TRADES]\n$lines")
        }

        val summary = if (summaryTags.isEmpty()) "No data context" else summaryTags.joinToString(" · ")
        return parts.joinToString("\n\n") to summary
    }
}

class AiCoachRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchModels(
        provider: AiProvider,
        apiKey: String,
        localLanUrl: String
    ): Result<List<CachedModelEntity>> = withContext(Dispatchers.IO) {
        runCatching {
            when (provider) {
                AiProvider.GEMINI_BYO -> fetchGeminiModels(apiKey)
                AiProvider.OPENROUTER -> fetchOpenRouterModels(apiKey)
                AiProvider.LOCAL_LAN -> fetchLocalLanModels(localLanUrl, apiKey)
            }
        }
    }

    private fun fetchGeminiModels(apiKey: String): List<CachedModelEntity> {
        require(apiKey.isNotBlank()) { "Enter your Gemini API key in Settings → AI Engine first." }
        val url = "https://generativelanguage.googleapis.com/v1beta/models?key=${apiKey.trim()}"
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                error("Gemini returned HTTP ${resp.code}: ${extractErrorMessage(bodyStr)}")
            }
            val arr = JSONObject(bodyStr).optJSONArray("models") ?: JSONArray()
            val out = mutableListOf<CachedModelEntity>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val methods = obj.optJSONArray("supportedGenerationMethods") ?: JSONArray()
                val supportsGen = (0 until methods.length()).any { methods.optString(it) == "generateContent" }
                if (!supportsGen) continue
                val fullName = obj.optString("name") // e.g. models/gemini-2.5-flash
                val cleanId = fullName.removePrefix("models/")
                val display = obj.optString("displayName", cleanId)
                val desc = obj.optString("description", "")
                val ctx = if (obj.has("inputTokenLimit")) obj.optInt("inputTokenLimit") else null
                out.add(
                    CachedModelEntity(
                        provider = AiProvider.GEMINI_BYO.name,
                        modelId = cleanId,
                        displayName = display,
                        description = desc,
                        contextLength = ctx,
                        supportsVision = cleanId.contains("gemini"),
                        isFree = false
                    )
                )
            }
            return out.sortedWith(
                compareByDescending<CachedModelEntity> { it.modelId.contains("2.5-flash") || it.modelId.contains("2.5-pro") }
                    .thenBy { it.displayName }
            )
        }
    }

    private fun fetchOpenRouterModels(apiKey: String): List<CachedModelEntity> {
        val reqBuilder = Request.Builder()
            .url("https://openrouter.ai/api/v1/models")
            .header("HTTP-Referer", "https://glassledger.local")
            .header("X-Title", "GlassLedger")
            .get()
        if (apiKey.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${apiKey.trim()}")
        }
        client.newCall(reqBuilder.build()).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                error("OpenRouter returned HTTP ${resp.code}: ${extractErrorMessage(bodyStr)}")
            }
            val arr = JSONObject(bodyStr).optJSONArray("data") ?: JSONArray()
            val out = mutableListOf<CachedModelEntity>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id")
                if (id.isBlank()) continue
                val name = obj.optString("name", id)
                val desc = obj.optString("description", "").take(180)
                val ctx = if (obj.has("context_length") && !obj.isNull("context_length")) obj.optInt("context_length") else null
                val pricing = obj.optJSONObject("pricing")
                val pPrompt = pricing?.optString("prompt")?.takeIf { it.isNotBlank() }
                val pComp = pricing?.optString("completion")?.takeIf { it.isNotBlank() }
                val isFree = (pPrompt == "0" || pPrompt == "0.0" || id.endsWith(":free"))
                val arch = obj.optJSONObject("architecture")
                val modality = arch?.optString("modality").orEmpty()
                val supportsVision = modality.contains("image", ignoreCase = true)
                out.add(
                    CachedModelEntity(
                        provider = AiProvider.OPENROUTER.name,
                        modelId = id,
                        displayName = name,
                        description = desc,
                        contextLength = ctx,
                        promptPrice = pPrompt,
                        completionPrice = pComp,
                        supportsVision = supportsVision,
                        isFree = isFree
                    )
                )
            }
            return out.sortedWith(compareByDescending<CachedModelEntity> { it.isFree }.thenBy { it.displayName })
        }
    }

    private fun fetchLocalLanModels(baseUrl: String, token: String): List<CachedModelEntity> {
        val clean = baseUrl.trim().trimEnd('/')
        require(clean.startsWith("http://") || clean.startsWith("https://")) {
            "Enter a valid LAN URL starting with http:// or https://"
        }
        // Try Ollama /api/tags first, then OpenAI-compatible /v1/models
        val ollamaReq = Request.Builder().url("$clean/api/tags").get().apply {
            if (token.isNotBlank()) header("Authorization", "Bearer $token")
        }.build()
        try {
            client.newCall(ollamaReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val bodyStr = resp.body?.string().orEmpty()
                    val arr = JSONObject(bodyStr).optJSONArray("models") ?: JSONArray()
                    val out = mutableListOf<CachedModelEntity>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val name = obj.optString("name").ifBlank { obj.optString("model") }
                        if (name.isBlank()) continue
                        out.add(
                            CachedModelEntity(
                                provider = AiProvider.LOCAL_LAN.name,
                                modelId = name,
                                displayName = name,
                                description = "Local Ollama model",
                                isFree = true
                            )
                        )
                    }
                    if (out.isNotEmpty()) return out
                }
            }
        } catch (_: Exception) {
            // Fall through to OpenAI-compatible /v1/models
        }

        val v1Req = Request.Builder().url("$clean/v1/models").get().apply {
            if (token.isNotBlank()) header("Authorization", "Bearer $token")
        }.build()
        client.newCall(v1Req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                error("Local server returned HTTP ${resp.code}: ${extractErrorMessage(bodyStr)}")
            }
            val arr = JSONObject(bodyStr).optJSONArray("data") ?: JSONArray()
            val out = mutableListOf<CachedModelEntity>()
            for (i in 0 until arr.length()) {
                val id = arr.getJSONObject(i).optString("id")
                if (id.isNotBlank()) {
                    out.add(
                        CachedModelEntity(
                            provider = AiProvider.LOCAL_LAN.name,
                            modelId = id,
                            displayName = id,
                            description = "Local OpenAI-compatible model",
                            isFree = true
                        )
                    )
                }
            }
            return out
        }
    }

    suspend fun sendChat(
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        localLanUrl: String,
        systemPrompt: String,
        contextSummary: String,
        history: List<CoachMessageEntity>,
        userPrompt: String,
        imagePath: String?,
        temperature: Float
    ): Result<AiReplyResult> = withContext(Dispatchers.IO) {
        runCatching {
            val imageB64 = imagePath?.let { encodeFileAsJpegBase64(it) }
            val text = when (provider) {
                AiProvider.GEMINI_BYO -> callGemini(apiKey, modelId, systemPrompt, history, userPrompt, imageB64, temperature)
                AiProvider.OPENROUTER -> callOpenRouter(apiKey, modelId, systemPrompt, history, userPrompt, imageB64, temperature)
                AiProvider.LOCAL_LAN -> callLocalLan(localLanUrl, apiKey, modelId, systemPrompt, history, userPrompt, temperature)
            }
            AiReplyResult(text = text, modelUsed = modelId, contextSummary = contextSummary)
        }
    }

    private fun callGemini(
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        history: List<CoachMessageEntity>,
        userPrompt: String,
        imageB64: String?,
        temperature: Float
    ): String {
        require(apiKey.isNotBlank()) { "Add your Gemini API key in Settings → AI Engine to chat." }
        val cleanModel = modelId.ifBlank { "gemini-2.5-flash" }.removePrefix("models/")
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=${apiKey.trim()}"

        val contents = JSONArray()
        history.takeLast(12).forEach { m ->
            contents.put(
                JSONObject().apply {
                    put("role", if (m.role == "user") "user" else "model")
                    put("parts", JSONArray().put(JSONObject().put("text", m.content)))
                }
            )
        }

        val userParts = JSONArray().put(JSONObject().put("text", userPrompt))
        if (imageB64 != null) {
            userParts.put(
                JSONObject().put(
                    "inline_data",
                    JSONObject()
                        .put("mime_type", "image/jpeg")
                        .put("data", imageB64)
                )
            )
        }
        contents.put(JSONObject().put("role", "user").put("parts", userParts))

        val payload = JSONObject().apply {
            put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
            put("contents", contents)
            put("generationConfig", JSONObject().put("temperature", temperature.toDouble()).put("maxOutputTokens", 2048))
        }

        val req = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonType))
            .build()

        client.newCall(req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                error("Gemini HTTP ${resp.code}: ${extractErrorMessage(bodyStr)}")
            }
            val json = JSONObject(bodyStr)
            val parts = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
            val sb = StringBuilder()
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val t = parts.optJSONObject(i)?.optString("text").orEmpty()
                    if (t.isNotEmpty()) sb.append(t)
                }
            }
            return sb.toString().ifBlank { error("Gemini returned an empty response.") }
        }
    }

    private fun callOpenRouter(
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        history: List<CoachMessageEntity>,
        userPrompt: String,
        imageB64: String?,
        temperature: Float
    ): String {
        require(apiKey.isNotBlank()) { "Add your OpenRouter API key in Settings → AI Engine to chat." }
        val cleanModel = modelId.ifBlank { "openai/gpt-4o-mini" }

        val messages = JSONArray().put(JSONObject().put("role", "system").put("content", systemPrompt))
        history.takeLast(12).forEach { m ->
            messages.put(JSONObject().put("role", m.role).put("content", m.content))
        }

        if (imageB64 != null) {
            val multiContent = JSONArray()
                .put(JSONObject().put("type", "text").put("text", userPrompt))
                .put(
                    JSONObject()
                        .put("type", "image_url")
                        .put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$imageB64"))
                )
            messages.put(JSONObject().put("role", "user").put("content", multiContent))
        } else {
            messages.put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val payload = JSONObject().apply {
            put("model", cleanModel)
            put("messages", messages)
            put("temperature", temperature.toDouble())
        }

        val req = Request.Builder()
            .url("https://openrouter.ai/api/v1/chat/completions")
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .header("HTTP-Referer", "https://glassledger.local")
            .header("X-Title", "GlassLedger")
            .post(payload.toString().toRequestBody(jsonType))
            .build()

        client.newCall(req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                error("OpenRouter HTTP ${resp.code}: ${extractErrorMessage(bodyStr)}")
            }
            val json = JSONObject(bodyStr)
            return json.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?.takeIf { it.isNotBlank() }
                ?: error("OpenRouter returned an empty response.")
        }
    }

    private fun callLocalLan(
        baseUrl: String,
        token: String,
        modelId: String,
        systemPrompt: String,
        history: List<CoachMessageEntity>,
        userPrompt: String,
        temperature: Float
    ): String {
        val clean = baseUrl.trim().trimEnd('/')
        require(modelId.isNotBlank()) { "Scan and pick a model from your Local LAN server first." }
        val messages = JSONArray().put(JSONObject().put("role", "system").put("content", systemPrompt))
        history.takeLast(10).forEach { m ->
            messages.put(JSONObject().put("role", m.role).put("content", m.content))
        }
        messages.put(JSONObject().put("role", "user").put("content", userPrompt))

        val payload = JSONObject().apply {
            put("model", modelId)
            put("messages", messages)
            put("stream", false)
            put("temperature", temperature.toDouble())
        }
        val req = Request.Builder()
            .url("$clean/v1/chat/completions")
            .apply { if (token.isNotBlank()) header("Authorization", "Bearer $token") }
            .post(payload.toString().toRequestBody(jsonType))
            .build()

        client.newCall(req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                error("Local LAN HTTP ${resp.code}: ${extractErrorMessage(bodyStr)}")
            }
            val json = JSONObject(bodyStr)
            return json.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?.takeIf { it.isNotBlank() }
                ?: error("Local server returned an empty response.")
        }
    }

    private fun encodeFileAsJpegBase64(path: String, maxDim: Int = 1024): String? {
        return try {
            val file = File(path)
            if (!file.exists()) return null
            val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            val scale = minOf(1f, maxDim.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1))
            val scaled = if (scale < 0.99f) {
                Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * scale).toInt().coerceAtLeast(1),
                    (raw.height * scale).toInt().coerceAtLeast(1),
                    true
                ).also { if (it !== raw) raw.recycle() }
            } else raw
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
            scaled.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    private fun extractErrorMessage(raw: String): String {
        return try {
            val obj = JSONObject(raw)
            obj.optJSONObject("error")?.optString("message")
                ?: obj.optString("message")
                ?: raw.take(180)
        } catch (_: Exception) {
            raw.take(180).ifBlank { "Request failed" }
        }
    }
}
