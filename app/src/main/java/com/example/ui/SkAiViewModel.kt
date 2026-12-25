package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.automation.DeviceActionExecutor
import com.example.automation.VoiceAssistantManager
import com.example.data.ai.ActionType
import com.example.data.ai.JarvisPlan
import com.example.data.ai.PlannedAction
import com.example.data.ai.SkJarvisAiService
import com.example.data.ai.StepStatus
import com.example.data.local.ChatMessageEntity
import com.example.data.local.CommandLogEntry
import com.example.data.local.MemoryCategory
import com.example.data.local.MemoryEntry
import com.example.data.local.SkAiDatabase
import com.example.data.local.SkAiRepository
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

private const val TAG = "SkAiViewModel"
private const val PREFS_NAME = "sk_ai_prefs"
private const val KEY_PERSONAL_GEMINI = "personal_gemini_api_key"

sealed interface CommandUiState {
    data object Idle : CommandUiState
    data object Planning : CommandUiState
    data class Executing(val plan: JarvisPlan) : CommandUiState
    data class Completed(val plan: JarvisPlan) : CommandUiState
    data class Error(val message: String) : CommandUiState
}

sealed interface ChatUiState {
    data object Idle : ChatUiState
    data object Loading : ChatUiState
    data class Streaming(val partialText: String) : ChatUiState
    data class Error(val message: String) : ChatUiState
}

class SkAiViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SkAiDatabase.getInstance(application)
    private val repository = SkAiRepository(database.skAiDao())
    private val aiService = SkJarvisAiService()
    val executor = DeviceActionExecutor(application)
    val voiceManager = VoiceAssistantManager(application)

    val memories: StateFlow<List<MemoryEntry>> = repository.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val commandLogs: StateFlow<List<CommandLogEntry>> = repository.commandLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.chatMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _commandUiState = MutableStateFlow<CommandUiState>(CommandUiState.Idle)
    val commandUiState: StateFlow<CommandUiState> = _commandUiState.asStateFlow()

    private val _chatUiState = MutableStateFlow<ChatUiState>(ChatUiState.Idle)
    val chatUiState: StateFlow<ChatUiState> = _chatUiState.asStateFlow()

    private val _commandInput = MutableStateFlow("")
    val commandInput: StateFlow<String> = _commandInput.asStateFlow()

    private val _pendingRiskAction = MutableStateFlow<PlannedAction?>(null)
    val pendingRiskAction: StateFlow<PlannedAction?> = _pendingRiskAction.asStateFlow()

    private val _isTorchOn = MutableStateFlow(executor.isTorchOn())
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    private val _volumePercent = MutableStateFlow(executor.getVolumePercent())
    val volumePercent: StateFlow<Int> = _volumePercent.asStateFlow()

    private val _brightnessPercent = MutableStateFlow(0.8f)
    val brightnessPercent: StateFlow<Float> = _brightnessPercent.asStateFlow()

    private val _autoSpeak = MutableStateFlow(true)
    val autoSpeak: StateFlow<Boolean> = _autoSpeak.asStateFlow()

    private val _voiceLangTag = MutableStateFlow("ps-AF")
    val voiceLangTag: StateFlow<String> = _voiceLangTag.asStateFlow()

    private val _feedbackBanner = MutableStateFlow<String?>(null)
    val feedbackBanner: StateFlow<String?> = _feedbackBanner.asStateFlow()

    private val _selectedImageUri = MutableStateFlow<Uri?>(null)
    val selectedImageUri: StateFlow<Uri?> = _selectedImageUri.asStateFlow()

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _personalApiKey = MutableStateFlow(prefs.getString(KEY_PERSONAL_GEMINI, "").orEmpty())
    val personalApiKey: StateFlow<String> = _personalApiKey.asStateFlow()

    private val _showApiKeyDialog = MutableStateFlow(false)
    val showApiKeyDialog: StateFlow<Boolean> = _showApiKeyDialog.asStateFlow()

    private val _apiKeyIsTesting = MutableStateFlow(false)
    val apiKeyIsTesting: StateFlow<Boolean> = _apiKeyIsTesting.asStateFlow()

    private val _apiKeyStatusMessage = MutableStateFlow<String?>(null)
    val apiKeyStatusMessage: StateFlow<String?> = _apiKeyStatusMessage.asStateFlow()

    private val _apiKeyTestSucceeded = MutableStateFlow<Boolean?>(null)
    val apiKeyTestSucceeded: StateFlow<Boolean?> = _apiKeyTestSucceeded.asStateFlow()

    private val sessionContext = mutableListOf<String>()

    fun openApiKeyDialog() {
        _apiKeyStatusMessage.value = null
        _apiKeyTestSucceeded.value = null
        _showApiKeyDialog.value = true
    }

    fun dismissApiKeyDialog() {
        _showApiKeyDialog.value = false
    }

    fun saveAndTestApiKey(rawKey: String) {
        val clean = rawKey.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _apiKeyIsTesting.value = true
            _apiKeyStatusMessage.value = "د Google Gemini سرور سره اتصال ازمایل کېږي..."
            _apiKeyTestSucceeded.value = null
            val result = aiService.testPersonalApiKey(clean)
            _apiKeyIsTesting.value = false
            result.fold(
                onSuccess = { msg ->
                    prefs.edit().putString(KEY_PERSONAL_GEMINI, clean).commit()
                    _personalApiKey.value = clean
                    _apiKeyTestSucceeded.value = true
                    _apiKeyStatusMessage.value = msg
                    _commandUiState.value = CommandUiState.Idle
                    _chatUiState.value = ChatUiState.Idle
                    _feedbackBanner.value = "شخصي Gemini کیلي فعاله شوه ✓"
                },
                onFailure = { err ->
                    _apiKeyTestSucceeded.value = false
                    _apiKeyStatusMessage.value = "تېروتنه: ${err.localizedMessage ?: "کیلي غلطه ده یا انټرنټ نشته."}"
                }
            )
        }
    }

    fun clearPersonalApiKey() {
        prefs.edit().remove(KEY_PERSONAL_GEMINI).commit()
        _personalApiKey.value = ""
        _apiKeyStatusMessage.value = "کیلي لیرې شوه. اوس به Firebase AI کارول کېږي."
        _apiKeyTestSucceeded.value = null
    }

    fun updateCommandInput(text: String) {
        _commandInput.value = text
    }

    fun toggleAutoSpeak() {
        _autoSpeak.value = !_autoSpeak.value
        if (!_autoSpeak.value) voiceManager.stopSpeaking()
    }

    fun setVoiceLanguage(tag: String) {
        _voiceLangTag.value = tag
    }

    fun clearBanner() {
        _feedbackBanner.value = null
    }

    fun setSelectedImage(uri: Uri?) {
        _selectedImageUri.value = uri
    }

    fun startVoiceCommand() {
        voiceManager.stopSpeaking()
        voiceManager.startListening(languageTag = _voiceLangTag.value) { spoken ->
            _commandInput.value = spoken
            submitCommand(spoken)
        }
    }

    fun stopVoiceCommand() {
        voiceManager.stopListening()
    }

    fun submitCommand(rawCommand: String) {
        val command = rawCommand.trim()
        if (command.isEmpty()) return
        _commandInput.value = ""
        voiceManager.clearError()

        viewModelScope.launch {
            _commandUiState.value = CommandUiState.Planning
            try {
                // Check if user triggered a saved Trainer Rule
                val matchedRule = memories.value.firstOrNull { entry ->
                    entry.triggerPhrase.isNotBlank() &&
                        command.contains(entry.triggerPhrase, ignoreCase = true)
                }
                val enrichedCommand = if (matchedRule != null) {
                    "$command (Matched saved SK Trainer Rule '${matchedRule.title}': ${matchedRule.value})"
                } else {
                    command
                }

                val plan = aiService.planVoiceCommand(
                    command = enrichedCommand,
                    memories = memories.value,
                    recentContext = sessionContext.toList(),
                    personalApiKey = _personalApiKey.value,
                )

                sessionContext.add("User: $command | SK: ${plan.replyPs}")
                if (sessionContext.size > 10) sessionContext.removeAt(0)

                if (_autoSpeak.value) {
                    voiceManager.speak(plan.replyPs)
                }

                executePlanSequentially(command, plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Command planning timed out", e)
                _commandUiState.value = CommandUiState.Error(
                    "د SK AI ځواب وخت پوره شو. مهرباني وکړئ بیا هڅه وکړئ."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Command planning failed", e)
                _commandUiState.value = CommandUiState.Error(formatAiError(e))
            }
        }
    }

    private suspend fun executePlanSequentially(originalCommand: String, initialPlan: JarvisPlan) {
        val mutableActions = initialPlan.actions.toMutableList()
        _commandUiState.value = CommandUiState.Executing(initialPlan.copy(actions = mutableActions.toList()))

        for (index in mutableActions.indices) {
            val current = mutableActions[index]
            if (current.requiresConfirmation && current.status == StepStatus.NEEDS_CONFIRMATION) {
                _pendingRiskAction.value = current
                _commandUiState.value = CommandUiState.Executing(
                    initialPlan.copy(actions = mutableActions.toList())
                )
                return
            }

            mutableActions[index] = current.copy(status = StepStatus.RUNNING)
            _commandUiState.value = CommandUiState.Executing(
                initialPlan.copy(actions = mutableActions.toList())
            )
            delay(180L)

            val updated = executor.executeStep(
                action = current,
                onBrightnessRequest = { pct -> _brightnessPercent.value = pct.coerceIn(0.1f, 1.0f) },
                onSaveMemoryRequest = { title, value ->
                    repository.addMemory(MemoryCategory.PREFERENCE, title, value)
                }
            )
            mutableActions[index] = updated
            if (updated.type == ActionType.TOGGLE_FLASHLIGHT && updated.status == StepStatus.SUCCESS) {
                _isTorchOn.value = executor.isTorchOn()
            }
            if (updated.type == ActionType.SET_VOLUME && updated.status == StepStatus.SUCCESS) {
                _volumePercent.value = executor.getVolumePercent()
            }

            _commandUiState.value = CommandUiState.Executing(
                initialPlan.copy(actions = mutableActions.toList())
            )
        }

        val finalPlan = initialPlan.copy(actions = mutableActions.toList())
        _commandUiState.value = CommandUiState.Completed(finalPlan)

        val anySuccess = mutableActions.isEmpty() || mutableActions.any { it.status == StepStatus.SUCCESS }
        val summary = mutableActions.joinToString(" • ") { it.labelPs }.ifBlank { initialPlan.intentSummaryPs }
        repository.logCommand(
            commandText = originalCommand,
            replyText = finalPlan.replyPs,
            stepsSummary = summary,
            succeeded = anySuccess,
        )
    }

    fun confirmRiskyAction() {
        val action = _pendingRiskAction.value ?: return
        _pendingRiskAction.value = null
        val state = _commandUiState.value
        val plan = when (state) {
            is CommandUiState.Executing -> state.plan
            is CommandUiState.Completed -> state.plan
            else -> return
        }

        viewModelScope.launch {
            val updatedList = plan.actions.map { step ->
                if (step.id == action.id) {
                    val approved = step.copy(requiresConfirmation = false, status = StepStatus.RUNNING)
                    executor.executeStep(
                        action = approved,
                        onBrightnessRequest = { pct -> _brightnessPercent.value = pct.coerceIn(0.1f, 1.0f) },
                        onSaveMemoryRequest = { title, value ->
                            repository.addMemory(MemoryCategory.PREFERENCE, title, value)
                        }
                    )
                } else {
                    step
                }
            }
            val finalPlan = plan.copy(actions = updatedList)
            _commandUiState.value = CommandUiState.Completed(finalPlan)
            _feedbackBanner.value = "تائید شوی عمل بشپړ شو."
        }
    }

    fun dismissRiskyAction() {
        val action = _pendingRiskAction.value ?: return
        _pendingRiskAction.value = null
        val state = _commandUiState.value
        if (state is CommandUiState.Executing) {
            val updated = state.plan.actions.map {
                if (it.id == action.id) {
                    it.copy(
                        status = StepStatus.CANCELLED,
                        resultDetailPs = "د کارن لخوا لغوه شو."
                    )
                } else {
                    it
                }
            }
            _commandUiState.value = CommandUiState.Completed(state.plan.copy(actions = updated))
        }
    }

    fun sendChatMessage(rawText: String) {
        val imageUri = _selectedImageUri.value
        val text = rawText.trim()
        if (text.isEmpty() && imageUri == null) return

        val displayUserText = text.ifBlank { "دا انځور وڅېړئ" }
        _selectedImageUri.value = null

        viewModelScope.launch {
            try {
                val previousHistoryPairs = chatMessages.value.takeLast(14).map { msg ->
                    msg.role to msg.text
                }
                val previousHistory = previousHistoryPairs.map { (role, msgText) ->
                    content(role) { text(msgText) }
                }

                repository.addChatMessage(
                    role = "user",
                    text = displayUserText,
                    hasAttachment = imageUri != null,
                )

                _chatUiState.value = ChatUiState.Loading
                val bitmap = imageUri?.let { loadScaledBitmap(it) }

                val finalReply = aiService.streamChatReply(
                    userMessage = displayUserText,
                    history = previousHistory,
                    memories = memories.value,
                    imageBitmap = bitmap,
                    personalApiKey = _personalApiKey.value,
                    historyPairs = previousHistoryPairs,
                    onChunk = { accumulated ->
                        _chatUiState.value = ChatUiState.Streaming(accumulated)
                    }
                )

                if (finalReply.isNotBlank()) {
                    repository.addChatMessage(role = "model", text = finalReply)
                    _chatUiState.value = ChatUiState.Idle
                    if (_autoSpeak.value) {
                        voiceManager.speak(finalReply)
                    }
                } else {
                    _chatUiState.value = ChatUiState.Error("د AI لخوا خالي ځواب راغی.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat streaming timed out", e)
                _chatUiState.value = ChatUiState.Error("د AI ځواب وخت پوره شو. مهرباني وکړئ بیا هڅه وکړئ.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat streaming failed", e)
                _chatUiState.value = ChatUiState.Error(formatAiError(e))
            }
        }
    }

    private fun formatAiError(e: Exception): String {
        val raw = e.localizedMessage.orEmpty()
        return if (
            raw.contains("App Check", ignoreCase = true) ||
            raw.contains("403") ||
            raw.contains("401") ||
            raw.contains("authentication credential", ignoreCase = true)
        ) {
            "د Firebase امنیتي تائید ستونزه ($raw). لاندې «د Gemini کیلي تنظیم» باندې کلیک وکړئ ترڅو خپله وړیا کیلي واچوئ."
        } else {
            raw.ifBlank { "د AI سره اړیکه ونه شوه. مهرباني وکړئ بیا هڅه وکړئ." }
        }
    }

    private suspend fun loadScaledBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val resolver = getApplication<Application>().contentResolver
            resolver.openInputStream(uri)?.use { stream ->
                val raw = BitmapFactory.decodeStream(stream) ?: return@withContext null
                val maxSide = 1024
                val ratio = minOf(maxSide.toFloat() / raw.width, maxSide.toFloat() / raw.height, 1f)
                val scaled = if (ratio < 1f) {
                    Bitmap.createScaledBitmap(
                        raw,
                        (raw.width * ratio).toInt().coerceAtLeast(1),
                        (raw.height * ratio).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    raw
                }
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                val bytes = out.toByteArray()
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode attached image", e)
            null
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChat()
            _chatUiState.value = ChatUiState.Idle
        }
    }

    fun toggleFlashlight() {
        val result = executor.toggleFlashlight()
        result.fold(
            onSuccess = { isOn ->
                _isTorchOn.value = isOn
                _feedbackBanner.value = if (isOn) "فلش لایټ چالان شو" else "فلش لایټ مړ شو"
            },
            onFailure = { err ->
                _feedbackBanner.value = err.localizedMessage ?: "فلش لایټ شتون نلري"
            }
        )
    }

    fun setVolume(percent: Int) {
        _volumePercent.value = executor.setVolumePercent(percent)
    }

    fun setBrightness(fraction: Float) {
        _brightnessPercent.value = fraction.coerceIn(0.1f, 1.0f)
    }

    fun openQuickApp(key: String) {
        val (_, detail) = executor.openAppByKey(key)
        _feedbackBanner.value = detail
    }

    fun openSetting(key: String) {
        val ok = executor.openSettingsScreen(key)
        _feedbackBanner.value = if (ok) "تنظیمات خلاص شول" else "تنظیمات خلاص نه شول"
    }

    fun triggerRiskyDemoCheck(labelPs: String, reasonPs: String) {
        val action = PlannedAction(
            id = UUID.randomUUID().toString(),
            type = ActionType.RISKY_CONFIRMATION,
            labelPs = labelPs,
            requiresConfirmation = true,
            confirmationReasonPs = reasonPs,
            status = StepStatus.NEEDS_CONFIRMATION,
        )
        _pendingRiskAction.value = action
    }

    fun saveMemory(
        category: MemoryCategory,
        title: String,
        value: String,
        triggerPhrase: String = ""
    ) {
        if (title.isBlank() || value.isBlank()) return
        viewModelScope.launch {
            repository.addMemory(category, title, value, triggerPhrase)
            _feedbackBanner.value = "په سمارټ حافظه کې خوندي شو"
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            repository.deleteMemory(id)
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearLogs()
        }
    }

    fun speakText(text: String) {
        voiceManager.speak(text)
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }
}
