package com.nexus.assistant.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nexus.assistant.ai.AiClient
import com.nexus.assistant.ai.AiMessage
import com.nexus.assistant.domain.ChatMessage
import com.nexus.assistant.settings.NexusSettings
import com.nexus.assistant.ui.components.AssistantStatus
import com.nexus.assistant.voice.SpeechManager
import com.nexus.assistant.voice.TtsManager
import kotlinx.coroutines.launch

class AssistantViewModel(app: Application) : AndroidViewModel(app) {
    val messages = mutableStateListOf<ChatMessage>()

    var status by mutableStateOf(AssistantStatus.ONLINE)
        private set

    var notice by mutableStateOf<String?>(null)
        private set

    private val ai = AiClient()
    private val speech = SpeechManager(app)
    private val tts = TtsManager(app) { speaking ->
        if (speaking) {
            status = AssistantStatus.SPEAKING
        } else if (status == AssistantStatus.SPEAKING) {
            status = AssistantStatus.ONLINE
        }
    }

    fun showNotice(text: String) {
        notice = text
    }

    fun startListening(s: NexusSettings) {
        if (!s.micEnabled) {
            notice = "Микрофон отключён в настройках"
            return
        }
        if (!speech.isAvailable()) {
            notice = "Распознавание речи недоступно на этом устройстве"
            return
        }
        tts.stop()
        notice = null
        status = AssistantStatus.LISTENING
        speech.start(
            onText = { text -> send(text, s) },
            onFail = { msg ->
                status = AssistantStatus.ONLINE
                notice = msg
            }
        )
    }

    fun stopListening() {
        speech.stop()
        if (status == AssistantStatus.LISTENING) {
            status = AssistantStatus.ONLINE
        }
    }

    fun stopSpeaking() {
        tts.stop()
    }

    fun stopAll() {
        speech.stop()
        tts.stop()
        if (status == AssistantStatus.LISTENING || status == AssistantStatus.SPEAKING) {
            status = AssistantStatus.ONLINE
        }
    }

    fun speak(text: String, rate: Float) {
        if (!tts.speak(text, rate)) {
            status = AssistantStatus.ONLINE
            notice = "Озвучивание недоступно: голосовой движок не готов"
        }
    }

    fun clearHistory() {
        messages.clear()
    }

    fun send(text: String, s: NexusSettings) {
        val t = text.trim()
        if (t.isEmpty()) return
        tts.stop()
        notice = null
        messages.add(ChatMessage(t, fromUser = true))

        if (s.backendUrl.isBlank()) {
            messages.add(
                ChatMessage(
                    "Сервер ИИ не настроен. Откройте Настройки и укажите адрес сервера.",
                    fromUser = false,
                    isError = true
                )
            )
            status = AssistantStatus.ONLINE
            return
        }

        status = AssistantStatus.THINKING
        val history = messages
            .filter { !it.isError }
            .takeLast(20)
            .map { AiMessage(if (it.fromUser) "user" else "assistant", it.text) }
            .dropWhile { it.role != "user" }

        viewModelScope.launch {
            val result = ai.reply(s.backendUrl.trim(), systemPrompt(s), history)
            result.onSuccess { reply ->
                messages.add(ChatMessage(reply, fromUser = false))
                if (s.speakReplies) {
                    speak(reply, s.speechRate)
                } else {
                    status = AssistantStatus.ONLINE
                }
            }
            result.onFailure { e ->
                messages.add(
                    ChatMessage(
                        "Ошибка: " + (e.message ?: "не удалось получить ответ"),
                        fromUser = false,
                        isError = true
                    )
                )
                status = AssistantStatus.ONLINE
            }
        }
    }

    private fun systemPrompt(s: NexusSettings): String {
        val styleText = when (s.style) {
            "Деловой" -> "деловой, по существу"
            "Краткий" -> "максимально краткий"
            else -> "тёплый и дружелюбный"
        }
        val userPart = if (s.userName.isBlank()) "" else " Пользователя зовут ${s.userName}."
        return "Ты — ${s.assistantName}, персональный голосовой ИИ-ассистент в Android-приложении." +
            " Отвечай на языке пользователя (русский или английский). Стиль общения: $styleText." +
            userPart +
            " Ответы должны подходить для озвучивания: без markdown и без длинных списков." +
            " Ты не выполняешь действия на телефоне сам."
    }

    override fun onCleared() {
        speech.stop()
        tts.shutdown()
        super.onCleared()
    }
}
