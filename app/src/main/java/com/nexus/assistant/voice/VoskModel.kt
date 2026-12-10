package com.nexus.assistant.voice

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

object VoskModel {
    private const val MODEL_URL =
        "https://alphacephei.com/vosk/models/vosk-model-small-ru-0.22.zip"
    private const val FOLDER = "vosk-model-small-ru-0.22"

    private fun root(context: Context): File = File(context.filesDir, "vosk")

    fun dir(context: Context): File = File(root(context), FOLDER)

    fun isReady(context: Context): Boolean {
        val d = dir(context)
        return File(d, "am").isDirectory &&
            File(d, "conf").isDirectory &&
            File(d, "graph").isDirectory
    }

    fun delete(context: Context) {
        root(context).deleteRecursively()
    }

    suspend fun download(context: Context, onProgress: (Int) -> Unit): Result<Unit> =
        withContext(Dispatchers.IO) {
            val root = root(context)
            val zip = File(root, "model.zip.part")
            val result = runCatching {
                root.mkdirs()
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
                        zip.outputStream().use { out ->
                            val buf = ByteArray(64 * 1024)
                            var done = 0L
                            var last = -1
                            while (true) {
                                val n = input.read(buf)
                                if (n < 0) break
                                out.write(buf, 0, n)
                                done += n
                                if (total > 0) {
                                    val pct = (done * 80 / total).toInt()
                                    if (pct != last) {
                                        last = pct
                                        onProgress(pct)
                                    }
                                }
                            }
                        }
                    }
                } finally {
                    conn.disconnect()
                }
                onProgress(85)
                val rootPath = root.canonicalPath + File.separator
                ZipInputStream(zip.inputStream().buffered()).use { zis ->
                    while (true) {
                        val entry = zis.nextEntry ?: break
                        val out = File(root, entry.name)
                        if (!out.canonicalPath.startsWith(rootPath)) {
                            error("Небезопасный архив")
                        }
                        if (entry.isDirectory) {
                            out.mkdirs()
                        } else {
                            out.parentFile?.mkdirs()
                            out.outputStream().use { zis.copyTo(it) }
                        }
                    }
                }
                zip.delete()
                if (!isReady(context)) {
                    error("Модель распакована неверно")
                }
                onProgress(100)
            }
            if (result.isFailure) {
                zip.delete()
                dir(context).deleteRecursively()
            }
            result
        }
}
