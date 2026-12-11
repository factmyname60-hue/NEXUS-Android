package com.nexus.assistant.domain

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import com.nexus.assistant.memory.MemoryStore
import com.nexus.assistant.safety.SafetyManager
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.random.Random

fun moneyText(v: Double): String {
    if (v == Math.floor(v) && Math.abs(v) < 1e12) return v.toLong().toString()
    return String.format(Locale.US, "%.2f", v).replace('.', ',')
}

class ListStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("nexus_lists", Context.MODE_PRIVATE)

    fun get(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun put(key: String, items: List<String>) {
        val arr = JSONArray()
        for (i in items) arr.put(i)
        prefs.edit().putString(key, arr.toString()).apply()
    }
}

class OrganizerCommands(private val context: Context) {
    private val lists = ListStore(context)
    private val memory = MemoryStore(context)

    private val addA = Regex("^(?:добавь|запиши|внеси) (?:в )?(?:список )?(?:покупок|покупки) (.+)$")
    private val addB = Regex("^(?:добавь|запиши|внеси) (.+?) (?:в )?(?:список )?(?:покупок|покупки)$")
    private val removeR = Regex("^(?:убери|удали|вычеркни) (.+?) (?:из списка покупок|из покупок)$")
    private val expenseAdd = Regex(
        "^(?:запиши|добавь|внеси) (?:расход|трату)\\s+(\\d+(?:[.,]\\d+)?)" +
            "(?: (?:рублей|рубля|рубль|руб|р|долларов|евро|гривен|тенге))?(?: на (.+))?$"
    )
    private val spentR = Regex(
        "^сколько я потратил(?: (сегодня|за сегодня|за неделю|за месяц|за всё время|за все время))?$"
    )

    fun handle(raw: String): CommandResult? {
        val t = normalizeCommand(raw)
        if (t.isEmpty()) return null
        return try {
            shopping(t) ?: expenses(t) ?: briefing(t) ?: smallTalk(t) ?: shareNotes(t)
        } catch (e: Exception) {
            CommandResult("Не получилось выполнить команду.")
        }
    }

    private fun share(text: String): Boolean {
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, text)
        val chooser = Intent.createChooser(send, "NEXUS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun items(text: String): List<String> =
        text.split(Regex("\\s*(?:,| и )\\s*"))
            .map { SafetyManager.sanitizeFree(it, 60) }
            .filter { it.isNotEmpty() }

    private fun shopping(t: String): CommandResult? {
        val add = addA.find(t) ?: addB.find(t)
        if (add != null) {
            val fresh = items(add.groupValues[1])
            if (fresh.isEmpty()) return null
            if (fresh.any { SafetyManager.isSensitive(it) }) {
                return CommandResult("Такое я не сохраняю.")
            }
            val cur = lists.get("shopping").toMutableList()
            for (n in fresh) {
                if (n !in cur) cur.add(n)
            }
            lists.put("shopping", cur.takeLast(100))
            return CommandResult("Добавил в список покупок: " + fresh.joinToString(", "))
        }
        if (t == "что в списке покупок" || t == "покажи список покупок" ||
            t == "список покупок" || t == "что купить" || t == "что нужно купить"
        ) {
            val cur = lists.get("shopping")
            return if (cur.isEmpty()) {
                CommandResult("Список покупок пуст.")
            } else {
                CommandResult("В списке покупок: " + cur.joinToString(", "))
            }
        }
        val rem = removeR.find(t)
        if (rem != null) {
            val x = rem.groupValues[1]
            val cur = lists.get("shopping").toMutableList()
            val before = cur.size
            cur.removeAll { item -> item == x || item.contains(x) }
            lists.put("shopping", cur)
            return if (cur.size < before) {
                CommandResult("Убрал из списка: $x")
            } else {
                CommandResult("Не нашёл в списке: $x")
            }
        }
        if (t == "очисти список покупок" || t == "удали список покупок" ||
            t == "очисти весь список покупок"
        ) {
            lists.put("shopping", emptyList())
            return CommandResult("Список покупок очищен.")
        }
        if (t == "отправь список покупок" || t == "поделись списком покупок" ||
            t == "перешли список покупок"
        ) {
            val cur = lists.get("shopping")
            if (cur.isEmpty()) return CommandResult("Список покупок пуст.")
            return if (share(cur.joinToString("\n"))) {
                CommandResult("Выберите, куда отправить список.", speak = false)
            } else {
                CommandResult("Не удалось открыть меню отправки.")
            }
        }
        return null
    }

    private fun startOfDay(): Calendar {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c
    }

    private fun expenses(t: String): CommandResult? {
        val add = expenseAdd.find(t)
        if (add != null) {
            val amount = add.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
            val cat = SafetyManager.sanitizeFree(add.groupValues[2].ifEmpty { "разное" }, 40)
            val cur = lists.get("expenses").toMutableList()
            cur.add(System.currentTimeMillis().toString() + "|" + amount + "|" + cat)
            lists.put("expenses", cur.takeLast(500))
            return CommandResult("Записал расход " + moneyText(amount) + " на " + cat)
        }
        val sp = spentR.find(t)
        if (sp != null) {
            val period = sp.groupValues[1].ifEmpty { "сегодня" }
            val start: Long
            val label: String
            if (period.endsWith("сегодня")) {
                start = startOfDay().timeInMillis
                label = "сегодня"
            } else if (period.contains("недел")) {
                start = System.currentTimeMillis() - 7L * 86_400_000L
                label = "за неделю"
            } else if (period.contains("месяц")) {
                val c = startOfDay()
                c.set(Calendar.DAY_OF_MONTH, 1)
                start = c.timeInMillis
                label = "в этом месяце"
            } else {
                start = 0L
                label = "за всё время"
            }
            var sum = 0.0
            var count = 0
            for (line in lists.get("expenses")) {
                val parts = line.split("|")
                if (parts.size < 3) continue
                val ts = parts[0].toLongOrNull() ?: continue
                val amount = parts[1].toDoubleOrNull() ?: continue
                if (ts >= start) {
                    sum += amount
                    count++
                }
            }
            return if (count == 0) {
                CommandResult("Расходов $label пока нет.")
            } else {
                CommandResult("Расходы $label: " + moneyText(sum) + " (записей: $count)")
            }
        }
        if (t == "покажи расходы" || t == "последние расходы" || t == "прочитай расходы") {
            val last = lists.get("expenses").takeLast(5).mapNotNull { line ->
                val p = line.split("|")
                if (p.size >= 3) {
                    val a = p[1].toDoubleOrNull()
                    if (a != null) moneyText(a) + " — " + p[2] else null
                } else {
                    null
                }
            }
            return if (last.isEmpty()) {
                CommandResult("Расходов пока нет.")
            } else {
                CommandResult("Последние расходы: " + last.joinToString("; "))
            }
        }
        return null
    }

    private fun briefing(t: String): CommandResult? {
        if (t != "утренняя сводка" && t != "сводка" && t != "сводка дня" &&
            t != "доброе утро" && t != "что у меня сегодня"
        ) return null
        val now = Date()
        val day = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now)
        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val shop = lists.get("shopping").size
        val notes = memory.all().size
        val greet = if (t == "доброе утро") "Доброе утро! " else ""
        return CommandResult(
            greet + "Сегодня $day, сейчас $time. Заряд $level%. " +
                "В списке покупок: $shop. Заметок в памяти: $notes."
        )
    }

    private fun pick(vararg variants: String): CommandResult =
        CommandResult(variants[Random.nextInt(variants.size)])

    private fun smallTalk(t: String): CommandResult? = when (t) {
        "привет", "здравствуй", "здравствуйте", "хай", "добрый день", "добрый вечер" ->
            pick("Здравствуйте! Чем помочь?", "Привет! Я слушаю.")
        "как дела", "как ты", "как жизнь", "как поживаешь" ->
            pick("Всё отлично, готов помогать.", "Хорошо, спасибо! А у вас?")
        "спасибо", "большое спасибо", "благодарю" ->
            pick("Пожалуйста!", "Всегда рад помочь.")
        "как тебя зовут", "кто ты", "ты кто" ->
            CommandResult("Я Нексус, ваш персональный ассистент.")
        "спокойной ночи", "доброй ночи" ->
            CommandResult("Спокойной ночи! Хороших снов.")
        "молодец", "ты молодец", "ты умный", "умница" ->
            pick("Спасибо, стараюсь.", "Приятно слышать.")
        "пока", "до свидания", "до встречи" ->
            pick("До встречи!", "Пока! Зовите, если понадоблюсь.")
        else -> null
    }

    private fun shareNotes(t: String): CommandResult? {
        if (t != "отправь заметки" && t != "поделись заметками" && t != "перешли заметки" &&
            t != "отправь записи"
        ) return null
        val all = memory.all()
        if (all.isEmpty()) return CommandResult("Заметок пока нет.")
        return if (share(all.joinToString("\n"))) {
            CommandResult("Выберите, куда отправить заметки.", speak = false)
        } else {
            CommandResult("Не удалось открыть меню отправки.")
        }
    }
}
