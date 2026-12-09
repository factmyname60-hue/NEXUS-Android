package com.nexus.assistant.ai

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

enum class ModelState { NOT_DOWNLOADED, DOWNLOADING, READY }

class LocalLlm(private val context: Context) {
    private val lock = Mutex()
    private var engine: LlmInference? = null

    fun modelFile(): File = File(context.filesDir, MODEL_FILE)

    fun isModelReady(): Boolean {
        val f = modelFile()
        return f.exists() && f.length() > MIN_BYTES
    }

    suspend fun download(onProgress: (Int) -> Unit): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val target = modelFile()
            val part = File(context.filesDir, "$MODEL_FILE.part")
            val conn = URL(MODEL_URL).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 20000
                conn.readTimeout = 60000
                conn.setRequestProperty("User-Agent", "NEXUS-Android")
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("Сервер загрузки ответил кодом $code")
                }
                val total = conn.contentLengthLong
                conn.inputStream.use { input ->
                    part.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        var done = 0L
                        var lastPct = -1
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            done += n
                            if (total > 0) {
                                val pct = (done * 100 / total).toInt()
                                if (pct != lastPct) {
                                    lastPct = pct
                                    onProgress(pct)
                                }
                            }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
            if (part.length() < MIN_BYTES) {
                part.delete()
                error("Файл модели скачался не полностью")
            }
            if (target.exists()) target.delete()
            if (!part.renameTo(target)) {
                error("Не удалось сохранить модель")
            }
            Unit
        }
    }

    suspend fun reply(system: String, history: List<AiMessage>): Result<String> =
        withContext(Dispatchers.Default) {
            runCatching {
                lock.withLock {
                    val e = engine ?: createEngine().also { engine = it }
                    clean(e.generateResponse(buildPrompt(system, history)))
                }
            }
        }

    fun release() {
        runCatching { engine?.close() }
        engine = null
    }

    private fun createEngine(): LlmInference {
        val options = LlmInference.LlmInferenceOptions.builder()
            .setModelPath(modelFile().absolutePath)
            .setMaxTokens(1280)
            .build()
        return LlmInference.createFromOptions(context, options)
    }

    private fun buildPrompt(system: String, history: List<AiMessage>): String {
        val head = "<|im_start|>system\n$system<|im_end|>\n"
        val tail = "<|im_start|>assistant\n"
        var budget = MAX_PROMPT_CHARS - head.length - tail.length
        val parts = ArrayList<String>()
        for (m in history.asReversed()) {
            val role = if (m.role == "user") "user" else "assistant"
            val part = "<|im_start|>$role\n${m.content.take(600)}<|im_end|>\n"
            if (part.length > budget && parts.isNotEmpty()) break
            parts.add(part)
            budget -= part.length
        }
        parts.reverse()
        return head + parts.joinToString("") + tail
    }

    private fun clean(text: String): String {
        val t = text.replace("<|im_end|>", "").replace("<|endoftext|>", "").trim()
        return if (t.isEmpty()) "Не удалось сформировать ответ, попробуйте переформулировать." else t
    }

    companion object {
        const val MODEL_URL =
            "https://huggingface.co/litert-community/Qwen2.5-0.5B-Instruct/resolve/main/Qwen2.5-0.5B-Instruct_multi-prefill-seq_q8_ekv1280.task"
        const val MODEL_FILE = "qwen25_05b_q8.task"
        const val MIN_BYTES = 400_000_000L
        const val MAX_PROMPT_CHARS = 1400
    }
}
