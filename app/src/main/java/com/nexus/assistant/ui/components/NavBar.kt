package com.nexus.assistant.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.assistant.ui.theme.NexusBg
import com.nexus.assistant.ui.theme.NexusBlue
import com.nexus.assistant.ui.theme.NexusGlow
import com.nexus.assistant.ui.theme.NexusPurple

@Composable
fun NexusNavBar(current: String, onSelect: (String) -> Unit) {
    val tabs = listOf(
        "home" to "ГЛАВНАЯ",
        "chat" to "ЧАТ",
        "commands" to "КОМАНДЫ",
        "memory" to "ПАМЯТЬ",
        "settings" to "НАСТРОЙКИ"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(NexusBg.copy(alpha = 0.9f))
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        for (tab in tabs) {
            val id = tab.first
            val selected = id == current
            val barWidth by animateDpAsState(if (selected) 28.dp else 0.dp, label = "tab")
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelect(id) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = tab.second,
                    color = if (selected) NexusGlow else Color.Gray,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp
                )
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .height(3.dp)
                        .width(barWidth)
                        .background(
                            Brush.horizontalGradient(listOf(NexusPurple, NexusBlue)),
                            RoundedCornerShape(2.dp)
                        )
                )
            }
        }
    }
}
