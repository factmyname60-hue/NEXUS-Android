package com.nexus.assistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.assistant.ui.theme.NexusGlow
import com.nexus.assistant.ui.theme.NexusSurface

val QuickCommands: List<Pair<String, String>> = listOf(
    "Время" to "который час",
    "Дата" to "какое сегодня число",
    "Заряд" to "сколько заряда",
    "Фонарик" to "включи фонарик",
    "Таймер 5 мин" to "поставь таймер на 5 минут",
    "Что умеешь" to "что ты умеешь"
)

@Composable
fun NexusChip(label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(NexusSurface.copy(alpha = 0.8f))
            .border(1.dp, NexusGlow.copy(alpha = 0.35f), shape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(label, color = Color.White, fontSize = 12.sp)
    }
}
