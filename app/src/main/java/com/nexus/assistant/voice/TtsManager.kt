package com.nexus.assistant.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.Locale

class TtsManager(
    context: Context,
    private val onSpeakingChanged: (Boolean) -> Unit
) {
    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ready = false

    init {
        create(GOOGLE_TTS)
    }

    private fun create(engine: String?) {
        tts = TextToSpeech(appContext, TextToSpeech.OnInitListener { status ->
            if (status == TextToSpeech.SUCCESS) {
                ready = true
                setup()
            } else if (engine != null) {
                tts?.shutdown()
                tts = null
                create(null)
            }
        }, engine)
    }

    private fun setup() {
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

    fun russianVoices(): List<Voice> {
        val engine = tts ?: return emptyList()
        if (!ready) return emptyList()
        return try {
            (engine.voices ?: emptySet<Voice>())
                .filter { it.locale.language == "ru" }
                .sortedBy { it.name }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun speak(text: String, rate: Float): Boolean =
        speakWith(text, rate, VoicePrefs.voiceName(appContext), VoicePrefs.pitch(appContext))

    fun speakWith(text: String, rate: Float, voiceName: String, pitch: Float): Boolean {
        val engine = tts ?: return false
        if (!ready) return false
        val cyrillic = text.any { it in 'а'..'я' || it in 'А'..'Я' }
        var voiceSet = false
        if (voiceName.isNotEmpty() && cyrillic) {
            val v = try {
                engine.voices?.firstOrNull { it.name == voiceName }
            } catch (e: Exception) {
                null
            }
            if (v != null) {
                engine.setVoice(v)
                voiceSet = true
            }
        }
        if (!voiceSet) {
            val locale = if (cyrillic) Locale.forLanguageTag("ru-RU") else Locale.getDefault()
            engine.setLanguage(locale)
        }
        engine.setPitch(pitch.coerceIn(0.5f, 1.5f))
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

    companion object {
        private const val GOOGLE_TTS = "com.google.android.tts"
    }
}
