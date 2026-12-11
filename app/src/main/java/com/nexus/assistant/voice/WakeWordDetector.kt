package com.nexus.assistant.voice

import android.content.Context
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.File

class WakeWordDetector(private val context: Context) {
    private var model: Model? = null
    private var recognizer: Recognizer? = null
    private var service: SpeechService? = null
    private var cachedKey = ""
    private var cachedWords: List<String> = emptyList()

    @Volatile
    private var fired = false

    @Volatile
    var mode: String = ""
        private set

    private fun inVocabulary(words: List<String>): List<String> {
        val key = words.joinToString("|")
        if (key == cachedKey) return cachedWords
        val f = File(VoskModel.dir(context), "graph/words.txt")
        val result = if (!f.exists()) {
            words
        } else {
            val want = words.toHashSet()
            val found = HashSet<String>()
            try {
                f.bufferedReader().useLines { lines ->
                    for (line in lines) {
                        val sp = line.indexOf(' ')
                        val w = if (sp > 0) line.substring(0, sp) else line
                        if (w in want) found.add(w)
                    }
                }
                words.filter { it in found }
            } catch (e: Exception) {
                words
            }
        }
        cachedKey = key
        cachedWords = result
        return result
    }

    private fun grammarOf(words: List<String>): String =
        words.joinToString(separator = ", ", prefix = "[", postfix = ", \"[unk]\"]") { "\"$it\"" }

    fun start(words: List<String>, onWake: () -> Unit): Boolean {
        stop()
        val all = words.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
        if (all.isEmpty()) return false
        return try {
            val m = model ?: Model(VoskModel.dir(context).absolutePath).also { model = it }
            val known = inVocabulary(all)
            val grammar = known.isNotEmpty()
            val rec = if (grammar) {
                Recognizer(m, 16000.0f, grammarOf(known))
            } else {
                Recognizer(m, 16000.0f)
            }
            val s = SpeechService(rec, 16000.0f)
            fired = false
            recognizer = rec
            service = s
            mode = if (grammar) "слова: " + known.joinToString(", ") else "свободный режим"
            val ok = s.startListening(object : RecognitionListener {
                override fun onPartialResult(hypothesis: String?) {
                    matchWake(hypothesis, known, all, grammar, onWake)
                }

                override fun onResult(hypothesis: String?) {
                    matchWake(hypothesis, known, all, grammar, onWake)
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

    private fun sim(a: String, b: String): Double {
        if (a == b) return 1.0
        val m = maxOf(a.length, b.length)
        if (m == 0) return 1.0
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
            }
            val tmp = prev
            prev = cur
            cur = tmp
        }
        return 1.0 - prev[b.length].toDouble() / m
    }

    private fun matchWake(
        hypothesis: String?,
        known: List<String>,
        all: List<String>,
        grammar: Boolean,
        onWake: () -> Unit
    ) {
        if (hypothesis == null || fired) return
        val text = try {
            val j = JSONObject(hypothesis)
            j.optString("text", j.optString("partial", ""))
        } catch (e: Exception) {
            ""
        }
        if (text.isEmpty()) return
        val hit = if (grammar) {
            known.any { text.contains(it) }
        } else {
            text.split(" ").any { tok ->
                tok.length >= 4 && all.any { w -> sim(tok, w) >= 0.62 }
            }
        }
        if (hit) {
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
