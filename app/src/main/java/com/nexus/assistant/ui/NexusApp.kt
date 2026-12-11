package com.nexus.assistant.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexus.assistant.settings.NexusSettings
import com.nexus.assistant.settings.SettingsStore
import com.nexus.assistant.ui.components.AssistantStatus
import com.nexus.assistant.ui.components.NexusNavBar
import com.nexus.assistant.ui.components.StarField
import com.nexus.assistant.ui.screens.ChatScreen
import com.nexus.assistant.ui.screens.HomeScreen
import com.nexus.assistant.ui.screens.MemoryScreen
import com.nexus.assistant.ui.screens.CommandsScreen
import com.nexus.assistant.ui.screens.SettingsScreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NexusApp() {
    val context = LocalContext.current
    val store = remember { SettingsStore(context.applicationContext) }
    val settings by store.settings.collectAsState(initial = NexusSettings())
    val scope = rememberCoroutineScope()
    val vm: AssistantViewModel = viewModel()

    var screen by rememberSaveable { mutableStateOf("home") }
    val imeVisible = WindowInsets.isImeVisible

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.startListening(settings)
        } else {
            vm.showNotice("Без разрешения на микрофон голосовой ввод не работает")
        }
    }

    LaunchedEffect(settings.micEnabled) {
        if (!settings.micEnabled) vm.stopListening()
    }

    BackHandler(enabled = screen != "home") { screen = "home" }

    Box(modifier = Modifier.fillMaxSize()) {
        StarField(animate = screen == "home")
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (screen) {
                    "chat" -> ChatScreen(vm = vm, settings = settings)
                    "commands" -> CommandsScreen { text ->
                        vm.send(text, settings)
                        screen = "chat"
                    }
                    "memory" -> MemoryScreen()
                    "settings" -> SettingsScreen(
                        settings = settings,
                        modelState = vm.modelState,
                        downloadPercent = vm.downloadPercent,
                        onDownload = { vm.downloadModel() },
                        onDeleteModel = { vm.deleteModel() },
                        onSave = { s -> scope.launch { store.save(s) } },
                        onBack = { screen = "home" }
                    )
                    else -> HomeScreen(
                        settings = settings,
                        status = vm.status,
                        notice = vm.notice,
                        lastReply = vm.messages
                            .lastOrNull { !it.fromUser && !it.isError }?.text,
                        onToggle = {
                            when {
                                vm.status == AssistantStatus.LISTENING ||
                                    vm.status == AssistantStatus.SPEAKING -> vm.stopAll()
                                vm.status == AssistantStatus.THINKING -> Unit
                                !settings.micEnabled ->
                                    vm.showNotice("Микрофон отключён в настройках")
                                context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                                    PackageManager.PERMISSION_GRANTED -> vm.startListening(settings)
                                else -> permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onQuick = { text -> vm.send(text, settings) }
                    )
                }
            }
            if (!imeVisible) {
                NexusNavBar(current = screen, onSelect = { screen = it })
            }
        }
    }
}
