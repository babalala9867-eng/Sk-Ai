package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.ChatMessageEntity
import com.example.ui.ChatUiState
import com.example.ui.SkAiViewModel
import com.example.ui.components.SkLogoBadge
import com.example.ui.components.SkMicroStamp
import com.example.ui.components.SkTopHeader
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SkCyan
import com.example.ui.theme.SkCyanBright
import com.example.ui.theme.SkCyanContainer
import com.example.ui.theme.SkGold
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val productivityStarters = listOf(
    "مسلکي ایمیل ولیکه" to "ما ته د رخصتۍ غوښتنې لپاره یو لنډ او مسلکي ایمیل په پښتو او انګلیسي ولیکه.",
    "ژباړه وکړه" to "لاندې جمله انګلیسي ته وژباړه: ستاسو د مرستې څخه ډیره مننه، موږ به سبا په لیدنه کې خبرې وکړو.",
    "د سفر پلان" to "د درې ورځو لپاره یو منظم او ارزانه د سفر پلان جوړ کړه.",
    "د مطالعې مهالویش" to "د ورځې د دوو ساعتونو لپاره د انګلیسي او پروګرامینګ د زده کړې مهالویش جوړ کړه.",
    "ریاضي حل کړه" to "دا ریاضي مسله ګام په ګام حل کړه: 3x + 12 = 39",
    "د کوډ مرسته" to "په Kotlin کې یو ساده Compose بټن کوډ ولیکه.",
)

@Composable
fun ChatScreen(
    viewModel: SkAiViewModel,
    modifier: Modifier = Modifier,
) {
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatState by viewModel.chatUiState.collectAsStateWithLifecycle()
    val selectedImageUri by viewModel.selectedImageUri.collectAsStateWithLifecycle()
    val personalApiKey by viewModel.personalApiKey.collectAsStateWithLifecycle()
    var draft by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        viewModel.setSelectedImage(uri)
    }

    LaunchedEffect(messages.size, chatState) {
        val totalItems = messages.size + if (chatState !is ChatUiState.Idle) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem((totalItems - 1).coerceAtLeast(0))
        }
    }

    val sendAction = {
        if (draft.isNotBlank() || selectedImageUri != null) {
            viewModel.sendChatMessage(draft)
            draft = ""
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A1426), ObsidianVoid)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
        ) {
            SkTopHeader(
                titlePs = "د SK AI خبرې",
                subtitlePs = if (personalApiKey.isNotBlank()) {
                    "شخصي Gemini کیلي فعاله • انځور او کوډ"
                } else {
                    "پښتو ژباړه، کوډ، ایمیل او انځور تحلیل"
                },
                statusLabel = "Gemini",
                isActive = chatState is ChatUiState.Streaming || chatState is ChatUiState.Loading,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = viewModel::openApiKeyDialog,
                            modifier = Modifier.testTag("chat_api_key_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = "Configure Gemini API key",
                                tint = if (personalApiKey.isNotBlank()) SkGold else SkCyanBright,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        if (messages.isNotEmpty()) {
                            IconButton(
                                onClick = viewModel::clearChatHistory,
                                modifier = Modifier.testTag("clear_chat_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = "Clear chat history",
                                    tint = TextSecondary,
                                )
                            }
                        }
                    }
                }
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (messages.isEmpty() && chatState is ChatUiState.Idle) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp, bottom = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SkLogoBadge(size = 84.dp, borderWidth = 2.dp)
                            Text(
                                text = "څنګه مرسته کولی شم؟",
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "پښتو پوښتنه ولیکئ یا انځور ولېږئ ترڅو SK AI سمدستي ځواب درکړي.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            productivityStarters.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    pair.forEach { (title, prompt) ->
                                        Surface(
                                            onClick = { viewModel.sendChatMessage(prompt) },
                                            shape = RoundedCornerShape(16.dp),
                                            color = ObsidianCard,
                                            border = BorderStroke(1.dp, ObsidianBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("starter_$title"),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = title,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = SkCyanBright,
                                                    )
                                                    SkMicroStamp()
                                                }
                                                Text(
                                                    text = prompt,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextSecondary,
                                                    maxLines = 2,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        ChatBubble(
                            message = msg,
                            onSpeak = { viewModel.speakText(msg.text) },
                        )
                    }
                }

                when (val state = chatState) {
                    ChatUiState.Idle -> Unit
                    ChatUiState.Loading -> {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 4.dp),
                            ) {
                                SkLogoBadge(size = 34.dp, borderWidth = 1.4.dp, glowing = false)
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = ObsidianCard,
                                    border = BorderStroke(1.dp, SkCyan.copy(alpha = 0.4f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            color = SkCyan,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "SK AI فکر کوي...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SkCyanBright,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    is ChatUiState.Streaming -> {
                        item {
                            ChatBubble(
                                message = ChatMessageEntity(
                                    id = -1,
                                    role = "model",
                                    text = state.partialText,
                                ),
                                onSpeak = {},
                                isStreaming = true,
                            )
                        }
                    }
                    is ChatUiState.Error -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = StatusDanger.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, StatusDanger.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                    )
                                    Button(
                                        onClick = viewModel::openApiKeyDialog,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SkGold,
                                            contentColor = ObsidianVoid,
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("chat_error_open_key_button"),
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
            }

            // Attachment preview + Input composer
            Surface(
                color = ObsidianCard.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, ObsidianBorder),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    if (selectedImageUri != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                        ) {
                            AsyncImage(
                                model = selectedImageUri,
                                contentDescription = "Selected image attachment",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                            Text(
                                text = "انځور ضمیمه شو (د SK AI تحلیل لپاره)",
                                style = MaterialTheme.typography.bodySmall,
                                color = SkCyanBright,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { viewModel.setSelectedImage(null) }) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Remove image",
                                    tint = TextSecondary,
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SkGold.copy(alpha = 0.14f))
                                .testTag("attach_image_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Image,
                                contentDescription = "Attach photo for AI vision",
                                tint = SkGold,
                            )
                        }
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = {
                                Text(
                                    "SK AI ته پیغام ولیکئ...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted,
                                )
                            },
                            maxLines = 3,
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
                            keyboardActions = KeyboardActions(onSend = { sendAction() }),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_input_field"),
                        )
                        IconButton(
                            onClick = sendAction,
                            enabled = (draft.isNotBlank() || selectedImageUri != null) &&
                                chatState !is ChatUiState.Loading,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (draft.isNotBlank() || selectedImageUri != null) SkCyan else ObsidianCardElevated
                                )
                                .testTag("chat_send_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send message",
                                tint = if (draft.isNotBlank() || selectedImageUri != null) ObsidianVoid else TextMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessageEntity,
    onSpeak: () -> Unit,
    isStreaming: Boolean = false,
) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!isUser) {
            SkLogoBadge(
                size = 34.dp,
                borderWidth = 1.4.dp,
                glowing = isStreaming,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.size(8.dp))
        }
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp,
            ),
            color = if (isUser) SkCyanContainer else ObsidianCard,
            border = BorderStroke(
                1.dp,
                if (isUser) SkCyan.copy(alpha = 0.45f)
                else if (isStreaming) SkGold.copy(alpha = 0.55f)
                else ObsidianBorder,
            ),
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (message.hasAttachment) {
                    Text(
                        text = "📎 انځور ضمیمه شوی",
                        style = MaterialTheme.typography.labelMedium,
                        color = SkGold,
                    )
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                )
                if (!isUser && !isStreaming) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SkMicroStamp()
                        IconButton(
                            onClick = onSpeak,
                            modifier = Modifier.testTag("speak_message_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Read reply aloud",
                                tint = SkGold,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(2.dp))
}
