package com.nexus.assistant.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class TtsManager(
    context: Context,
    private val onSpeakingChanged: (Boolean) -> Unit
) {
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ready = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ready = true
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        main.post { onSpeakingChanged(true) }
                    }

                    override fun onDone(utteranceId: String?) {
                        main.post { onSpeakingChanged(false) }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        main.post { onSpeakingChanged(false) }
                    }

                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                        main.post { onSpeakingChanged(false) }
                    }
                })
            }
        }
    }

    fun speak(text: String, rate: Float): Boolean {
        val engine = tts ?: return false
        if (!ready) return false
        val cyrillic = text.any { it in 'а'..'я' || it in 'А'..'Я' }
        val locale = if (cyrillic) Locale.forLanguageTag("ru-RU") else Locale.getDefault()
        engine.setLanguage(locale)
        engine.setSpeechRate(rate)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "nexus")
        return true
    }

    fun stop() {
        tts?.stop()
        onSpeakingChanged(false)
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
