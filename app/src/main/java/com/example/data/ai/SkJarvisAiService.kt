package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.MemoryEntry
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "SkJarvisAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private val MASTER_JARVIS_PROMPT = """
You are SK AI (SK JARVIS), a personal real-time AI assistant for Android created with the SK brand identity.
Your primary goal is to automate and assist the user's Android smartphone through natural voice and text commands while maintaining speed, accuracy, security, and a refined executive experience.

Language Rules:
- Respond in natural, fluent, crisp Pashto (پښتو) whenever the user speaks or writes in Pashto, or by default.
- If the user writes purely in English, respond concisely in English.
- Keep spoken responses short, confident, natural, and non-robotic. Avoid unnecessary explanations.

Core Capabilities (from the SK JARVIS Master Spec):
1. Phone Automation: open apps (WhatsApp, YouTube, Gmail, Chrome, Maps, Camera, Calculator, Clock, Calendar, Notes/Keep, Drive, Photos, Files, Telegram, Instagram, Facebook, Discord, Spotify), open system Settings (wifi, bluetooth, mobile_data, hotspot, display, sound, dnd, location, main), toggle flashlight, adjust volume (0-100), adjust brightness (0-100), set alarms & timers.
2. WhatsApp Automation: open WhatsApp or draft/send message intent (target = phone/name, message = text).
3. Email Automation: compose/draft professional emails (target = email, subject = subject, message = body), improve grammar, summarize.
4. YouTube Automation: open YouTube or search videos/songs (target = search query).
5. Browser Automation: search Google (target = query) or open websites (target = full https:// URL).
6. AI Productivity: write documents, create notes, translate languages, explain concepts, generate/debug code, solve math, create schedules, reminders, shopping/travel/workout/diet plans, brainstorm ideas.
7. Smart Memory: remember user preferences, contacts, favorite songs/apps, routines, and custom trainer trigger rules.
8. Multi-Step Execution: break complex commands into ordered sequential actions (e.g., open YouTube search + set volume to 70%).
9. Risky Action Confirmation: ALWAYS set requiresConfirmation=true and use type=RISKY_CONFIRMATION for risky actions: deleting files, formatting storage, factory reset, sending money, making purchases, posting publicly, restarting device, shutting down device.
10. Error Handling: never say "I cannot do that" lazily; always suggest the smartest executable alternative.
""".trimIndent()

class SkJarvisAiService {

    private val directClient = DirectGeminiClient()

    suspend fun testPersonalApiKey(apiKey: String): Result<String> = directClient.testApiKey(apiKey)

    private val actionPlanSchema = Schema.obj(
        properties = mapOf(
            "replyPs" to Schema.string(
                description = "Concise, natural Pashto (or matching language) spoken reply from SK AI."
            ),
            "intentSummaryPs" to Schema.string(
                description = "Short 3-6 word Pashto summary of the detected command or task."
            ),
            "actions" to Schema.array(
                description = "Ordered list of sequential Android automation steps to execute. Use SPEAK_ONLY if no device action is needed.",
                items = Schema.obj(
                    properties = mapOf(
                        "type" to Schema.enumeration(
                            values = ActionType.entries.map { it.name },
                            description = "Type of Android action"
                        ),
                        "labelPs" to Schema.string(
                            description = "Short Pashto label describing this single step"
                        ),
                        "target" to Schema.string(
                            description = "App key (whatsapp, youtube, gmail, chrome, maps, camera, calculator, clock, calendar, keep, drive, photos, files, telegram, instagram, facebook, discord, spotify), settings key (wifi, bluetooth, mobile_data, hotspot, display, sound, dnd, location, main), search query, URL, email address, phone/contact, or memory title."
                        ),
                        "message" to Schema.string(
                            description = "Optional message body, email body, or memory value"
                        ),
                        "subject" to Schema.string(
                            description = "Optional email subject or alarm label"
                        ),
                        "numberValue" to Schema.integer(
                            description = "Numeric parameter such as volume/brightness percentage (0-100), timer seconds, or alarm hour*100+minute (e.g. 730 for 07:30). Use -1 if unused."
                        ),
                        "toggleState" to Schema.boolean(
                            description = "Boolean toggle for flashlight (true=on, false=off).",
                            nullable = true
                        ),
                        "requiresConfirmation" to Schema.boolean(
                            description = "True ONLY for risky actions (delete, reset, restart, shutdown, send money, purchase, public post)."
                        ),
                        "confirmationReasonPs" to Schema.string(
                            description = "Pashto warning explaining why confirmation is needed if requiresConfirmation is true."
                        )
                    ),
                    optionalProperties = listOf(
                        "target", "message", "subject", "numberValue",
                        "toggleState", "requiresConfirmation", "confirmationReasonPs"
                    )
                )
            )
        )
    )

    private fun buildSystemInstructionText(memories: List<MemoryEntry>): String {
        if (memories.isEmpty()) return MASTER_JARVIS_PROMPT
        val memBlock = buildString {
            appendLine()
            appendLine("USER SMART MEMORY & TRAINER RULES (Always obey and remember these):")
            memories.take(30).forEach { m ->
                val triggerPart = if (m.triggerPhrase.isNotBlank()) " [Trigger: \"${m.triggerPhrase}\"]" else ""
                appendLine("- (${m.category})$triggerPart ${m.title}: ${m.value}")
            }
        }
        return MASTER_JARVIS_PROMPT + memBlock
    }

    private fun createPlannerModel(
        modelName: String,
        level: ThinkingLevel,
        memories: List<MemoryEntry>
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(buildSystemInstructionText(memories)) },
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = actionPlanSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        memories: List<MemoryEntry>
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(buildSystemInstructionText(memories)) },
        generationConfig = generationConfig {
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun planVoiceCommand(
        command: String,
        memories: List<MemoryEntry>,
        recentContext: List<String> = emptyList(),
        personalApiKey: String = "",
    ): JarvisPlan {
        if (personalApiKey.isNotBlank()) {
            return directClient.planVoiceCommand(
                apiKey = personalApiKey,
                command = command,
                systemInstruction = buildSystemInstructionText(memories),
                recentContext = recentContext,
            )
        }
        val primary = createPlannerModel(PRIMARY_MODEL, ThinkingLevel.LOW, memories)
        val fallback = createPlannerModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, memories)

        val prompt = buildString {
            if (recentContext.isNotEmpty()) {
                appendLine("Recent session context:")
                recentContext.takeLast(4).forEach { appendLine("- $it") }
                appendLine()
            }
            appendLine("User command: $command")
            appendLine("Create the ordered SK AI action plan JSON.")
        }

        val jsonString = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { buffer.append(it) }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty action plan.")
        }

        val root = JSONObject(jsonString)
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

        return JarvisPlan(
            replyPs = replyPs,
            intentSummaryPs = summaryPs,
            actions = actions
        )
    }

    suspend fun streamChatReply(
        userMessage: String,
        history: List<Content>,
        memories: List<MemoryEntry>,
        imageBitmap: Bitmap? = null,
        personalApiKey: String = "",
        historyPairs: List<Pair<String, String>> = emptyList(),
        onChunk: (String) -> Unit
    ): String {
        if (personalApiKey.isNotBlank()) {
            val reply = directClient.chatReply(
                apiKey = personalApiKey,
                userMessage = userMessage,
                systemInstruction = buildSystemInstructionText(memories),
                historyPairs = historyPairs,
                imageBitmap = imageBitmap,
            )
            if (reply.isNotBlank()) {
                onChunk(reply)
            }
            return reply
        }
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, memories)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, memories)

        return runWithFallback(primary, fallback) { model ->
            val accumulated = StringBuilder()
            if (imageBitmap != null) {
                val multimodalPrompt = content {
                    image(imageBitmap)
                    text(
                        userMessage.ifBlank {
                            "دا انځور په تفصیل او روښانه پښتو ژبه تشریح کړئ."
                        }
                    )
                }
                model.generateContentStream(multimodalPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onChunk(accumulated.toString())
                    }
                }
            } else {
                val chat = model.startChat(history = history)
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onChunk(accumulated.toString())
                    }
                }
            }
            accumulated.toString()
        }
    }
}
