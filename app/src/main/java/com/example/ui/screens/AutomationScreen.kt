package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NetworkCell
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automation.SupportedApps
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

private data class SettingShortcut(
    val key: String,
    val labelPs: String,
    val icon: ImageVector,
    val accent: Color,
)

private val settingsShortcuts = listOf(
    SettingShortcut("wifi", "وای فای", Icons.Filled.Wifi, SkCyan),
    SettingShortcut("bluetooth", "بلوټوت", Icons.Filled.Bluetooth, SkCyanBright),
    SettingShortcut("mobile_data", "موبایل ډیټا", Icons.Filled.NetworkCell, StatusSuccess),
    SettingShortcut("hotspot", "هاټسپاټ", Icons.Filled.WifiTethering, SkGold),
    SettingShortcut("display", "رڼا/سکرین", Icons.Filled.BrightnessHigh, SkGold),
    SettingShortcut("dnd", "چپ حالت", Icons.Filled.DoNotDisturbOn, StatusDanger),
    SettingShortcut("location", "ځای/GPS", Icons.Filled.LocationOn, StatusSuccess),
    SettingShortcut("battery", "بیټرۍ", Icons.Filled.BatteryChargingFull, SkCyan),
)

@Composable
fun AutomationScreen(
    viewModel: SkAiViewModel,
    modifier: Modifier = Modifier,
) {
    val isTorchOn by viewModel.isTorchOn.collectAsStateWithLifecycle()
    val volumePercent by viewModel.volumePercent.collectAsStateWithLifecycle()
    val brightnessPercent by viewModel.brightnessPercent.collectAsStateWithLifecycle()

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
                titlePs = "د موبایل اتومات",
                subtitlePs = "سیسټم کنټرول، اپلیکیشنونه او خوندیتوب",
                statusLabel = "فعال",
                isActive = isTorchOn,
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Live Device Controls Card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    SkLogoBadge(size = 32.dp, borderWidth = 1.4.dp, glowing = false)
                                    Text(
                                        text = "د وسیلې ژوندي کنټرولونه",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                    )
                                }
                                SkMicroStamp()
                            }

                            // Flashlight Row
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isTorchOn) SkGold.copy(alpha = 0.14f) else ObsidianVoid.copy(alpha = 0.7f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isTorchOn) SkGold.copy(alpha = 0.6f) else ObsidianBorder
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isTorchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                                            contentDescription = "Flashlight status",
                                            tint = if (isTorchOn) SkGold else TextSecondary,
                                        )
                                        Column {
                                            Text(
                                                text = "فلش لایټ",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                            )
                                            Text(
                                                text = if (isTorchOn) "چالان دی" else "مړ دی",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isTorchOn) SkGold else TextMuted,
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = isTorchOn,
                                        onCheckedChange = { viewModel.toggleFlashlight() },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = ObsidianVoid,
                                            checkedTrackColor = SkGold,
                                        ),
                                        modifier = Modifier.testTag("flashlight_switch"),
                                    )
                                }
                            }

                            // Volume Slider
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = null,
                                            tint = SkCyan,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "د رسنیو غږ",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                        )
                                    }
                                    Text(
                                        text = "$volumePercent%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SkCyanBright,
                                    )
                                }
                                Slider(
                                    value = volumePercent.toFloat(),
                                    onValueChange = { viewModel.setVolume(it.toInt()) },
                                    valueRange = 0f..100f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = SkCyan,
                                        activeTrackColor = SkCyan,
                                        inactiveTrackColor = ObsidianBorder,
                                    ),
                                    modifier = Modifier.testTag("volume_slider"),
                                )
                            }

                            // Screen Brightness Slider
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.BrightnessHigh,
                                            contentDescription = null,
                                            tint = SkGold,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "د سکرین رڼا",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                        )
                                    }
                                    Text(
                                        text = "${(brightnessPercent * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SkGold,
                                    )
                                }
                                Slider(
                                    value = brightnessPercent,
                                    onValueChange = { viewModel.setBrightness(it) },
                                    valueRange = 0.1f..1f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = SkGold,
                                        activeTrackColor = SkGold,
                                        inactiveTrackColor = ObsidianBorder,
                                    ),
                                    modifier = Modifier.testTag("brightness_slider"),
                                )
                            }
                        }
                    }
                }

                // System Settings Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "د سیسټم تنظیمات",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        settingsShortcuts.chunked(4).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowItems.forEach { shortcut ->
                                    Surface(
                                        onClick = { viewModel.openSetting(shortcut.key) },
                                        shape = RoundedCornerShape(16.dp),
                                        color = ObsidianCard,
                                        border = BorderStroke(1.dp, ObsidianBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("setting_${shortcut.key}"),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .padding(vertical = 12.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(shortcut.accent.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = shortcut.icon,
                                                    contentDescription = shortcut.labelPs,
                                                    tint = shortcut.accent,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            Text(
                                                text = shortcut.labelPs,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextPrimary,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // App Launcher Automation Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "د اپلیکیشنونو اتومات خلاصول",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            SkMicroStamp()
                        }

                        // Built-in Phone Tools row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                Triple("camera", "کیمره", Icons.Filled.CameraAlt),
                                Triple("calculator", "حساب", Icons.Filled.Calculate),
                                Triple("clock", "ساعت/الارم", Icons.Filled.Alarm),
                            ).forEach { (key, label, icon) ->
                                Surface(
                                    onClick = { viewModel.openQuickApp(key) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = ObsidianCardElevated,
                                    border = BorderStroke(1.dp, SkCyan.copy(alpha = 0.3f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("app_quick_$key"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            icon,
                                            contentDescription = label,
                                            tint = SkCyanBright,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.size(6.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        SupportedApps.all.chunked(3).forEach { rowApps ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowApps.forEach { app ->
                                    Surface(
                                        onClick = { viewModel.openQuickApp(app.key) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = ObsidianCard,
                                        border = BorderStroke(1.dp, ObsidianBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("app_launch_${app.key}"),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = app.labelPs,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = app.labelEn,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMuted,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                                repeat(3 - rowApps.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // SK Security Shield Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, SkGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    SkLogoBadge(size = 38.dp, borderWidth = 1.5.dp, glowing = false)
                                    Icon(
                                        Icons.Filled.Shield,
                                        contentDescription = null,
                                        tint = SkGold,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .align(Alignment.BottomEnd),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "د SK خوندیتوب سپر",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SkGold,
                                    )
                                    Text(
                                        text = "د فایلونو ړنګول، ری سیټ، ریسټارټ او پیسو لېږلو مخکې تل تائید غواړي.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    viewModel.triggerRiskyDemoCheck(
                                        labelPs = "د موبایل بیا پیلول (Restart)",
                                        reasonPs = "دا یو حساس سیسټمي عمل دی. د SK امنیتي سپر ستاسو څخه ښکاره اجازه غواړي."
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SkGold.copy(alpha = 0.16f),
                                    contentColor = SkGold,
                                ),
                                border = BorderStroke(1.dp, SkGold.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("test_security_shield_button"),
                            ) {
                                Text("د SK امنیتي تائید ازموینه")
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}
