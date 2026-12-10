package com.nexus.assistant.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.assistant.domain.ChatMessage
import com.nexus.assistant.settings.NexusSettings
import com.nexus.assistant.ui.AssistantViewModel
import com.nexus.assistant.ui.components.AssistantStatus
import com.nexus.assistant.ui.components.NexusChip
import com.nexus.assistant.ui.components.QuickCommands
import com.nexus.assistant.ui.theme.NexusBlue
import com.nexus.assistant.ui.theme.NexusGlow
import com.nexus.assistant.ui.theme.NexusPurple
import com.nexus.assistant.ui.theme.NexusSurface

@Composable
fun ChatScreen(vm: AssistantViewModel, settings: NexusSettings) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val thinking = vm.status == AssistantStatus.THINKING

    LaunchedEffect(vm.messages.size, thinking) {
        val count = vm.messages.size + if (thinking) 1 else 0
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "ЧАТ",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp
            )
            if (vm.status == AssistantStatus.SPEAKING) {
                TextButton(onClick = { vm.stopSpeaking() }) {
                    Text("СТОП ГОЛОС", color = NexusGlow)
                }
            } else {
                TextButton(onClick = { vm.clearHistory() }) {
                    Text("ОЧИСТИТЬ", color = NexusGlow)
                }
            }
        }

        if (vm.messages.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Напишите вопрос или команду",
                    color = Color.LightGray,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.size(12.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (chip in QuickCommands) {
                        NexusChip(chip.first) { vm.send(chip.second, settings) }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(vm.messages) { m ->
                    MessageBubble(m) { vm.speak(m.text, settings.speechRate) }
                }
                if (thinking) {
                    item { TypingDots() }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Сообщение…") },
                shape = RoundedCornerShape(24.dp),
                maxLines = 3
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(NexusPurple, NexusBlue)))
                    .clickable {
                        if (input.isNotBlank()) {
                            vm.send(input, settings)
                            input = ""
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                SendIcon()
            }
        }
    }
}

@Composable
private fun MessageBubble(m: ChatMessage, onRepeat: () -> Unit) {
    val user = m.fromUser
    val shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (user) 18.dp else 4.dp,
        bottomEnd = if (user) 4.dp else 18.dp
    )
    val fill: Brush = when {
        m.isError -> Brush.linearGradient(listOf(Color(0xFF5A1F2B), Color(0xFF3D1520)))
        user -> Brush.linearGradient(listOf(NexusPurple, NexusBlue))
        else -> Brush.linearGradient(listOf(NexusSurface, Color(0xFF111634)))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = if (user) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!user) {
            MiniOrb()
            Spacer(modifier = Modifier.width(8.dp))
        }
        Column(
            modifier = Modifier
                .widthIn(max = 290.dp)
                .clip(shape)
                .background(fill)
                .border(1.dp, NexusGlow.copy(alpha = if (user) 0f else 0.25f), shape)
                .padding(12.dp)
        ) {
            Text(text = m.text, color = Color.White, fontSize = 15.sp)
            if (!user && !m.isError) {
                Text(
                    text = "Повторить вслух",
                    color = NexusGlow,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .clickable { onRepeat() }
                )
            }
        }
    }
}

@Composable
private fun MiniOrb() {
    Canvas(modifier = Modifier.size(24.dp)) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, NexusGlow, NexusPurple, NexusBlue),
                center = center,
                radius = size.minDimension / 2f
            ),
            radius = size.minDimension / 2f
        )
    }
}

@Composable
private fun TypingDots() {
    val transition = rememberInfiniteTransition(label = "dots")
    Row(
        modifier = Modifier.padding(start = 44.dp, top = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (i in 0 until 3) {
            val a by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = StartOffset(i * 150)
                ),
                label = "dot$i"
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(NexusGlow.copy(alpha = a))
            )
        }
    }
}

@Composable
private fun SendIcon() {
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.1f, h * 0.1f)
            lineTo(w * 0.92f, h * 0.5f)
            lineTo(w * 0.1f, h * 0.9f)
            lineTo(w * 0.28f, h * 0.5f)
            close()
        }
        drawPath(path, Color.White)
    }
}
