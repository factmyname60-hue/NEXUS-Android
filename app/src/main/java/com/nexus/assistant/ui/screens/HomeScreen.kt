package com.nexus.assistant.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.assistant.settings.NexusSettings
import com.nexus.assistant.ui.components.AssistantStatus
import com.nexus.assistant.ui.components.NexusChip
import com.nexus.assistant.ui.components.NexusCore
import com.nexus.assistant.ui.components.QuickCommands
import com.nexus.assistant.ui.theme.NexusBlue
import com.nexus.assistant.ui.theme.NexusGlow
import com.nexus.assistant.ui.theme.NexusPurple
import com.nexus.assistant.ui.theme.NexusSurface

@Composable
fun HomeScreen(
    settings: NexusSettings,
    status: AssistantStatus,
    notice: String?,
    lastReply: String?,
    onToggle: () -> Unit,
    onQuick: (String) -> Unit
) {
    val listening = status == AssistantStatus.LISTENING
    val speaking = status == AssistantStatus.SPEAKING
    val active = listening || speaking
    val shown = if (settings.micEnabled || status != AssistantStatus.ONLINE) {
        status
    } else {
        AssistantStatus.OFFLINE
    }
    val greeting = if (settings.userName.isBlank()) "Привет" else "Привет, ${settings.userName}"
    val micText = when {
        listening -> "МИКРОФОН ВКЛЮЧЁН — идёт прослушивание"
        settings.micEnabled -> "Микрофон выключен"
        else -> "Микрофон отключён в настройках"
    }
    val micColor = when {
        listening -> Color(0xFFFF4D4D)
        settings.micEnabled -> NexusBlue
        else -> Color.Gray
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = settings.assistantName.uppercase(),
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 6.sp
            )
            Text(text = greeting, color = Color.LightGray, fontSize = 13.sp)
        }

        NexusCore(status = shown, modifier = Modifier.size(220.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            StatusPill(shown.name, micColor)
            Text(
                text = micText,
                color = Color.LightGray,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
            if (notice != null) {
                Text(
                    text = notice,
                    color = Color(0xFFFFB4B4),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (lastReply != null) {
                ReplyCard(lastReply)
            }
        }

        MicButton(active = active, enabled = settings.micEnabled, onClick = onToggle)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (chip in QuickCommands) {
                NexusChip(chip.first) { onQuick(chip.second) }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, dot: Color) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(NexusSurface.copy(alpha = 0.8f))
            .border(1.dp, NexusGlow.copy(alpha = 0.3f), shape)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dot)
        )
        Text(
            text = "  $text",
            color = NexusGlow,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 3.sp
        )
    }
}

@Composable
private fun ReplyCard(text: String) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .padding(top = 10.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(NexusSurface.copy(alpha = 0.7f))
            .border(1.dp, NexusGlow.copy(alpha = 0.2f), shape)
            .padding(12.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 13.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MicButton(active: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val usable = enabled || active
    val fill = if (usable) {
        Brush.linearGradient(listOf(NexusPurple, NexusBlue))
    } else {
        Brush.linearGradient(listOf(Color.DarkGray, Color.Gray))
    }
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(104.dp)) {
        if (active) PulseRing()
        Box(
            modifier = Modifier
                .size(78.dp)
                .clip(CircleShape)
                .background(fill)
                .clickable(enabled = usable) { onClick() },
            contentAlignment = Alignment.Center
        ) {
            MicIcon(stop = active)
        }
    }
}

@Composable
private fun PulseRing() {
    val transition = rememberInfiniteTransition(label = "ring")
    val s by transition.animateFloat(
        initialValue = 0.75f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scale"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val alpha = (1f - (s - 0.75f) * 4f).coerceIn(0f, 1f) * 0.5f
        drawCircle(
            color = NexusGlow.copy(alpha = alpha),
            radius = size.minDimension / 2f * s,
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

@Composable
private fun MicIcon(stop: Boolean) {
    Canvas(modifier = Modifier.size(34.dp)) {
        val w = size.width
        val h = size.height
        if (stop) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.18f, h * 0.18f),
                size = Size(w * 0.64f, h * 0.64f),
                cornerRadius = CornerRadius(w * 0.12f)
            )
        } else {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.34f, 0f),
                size = Size(w * 0.32f, h * 0.58f),
                cornerRadius = CornerRadius(w * 0.16f)
            )
            drawArc(
                color = Color.White,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.18f, h * 0.18f),
                size = Size(w * 0.64f, h * 0.55f),
                style = Stroke(width = w * 0.07f, cap = StrokeCap.Round)
            )
            drawLine(
                color = Color.White,
                start = Offset(w * 0.5f, h * 0.73f),
                end = Offset(w * 0.5f, h * 0.92f),
                strokeWidth = w * 0.07f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(w * 0.32f, h * 0.95f),
                end = Offset(w * 0.68f, h * 0.95f),
                strokeWidth = w * 0.07f,
                cap = StrokeCap.Round
            )
        }
    }
}
