package com.nexus.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.assistant.memory.MemoryStore
import com.nexus.assistant.safety.SafetyManager
import com.nexus.assistant.ui.theme.NexusGlow
import com.nexus.assistant.ui.theme.NexusPurple
import com.nexus.assistant.ui.theme.NexusSurface

@Composable
fun MemoryScreen() {
    val context = LocalContext.current
    val store = remember { MemoryStore(context) }
    var items by remember { mutableStateOf(store.all()) }
    var editing by remember { mutableStateOf(-1) }
    var editText by remember { mutableStateOf("") }
    var newText by remember { mutableStateOf("") }
    var info by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "ПАМЯТЬ",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        Text(
            text = "Записи, которые вы просили запомнить («Нексус, запомни что …»). Пароли и номера карт не сохраняются.",
            color = Color.Gray,
            fontSize = 12.sp
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newText,
                onValueChange = { newText = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Новая запись…") },
                singleLine = true
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    val t = SafetyManager.sanitizeFree(newText, 200)
                    if (t.isNotEmpty()) {
                        if (SafetyManager.isSensitive(t)) {
                            info = "Такое (пароли, номера карт и документов) я не сохраняю."
                        } else {
                            store.add(t)
                            newText = ""
                            items = store.all()
                            info = null
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NexusPurple)
            ) {
                Text("ДОБАВИТЬ", fontSize = 12.sp)
            }
        }

        if (info != null) {
            Text(text = info ?: "", color = NexusGlow, fontSize = 12.sp)
        }

        if (items.isEmpty()) {
            Text(
                text = "Пока пусто. Скажите: «Нексус, запомни что ключи в синей сумке».",
                color = Color.LightGray,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(items) { i, text ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NexusSurface.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        if (editing == i) {
                            OutlinedTextField(
                                value = editText,
                                onValueChange = { editText = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row {
                                TextButton(onClick = {
                                    val t = SafetyManager.sanitizeFree(editText, 200)
                                    if (t.isNotEmpty() && !SafetyManager.isSensitive(t)) {
                                        store.update(i, t)
                                        editing = -1
                                        items = store.all()
                                        info = null
                                    } else {
                                        info = "Пустую запись или пароль/номер сохранить нельзя."
                                    }
                                }) { Text("СОХРАНИТЬ", color = NexusGlow) }
                                TextButton(onClick = { editing = -1 }) {
                                    Text("ОТМЕНА", color = Color.Gray)
                                }
                            }
                        } else {
                            Text(text = text, color = Color.White, fontSize = 15.sp)
                            Row {
                                TextButton(onClick = {
                                    editing = i
                                    editText = text
                                }) { Text("ИЗМЕНИТЬ", color = NexusGlow, fontSize = 12.sp) }
                                TextButton(onClick = {
                                    store.remove(i)
                                    items = store.all()
                                    editing = -1
                                }) { Text("УДАЛИТЬ", color = Color(0xFFFFB4B4), fontSize = 12.sp) }
                            }
                        }
                    }
                }
            }
            TextButton(onClick = {
                if (confirmClear) {
                    store.clear()
                    items = emptyList()
                    confirmClear = false
                } else {
                    confirmClear = true
                }
            }) {
                Text(
                    text = if (confirmClear) "НАЖМИТЕ ЕЩЁ РАЗ, ЧТОБЫ УДАЛИТЬ ВСЁ" else "ОЧИСТИТЬ ВСЮ ПАМЯТЬ",
                    color = Color(0xFFFFB4B4),
                    fontSize = 12.sp
                )
            }
        }
    }
}
