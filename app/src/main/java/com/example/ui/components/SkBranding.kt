package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ai.PlannedAction
import com.example.ui.theme.DisplayHudFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SkCyan
import com.example.ui.theme.SkCyanBright
import com.example.ui.theme.SkGold
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

/**
 * Reusable circular SK Logo Emblem backed by our generated holographic SK artwork.
 * Placed across headers, avatars, cards, dialogs, and empty states per brand requirement.
 */
@Composable
fun SkLogoBadge(
    size: Dp = 40.dp,
    borderWidth: Dp = 1.5.dp,
    glowing: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_sk_emblem_1798111668630)
    } else {
        null
    }
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (glowing) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        ambientColor = SkCyan.copy(alpha = 0.5f),
                        spotColor = SkGold.copy(alpha = 0.35f),
                    )
                } else {
                    Modifier
                }
            )
            .clip(CircleShape)
            .background(ObsidianVoid)
            .border(
                width = borderWidth,
                brush = Brush.sweepGradient(listOf(SkCyan, SkGold, SkCyanBright, SkCyan)),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = R.drawable.img_sk_emblem_1798111668630,
            contentDescription = "SK AI Logo",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape),
        )
    }
}

/**
 * Minimal crisp inline SK monogram pill stamped on automation cards and responses.
 */
@Composable
fun SkMicroStamp(modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(8.dp))
                .background(ObsidianVoid.copy(alpha = 0.8f))
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(SkCyan.copy(alpha = 0.6f), SkGold.copy(alpha = 0.6f))
                    ),
                    shape = RoundedCornerShape(8.dp),
                )
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = "SK",
                fontFamily = DisplayHudFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = SkCyan,
                letterSpacing = 0.8.sp,
            )
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(SkGold)
            )
        }
    }
}

/**
 * Standardized top app bar for every screen, carrying the SK Logo Badge and status pill.
 */
@Composable
fun SkTopHeader(
    titlePs: String,
    subtitlePs: String,
    statusLabel: String,
    isActive: Boolean = false,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            SkLogoBadge(size = 44.dp, borderWidth = 1.8.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = titlePs,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    SkMicroStamp()
                }
                Text(
                    text = subtitlePs,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        if (trailing != null) {
            trailing()
        } else {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isActive) SkCyan.copy(alpha = 0.16f) else ObsidianCard,
                border = BorderStroke(
                    1.dp,
                    if (isActive) SkCyan.copy(alpha = 0.7f) else ObsidianBorder
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isActive) SkCyan else StatusSuccess)
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isActive) SkCyanBright else TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Animated futuristic SK Arc Reactor Core Orb for the Voice Command Hub.
 */
@Composable
fun SkArcCoreOrb(
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    rmsDb: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "sk_arc_core")
    val slowRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    isListening -> 2600
                    isThinking -> 1800
                    isSpeaking -> 3000
                    else -> 12000
                },
                easing = LinearEasing,
            ),
        ),
        label = "outer_rot",
    )
    val counterRotation by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isThinking || isListening) 3200 else 16000,
                easing = LinearEasing,
            ),
        ),
        label = "inner_rot",
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    isListening -> 550
                    isThinking -> 700
                    isSpeaking -> 650
                    else -> 2200
                },
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "core_pulse",
    )

    val audioBoost = if (isListening) (rmsDb / 12f).coerceIn(0f, 1f) * 0.14f else 0f
    val primaryArcColor = when {
        isListening -> SkCyanBright
        isThinking -> SkGold
        isSpeaking -> StatusSuccess
        else -> SkCyan
    }
    val secondaryArcColor = when {
        isThinking -> SkCyan
        else -> SkGold
    }

    Box(
        modifier = modifier
            .size(216.dp)
            .clip(CircleShape)
            .testTag("sk_voice_core_orb")
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension / 2f

            // Ambient radial energy field
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryArcColor.copy(alpha = if (isListening || isThinking) 0.28f else 0.14f),
                        secondaryArcColor.copy(alpha = 0.06f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = maxRadius * (0.95f + audioBoost),
                ),
                radius = maxRadius,
                center = center,
            )

            // Outer segmented HUD ring
            val outerR = maxRadius * 0.90f * pulse.coerceAtMost(1.04f)
            val outerTopLeft = Offset(center.x - outerR, center.y - outerR)
            val outerSize = Size(outerR * 2f, outerR * 2f)
            for (i in 0 until 6) {
                drawArc(
                    color = primaryArcColor.copy(alpha = if (i % 2 == 0) 0.85f else 0.3f),
                    startAngle = slowRotation + i * 60f,
                    sweepAngle = if (i % 2 == 0) 34f else 18f,
                    useCenter = false,
                    topLeft = outerTopLeft,
                    size = outerSize,
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            // Middle counter-rotating gold/cyan ring
            val midR = maxRadius * 0.77f
            val midTopLeft = Offset(center.x - midR, center.y - midR)
            val midSize = Size(midR * 2f, midR * 2f)
            for (i in 0 until 4) {
                drawArc(
                    color = secondaryArcColor.copy(alpha = 0.78f),
                    startAngle = counterRotation + i * 90f,
                    sweepAngle = 48f,
                    useCenter = false,
                    topLeft = midTopLeft,
                    size = midSize,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            // Fine hairline ring
            drawCircle(
                color = primaryArcColor.copy(alpha = 0.25f),
                radius = maxRadius * 0.67f,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        SkLogoBadge(
            size = (128.dp * (0.96f + audioBoost)).coerceIn(120.dp, 142.dp),
            borderWidth = 2.5.dp,
            glowing = true,
        )
    }
}

/**
 * Confirmation modal featuring SK Shield emblem before executing any risky action.
 */
@Composable
fun RiskyActionConfirmationDialog(
    action: PlannedAction,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = TextSecondary,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Box(contentAlignment = Alignment.Center) {
                SkLogoBadge(size = 56.dp, borderWidth = 2.dp)
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = "SK Security Shield",
                    tint = StatusDanger,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(ObsidianVoid)
                        .padding(2.dp),
                )
            }
        },
        title = {
            Text(
                text = "د SK AI امنیتي تائید",
                style = MaterialTheme.typography.titleLarge,
                color = SkGold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = action.labelPs,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = action.confirmationReasonPs.ifBlank {
                        "دا یو حساس عمل دی. آیا تاسو ډاډه یاست چې دوام ورکړئ؟"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "د SK خوندیتوب سیسټم ستاسو له اجازې پرته هیڅ حساس بدلون نه کوي.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StatusDanger,
                    contentColor = Color.White,
                ),
                modifier = Modifier.testTag("confirm_risky_action_button"),
            ) {
                Text("هو، تائید یې کوم")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.testTag("cancel_risky_action_button"),
            ) {
                Text("لغوه کول", color = TextSecondary)
            }
        },
    )
}
