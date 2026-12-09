package com.nexus.assistant.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexus.assistant.settings.NexusSettings
import com.nexus.assistant.settings.SettingsStore
import com.nexus.assistant.ui.components.AssistantStatus
import com.nexus.assistant.ui.screens.ChatScreen
import com.nexus.assistant.ui.screens.ChatViewModel
import com.nexus.assistant.ui.screens.HomeScreen
import com.nexus.assistant.ui.screens.SettingsScreen
import kotlinx.coroutines.launch

@Composable
fun NexusApp() {
    val context = LocalContext.current
    val store = remember { SettingsStore(context.applicationContext) }
    val settings by store.settings.collectAsState(initial = NexusSettings())
    val scope = rememberCoroutineScope()
    val chatVm: ChatViewModel = viewModel()

    var screen by rememberSaveable { mutableStateOf("home") }
    var listening by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(settings.micEnabled) {
        if (!settings.micEnabled) listening = false
    }

    BackHandler(enabled = screen != "home") { screen = "home" }

    when (screen) {
        "chat" -> ChatScreen(
            vm = chatVm,
            assistantName = settings.assistantName,
            onBack = { screen = "home" }
        )
        "settings" -> SettingsScreen(
            settings = settings,
            onSave = { s -> scope.launch { store.save(s) } },
            onBack = { screen = "home" }
        )
        else -> HomeScreen(
            settings = settings,
            status = if (listening) AssistantStatus.LISTENING else AssistantStatus.ONLINE,
            onToggle = { listening = !listening },
            onChat = { screen = "chat" },
            onSettings = { screen = "settings" }
        )
    }
}
