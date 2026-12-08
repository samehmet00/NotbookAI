package com.example.notebookia._3_Yapay_Zeka_Sistemi
import com.example.notebookia._2_Cizim_Ve_PDF_Motoru.*
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
internal object YapayZekaBaglayici {
    private const val CONNECT_TIMEOUT_MS = 20_000
    private const val READ_TIMEOUT_MS = 75_000
    private const val SYSTEM_PROMPT =
        "Sen NotebookIA uygulamasının yerleşik yapay zekâ asistanısın. " +
            "Kullanıcıya PDF belgeleri, el yazısı notları ve yazılı belgeler üzerinde yardımcı olursun. " +
            "Açık, doğru, düzenli ve doğrudan kullanılabilir Türkçe yanıtlar ver (aksi istenmedikçe)."
    suspend fun testConnection(config: AiProviderConfig): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            validateConfig(config)
            val reply = executeCompletion(
                config = config,
                history = emptyList(),
                userPrompt = "Bağlantı testi: Sadece 'Hazır' yaz.",
                imagePngBytes = null,
            )
            reply.ifBlank { "Bağlantı başarılı" }
        }
    }
    suspend fun sendMessage(
        config: AiProviderConfig,
        history: List<AiChatMessage>,
        userPrompt: String,
        documentTextContext: String? = null,
        imagePngBytes: ByteArray? = null,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            validateConfig(config)
            val fullPrompt = buildString {
                if (!documentTextContext.isNullOrBlank()) {
                    append("Belge metni bağlamı:\n\"\"\"\n")
                    append(documentTextContext.take(16_000))
                    append("\n\"\"\"\n\n")
                }
                append(userPrompt.trim())
            }
            val effectiveImage = if (config.supportsVision) imagePngBytes else null
            executeCompletion(
                config = config,
                history = history.filter { !it.isError }.takeLast(10),
                userPrompt = fullPrompt,
                imagePngBytes = effectiveImage,
            )
        }
    }
    internal fun validateConfig(config: AiProviderConfig) {
        if (config.apiKey.isBlank()) {
            throw IOException("API anahtarı boş. Lütfen AI Bağlantıları ekranından anahtarınızı girin.")
        }
        if (config.modelId.isBlank()) {
            throw IOException("Model adı boş olamaz.")
        }
        val url = config.effectiveBaseUrl
        if (!url.startsWith("https://", ignoreCase = true)) {
            throw IOException("Güvenlik nedeniyle sunucu adresi https:// ile başlamalıdır.")
        }
    }
    private fun executeCompletion(
        config: AiProviderConfig,
        history: List<AiChatMessage>,
        userPrompt: String,
        imagePngBytes: ByteArray?,
    ): String {
        val base64Image = imagePngBytes?.let { Base64.encodeToString(it, Base64.NO_WRAP) }
        return when (config.provider) {
            AiProviderType.GEMINI -> callGemini(config, history, userPrompt, base64Image)
            AiProviderType.OPENAI, AiProviderType.OPENAI_COMPATIBLE ->
                callOpenAiCompatible(config, history, userPrompt, base64Image)
            AiProviderType.CLAUDE -> callClaude(config, history, userPrompt, base64Image)
        }
    }
    private fun callGemini(
        config: AiProviderConfig,
        history: List<AiChatMessage>,
        userPrompt: String,
        base64Image: String?,
    ): String {
        val encodedModel = URLEncoder.encode(config.modelId.trim(), Charsets.UTF_8.name())
        val endpoint = "${config.effectiveBaseUrl}/v1beta/models/$encodedModel:generateContent"
        val contents = JSONArray()
        history.forEach { msg ->
            contents.put(
                JSONObject()
                    .put("role", if (msg.isUser) "user" else "model")
                    .put("parts", JSONArray().put(JSONObject().put("text", msg.text))),
            )
        }
        val currentParts = JSONArray().apply {
            if (base64Image != null) {
                put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject()
                            .put("mimeType", "image/png")
                            .put("data", base64Image),
                    ),
                )
            }
            put(JSONObject().put("text", userPrompt))
        }
        contents.put(
            JSONObject()
                .put("role", "user")
                .put("parts", currentParts),
        )
        val body = JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", SYSTEM_PROMPT))),
            )
            .put("contents", contents)
            .put(
                "generationConfig",
                JSONObject().put("temperature", 0.3),
            )
            .toString()
        val responseRaw = postJson(
            urlString = endpoint,
            headers = mapOf("x-goog-api-key" to config.apiKey.trim()),
            jsonBody = body,
        )
        return parseGeminiResponse(responseRaw)
    }
    private fun callOpenAiCompatible(
        config: AiProviderConfig,
        history: List<AiChatMessage>,
        userPrompt: String,
        base64Image: String?,
    ): String {
        val base = config.effectiveBaseUrl.trimEnd('/')
        val endpoint = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", SYSTEM_PROMPT))
            history.forEach { msg ->
                put(
                    JSONObject()
                        .put("role", if (msg.isUser) "user" else "assistant")
                        .put("content", msg.text),
                )
            }
            if (base64Image != null) {
                val contentArray = JSONArray()
                    .put(JSONObject().put("type", "text").put("text", userPrompt))
                    .put(
                        JSONObject()
                            .put("type", "image_url")
                            .put(
                                "image_url",
                                JSONObject().put("url", "data:image/png;base64,$base64Image"),
                            ),
                    )
                put(JSONObject().put("role", "user").put("content", contentArray))
            } else {
                put(JSONObject().put("role", "user").put("content", userPrompt))
            }
        }
        val body = JSONObject()
            .put("model", config.modelId.trim())
            .put("messages", messages)
            .put("temperature", 0.3)
            .toString()
        val responseRaw = postJson(
            urlString = endpoint,
            headers = mapOf("Authorization" to "Bearer ${config.apiKey.trim()}"),
            jsonBody = body,
        )
        return parseOpenAiResponse(responseRaw)
    }
    private fun callClaude(
        config: AiProviderConfig,
        history: List<AiChatMessage>,
        userPrompt: String,
        base64Image: String?,
    ): String {
        val endpoint = "${config.effectiveBaseUrl}/v1/messages"
        val messages = JSONArray().apply {
            history.forEach { msg ->
                put(
                    JSONObject()
                        .put("role", if (msg.isUser) "user" else "assistant")
                        .put("content", msg.text),
                )
            }
            if (base64Image != null) {
                val contentArray = JSONArray()
                    .put(
                        JSONObject()
                            .put("type", "image")
                            .put(
                                "source",
                                JSONObject()
                                    .put("type", "base64")
                                    .put("media_type", "image/png")
                                    .put("data", base64Image),
                            ),
                    )
                    .put(JSONObject().put("type", "text").put("text", userPrompt))
                put(JSONObject().put("role", "user").put("content", contentArray))
            } else {
                put(JSONObject().put("role", "user").put("content", userPrompt))
            }
        }
        val body = JSONObject()
            .put("model", config.modelId.trim())
            .put("max_tokens", 2048)
            .put("system", SYSTEM_PROMPT)
            .put("messages", messages)
            .toString()
        val responseRaw = postJson(
            urlString = endpoint,
            headers = mapOf(
                "x-api-key" to config.apiKey.trim(),
                "anthropic-version" to "2023-06-01",
            ),
            jsonBody = body,
        )
        return parseClaudeResponse(responseRaw)
    }
    private fun postJson(
        urlString: String,
        headers: Map<String, String>,
        jsonBody: String,
    ): String {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doInput = true
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        return try {
            connection.outputStream.use { out ->
                out.write(jsonBody.toByteArray(Charsets.UTF_8))
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val bodyText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IOException(formatHttpError(code, bodyText))
            }
            bodyText
        } finally {
            connection.disconnect()
        }
    }
    internal fun parseGeminiResponse(raw: String): String {
        val json = JSONObject(raw)
        val candidates = json.optJSONArray("candidates")
        if (candidates == null || candidates.length() == 0) {
            val blockReason = json.optJSONObject("promptFeedback")?.optString("blockReason")
            throw IOException(blockReason?.let { "Yanıt engellendi ($it)." } ?: "Gemini yanıt üretmedi.")
        }
        val parts = candidates.getJSONObject(0)
            .optJSONObject("content")
            ?.optJSONArray("parts")
            ?: throw IOException("Gemini yanıt içeriği boş.")
        val text = buildString {
            for (i in 0 until parts.length()) {
                val partText = parts.getJSONObject(i).optString("text", "")
                if (partText.isNotEmpty()) append(partText)
            }
        }.trim()
        if (text.isEmpty()) throw IOException("Gemini boş yanıt döndürdü.")
        return text
    }
    internal fun parseOpenAiResponse(raw: String): String {
        val json = JSONObject(raw)
        val choices = json.optJSONArray("choices")
        if (choices == null || choices.length() == 0) {
            throw IOException("Model yanıt üretmedi.")
        }
        val message = choices.getJSONObject(0).optJSONObject("message")
        val content = message?.opt("content")
        val text = when (content) {
            is String -> content
            is JSONArray -> buildString {
                for (i in 0 until content.length()) {
                    val item = content.optJSONObject(i)
                    if (item?.optString("type") == "text") {
                        append(item.optString("text", ""))
                    }
                }
            }
            else -> message?.optString("content", "").orEmpty()
        }.trim()
        if (text.isEmpty()) throw IOException("Model boş yanıt döndürdü.")
        return text
    }
    internal fun parseClaudeResponse(raw: String): String {
        val json = JSONObject(raw)
        val content = json.optJSONArray("content")
            ?: throw IOException("Claude yanıt içeriği boş.")
        val text = buildString {
            for (i in 0 until content.length()) {
                val block = content.getJSONObject(i)
                if (block.optString("type") == "text") {
                    append(block.optString("text", ""))
                }
            }
        }.trim()
        if (text.isEmpty()) throw IOException("Claude boş yanıt döndürdü.")
        return text
    }
    internal fun formatHttpError(code: Int, rawBody: String): String {
        val parsedMsg = runCatching {
            val obj = JSONObject(rawBody)
            obj.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: obj.optString("message").takeIf { it.isNotBlank() }
        }.getOrNull()
        val hint = when (code) {
            401, 403 -> "API anahtarı geçersiz veya yetkisiz."
            404 -> "Seçilen model veya adres bulunamadı."
            429 -> "İstek sınırı (kota) aşıldı. Bir süre sonra tekrar deneyin."
            in 500..599 -> "AI sunucusu geçici olarak yanıt veremiyor."
            else -> "AI isteği başarısız oldu (HTTP $code)."
        }
        return if (!parsedMsg.isNullOrBlank()) "$hint (${parsedMsg.take(140)})" else hint
    }
    internal fun parseMarkdownTable(markdown: String): WordDocumentObject.Table? {
        val lines = markdown.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("|") && it.count { c -> c == '|' } >= 2 }
            .toList()
        if (lines.size < 2) return null
        val rows = mutableListOf<List<String>>()
        lines.forEach { line ->
            val rawCells = line.trim('|').split('|').map { it.trim() }
            val isSeparator = rawCells.all { cell ->
                cell.isNotEmpty() && cell.all { it == '-' || it == ':' || it == ' ' }
            }
            if (!isSeparator && rawCells.isNotEmpty()) {
                rows += rawCells.take(40)
            }
        }
        if (rows.size < 2) return null
        val colCount = rows.maxOf { it.size }.coerceIn(1, 40)
        val normalized = rows.take(500).map { row ->
            List(colCount) { idx -> row.getOrNull(idx).orEmpty() }
        }
        return WordDocumentObject.Table(rows = normalized, firstRowIsHeader = true)
    }
}
