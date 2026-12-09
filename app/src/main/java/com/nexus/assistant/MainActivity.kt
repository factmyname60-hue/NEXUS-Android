package com.nexus.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.nexus.assistant.ui.AssistantViewModel
import com.nexus.assistant.ui.NexusApp
import com.nexus.assistant.ui.theme.NexusTheme

class MainActivity : ComponentActivity() {
    private val assistantVm: AssistantViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NexusTheme {
                NexusApp()
            }
        }
    }

    override fun onStop() {
        assistantVm.stopAll()
        super.onStop()
    }
}
