package com.nexus.assistant.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.assistant.service.WakeService
import com.nexus.assistant.ui.theme.NexusGlow
import com.nexus.assistant.ui.theme.NexusSurface

private fun hasPerm(context: Context, p: String): Boolean =
    context.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

private fun startWake(context: Context): String? {
    if (!hasPerm(context, Manifest.permission.RECORD_AUDIO)) {
        return "Нужно разрешение на микрофон"
    }
    if (!Settings.canDrawOverlays(context)) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:" + context.packageName)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return "Разрешите «Поверх других окон» для NEXUS, вернитесь и включите снова"
    }
    context.startForegroundService(Intent(context, WakeService::class.java))
    return null
}

@Composable
fun WakeCard() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(WakeService.isRunning) }
    var message by remember { mutableStateOf<String?>(null) }

    val perms = if (Build.VERSION.SDK_INT >= 33) {
        arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
    } else {
        arrayOf(Manifest.permission.RECORD_AUDIO)
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (perms.all { result[it] == true }) {
            message = startWake(context)
            enabled = message == null
        } else {
            message = "Без этих разрешений фоновый режим не работает"
            enabled = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NexusSurface, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Фоновый режим «Эй, Нексус»", color = Color.White, fontSize = 15.sp)
            Switch(
                checked = enabled,
                onCheckedChange = { want ->
                    if (want) {
                        if (perms.all { hasPerm(context, it) }) {
                            message = startWake(context)
                            enabled = message == null
                        } else {
                            launcher.launch(perms)
                        }
                    } else {
                        context.stopService(Intent(context, WakeService::class.java))
                        enabled = false
                        message = null
                    }
                }
            )
        }
        Text(
            "Микрофон слушает, пока приложение закрыто. В уведомлении видно, что микрофон включён, и есть кнопка «Остановить». Сейчас понимает команды: открой приложение, время, дата.",
            color = Color.LightGray,
            fontSize = 12.sp
        )
        Text(
            "Xiaomi: разрешите автозапуск, батарея «Без ограничений» и «Всплывающие окна в фоне» в настройках приложения NEXUS.",
            color = Color.Gray,
            fontSize = 11.sp
        )
        if (message != null) {
            Text(text = message ?: "", color = NexusGlow, fontSize = 12.sp)
        }
    }
}
