package com.nexus.assistant.domain

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MoreCommands(private val context: Context) {

    private val domainRegex =
        Regex("^[a-z0-9]([a-z0-9-]*[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)*\\.[a-z]{2,}$")
    private val siteRegex =
        Regex("^(?:эй\\s+)?(?:нексус[,\\s]+)?(?:открой|зайди на|перейди на|покажи) сайт\\s+(\\S+)$")

    fun handle(raw: String): CommandResult? {
        val t = normalizeCommand(raw)
        if (t.isEmpty()) return null
        return try {
            site(raw) ?: calendar(t) ?: camera(t) ?: system(t)
        } catch (e: Exception) {
            CommandResult("Не получилось выполнить команду.")
        }
    }

    private fun launch(intent: Intent): Boolean {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun openUrl(url: String, label: String): CommandResult =
        if (launch(Intent(Intent.ACTION_VIEW, Uri.parse(url)))) {
            CommandResult(label, speak = false)
        } else {
            CommandResult("Не нашёл браузер.")
        }

    private fun site(raw: String): CommandResult? {
        val m = siteRegex.find(raw.trim().lowercase()) ?: return null
        val cleaned = m.groupValues[1].trimEnd('.', ',', '!', '?')
            .removePrefix("https://").removePrefix("http://").removePrefix("www.")
        val host = cleaned.substringBefore('/')
        if (domainRegex.matches(host)) {
            return openUrl("https://$host", "Открываю $host")
        }
        return openUrl(
            "https://www.google.com/search?q=" + Uri.encode("$cleaned сайт"),
            "Ищу сайт: $cleaned"
        )
    }

    private fun calendar(t: String): CommandResult? {
        val now = Date()
        return when (t) {
            "какой сегодня день недели", "какой день недели", "день недели",
            "какой сейчас день недели" ->
                CommandResult("Сегодня " + SimpleDateFormat("EEEE", Locale.getDefault()).format(now))
            "какой сейчас месяц", "какой сегодня месяц", "какой месяц", "какой нынче месяц" ->
                CommandResult("Сейчас " + SimpleDateFormat("LLLL", Locale.getDefault()).format(now))
            "какой сейчас год", "какой сегодня год", "какой год", "какой нынче год" ->
                CommandResult("Сейчас " + SimpleDateFormat("yyyy", Locale.getDefault()).format(now) + " год")
            else -> null
        }
    }

    private fun camera(t: String): CommandResult? {
        val photo = t == "сделай фото" || t == "сделай снимок" || t == "сфотографируй" ||
            t == "открой камеру и сделай фото"
        if (photo) {
            return if (launch(Intent(MediaStore.ACTION_IMAGE_CAPTURE))) {
                CommandResult("Открываю камеру", speak = false)
            } else {
                CommandResult("Не нашёл приложение камеры.")
            }
        }
        val video = t == "запиши видео" || t == "сними видео" || t == "включи запись видео"
        if (video) {
            return if (launch(Intent(MediaStore.ACTION_VIDEO_CAPTURE))) {
                CommandResult("Открываю камеру для видео", speak = false)
            } else {
                CommandResult("Не нашёл приложение камеры.")
            }
        }
        return null
    }

    private fun system(t: String): CommandResult? {
        if (t.contains("авиарежим") || t.contains("режим полета") || t.contains("режим полёта")) {
            return if (launch(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))) {
                CommandResult("Открываю настройки авиарежима", speak = false)
            } else {
                CommandResult("Не удалось открыть настройки.")
            }
        }
        if (t.contains("не беспокоить")) {
            val ok = launch(Intent("android.settings.ZEN_MODE_PRIORITY_SETTINGS")) ||
                launch(Intent(Settings.ACTION_SOUND_SETTINGS))
            return if (ok) {
                CommandResult("Открываю настройки «Не беспокоить»", speak = false)
            } else {
                CommandResult("Не удалось открыть настройки.")
            }
        }
        return null
    }
}
