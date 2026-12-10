package com.nexus.assistant.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nexus.assistant.ui.theme.NexusBg
import com.nexus.assistant.ui.theme.NexusBlue
import com.nexus.assistant.ui.theme.NexusPurple
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private data class Star(
    val x: Float,
    val y: Float,
    val r: Float,
    val speed: Float,
    val tw: Float,
    val phase: Float
)

@Composable
fun StarField(modifier: Modifier = Modifier, animate: Boolean = true) {
    val stars = remember {
        val rnd = Random(42)
        List(70) {
            Star(
                x = rnd.nextFloat(),
                y = rnd.nextFloat(),
                r = 0.5f + rnd.nextFloat() * 1.2f,
                speed = 0.002f + rnd.nextFloat() * 0.006f,
                tw = 0.6f + rnd.nextFloat() * 1.6f,
                phase = rnd.nextFloat() * 6.28f
            )
        }
    }
    val time = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(animate) {
        val base = withFrameNanos { it }
        while (animate) {
            delay(100)
            withFrameNanos { now ->
                time.floatValue = ((now - base) / 1_000_000_000.0).toFloat()
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = time.floatValue
        drawRect(brush = Brush.verticalGradient(listOf(NexusBg, Color(0xFF0E1230))))

        val purpleCenter = Offset(size.width * 0.85f, size.height * 0.12f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NexusPurple.copy(alpha = 0.22f), Color.Transparent),
                center = purpleCenter,
                radius = size.width * 0.8f
            ),
            radius = size.width * 0.8f,
            center = purpleCenter
        )
        val blueCenter = Offset(size.width * 0.1f, size.height * 0.85f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NexusBlue.copy(alpha = 0.18f), Color.Transparent),
                center = blueCenter,
                radius = size.width * 0.9f
            ),
            radius = size.width * 0.9f,
            center = blueCenter
        )

        for (s in stars) {
            val y = (s.y + t * s.speed) % 1f
            val a = 0.25f + 0.55f * abs(sin(t * s.tw + s.phase))
            drawCircle(
                color = Color.White.copy(alpha = a),
                radius = s.r.dp.toPx(),
                center = Offset(s.x * size.width, y * size.height)
            )
        }
    }
}
