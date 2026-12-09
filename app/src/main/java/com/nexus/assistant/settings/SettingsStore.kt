package com.nexus.assistant.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nexusDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexus_settings")

data class NexusSettings(
    val assistantName: String = "NEXUS",
    val userName: String = "",
    val wakePhrase: String = "NEXUS",
    val style: String = "Дружелюбный",
    val speechRate: Float = 1.0f,
    val micEnabled: Boolean = true,
    val backendUrl: String = "",
    val speakReplies: Boolean = true
)

class SettingsStore(private val context: Context) {
    private val assistantKey = stringPreferencesKey("assistant_name")
    private val userKey = stringPreferencesKey("user_name")
    private val wakeKey = stringPreferencesKey("wake_phrase")
    private val styleKey = stringPreferencesKey("style")
    private val rateKey = floatPreferencesKey("speech_rate")
    private val micKey = booleanPreferencesKey("mic_enabled")
    private val backendKey = stringPreferencesKey("backend_url")
    private val speakKey = booleanPreferencesKey("speak_replies")

    val settings: Flow<NexusSettings> = context.nexusDataStore.data.map { p ->
        NexusSettings(
            assistantName = p[assistantKey] ?: "NEXUS",
            userName = p[userKey] ?: "",
            wakePhrase = p[wakeKey] ?: "NEXUS",
            style = p[styleKey] ?: "Дружелюбный",
            speechRate = p[rateKey] ?: 1.0f,
            micEnabled = p[micKey] ?: true,
            backendUrl = p[backendKey] ?: "",
            speakReplies = p[speakKey] ?: true
        )
    }

    suspend fun save(s: NexusSettings) {
        context.nexusDataStore.edit { p ->
            p[assistantKey] = s.assistantName
            p[userKey] = s.userName
            p[wakeKey] = s.wakePhrase
            p[styleKey] = s.style
            p[rateKey] = s.speechRate
            p[micKey] = s.micEnabled
            p[backendKey] = s.backendUrl
            p[speakKey] = s.speakReplies
        }
    }
}
