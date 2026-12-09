package com.nexus.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.assistant.settings.NexusSettings
import com.nexus.assistant.ui.components.AssistantStatus
import com.nexus.assistant.ui.components.NexusCore
import com.nexus.assistant.ui.theme.NexusBg
import com.nexus.assistant.ui.theme.NexusBlue
import com.nexus.assistant.ui.theme.NexusGlow
import com.nexus.assistant.ui.theme.NexusPurple

@Composable
fun HomeScreen(
    settings: NexusSettings,
    status: AssistantStatus,
    onToggle: () -> Unit,
    onChat: () -> Unit,
    onSettings: () -> Unit
) {
    val greeting = if (settings.userName.isBlank()) "Привет" else "Привет, ${settings.userName}"
    val listening = status == AssistantStatus.LISTENING

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NexusBg, Color(0xFF0E1230))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        TextButton(onClick = onSettings, modifier = Modifier.align(Alignment.TopEnd)) {
            Text("НАСТРОЙКИ", color = NexusGlow)
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = settings.assistantName.uppercase(),
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 6.sp
                )
                Text(text = greeting, color = Color.LightGray, fontSize = 14.sp)
            }

            NexusCore(status = status)

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = status.name,
                    color = NexusGlow,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 4.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(
                                if (settings.micEnabled) NexusBlue else Color.Gray,
                                CircleShape
                            )
                    )
                    Text(
                        text = if (settings.micEnabled) {
                            "  Микрофон разрешён, сейчас не используется"
                        } else {
                            "  Микрофон отключён в настройках"
                        },
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )
                }
                if (listening) {
                    Text(
                        text = "Демо-режим: голос появится на этапе 5",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Button(
                    onClick = onToggle,
                    enabled = settings.micEnabled,
                    colors = ButtonDefaults.buttonColors(containerColor = NexusPurple)
                ) {
                    Text(if (listening) "СТОП" else "АКТИВИРОВАТЬ")
                }
                OutlinedButton(
                    onClick = onChat,
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    Text("ТЕКСТОВЫЙ ЧАТ", color = NexusGlow)
                }
            }
        }
    }
}
