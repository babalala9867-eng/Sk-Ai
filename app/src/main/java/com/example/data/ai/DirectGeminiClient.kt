package com.example.data.ai

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.data.local.MemoryEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit

private const val TAG = "DirectGeminiClient"
private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
private const val DIRECT_PRIMARY_MODEL = "gemini-3.5-flash-lite"
private const val DIRECT_FALLBACK_MODEL = "gemini-3.8-flash"

class DirectGeminiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testApiKey(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("مهرباني وکړئ کیلي ولیکئ."))
        }
        try {
            val body = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put("parts", JSONArray().put(JSONObject().put("text", "Reply with OK in one word.")))
                        }
                    )
                )
            }
            val text = executeWithFallback(cleanKey, body)
            if (text.isNotBlank()) {
                Result.success("اتصال بریالی شو! SK AI اوس چمتو دی.")
            } else {
                Result.failure(IllegalStateException("خالي ځواب راغی."))
            }
        } catch (e: Exception) {
            Log.e(TAG, "API key test failed", e)
            Result.failure(e)
        }
    }

    suspend fun planVoiceCommand(
        apiKey: String,
        command: String,
        systemInstruction: String,
        recentContext: List<String>,
    ): JarvisPlan = withContext(Dispatchers.IO) {
        val promptText = buildString {
            if (recentContext.isNotEmpty()) {
                appendLine("Recent session context:")
                recentContext.takeLast(4).forEach { appendLine("- $it") }
                appendLine()
            }
            appendLine("User command: $command")
            appendLine("Return ONLY valid JSON matching the required schema.")
        }

        val actionTypes = JSONArray().apply {
            ActionType.entries.forEach { put(it.name) }
        }

        val schema = JSONObject().apply {
            put("type", "OBJECT")
            put("properties", JSONObject().apply {
                put("replyPs", JSONObject().put("type", "STRING"))
                put("intentSummaryPs", JSONObject().put("type", "STRING"))
                put("actions", JSONObject().apply {
                    put("type", "ARRAY")
                    put("items", JSONObject().apply {
                        put("type", "OBJECT")
                        put("properties", JSONObject().apply {
                            put("type", JSONObject().apply {
                                put("type", "STRING")
                                put("enum", actionTypes)
                            })
                            put("labelPs", JSONObject().put("type", "STRING"))
                            put("target", JSONObject().put("type", "STRING"))
                            put("message", JSONObject().put("type", "STRING"))
                            put("subject", JSONObject().put("type", "STRING"))
                            put("numberValue", JSONObject().put("type", "INTEGER"))
                            put("toggleState", JSONObject().apply {
                                put("type", "BOOLEAN")
                                put("nullable", true)
                            })
                            put("requiresConfirmation", JSONObject().put("type", "BOOLEAN"))
                            put("confirmationReasonPs", JSONObject().put("type", "STRING"))
                        })
                        put("required", JSONArray().put("type").put("labelPs"))
                    })
                })
            })
            put("required", JSONArray().put("replyPs").put("intentSummaryPs").put("actions"))
        }

        val payload = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", promptText)))
                    }
                )
            )
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("responseSchema", schema)
                put("maxOutputTokens", 4096)
            })
        }

        val rawJson = executeWithFallback(apiKey.trim(), payload)
        parsePlanJson(rawJson)
    }

    suspend fun chatReply(
        apiKey: String,
        userMessage: String,
        systemInstruction: String,
        historyPairs: List<Pair<String, String>>,
        imageBitmap: Bitmap? = null,
    ): String = withContext(Dispatchers.IO) {
        val contentsArray = JSONArray()
        historyPairs.takeLast(14).forEach { (role, text) ->
            contentsArray.put(
                JSONObject().apply {
                    put("role", if (role == "user") "user" else "model")
                    put("parts", JSONArray().put(JSONObject().put("text", text)))
                }
            )
        }

        val userParts = JSONArray()
        if (imageBitmap != null) {
            val baos = ByteArrayOutputStream()
            imageBitmap.compress(Bitmap.CompressFormat.JPEG, 82, baos)
            val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            userParts.put(
                JSONObject().put(
                    "inlineData",
                    JSONObject().apply {
                        put("mimeType", "image/jpeg")
                        put("data", b64)
                    }
                )
            )
        }
        userParts.put(
            JSONObject().put(
                "text",
                userMessage.ifBlank { "دا انځور په تفصیل او روښانه پښتو ژبه تشریح کړئ." }
            )
        )
        contentsArray.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", userParts)
            }
        )

        val payload = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
            )
            put("contents", contentsArray)
            put("generationConfig", JSONObject().put("maxOutputTokens", 4096))
        }

        executeWithFallback(apiKey.trim(), payload)
    }

    private fun executeWithFallback(apiKey: String, payload: JSONObject): String {
        val models = listOf(DIRECT_PRIMARY_MODEL, DIRECT_FALLBACK_MODEL, "gemini-flash-latest")
        var lastError: Exception? = null
        for (model in models) {
            try {
                return callGenerateContent(model, apiKey, payload)
            } catch (e: Exception) {
                lastError = e
                val msg = e.message.orEmpty().lowercase()
                val shouldRetry = "429" in msg || "404" in msg || "503" in msg || "504" in msg ||
                    "not found" in msg || "unavailable" in msg || "overloaded" in msg ||
                    "timeout" in msg
                if (!shouldRetry) throw e
                Log.w(TAG, "Direct model $model failed transiently; trying fallback", e)
            }
        }
        throw lastError ?: IllegalStateException("د Gemini سرور سره اړیکه ونه شوه.")
    }

    private fun callGenerateContent(model: String, apiKey: String, payload: JSONObject): String {
        val url = "$BASE_URL/$model:generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errMsg = try {
                    JSONObject(rawBody).optJSONObject("error")?.optString("message")
                } catch (_: Exception) {
                    null
                }.orEmpty().ifBlank { "HTTP ${response.code}" }
                throw IllegalStateException("(${response.code}) $errMsg")
            }

            val root = JSONObject(rawBody)
            val candidates = root.optJSONArray("candidates") ?: return ""
            if (candidates.length() == 0) return ""
            val parts = candidates.getJSONObject(0)
                .optJSONObject("content")
                ?.optJSONArray("parts") ?: return ""

            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                val p = parts.getJSONObject(i)
                if (!p.optBoolean("thought", false)) {
                    sb.append(p.optString("text", ""))
                }
            }
            return sb.toString()
        }
    }

    private fun parsePlanJson(jsonString: String): JarvisPlan {
        val trimmed = jsonString.trim()
        val clean = if (trimmed.startsWith("```")) {
            trimmed.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        } else {
            trimmed
        }
        val root = JSONObject(clean)
        val replyPs = root.optString("replyPs", "سمه ده، ستاسو امر اجرا کوم.")
        val summaryPs = root.optString("intentSummaryPs", "غږیز امر")
        val actionsJson = root.optJSONArray("actions")
        val actions = mutableListOf<PlannedAction>()

        if (actionsJson != null) {
            for (i in 0 until actionsJson.length()) {
                val obj = actionsJson.getJSONObject(i)
                val typeName = obj.optString("type", ActionType.SPEAK_ONLY.name)
                val actionType = ActionType.entries.firstOrNull { it.name == typeName }
                    ?: ActionType.SPEAK_ONLY
                val requiresConfirm = obj.optBoolean("requiresConfirmation", false) ||
                    actionType == ActionType.RISKY_CONFIRMATION
                val toggleObj = if (obj.has("toggleState") && !obj.isNull("toggleState")) {
                    obj.optBoolean("toggleState")
                } else {
                    null
                }
                actions.add(
                    PlannedAction(
                        id = UUID.randomUUID().toString(),
                        type = actionType,
                        labelPs = obj.optString("labelPs", summaryPs),
                        target = obj.optString("target", ""),
                        message = obj.optString("message", ""),
                        subject = obj.optString("subject", ""),
                        numberValue = obj.optInt("numberValue", -1),
                        toggleState = toggleObj,
                        requiresConfirmation = requiresConfirm,
                        confirmationReasonPs = obj.optString(
                            "confirmationReasonPs",
                            if (requiresConfirm) "دا یو حساس عمل دی. آیا تاسو ډاډه یاست؟" else ""
                        ),
                        status = if (requiresConfirm) StepStatus.NEEDS_CONFIRMATION else StepStatus.PENDING
                    )
                )
            }
        }
        return JarvisPlan(replyPs = replyPs, intentSummaryPs = summaryPs, actions = actions)
    }
}
