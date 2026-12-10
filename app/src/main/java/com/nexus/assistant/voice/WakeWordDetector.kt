package com.nexus.assistant.voice

import android.content.Context
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService

class WakeWordDetector(private val context: Context) {
    private var model: Model? = null
    private var recognizer: Recognizer? = null
    private var service: SpeechService? = null

    @Volatile
    private var fired = false

    fun start(words: List<String>, onWake: () -> Unit): Boolean {
        stop()
        val list = words.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
        if (list.isEmpty()) return false
        return try {
            val m = model ?: Model(VoskModel.dir(context).absolutePath).also { model = it }
            val grammar = list.joinToString(
                separator = ", ",
                prefix = "[",
                postfix = ", \"[unk]\"]"
            ) { "\"$it\"" }
            val rec = Recognizer(m, 16000.0f, grammar)
            val s = SpeechService(rec, 16000.0f)
            fired = false
            recognizer = rec
            service = s
            val ok = s.startListening(object : RecognitionListener {
                override fun onPartialResult(hypothesis: String?) {
                    matchWake(hypothesis, list, onWake)
                }

                override fun onResult(hypothesis: String?) {
                    matchWake(hypothesis, list, onWake)
                }

                override fun onFinalResult(hypothesis: String?) {}

                override fun onError(exception: Exception?) {}

                override fun onTimeout() {}
            })
            if (!ok) stop()
            ok
        } catch (e: Exception) {
            stop()
            false
        }
    }

    private fun matchWake(hypothesis: String?, words: List<String>, onWake: () -> Unit) {
        if (hypothesis == null || fired) return
        val text = try {
            val j = JSONObject(hypothesis)
            j.optString("text", j.optString("partial", ""))
        } catch (e: Exception) {
            ""
        }
        if (text.isEmpty()) return
        if (words.any { text.contains(it) }) {
            fired = true
            onWake()
        }
    }

    fun stop() {
        val s = service
        service = null
        if (s != null) {
            try {
                s.stop()
            } catch (e: Exception) {
            }
            try {
                s.shutdown()
            } catch (e: Exception) {
            }
        }
        val r = recognizer
        recognizer = null
        try {
            r?.close()
        } catch (e: Exception) {
        }
    }

    fun release() {
        stop()
        try {
            model?.close()
        } catch (e: Exception) {
        }
        model = null
    }
}
