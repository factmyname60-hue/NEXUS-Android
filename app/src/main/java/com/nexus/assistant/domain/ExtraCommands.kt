package com.nexus.assistant.domain

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import android.view.KeyEvent
import com.nexus.assistant.safety.SafetyManager
import java.util.Locale

class ExtraCommands(private val context: Context) {

    fun handle(raw: String): CommandResult? {
        val t = normalizeCommand(raw)
        if (t.isEmpty()) return null
        return try {
            help(t) ?: media(t) ?: volume(t) ?: remind(t) ?: web(t) ?: settingsScreen(t) ?: dial(t) ?: copy(t)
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

    private fun searchUrl(q: String): String =
        "https://www.google.com/search?q=" + Uri.encode(q)

    private fun durationText(seconds: Int): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        val parts = ArrayList<String>()
        if (h > 0) parts.add("$h ч")
        if (m > 0) parts.add("$m мин")
        if (s > 0) parts.add("$s сек")
        return parts.joinToString(" ")
    }

    private fun help(t: String): CommandResult? {
        if (t == "что ты умеешь" || t == "помощь" || t == "команды" || t == "список команд") {
            return CommandResult(
                "Полный список на вкладке «Команды». Например: открой телеграм, " +
                    "поставь таймер на 5 минут, включи фонарик, погода в Москве, расскажи шутку."
            )
        }
        return null
    }

    private fun media(t: String): CommandResult? {
        val code = when {
            t == "пауза" || t == "поставь на паузу" || t == "останови музыку" ||
                t == "выключи музыку" -> KeyEvent.KEYCODE_MEDIA_PAUSE
            t == "продолжи" || t == "продолжи музыку" || t == "включи музыку" ||
                t == "играй" -> KeyEvent.KEYCODE_MEDIA_PLAY
            (t.startsWith("следующ") && (t.contains("трек") || t.contains("песн"))) ||
                t == "дальше" -> KeyEvent.KEYCODE_MEDIA_NEXT
            t.startsWith("предыдущ") && (t.contains("трек") || t.contains("песн")) ->
                KeyEvent.KEYCODE_MEDIA_PREVIOUS
            else -> return null
        }
        val label = when (code) {
            KeyEvent.KEYCODE_MEDIA_PAUSE -> "Пауза"
            KeyEvent.KEYCODE_MEDIA_PLAY -> "Продолжаю"
            KeyEvent.KEYCODE_MEDIA_NEXT -> "Следующий трек"
            else -> "Предыдущий трек"
        }
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
        return CommandResult(label, speak = false)
    }

    private fun volume(t: String): CommandResult? {
        val m = Regex("громкост\\p{L}* на (\\d{1,3})").find(t)
        val wantsMax = t.contains("максимальн") && t.contains("громкост")
        val wantsMin = t.contains("минимальн") && t.contains("громкост")
        if (m == null && !wantsMax && !wantsMin) return null
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        var level = 0
        var label = ""
        if (m != null) {
            val pct = (m.groupValues[1].toIntOrNull() ?: return null).coerceIn(0, 100)
            level = pct * max / 100
            label = "Громкость $pct%"
        } else if (wantsMax) {
            level = max
            label = "Максимальная громкость"
        } else {
            level = if (max >= 1) 1 else 0
            label = "Минимальная громкость"
        }
        am.setStreamVolume(AudioManager.STREAM_MUSIC, level, AudioManager.FLAG_SHOW_UI)
        return CommandResult(label, speak = false)
    }

    private fun remind(t: String): CommandResult? {
        val rel = Regex("^напомни(?: мне)? через (\\d+) (секунд\\p{L}*|минут\\p{L}*|час\\p{L}*) (.+)$").find(t)
        if (rel != null) {
            val n = rel.groupValues[1].toIntOrNull() ?: return null
            val unit = rel.groupValues[2]
            val seconds = when {
                unit.startsWith("сек") -> n
                unit.startsWith("мин") -> n * 60
                else -> n * 3600
            }
            if (seconds !in 1..86400) return CommandResult("Могу напоминать от секунды до суток.")
            val what = SafetyManager.sanitizeFree(rel.groupValues[3], 60)
            val intent = Intent(AlarmClock.ACTION_SET_TIMER)
                .putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                .putExtra(AlarmClock.EXTRA_MESSAGE, what)
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            return if (launch(intent)) {
                CommandResult("Напомню через " + durationText(seconds) + ": " + what)
            } else {
                CommandResult("Не нашёл приложение «Часы».")
            }
        }
        val at = Regex("^напомни(?: мне)? в (\\d{1,2})(?:[: ](\\d{1,2}))? (.+)$").find(t)
        if (at != null) {
            val hour = at.groupValues[1].toIntOrNull() ?: return null
            val minute = at.groupValues[2].toIntOrNull() ?: 0
            if (hour > 23 || minute > 59) return CommandResult("Не понял время.")
            val what = SafetyManager.sanitizeFree(at.groupValues[3], 60)
            val intent = Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR, hour)
                .putExtra(AlarmClock.EXTRA_MINUTES, minute)
                .putExtra(AlarmClock.EXTRA_MESSAGE, what)
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            val label = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
            return if (launch(intent)) {
                CommandResult("Напомню в $label: $what")
            } else {
                CommandResult("Не нашёл приложение «Часы».")
            }
        }
        return null
    }

    private fun web(t: String): CommandResult? {
        if (t.startsWith("погода") || t.startsWith("какая погода") ||
            t.startsWith("какая сегодня погода")
        ) {
            val city = Regex("погода(?: в| на)? ?(.*)$").find(t)?.groupValues?.get(1)?.trim() ?: ""
            val q = if (city.isEmpty() || city == "сегодня") "погода" else "погода $city"
            return openUrl(searchUrl(q), "Открываю: $q")
        }
        Regex("^курс (\\p{L}+)").find(t)?.let {
            return openUrl(searchUrl("курс " + it.groupValues[1]), "Открываю курс")
        }
        Regex("на ютуб\\p{L}* (.+)$").find(t)?.let {
            val q = SafetyManager.sanitizeFree(it.groupValues[1], 100)
            return openUrl(
                "https://www.youtube.com/results?search_query=" + Uri.encode(q),
                "Ищу на YouTube: $q"
            )
        }
        val tr = Regex(
            "^переведи(?: на)? (английский|русский|немецкий|испанский|французский|итальянский|турецкий|китайский) (.+)$"
        ).find(t)
        if (tr != null) {
            val code = when (tr.groupValues[1]) {
                "английский" -> "en"
                "русский" -> "ru"
                "немецкий" -> "de"
                "испанский" -> "es"
                "французский" -> "fr"
                "итальянский" -> "it"
                "турецкий" -> "tr"
                else -> "zh-CN"
            }
            val text = SafetyManager.sanitizeFree(tr.groupValues[2], 200)
            return openUrl(
                "https://translate.google.com/?sl=auto&tl=" + code + "&text=" + Uri.encode(text) + "&op=translate",
                "Открываю переводчик"
            )
        }
        return null
    }

    private fun settingsScreen(t: String): CommandResult? {
        val m = Regex(
            "^(?:открой|включи|покажи) настройки (экрана|дисплея|звука|батареи|геолокации|даты|приложений)$"
        ).find(t)
        if (m != null) {
            val action = when (m.groupValues[1]) {
                "экрана", "дисплея" -> Settings.ACTION_DISPLAY_SETTINGS
                "звука" -> Settings.ACTION_SOUND_SETTINGS
                "батареи" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
                "геолокации" -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
                "даты" -> Settings.ACTION_DATE_SETTINGS
                else -> Settings.ACTION_APPLICATION_SETTINGS
            }
            return if (launch(Intent(action))) {
                CommandResult("Открываю настройки", speak = false)
            } else {
                CommandResult("Не удалось открыть настройки.")
            }
        }
        if (t == "покажи будильники" || t == "открой будильники") {
            return if (launch(Intent(AlarmClock.ACTION_SHOW_ALARMS))) {
                CommandResult("Показываю будильники", speak = false)
            } else {
                CommandResult("Не нашёл приложение «Часы».")
            }
        }
        if (t == "покажи таймеры" || t == "открой таймеры") {
            return if (launch(Intent(AlarmClock.ACTION_SHOW_TIMERS))) {
                CommandResult("Показываю таймеры", speak = false)
            } else {
                CommandResult("Не нашёл приложение «Часы».")
            }
        }
        return null
    }

    private fun dial(t: String): CommandResult? {
        val m = Regex("^(?:набери|позвони)(?: на)? номер ([\\d +-]{3,20})$").find(t) ?: return null
        val number = m.groupValues[1].filter { it.isDigit() || it == '+' }
        if (number.length < 3) return null
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number)))
        return if (launch(intent)) {
            CommandResult("Открываю набор номера $number. Нажмите вызов сами.", speak = false)
        } else {
            CommandResult("Не нашёл приложение для звонков.")
        }
    }

    private fun copy(t: String): CommandResult? {
        val m = Regex("^скопируй (.+)$").find(t) ?: return null
        val text = SafetyManager.sanitizeFree(m.groupValues[1], 200)
        if (text.isEmpty()) return null
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("NEXUS", text))
        return CommandResult("Скопировал", speak = false)
    }
}
