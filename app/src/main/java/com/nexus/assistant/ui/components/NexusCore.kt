package com.nexus.assistant.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.nexus.assistant.ui.theme.NexusBlue
import com.nexus.assistant.ui.theme.NexusGlow
import com.nexus.assistant.ui.theme.NexusPurple

enum class AssistantStatus { ONLINE, OFFLINE, LISTENING, THINKING, SPEAKING }

@Composable
fun NexusCore(status: AssistantStatus, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "core")
    val pulseMs = when (status) {
        AssistantStatus.LISTENING -> 900
        AssistantStatus.THINKING -> 600
        AssistantStatus.SPEAKING -> 700
        else -> 2200
    }
    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(pulseMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing)
        ),
        label = "rotation"
    )
    val dim = if (status == AssistantStatus.OFFLINE) 0.35f else 1f

    Canvas(modifier = modifier.size(260.dp)) {
        val c = center
        val r = size.minDimension / 2f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NexusGlow.copy(alpha = 0.45f * dim), Color.Transparent),
                center = c,
                radius = r
            ),
            radius = r * pulse,
            center = c
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = dim),
                    NexusGlow.copy(alpha = dim),
                    NexusPurple.copy(alpha = dim),
                    NexusBlue.copy(alpha = 0.6f * dim)
                ),
                center = c,
                radius = r * 0.5f * pulse
            ),
            radius = r * 0.5f * pulse,
            center = c
        )
        rotate(degrees = rotation, pivot = c) {
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(NexusBlue, NexusPurple, Color.Transparent, NexusBlue),
                    center = c
                ),
                startAngle = 0f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(c.x - r * 0.72f, c.y - r * 0.72f),
                size = Size(r * 1.44f, r * 1.44f),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        drawCircle(
            color = NexusGlow.copy(alpha = 0.5f * dim),
            radius = r * 0.85f,
            center = c,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}
