package com.nexus.assistant.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AiMessage(val role: String, val content: String)

class AiClient {
    suspend fun reply(
        backendUrl: String,
        system: String,
        history: List<AiMessage>
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(backendUrl.startsWith("https://")) {
                "Адрес сервера должен начинаться с https://"
            }
            val conn = URL(backendUrl).openConnection() as HttpURLConnection
            try {
                conn.requestMethod = "POST"
                conn.connectTimeout = 15000
                conn.readTimeout = 60000
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")

                val msgs = JSONArray()
                for (m in history) {
                    msgs.put(JSONObject().put("role", m.role).put("content", m.content))
                }
                val body = JSONObject().put("system", system).put("messages", msgs)
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                if (code !in 200..299) {
                    error("Сервер ответил кодом $code")
                }
                JSONObject(text).getString("reply")
            } finally {
                conn.disconnect()
            }
        }
    }
}
