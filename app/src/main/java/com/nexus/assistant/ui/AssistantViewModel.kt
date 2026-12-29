package com.nexus.assistant.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nexus.assistant.ai.AiMessage
import com.nexus.assistant.ai.LocalLlm
import com.nexus.assistant.ai.ModelState
import com.nexus.assistant.domain.ChatMessage
import com.nexus.assistant.domain.DialogState
import com.nexus.assistant.domain.SmartCommands
import com.nexus.assistant.settings.NexusSettings
import com.nexus.assistant.ui.components.AssistantStatus
import com.nexus.assistant.voice.SpeechManager
import com.nexus.assistant.voice.TtsManager
import kotlinx.coroutines.launch

class AssistantViewModel(app: Application) : AndroidViewModel(app) {
    val messages = mutableStateListOf<ChatMessage>()

    private var voiceTurn = false
    private var lastSettings: NexusSettings? = null

    var status by mutableStateOf(AssistantStatus.ONLINE)
        private set

    var notice by mutableStateOf<String?>(null)
        private set

    private val llm = LocalLlm(app)
    private val executor = SmartCommands(app)
    private val speech = SpeechManager(app)
    private var voiceTurn = false
    private var lastSettings: NexusSettings? = null
    private val tts = TtsManager(app) { speaking ->
        if (speaking) {
            status = AssistantStatus.SPEAKING
        } else if (status == AssistantStatus.SPEAKING) {
            status = AssistantStatus.ONLINE
            onSpeechEnded()
        }
    }

    private fun onSpeechEnded() {
        val settings = lastSettings ?: return
        if (voiceTurn && DialogState.enabled && settings.micEnabled) {
            startListening(settings)
        }
    }

    var modelState by mutableStateOf(
        if (llm.isModelReady()) ModelState.READY else ModelState.NOT_DOWNLOADED
    )
        private set

    var downloadPercent by mutableStateOf(0)
        private set

    fun downloadModel() {
        if (modelState == ModelState.DOWNLOADING) return
        modelState = ModelState.DOWNLOADING
        downloadPercent = 0
        notice = null
        viewModelScope.launch {
            val r = llm.download { p -> downloadPercent = p }
            r.onSuccess {
                modelState = ModelState.READY
                notice = "Модель загружена"
            }
            r.onFailure { e ->
                modelState = ModelState.NOT_DOWNLOADED
                notice = "Не удалось скачать модель: " + (e.message ?: "ошибка сети")
            }
        }
    }

    fun deleteModel() {
        llm.release()
        llm.modelFile().delete()
        modelState = ModelState.NOT_DOWNLOADED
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
            onText = { text -> send(text, s, true) },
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

    private fun onSpeechEnded() {
        val settings = lastSettings
        if (voiceTurn && settings != null) {
            startListening(settings)
        }
    }

    fun stopSpeaking() {
        voiceTurn = false
        tts.stop()
    }

    fun stopAll() {
        voiceTurn = false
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

    fun send(text: String, s: NexusSettings, fromVoice: Boolean = false) {
        val t = text.trim()
        voiceTurn = fromVoice
        lastSettings = s
        if (t.isEmpty()) return
        if (status == AssistantStatus.THINKING) return
        tts.stop()
        notice = null
        messages.add(ChatMessage(t, fromUser = true))

        if (modelState != ModelState.READY) {
            messages.add(
                ChatMessage(
                    "Не совсем понял. Могу выполнять команды, болтать, играть и помогать: список на вкладке «Команды». Для сложных вопросов можно скачать модель в Настройках.",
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
            .takeLast(8)
            .map { AiMessage(if (it.fromUser) "user" else "assistant", it.text) }
            .dropWhile { it.role != "user" }

        viewModelScope.launch {
            val result = llm.reply(systemPrompt(s), history)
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
                        "Ошибка модели: " + (e.message ?: "неизвестная ошибка"),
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
            "Краткий" -> "очень краткий"
            else -> "дружелюбный"
        }
        val userPart = if (s.userName.isBlank()) "" else " Пользователя зовут ${s.userName}."
        return "Ты — ${s.assistantName}, голосовой ассистент. Отвечай на языке пользователя." +
            " Стиль: $styleText.$userPart Отвечай коротко, без списков и markdown."
    }

    override fun onCleared() {
        speech.stop()
        tts.shutdown()
        llm.release()
        super.onCleared()
    }
}
