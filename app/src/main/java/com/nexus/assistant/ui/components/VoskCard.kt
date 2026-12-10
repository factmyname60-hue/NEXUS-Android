package com.nexus.assistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.assistant.service.WakePrefs
import com.nexus.assistant.ui.theme.NexusGlow
import com.nexus.assistant.ui.theme.NexusPurple
import com.nexus.assistant.ui.theme.NexusSurface
import com.nexus.assistant.voice.VoskModel
import kotlinx.coroutines.launch

@Composable
fun VoskCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var ready by remember { mutableStateOf(VoskModel.isReady(context)) }
    var downloading by remember { mutableStateOf(false) }
    var percent by remember { mutableStateOf(0) }
    var useVosk by remember { mutableStateOf(WakePrefs.useVosk(context)) }
    var message by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NexusSurface, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Офлайн-детектор «Нексус» (Vosk)", color = Color.White, fontSize = 15.sp)
        Text(
            "Слушает слово «Нексус» на самом телефоне: без интернета и без постоянной отправки звука в Google, нагрузка заметно меньше. Нужно один раз скачать модель (около 45 МБ, лучше по Wi-Fi). Команду после слова распознаёт Google.",
            color = Color.LightGray,
            fontSize = 12.sp
        )

        if (downloading) {
            LinearProgressIndicator(
                progress = { percent / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = NexusPurple
            )
            Text(
                "Загрузка: $percent%. Не уходите с этого экрана.",
                color = Color.LightGray,
                fontSize = 12.sp
            )
        } else if (ready) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Использовать офлайн-детектор",
                    color = Color.White,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = useVosk,
                    onCheckedChange = {
                        useVosk = it
                        WakePrefs.setUseVosk(context, it)
                    }
                )
            }
            OutlinedButton(onClick = {
                VoskModel.delete(context)
                ready = false
            }) {
                Text("УДАЛИТЬ МОДЕЛЬ", color = NexusGlow)
            }
        } else {
            Button(
                onClick = {
                    downloading = true
                    percent = 0
                    message = null
                    scope.launch {
                        val r = VoskModel.download(context) { p -> percent = p }
                        downloading = false
                        ready = VoskModel.isReady(context)
                        r.onSuccess {
                            message = "Готово. Выключите и снова включите фоновый режим."
                        }
                        r.onFailure { e ->
                            message = "Не удалось скачать: " + (e.message ?: "ошибка сети")
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NexusPurple)
            ) {
                Text("СКАЧАТЬ МОДЕЛЬ (45 МБ)")
            }
        }

        if (message != null) {
            Text(text = message ?: "", color = NexusGlow, fontSize = 12.sp)
        }
    }
}
