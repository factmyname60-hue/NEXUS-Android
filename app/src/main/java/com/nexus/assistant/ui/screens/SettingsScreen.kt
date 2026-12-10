package com.nexus.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.assistant.ai.ModelState
import com.nexus.assistant.settings.NexusSettings
import com.nexus.assistant.ui.components.WakeCard
import com.nexus.assistant.ui.components.VoskCard
import com.nexus.assistant.ui.components.VoicePicker
import com.nexus.assistant.ui.theme.NexusBg
import com.nexus.assistant.ui.theme.NexusGlow
import com.nexus.assistant.ui.theme.NexusPurple
import com.nexus.assistant.ui.theme.NexusSurface

@Composable
fun SettingsScreen(
    settings: NexusSettings,
    modelState: ModelState,
    downloadPercent: Int,
    onDownload: () -> Unit,
    onDeleteModel: () -> Unit,
    onSave: (NexusSettings) -> Unit,
    onBack: () -> Unit
) {
    var assistantName by remember(settings) { mutableStateOf(settings.assistantName) }
    var userName by remember(settings) { mutableStateOf(settings.userName) }
    var wakePhrase by remember(settings) { mutableStateOf(settings.wakePhrase) }
    var style by remember(settings) { mutableStateOf(settings.style) }
    var rate by remember(settings) { mutableStateOf(settings.speechRate) }
    var mic by remember(settings) { mutableStateOf(settings.micEnabled) }
    var speakReplies by remember(settings) { mutableStateOf(settings.speakReplies) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text("← НАЗАД", color = NexusGlow) }
        Text("НАСТРОЙКИ", color = Color.White, fontSize = 22.sp)
        WakeCard()
        VoskCard()
        VoicePicker()

        Text("Модель ИИ", color = NexusGlow)
        when (modelState) {
            ModelState.READY -> {
                Text(
                    "Qwen2.5 0.5B загружена. Работает на телефоне, без интернета.",
                    color = Color.LightGray,
                    fontSize = 13.sp
                )
                OutlinedButton(onClick = onDeleteModel) {
                    Text("УДАЛИТЬ МОДЕЛЬ", color = NexusGlow)
                }
            }
            ModelState.DOWNLOADING -> {
                LinearProgressIndicator(
                    progress = { downloadPercent / 100f },
                    modifier = Modifier.fillMaxWidth(),
                    color = NexusPurple
                )
                Text(
                    "Загрузка: $downloadPercent%. Не закрывайте приложение и не гасите экран.",
                    color = Color.LightGray,
                    fontSize = 13.sp
                )
            }
            ModelState.NOT_DOWNLOADED -> {
                Text(
                    "Нужно один раз скачать модель (около 550 МБ), лучше по Wi-Fi.",
                    color = Color.LightGray,
                    fontSize = 13.sp
                )
                Button(
                    onClick = onDownload,
                    colors = ButtonDefaults.buttonColors(containerColor = NexusPurple)
                ) {
                    Text("СКАЧАТЬ МОДЕЛЬ")
                }
            }
        }

        Text("Личность", color = NexusGlow)
        OutlinedTextField(
            value = assistantName,
            onValueChange = { assistantName = it },
            label = { Text("Имя ассистента") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = userName,
            onValueChange = { userName = it },
            label = { Text("Ваше имя") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text("Стиль общения", color = Color.LightGray)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Дружелюбный", "Деловой", "Краткий").forEach { option ->
                Button(
                    onClick = { style = option },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (style == option) NexusPurple else NexusSurface
                    )
                ) {
                    Text(option, fontSize = 12.sp)
                }
            }
        }

        Text("Голос", color = NexusGlow)
        OutlinedTextField(
            value = wakePhrase,
            onValueChange = { wakePhrase = it },
            label = { Text("Фраза активации") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            "Фраза сохраняется, но пока не используется: фоновое прослушивание — отдельный этап.",
            color = Color.Gray,
            fontSize = 11.sp
        )
        Text("Скорость речи: x" + "%.1f".format(rate), color = Color.LightGray)
        Slider(
            value = rate,
            onValueChange = { rate = it },
            valueRange = 0.5f..2f
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Озвучивать ответы", color = Color.White)
            Switch(checked = speakReplies, onCheckedChange = { speakReplies = it })
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Микрофон разрешён", color = Color.White)
            Switch(checked = mic, onCheckedChange = { mic = it })
        }

        Button(
            onClick = {
                onSave(
                    NexusSettings(
                        assistantName = assistantName.trim().ifEmpty { "NEXUS" },
                        userName = userName.trim(),
                        wakePhrase = wakePhrase.trim().ifEmpty { "NEXUS" },
                        style = style,
                        speechRate = rate,
                        micEnabled = mic,
                        backendUrl = settings.backendUrl,
                        speakReplies = speakReplies
                    )
                )
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = NexusPurple)
        ) {
            Text("СОХРАНИТЬ")
        }
    }
}
