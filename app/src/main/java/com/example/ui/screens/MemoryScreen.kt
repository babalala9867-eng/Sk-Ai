package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.CommandLogEntry
import com.example.data.local.MemoryCategory
import com.example.data.local.MemoryEntry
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
import com.example.ui.theme.SkGold
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class TrainerPreset(
    val category: MemoryCategory,
    val title: String,
    val trigger: String,
    val value: String,
)

private val trainerPresets = listOf(
    TrainerPreset(
        MemoryCategory.TRAINER_RULE,
        "ماښام حالت",
        "ماښام",
        "د موبایل غږ 35 فیصدو ته ټیټ کړه او د سکرین رڼا 30 فیصدو ته راوله.",
    ),
    TrainerPreset(
        MemoryCategory.FAVORITE_MEDIA,
        "خوښې سندرې",
        "زما سندرې",
        "په یوټیوب کې د پښتو کلاسیک او غزل سندرې ولټوه او غږ 70 فیصدو ته لوړ کړه.",
    ),
    TrainerPreset(
        MemoryCategory.PREFERENCE,
        "لنډ پښتو ځوابونه",
        "",
        "تل په لنډه، روښانه او طبیعي پښتو ژبه ځواب ورکړه.",
    ),
    TrainerPreset(
        MemoryCategory.ROUTINE,
        "د سهار پیل",
        "سهار پخیر",
        "الارم بند حالت کې سهارني خبرونه په ګوګل کې ولټوه او ښه ورځ وه وايه.",
    ),
)

@Composable
fun MemoryScreen(
    viewModel: SkAiViewModel,
    modifier: Modifier = Modifier,
) {
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val logs by viewModel.commandLogs.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF0A1426), ObsidianVoid))
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
        ) {
            SkTopHeader(
                titlePs = "سمارټ حافظه او ټرینر",
                subtitlePs = "SK AI ستاسو عادتونه او قواعد زده کوي",
                statusLabel = "${memories.size} قواعد",
                isActive = memories.isNotEmpty(),
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // SK Trainer Hero Card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = ObsidianCard,
                        border = BorderStroke(
                            1.dp,
                            Brush.horizontalGradient(
                                listOf(SkGold.copy(alpha = 0.55f), SkCyan.copy(alpha = 0.5f))
                            )
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SkLogoBadge(size = 54.dp, borderWidth = 2.dp)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "SK AI ټرینر سټوډیو",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SkGold,
                                    )
                                    SkMicroStamp()
                                }
                                Text(
                                    text = "هر غوره توب یا قاعده چې دلته خوندي کړئ، SK AI یې په اتومات ډول په ټولو ځوابونو او امرونو کې په یاد ساتي.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                }

                // One-tap Trainer Presets
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "د ټرینر چمتو قالبونه (یو کلیک اضافه کړئ)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            trainerPresets.forEach { preset ->
                                Surface(
                                    onClick = {
                                        viewModel.saveMemory(
                                            category = preset.category,
                                            title = preset.title,
                                            value = preset.value,
                                            triggerPhrase = preset.trigger,
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = ObsidianCardElevated,
                                    border = BorderStroke(1.dp, SkCyan.copy(alpha = 0.35f)),
                                    modifier = Modifier.testTag("preset_${preset.title}"),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .widthIn(max = 190.dp)
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "+ ${preset.title}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = SkCyanBright,
                                        )
                                        Text(
                                            text = preset.value,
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

                // Saved Memories
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "خوندي شوي قواعد او حافظه",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        SkMicroStamp()
                    }
                }

                if (memories.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    Icons.Filled.Psychology,
                                    contentDescription = null,
                                    tint = SkCyan,
                                    modifier = Modifier.size(28.dp),
                                )
                                Text(
                                    text = "تر اوسه هیڅ قاعده نه ده خوندي شوې. د پورته قالبونو څخه یو غوره کړئ یا د (+) تڼۍ کیکاږئ.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                } else {
                    items(memories, key = { it.id }) { entry ->
                        MemoryCard(
                            entry = entry,
                            onDelete = { viewModel.deleteMemory(entry.id) },
                        )
                    }
                }

                // Command History Logs
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "وروستي اجرا شوي امرونه",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        if (logs.isNotEmpty()) {
                            IconButton(
                                onClick = viewModel::clearLogs,
                                modifier = Modifier.testTag("clear_logs_button"),
                            ) {
                                Icon(
                                    Icons.Filled.DeleteSweep,
                                    contentDescription = "Clear command logs",
                                    tint = TextSecondary,
                                )
                            }
                        }
                    }
                }

                if (logs.isEmpty()) {
                    item {
                        Text(
                            text = "کله چې په مرکز کې غږیز یا لیکلی امر اجرا کړئ، دلته به ثبت شي.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                } else {
                    items(logs, key = { "log_${it.id}" }) { log ->
                        CommandLogRow(log)
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = SkCyan,
            contentColor = ObsidianVoid,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(20.dp)
                .testTag("add_memory_fab"),
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add SK Trainer memory rule")
        }
    }

    if (showAddDialog) {
        AddMemoryDialog(
            onDismiss = { showAddDialog = false },
            onSave = { category, title, value, trigger ->
                viewModel.saveMemory(category, title, value, trigger)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun MemoryCard(
    entry: MemoryEntry,
    onDelete: () -> Unit,
) {
    val categoryLabel = MemoryCategory.entries.firstOrNull { it.name == entry.category }?.labelPs
        ?: "حافظه"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SkLogoBadge(size = 32.dp, borderWidth = 1.2.dp, glowing = false)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SkGold.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = SkGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                if (entry.triggerPhrase.isNotBlank()) {
                    Text(
                        text = "ټریګر کلمه: «${entry.triggerPhrase}»",
                        style = MaterialTheme.typography.labelMedium,
                        color = SkCyanBright,
                    )
                }
                Text(
                    text = entry.value,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_memory_${entry.id}"),
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Delete memory",
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun CommandLogRow(log: CommandLogEntry) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (log.succeeded) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = if (log.succeeded) StatusSuccess else StatusDanger,
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.commandText,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    maxLines = 1,
                )
                Text(
                    text = log.stepsSummary.ifBlank { log.replyText },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                )
            }
            SkMicroStamp()
        }
    }
}

@Composable
private fun AddMemoryDialog(
    onDismiss: () -> Unit,
    onSave: (MemoryCategory, String, String, String) -> Unit,
) {
    var category by remember { mutableStateOf(MemoryCategory.TRAINER_RULE) }
    var title by remember { mutableStateOf("") }
    var trigger by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        shape = RoundedCornerShape(24.dp),
        icon = { SkLogoBadge(size = 44.dp, borderWidth = 1.6.dp) },
        title = {
            Text(
                text = "نوې SK قاعده یا حافظه",
                style = MaterialTheme.typography.titleLarge,
                color = SkCyanBright,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MemoryCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.labelPs, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SkCyan.copy(alpha = 0.22f),
                                selectedLabelColor = SkCyanBright,
                            ),
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("سرلیک") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SkCyan,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_title_input"),
                )
                OutlinedTextField(
                    value = trigger,
                    onValueChange = { trigger = it },
                    label = { Text("ټریګر کلمه (اختیاري)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SkGold,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_trigger_input"),
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("څه باید SK AI په یاد وساتي یا وکړي؟") },
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SkCyan,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_value_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(category, title, value, trigger) },
                enabled = title.isNotBlank() && value.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SkCyan,
                    contentColor = ObsidianVoid,
                ),
                modifier = Modifier.testTag("save_memory_button"),
            ) {
                Text("خوندي کول")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, ObsidianBorder),
            ) {
                Text("لغوه", color = TextSecondary)
            }
        },
    )
}
