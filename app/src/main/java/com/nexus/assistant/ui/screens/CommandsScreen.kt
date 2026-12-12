package com.nexus.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.assistant.domain.CommandCatalog
import com.nexus.assistant.domain.ExtraCatalog
import com.nexus.assistant.domain.PackCatalog
import com.nexus.assistant.domain.ChatCatalog
import com.nexus.assistant.domain.GadgetCatalog
import com.nexus.assistant.domain.CommandItem
import com.nexus.assistant.ui.theme.NexusGlow
import com.nexus.assistant.ui.theme.NexusSurface

@Composable
fun CommandsScreen(onRun: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    val groups = (CommandCatalog + ExtraCatalog + PackCatalog + ChatCatalog + GadgetCatalog)
        .map { g ->
            g.title to g.items.filter {
                q.isEmpty() || it.title.lowercase().contains(q) || it.example.lowercase().contains(q)
            }
        }
        .filter { it.second.isNotEmpty() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "КОМАНДЫ",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        Text(
            text = "Нажмите на фразу, и она выполнится. В фоне скажите «Нексус», сделайте паузу и произнесите команду.",
            color = Color.Gray,
            fontSize = 12.sp
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            placeholder = { Text("Поиск по командам…") },
            singleLine = true
        )
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            for (group in groups) {
                item {
                    Text(
                        text = group.first,
                        color = NexusGlow,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(group.second) { entry ->
                    CommandRow(entry, onRun)
                }
            }
        }
    }
}

@Composable
private fun CommandRow(entry: CommandItem, onRun: (String) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(NexusSurface.copy(alpha = 0.85f))
            .border(1.dp, NexusGlow.copy(alpha = 0.2f), shape)
            .clickable { onRun(entry.example) }
            .padding(12.dp)
    ) {
        Text(text = entry.title, color = Color.White, fontSize = 14.sp)
        Text(
            text = "«" + entry.example + "»",
            color = NexusGlow,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}
