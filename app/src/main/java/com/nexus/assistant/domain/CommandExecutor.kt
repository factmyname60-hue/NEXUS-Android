package com.nexus.assistant.domain

import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.AlarmClock
import android.provider.Settings
import com.nexus.assistant.memory.MemoryStore
import com.nexus.assistant.safety.SafetyManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

data class CommandResult(val text: String, val speak: Boolean = true)

class CommandExecutor(private val context: Context) {
    private val memory = MemoryStore(context)

    fun handle(text: String): CommandResult? {
        val command = CommandParser.parse(text) ?: return null
        if (!SafetyManager.isAllowed(command)) {
            return CommandResult("Это действие запрещено правилами безопасности.")
        }
        return try {
            run(command)
        } catch (e: Exception) {
            CommandResult("Не получилось выполнить команду.")
        }
    }

    private fun run(command: Command): CommandResult = when (command) {
        is Command.OpenApp -> openApp(command.query)
        is Command.OpenSettings -> openSettings(command.kind)
        Command.ShowTime -> CommandResult("Сейчас " + fmt("HH:mm"))
        Command.ShowDate -> CommandResult("Сегодня " + fmt("d MMMM yyyy, EEEE"))
        Command.Battery -> battery()
        Command.Help -> CommandResult(
            "Я умею: открывать приложения, говорить время и дату, ставить таймер и будильник, " +
                "включать фонарик, менять громкость, искать в интернете, прокладывать маршрут, " +
                "считать, бросать монетку и кубик, запоминать заметки."
        )
        is Command.Timer -> timer(command.seconds)
        is Command.Alarm -> alarm(command.hour, command.minute)
        is Command.Flashlight -> flashlight(command.on)
        is Command.Volume -> volume(command.up)
        is Command.WebSearch -> webSearch(command.query)
        is Command.Navigate -> navigate(command.place)
        is Command.Calc -> calc(command)
        Command.Coin -> CommandResult(if (Random.nextBoolean()) "Орёл" else "Решка")
        is Command.Dice -> CommandResult("Выпало " + (Random.nextInt(command.sides) + 1))
        is Command.Remember -> remember(command.text)
        Command.Recall -> recall()
    }

    private fun fmt(pattern: String): String =
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date())

    private fun launch(intent: Intent): Boolean {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun battery(): CommandResult {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val suffix = if (bm.isCharging) ", идёт зарядка" else ""
        return CommandResult("Заряд $level%$suffix")
    }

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

    private fun timer(seconds: Int): CommandResult {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            .putExtra(AlarmClock.EXTRA_MESSAGE, "NEXUS")
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        return if (launch(intent)) {
            CommandResult("Таймер на " + durationText(seconds))
        } else {
            CommandResult("Не нашёл приложение «Часы» для таймера.")
        }
    }

    private fun alarm(hour: Int, minute: Int): CommandResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR, hour)
            .putExtra(AlarmClock.EXTRA_MINUTES, minute)
            .putExtra(AlarmClock.EXTRA_MESSAGE, "NEXUS")
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        val label = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
        return if (launch(intent)) {
            CommandResult("Будильник на $label")
        } else {
            CommandResult("Не нашёл приложение «Часы» для будильника.")
        }
    }

    private fun flashlight(on: Boolean): CommandResult {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = cm.cameraIdList.firstOrNull {
            cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return CommandResult("На этом телефоне нет вспышки.")
        cm.setTorchMode(id, on)
        return CommandResult(if (on) "Фонарик включён" else "Фонарик выключен", speak = false)
    }

    private fun volume(up: Boolean): CommandResult {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI
        )
        return CommandResult(if (up) "Громче" else "Тише", speak = false)
    }

    private fun webSearch(query: String): CommandResult {
        val q = SafetyManager.sanitizeFree(query, 100)
        val uri = Uri.parse("https://www.google.com/search?q=" + Uri.encode(q))
        return if (launch(Intent(Intent.ACTION_VIEW, uri))) {
            CommandResult("Ищу: $q", speak = false)
        } else {
            CommandResult("Не нашёл браузер.")
        }
    }

    private fun navigate(place: String): CommandResult {
        val p = SafetyManager.sanitizeFree(place, 100)
        val uri = Uri.parse("geo:0,0?q=" + Uri.encode(p))
        return if (launch(Intent(Intent.ACTION_VIEW, uri))) {
            CommandResult("Открываю карту: $p", speak = false)
        } else {
            CommandResult("Не нашёл приложение с картами.")
        }
    }

    private fun openSettings(kind: String): CommandResult {
        val action = if (kind == "bluetooth") {
            Settings.ACTION_BLUETOOTH_SETTINGS
        } else {
            Settings.ACTION_WIFI_SETTINGS
        }
        val name = if (kind == "bluetooth") "Bluetooth" else "Wi-Fi"
        return if (launch(Intent(action))) {
            CommandResult("Открываю настройки $name", speak = false)
        } else {
            CommandResult("Не удалось открыть настройки.")
        }
    }

    private fun num(v: Double): String {
        if (v == Math.floor(v) && Math.abs(v) < 1e12) return v.toLong().toString()
        return String.format(Locale.getDefault(), "%.4f", v).trimEnd('0').trimEnd(',', '.')
    }

    private fun opWord(op: Char): String = when (op) {
        '+' -> "плюс"
        '-' -> "минус"
        '*' -> "умножить на"
        else -> "разделить на"
    }

    private fun calc(c: Command.Calc): CommandResult {
        if (c.op == '/' && c.b == 0.0) return CommandResult("На ноль делить нельзя.")
        val r = when (c.op) {
            '+' -> c.a + c.b
            '-' -> c.a - c.b
            '*' -> c.a * c.b
            else -> c.a / c.b
        }
        return CommandResult("${num(c.a)} ${opWord(c.op)} ${num(c.b)} равно ${num(r)}")
    }

    private fun remember(raw: String): CommandResult {
        val t = SafetyManager.sanitizeFree(raw, 200)
        if (SafetyManager.isSensitive(t)) {
            return CommandResult("Такое (пароли, номера карт и документов) я не сохраняю.")
        }
        memory.add(t)
        return CommandResult("Запомнил: $t")
    }

    private fun recall(): CommandResult {
        val items = memory.all()
        if (items.isEmpty()) return CommandResult("Пока ничего не запомнил.")
        return CommandResult("Я помню: " + items.takeLast(5).joinToString("; "))
    }

    private fun openApp(rawQuery: String): CommandResult {
        val query = SafetyManager.sanitizeQuery(rawQuery)
        if (query.isEmpty()) return CommandResult("Какое приложение открыть?")
        val pm = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps: List<ResolveInfo> = pm.queryIntentActivities(launcher, 0)
        val wanted = expand(query)

        var bestPackage: String? = null
        var bestLabel = ""
        var bestScore = 0
        for (ri in apps) {
            val rawLabel = ri.loadLabel(pm).toString()
            val label = rawLabel.lowercase()
            val packageName = ri.activityInfo.packageName
          
cd ~/NEXUS-Android
B=app/src/main/java/com/nexus/assistant

cat > $B/service/WakePrefs.kt <<'EOF'
package com.nexus.assistant.service

import android.content.Context

object WakePrefs {
    private fun p(c: Context) =
        c.applicationContext.getSharedPreferences("nexus_wake", Context.MODE_PRIVATE)

    fun offListen(c: Context): Boolean = p(c).getBoolean("off_listen", false)
    fun chargeOnly(c: Context): Boolean = p(c).getBoolean("charge_only", true)

    fun setOffListen(c: Context, v: Boolean) {
        p(c).edit().putBoolean("off_listen", v).apply()
    }

    fun setChargeOnly(c: Context, v: Boolean) {
        p(c).edit().putBoolean("charge_only", v).apply()
    }
}
