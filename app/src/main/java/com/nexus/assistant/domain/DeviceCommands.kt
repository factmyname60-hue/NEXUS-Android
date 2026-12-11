package com.nexus.assistant.domain

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PersistableBundle
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import com.nexus.assistant.safety.SafetyManager
import java.security.SecureRandom
import java.util.Calendar
import kotlin.random.Random

class DeviceCommands(private val context: Context) {

    private val nearA = Regex("^(?:найди|покажи) (?:рядом|поблизости) (.+)$")
    private val nearB = Regex("^(?:найди|покажи) (.+) (?:рядом|поблизости|недалеко)$")
    private val nearC = Regex("^где ближайш\\p{L}+ (.+)$")
    private val marketR = Regex("^найди приложение (.+?)(?: в плей маркете| в гугл плей| в плей маркет)?$")
    private val manyDice = Regex("^брось (\\d+|два|три|четыре|пять) кубик\\p{L}*$")
    private val sidesDice = Regex("^брось кубик (?:d|д)?(\\d{1,3})$")
    private val splitR = Regex(
        "^раздели (?:счёт |счет )?(\\d+(?:[.,]\\d+)?) на (\\d+|двоих|троих|четверых|пятерых)" +
            "(?: человек\\p{L}*)?$"
    )
    private val untilR = Regex(
        "^сколько (?:дней )?(?:осталось )?до (\\d{1,2}) " +
            "(января|февраля|марта|апреля|мая|июня|июля|августа|сентября|октября|ноября|декабря)$"
    )
    private val passwordR = Regex(
        "^(?:придумай|сгенерируй|создай) пароль(?: (?:из )?(\\d{1,2}))?(?: символ\\p{L}*)?$"
    )
    private val eventR = Regex(
        "^(?:добавь|создай|запиши) (?:в календарь|событие|встречу)(?: в календарь)? (.+?) " +
            "(сегодня|завтра|послезавтра)(?: в (\\d{1,2})(?:[: ](\\d{1,2}))?)?$"
    )
    private val months = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря"
    )

    fun handle(raw: String): CommandResult? {
        val t = normalizeCommand(raw)
        if (t.isEmpty()) return null
        return try {
            dialog(t) ?: nearby(t) ?: market(t) ?: storage(t) ?: phoneInfo(t) ?: dice(t) ?:
                pomodoro(t) ?: splitBill(t) ?: daysUntil(t) ?: password(t) ?: tools(t) ?: addEvent(t)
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

    private fun wordNum(w: String): Int? = w.toIntOrNull() ?: when (w) {
        "один" -> 1
        "два", "двоих" -> 2
        "три", "троих" -> 3
        "четыре", "четверых" -> 4
        "пять", "пятерых" -> 5
        else -> null
    }

    private fun daysWord(n: Int): String {
        val m100 = n % 100
        val m10 = n % 10
        return when {
            m100 in 11..14 -> "дней"
            m10 == 1 -> "день"
            m10 in 2..4 -> "дня"
            else -> "дней"
        }
    }

    private fun dialog(t: String): CommandResult? {
        if (t == "включи режим диалога" || t == "запусти режим диалога" || t == "режим диалога") {
            DialogState.enabled = true
            return CommandResult(
                "Режим диалога включён. Я буду слушать после каждого ответа. Скажите «хватит», чтобы выйти."
            )
        }
        if (t == "выключи режим диалога" || t == "отключи режим диалога" ||
            (DialogState.enabled && (t == "хватит" || t == "стоп диалог" || t == "закончить диалог"))
        ) {
            DialogState.enabled = false
            return CommandResult("Режим диалога выключен.")
        }
        return null
    }

    private fun nearby(t: String): CommandResult? {
        val m = nearA.find(t) ?: nearB.find(t) ?: nearC.find(t) ?: return null
        val place = SafetyManager.sanitizeFree(m.groupValues[1], 60)
        if (place.isEmpty()) return null
        val uri = Uri.parse("geo:0,0?q=" + Uri.encode(place))
        return if (launch(Intent(Intent.ACTION_VIEW, uri))) {
            CommandResult("Ищу рядом: $place", speak = false)
        } else {
            CommandResult("Не нашёл приложение с картами.")
        }
    }

    private fun market(t: String): CommandResult? {
        val m = marketR.find(t) ?: return null
        val name = SafetyManager.sanitizeFree(m.groupValues[1], 50)
        if (name.isEmpty()) return null
        val store = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=" + Uri.encode(name) + "&c=apps"))
        if (launch(store)) return CommandResult("Ищу в магазине: $name", speak = false)
        val web = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/search?q=" + Uri.encode(name) + "&c=apps")
        )
        return if (launch(web)) {
            CommandResult("Ищу в магазине: $name", speak = false)
        } else {
            CommandResult("Не удалось открыть магазин приложений.")
        }
    }

    private fun storage(t: String): CommandResult? {
        if (!(t.contains("сколько") &&
                (t.contains("места") || t.contains("свободной памяти") || t.contains("памяти осталось")))
        ) return null
        val st = StatFs(Environment.getDataDirectory().path)
        val free = st.availableBytes / 1_000_000_000.0
        val total = st.totalBytes / 1_000_000_000.0
        val text = String.format(java.util.Locale.US, "%.1f", free).replace('.', ',') +
            " ГБ свободно из " + String.format(java.util.Locale.US, "%.1f", total).replace('.', ',') + " ГБ"
        return CommandResult(text)
    }

    private fun phoneInfo(t: String): CommandResult? {
        val hit = t == "информация о телефоне" || t == "информация об устройстве" ||
            t == "какой у меня телефон" || t == "какая версия андроид" || t == "какой у меня андроид"
        if (!hit) return null
        return CommandResult(
            "Телефон: " + Build.MANUFACTURER + " " + Build.MODEL + ", Android " + Build.VERSION.RELEASE
        )
    }

    private fun dice(t: String): CommandResult? {
        val many = manyDice.find(t)
        if (many != null) {
            val n = wordNum(many.groupValues[1]) ?: return null
            if (n !in 1..10) return CommandResult("Могу бросить от одного до десяти кубиков.")
            val rolls = List(n) { Random.nextInt(6) + 1 }
            return CommandResult("Выпало: " + rolls.joinToString(", ") + ". Сумма " + rolls.sum())
        }
        val sides = sidesDice.find(t)
        if (sides != null) {
            val s = sides.groupValues[1].toIntOrNull() ?: return null
            if (s < 2) return CommandResult("У кубика должно быть хотя бы две грани.")
            return CommandResult("Выпало " + (Random.nextInt(s) + 1) + " из " + s)
        }
        return null
    }

    private fun pomodoro(t: String): CommandResult? {
        val work = t == "помодоро" || t == "запусти помодоро" || t == "включи помодоро" ||
            t == "начни помодоро"
        val rest = t == "короткий перерыв" || t == "перерыв пять минут" || t == "перерыв 5 минут"
        if (!work && !rest) return null
        val seconds = if (work) 1500 else 300
        val label = if (work) "Помодоро: работа" else "Перерыв"
        val intent = Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            .putExtra(AlarmClock.EXTRA_MESSAGE, label)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        return if (launch(intent)) {
            CommandResult(if (work) "Помодоро: 25 минут работы" else "Перерыв 5 минут")
        } else {
            CommandResult("Не нашёл приложение «Часы».")
        }
    }

    private fun splitBill(t: String): CommandResult? {
        val m = splitR.find(t) ?: return null
        val amount = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val n = wordNum(m.groupValues[2]) ?: return null
        if (n < 1) return null
        return CommandResult("Каждому по " + moneyText(amount / n))
    }

    private fun daysUntil(t: String): CommandResult? {
        val m = untilR.find(t) ?: return null
        val day = m.groupValues[1].toIntOrNull() ?: return null
        val month = months.indexOf(m.groupValues[2])
        if (day !in 1..31 || month < 0) return null
        val today = Calendar.getInstance()
        today.set(Calendar.HOUR_OF_DAY, 0)
        today.set(Calendar.MINUTE, 0)
        today.set(Calendar.SECOND, 0)
        today.set(Calendar.MILLISECOND, 0)
        val target = Calendar.getInstance()
        target.set(today.get(Calendar.YEAR), month, day, 0, 0, 0)
        target.set(Calendar.MILLISECOND, 0)
        if (target.before(today)) target.add(Calendar.YEAR, 1)
        val days = Math.round((target.timeInMillis - today.timeInMillis) / 86_400_000.0).toInt()
        return if (days == 0) {
            CommandResult("Это сегодня!")
        } else {
            CommandResult("До $day " + m.groupValues[2] + " осталось $days " + daysWord(days))
        }
    }

    private fun password(t: String): CommandResult? {
        val m = passwordR.find(t) ?: return null
        val len = (m.groupValues[1].toIntOrNull() ?: 14).coerceIn(8, 32)
        val alphabet = "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789!@#%*-_?"
        val rnd = SecureRandom()
        val pwd = buildString {
            repeat(len) { append(alphabet[rnd.nextInt(alphabet.length)]) }
        }
        val clip = ClipData.newPlainText("NEXUS", pwd)
        if (Build.VERSION.SDK_INT >= 33) {
            val extras = PersistableBundle()
            extras.putBoolean("android.content.extra.IS_SENSITIVE", true)
            clip.description.extras = extras
        }
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(clip)
        return CommandResult(
            "Пароль: $pwd\nСкопирован в буфер обмена. Я его не сохраняю и не произношу вслух.",
            speak = false
        )
    }

    private fun tools(t: String): CommandResult? {
        if (t == "включи диктофон" || t == "открой диктофон" || t == "запусти диктофон") {
            return if (launch(Intent(MediaStore.Audio.Media.RECORD_SOUND_ACTION))) {
                CommandResult("Открываю диктофон", speak = false)
            } else {
                CommandResult("Не нашёл приложение диктофона.")
            }
        }
        if (t == "открой загрузки" || t == "покажи загрузки" ||
            t == "открой скачанные файлы" || t == "покажи скачанные файлы"
        ) {
            return if (launch(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))) {
                CommandResult("Открываю загрузки", speak = false)
            } else {
                CommandResult("Не удалось открыть загрузки.")
            }
        }
        return null
    }

    private fun addEvent(t: String): CommandResult? {
        val m = eventR.find(t) ?: return null
        val title = SafetyManager.sanitizeFree(m.groupValues[1], 80)
        if (title.isEmpty()) return null
        val hour = m.groupValues[3].toIntOrNull() ?: 9
        val minute = m.groupValues[4].toIntOrNull() ?: 0
        if (hour > 23 || minute > 59) return CommandResult("Не понял время.")
        val cal = Calendar.getInstance()
        val shift = when (m.groupValues[2]) {
            "завтра" -> 1
            "послезавтра" -> 2
            else -> 0
        }
        cal.add(Calendar.DAY_OF_YEAR, shift)
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val begin = cal.timeInMillis
        val intent = Intent(Intent.ACTION_INSERT)
            .setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, title)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, begin + 3_600_000L)
        return if (launch(intent)) {
            CommandResult("Открываю календарь: $title. Подтвердите сохранение.", speak = false)
        } else {
            CommandResult("Не нашёл приложение календаря.")
        }
    }
}
