package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.JarvisPlan
import com.example.data.ai.PlannedAction
import com.example.data.ai.StepStatus
import com.example.ui.CommandUiState
import com.example.ui.SkAiViewModel
import com.example.ui.components.SkArcCoreOrb
import com.example.ui.components.SkLogoBadge
import com.example.ui.components.SkMicroStamp
import com.example.ui.components.SkTopHeader
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SkCyan
import com.example.ui.theme.SkCyanBright
import com.example.ui.theme.SkGold
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class QuickPromptItem(
    val labelPs: String,
    val prompt: String,
    val icon: ImageVector,
    val accent: Color,
)

private val quickCommands = listOf(
    QuickPromptItem(
        "یوټیوب + غږ ۷۰٪",
        "یوټیوب خلاص کړه، د پشتو نوې سندرې ولټوه او غږ ۷۰ فیصده ته لوړ کړه",
        Icons.Filled.PlayArrow,
        SkCyan,
    ),
    QuickPromptItem(
        "فلش لایټ چالان",
        "د موبایل فلش لایټ چالان کړه",
        Icons.Filled.FlashlightOn,
        SkGold,
    ),
    QuickPromptItem(
        "واټساپ پیغام",
        "واټساپ خلاص کړه او د سلام او خیریت لنډ پیغام چمتو کړه",
        Icons.AutoMirrored.Filled.Chat,
        StatusSuccess,
    ),
    QuickPromptItem(
        "مسلکي ایمیل",
        "د کاري ناستې لپاره یو لنډ مسلکي ایمیل په جیمیل کې چمتو کړه",
        Icons.Outlined.Mail,
        SkCyanBright,
    ),
    QuickPromptItem(
        "وای فای تنظیمات",
        "د وای فای تنظیمات خلاص کړه",
        Icons.Filled.Settings,
        SkGold,
    ),
    QuickPromptItem(
        "ګوګل لټون",
        "په ګوګل کې د افغانستان ننني خبرونه ولټوه",
        Icons.Outlined.Search,
        SkCyan,
    ),
)

@Composable
fun HubScreen(
    viewModel: SkAiViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val uiState by viewModel.commandUiState.collectAsStateWithLifecycle()
    val input by viewModel.commandInput.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceManager.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceManager.isSpeaking.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.voiceManager.partialTranscript.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceManager.voiceError.collectAsStateWithLifecycle()
    val rmsDb by viewModel.voiceManager.rmsDb.collectAsStateWithLifecycle()
    val autoSpeak by viewModel.autoSpeak.collectAsStateWithLifecycle()
    val voiceLang by viewModel.voiceLangTag.collectAsStateWithLifecycle()
    val personalApiKey by viewModel.personalApiKey.collectAsStateWithLifecycle()
    val memoryCount = viewModel.memories.collectAsStateWithLifecycle().value.size

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceCommand()
        }
    }

    val handleOrbTap: () -> Unit = {
        if (isListening) {
            viewModel.stopVoiceCommand()
        } else {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                viewModel.startVoiceCommand()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val isThinking = uiState is CommandUiState.Planning || uiState is CommandUiState.Executing

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A1426),
                        ObsidianVoid,
                        Color(0xFF070C17),
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
        ) {
            val isActiveStatus = isListening || isThinking || isSpeaking
            val headerStatus = when {
                isListening -> "اورېدل..."
                isThinking -> "اجرا کېږي"
                isSpeaking -> "خبرې کوي"
                else -> "چمتو"
            }
            SkTopHeader(
                titlePs = "SK AI مرستیال",
                subtitlePs = if (personalApiKey.isNotBlank()) {
                    "شخصي Gemini کیلي فعاله • $memoryCount قواعد"
                } else {
                    "پښتو غږیز مرستیال • $memoryCount قواعد"
                },
                statusLabel = headerStatus,
                isActive = isActiveStatus,
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(
                            onClick = viewModel::openApiKeyDialog,
                            modifier = Modifier.testTag("hub_api_key_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = "Configure Gemini API key",
                                tint = if (personalApiKey.isNotBlank()) SkGold else SkCyanBright,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isActiveStatus) SkCyan.copy(alpha = 0.16f) else ObsidianCard,
                            border = BorderStroke(
                                1.dp,
                                if (isActiveStatus) SkCyan.copy(alpha = 0.7f) else ObsidianBorder
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isActiveStatus) SkCyan else StatusSuccess)
                                )
                                Text(
                                    text = headerStatus,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isActiveStatus) SkCyanBright else TextSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                },
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Voice Settings Micro Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(
                                onClick = {
                                    viewModel.setVoiceLanguage(if (voiceLang == "ps-AF") "en-US" else "ps-AF")
                                },
                                label = {
                                    Text(
                                        text = if (voiceLang == "ps-AF") "ژبه: پښتو" else "Language: EN",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = ObsidianCard,
                                    labelColor = SkCyanBright,
                                ),
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.testTag("language_toggle_chip"),
                            )
                            AssistChip(
                                onClick = viewModel::toggleAutoSpeak,
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (autoSpeak) Icons.AutoMirrored.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                        contentDescription = "Auto speak toggle",
                                        tint = if (autoSpeak) SkGold else TextMuted,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (autoSpeak) "غږیز ځواب فعال" else "غږ بند",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = ObsidianCard,
                                    labelColor = if (autoSpeak) TextPrimary else TextSecondary,
                                ),
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.testTag("auto_speak_toggle_chip"),
                            )
                        }
                    }
                }

                // Animated SK Arc Reactor Orb
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        SkArcCoreOrb(
                            isListening = isListening,
                            isThinking = isThinking,
                            isSpeaking = isSpeaking,
                            rmsDb = rmsDb,
                            onClick = handleOrbTap,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = when {
                                isListening -> partialTranscript.ifBlank { "ستاسو امر اورم... خبرې وکړئ" }
                                uiState is CommandUiState.Planning -> "SK AI ستاسو امر تحلیلوي..."
                                uiState is CommandUiState.Executing -> "ګام په ګام اتومات اجرا کېږي..."
                                else -> "د غږیز امر لپاره پر SK لوګو کلیک وکړئ"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = when {
                                isListening -> SkCyanBright
                                isThinking -> SkGold
                                else -> TextSecondary
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                // Voice Error Banner
                item {
                    AnimatedVisibility(
                        visible = voiceError != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        voiceError?.let { err ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = StatusDanger.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, StatusDanger.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = StatusDanger,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { viewModel.voiceManager.clearError() }) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Dismiss error",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Active Plan / Response Card
                item {
                    when (val state = uiState) {
                        CommandUiState.Idle -> {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = ObsidianCard,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    SkLogoBadge(size = 38.dp, borderWidth = 1.4.dp, glowing = false)
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = "سلام، زه ستاسو SK AI یم",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = SkCyanBright,
                                            )
                                            SkMicroStamp()
                                        }
                                        Text(
                                            text = "ما ته ووایئ: «یوټیوب خلاص کړه او غږ ۷۰٪ کړه»، «فلش لایټ چالان کړه»، یا «یو ایمیل چمتو کړه».",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                            }
                        }

                        CommandUiState.Planning -> {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = ObsidianCard,
                                border = BorderStroke(1.dp, SkGold.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    CircularProgressIndicator(
                                        color = SkGold,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(26.dp),
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "د SK AI پلان جوړېږي...",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SkGold,
                                        )
                                        Text(
                                            text = "ستاسو امر په څو اتومات ګامونو وېشل کېږي.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                            }
                        }

                        is CommandUiState.Executing -> {
                            JarvisExecutionCard(
                                plan = state.plan,
                                onSpeakReply = { viewModel.speakText(state.plan.replyPs) },
                            )
                        }

                        is CommandUiState.Completed -> {
                            JarvisExecutionCard(
                                plan = state.plan,
                                onSpeakReply = { viewModel.speakText(state.plan.replyPs) },
                            )
                        }

                        is CommandUiState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = StatusDanger.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, StatusDanger.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        SkLogoBadge(size = 34.dp, borderWidth = 1.2.dp, glowing = false)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "تېروتنه",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = StatusDanger,
                                            )
                                            Text(
                                                text = state.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextPrimary,
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = viewModel::openApiKeyDialog,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SkGold,
                                            contentColor = ObsidianVoid,
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("error_open_key_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Key,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "د Gemini کیلي تنظیم",
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Command Suggestions
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "چټک امرونه",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            SkMicroStamp()
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            quickCommands.forEach { item ->
                                Surface(
                                    onClick = { viewModel.submitCommand(item.prompt) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = ObsidianCardElevated,
                                    border = BorderStroke(1.dp, item.accent.copy(alpha = 0.35f)),
                                    modifier = Modifier.testTag("quick_cmd_${item.labelPs}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.labelPs,
                                            tint = item.accent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = item.labelPs,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(6.dp)) }
            }

            // Bottom Command Input Bar
            Surface(
                color = ObsidianCard.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, ObsidianBorder),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = handleOrbTap,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isListening) StatusDanger else SkCyan.copy(alpha = 0.16f))
                            .testTag("hub_mic_button"),
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Filled.MicOff else Icons.Filled.Mic,
                            contentDescription = "Voice command microphone",
                            tint = if (isListening) Color.White else SkCyanBright,
                        )
                    }
                    OutlinedTextField(
                        value = input,
                        onValueChange = viewModel::updateCommandInput,
                        placeholder = {
                            Text(
                                "پښتو یا انګلیسي امر ولیکئ...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SkCyan,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedContainerColor = ObsidianVoid,
                            unfocusedContainerColor = ObsidianVoid,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = { viewModel.submitCommand(input) }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_command_input"),
                    )
                    IconButton(
                        onClick = { viewModel.submitCommand(input) },
                        enabled = input.isNotBlank() && !isThinking,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (input.isNotBlank()) SkCyan else ObsidianCardElevated
                            )
                            .testTag("hub_send_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send command",
                            tint = if (input.isNotBlank()) ObsidianVoid else TextMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JarvisExecutionCard(
    plan: JarvisPlan,
    onSpeakReply: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ObsidianCard,
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(listOf(SkCyan.copy(alpha = 0.55f), SkGold.copy(alpha = 0.45f)))
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    SkLogoBadge(size = 34.dp, borderWidth = 1.5.dp, glowing = false)
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = plan.intentSummaryPs,
                                style = MaterialTheme.typography.titleSmall,
                                color = SkCyanBright,
                            )
                            SkMicroStamp()
                        }
                    }
                }
                IconButton(
                    onClick = onSpeakReply,
                    modifier = Modifier.testTag("replay_reply_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Replay SK AI reply",
                        tint = SkGold,
                    )
                }
            }

            Text(
                text = plan.replyPs,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary,
            )

            if (plan.actions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    plan.actions.forEach { step ->
                        ActionStepRow(step)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionStepRow(step: PlannedAction) {
    val (color, icon) = when (step.status) {
        StepStatus.SUCCESS -> StatusSuccess to Icons.Filled.CheckCircle
        StepStatus.FAILED -> StatusDanger to Icons.Filled.ErrorOutline
        StepStatus.NEEDS_CONFIRMATION -> SkGold to Icons.Filled.Shield
        StepStatus.CANCELLED -> TextMuted to Icons.Filled.Close
        StepStatus.RUNNING -> SkCyan to Icons.Filled.PlayArrow
        StepStatus.PENDING -> TextMuted to Icons.Filled.PlayArrow
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianVoid.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (step.status == StepStatus.RUNNING) {
                CircularProgressIndicator(
                    color = SkCyan,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = step.status.name,
                    tint = color,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = step.labelPs,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                )
                if (step.resultDetailPs.isNotBlank()) {
                    Text(
                        text = step.resultDetailPs,
                        style = MaterialTheme.typography.bodySmall,
                        color = color,
                    )
                }
            }
        }
    }
}
