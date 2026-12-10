package com.nexus.assistant.ui.components

import android.speech.tts.Voice
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.assistant.ui.theme.NexusGlow
import com.nexus.assistant.ui.theme.NexusPurple
import com.nexus.assistant.ui.theme.NexusSurface
import com.nexus.assistant.voice.TtsManager
import com.nexus.assistant.voice.VoicePrefs
import kotlinx.coroutines.delay

private const val SAMPLE = "Привет! Я Нексус. Так звучит мой голос."

@Composable
fun VoicePicker() {
    val context = LocalContext.current
    val tts = remember { TtsManager(context) { } }
    DisposableEffect(Unit) {
        onDispose { tts.shutdown() }
    }
    var voices by remember { mutableStateOf<List<Voice>>(emptyList()) }
    var selected by remember { mutableStateOf(VoicePrefs.voiceName(context)) }
    var pitch by remember { mutableStateOf(VoicePrefs.pitch(context)) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        var tries = 0
        while (tries < 25) {
            val list = tts.russianVoices()
            if (list.isNotEmpty()) {
                voices = list
                break
            }
            delay(300)
            tries++
        }
        loaded = true
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NexusSurface, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Голос ассистента", color = Color.White, fontSize = 15.sp)
        Text(
            "Нажмите на голос, чтобы выбрать и услышать его. Для лучшего звучания установите «Службы речи Google» и скачайте русский голос высокого качества (Настройки → Язык и ввод → Синтез речи).",
            color = Color.LightGray,
            fontSize = 12.sp
        )

        voices.forEachIndexed { i, v ->
            val label = "Голос ${i + 1}" +
                (if (v.isNetworkConnectionRequired) " · онлайн" else " · офлайн") +
                (if (v.quality >= Voice.QUALITY_HIGH) " · высокое качество" else "")
            Button(
                onClick = {
                    selected = v.name
                    VoicePrefs.setVoice(context, v.name)
                    tts.speakWith(SAMPLE, 1.0f, v.name, pitch)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selected == v.name) NexusPurple else Color(0xFF232A55)
                )
            ) {
                Text(label, fontSize = 12.sp)
            }
        }

        if (voices.isEmpty() && loaded) {
            Text(
                "Русские голоса не найдены. Будет использован голос по умолчанию.",
                color = NexusGlow,
                fontSize = 12.sp
            )
        }

        Text("Высота голоса: " + "%.1f".format(pitch), color = Color.LightGray, fontSize = 12.sp)
        Slider(
            value = pitch,
            onValueChange = { pitch = it },
            onValueChangeFinished = { VoicePrefs.setPitch(context, pitch) },
            valueRange = 0.7f..1.3f
        )

        OutlinedButton(
            onClick = { tts.speakWith(SAMPLE, 1.0f, selected, pitch) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("ПРОВЕРИТЬ ГОЛОС", color = NexusGlow)
        }
        OutlinedButton(
            onClick = {
                selected = ""
                VoicePrefs.setVoice(context, "")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("ГОЛОС ПО УМОЛЧАНИЮ", color = NexusGlow)
        }
    }
}
