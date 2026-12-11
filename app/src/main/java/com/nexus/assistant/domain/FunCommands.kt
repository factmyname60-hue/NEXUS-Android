package com.nexus.assistant.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.random.Random

object FunCommands {
    private val jokes = listOf(
        "Почему программисты путают Хэллоуин и Рождество? Потому что 31 октября равно 25 декабря.",
        "Сколько программистов нужно, чтобы поменять лампочку? Ни одного, это проблема железа.",
        "Я бы рассказал шутку про UDP, но боюсь, что она до вас не дойдёт.",
        "Мы с Wi-Fi расстались: у нас не было связи.",
        "Кот сел на клавиатуру и написал программу. Работает, только если его погладить.",
        "Хороший ассистент — это когда ты говоришь «потом», а он уже напомнил."
    )

    private val facts = listOf(
        "Мёд практически не портится: съедобный мёд находили в очень древних захоронениях.",
        "У осьминога три сердца.",
        "Венера вращается в сторону, обратную вращению большинства планет, а её сутки длиннее года.",
        "С точки зрения ботаники банан — ягода, а клубника — нет.",
        "Деревьев на Земле больше, чем звёзд в нашей галактике, по современным оценкам.",
        "Температура воздуха в канале молнии может достигать десятков тысяч градусов.",
        "Сердце креветки находится в области головы."
    )

    private val cities = listOf(
        Triple("москв", "Europe/Moscow", "Москве"),
        Triple("лондон", "Europe/London", "Лондоне"),
        Triple("нью", "America/New_York", "Нью-Йорке"),
        Triple("токио", "Asia/Tokyo", "Токио"),
        Triple("париж", "Europe/Paris", "Париже"),
        Triple("берлин", "Europe/Berlin", "Берлине"),
        Triple("пекин", "Asia/Shanghai", "Пекине"),
        Triple("дуба", "Asia/Dubai", "Дубае"),
        Triple("стамбул", "Europe/Istanbul", "Стамбуле"),
        Triple("киев", "Europe/Kiev", "Киеве"),
        Triple("минск", "Europe/Minsk", "Минске"),
        Triple("сидне", "Australia/Sydney", "Сиднее")
    )

    fun handle(raw: String): CommandResult? {
        val t = normalizeCommand(raw)
        if (t.isEmpty()) return null
        return try {
            percent(t) ?: randomNumber(t) ?: choose(t) ?: convert(t) ?: worldTime(t) ?: newYear(t) ?: entertainment(t)
        } catch (e: Exception) {
            CommandResult("Не получилось посчитать.")
        }
    }

    private fun numText(v: Double): String {
        val s = if (Math.abs(v) >= 100) String.format(Locale.US, "%.1f", v) else String.format(Locale.US, "%.2f", v)
        val trimmed = if (s.contains('.')) s.trimEnd('0').trimEnd('.') else s
        return trimmed.replace('.', ',')
    }

    private fun percent(t: String): CommandResult? {
        val m = Regex("(\\d+(?:[.,]\\d+)?)\\s*(?:%|процент\\p{L}*)\\s+от\\s+(\\d+(?:[.,]\\d+)?)").find(t) ?: return null
        val p = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val base = m.groupValues[2].replace(',', '.').toDoubleOrNull() ?: return null
        return CommandResult(numText(p) + " процентов от " + numText(base) + " — это " + numText(p / 100.0 * base))
    }

    private fun randomNumber(t: String): CommandResult? {
        val m = Regex("случайн\\p{L}* число от (\\d+) до (\\d+)").find(t) ?: return null
        val a = m.groupValues[1].toIntOrNull() ?: return null
        val b = m.groupValues[2].toIntOrNull() ?: return null
        if (a > b) return CommandResult("Первое число должно быть меньше второго.")
        return CommandResult("Выпало " + Random.nextInt(a, b + 1))
    }

    private fun choose(t: String): CommandResult? {
        val m = Regex("^выбери(?: между)? (.+?) (?:или|и) (.+)$").find(t) ?: return null
        val pick = if (Random.nextBoolean()) m.groupValues[1] else m.groupValues[2]
        return CommandResult("Я выбираю: $pick")
    }

    private fun unitOf(w: String): String? = when {
        w.startsWith("км") || w.startsWith("километр") -> "km"
        w.startsWith("мил") -> "mi"
        w.startsWith("кг") || w.startsWith("килограмм") -> "kg"
        w.startsWith("фунт") -> "lb"
        w.startsWith("цельс") -> "c"
        w.startsWith("фаренг") -> "f"
        w.startsWith("сантиметр") || w == "см" -> "cm"
        w.startsWith("метр") || w == "м" -> "m"
        w.startsWith("фут") -> "ft"
        w.startsWith("дюйм") -> "in"
        else -> null
    }

    private fun unitLabel(u: String): String = when (u) {
        "km" -> "км"
        "mi" -> "миль"
        "kg" -> "кг"
        "lb" -> "фунтов"
        "c" -> "градусов Цельсия"
        "f" -> "градусов Фаренгейта"
        "m" -> "м"
        "ft" -> "футов"
        "cm" -> "см"
        else -> "дюймов"
    }

    private fun convert(t: String): CommandResult? {
        val m = Regex(
            "(-?\\d+(?:[.,]\\d+)?)\\s*(?:градус\\p{L}*\\s*)?(\\p{L}+)\\s+в\\s+(?:градус\\p{L}*\\s*)?(\\p{L}+)"
        ).find(t) ?: return null
        val v = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val src = unitOf(m.groupValues[2]) ?: return null
        val dst = unitOf(m.groupValues[3]) ?: return null
        val r = when (src to dst) {
            "km" to "mi" -> v * 0.621371
            "mi" to "km" -> v / 0.621371
            "kg" to "lb" -> v * 2.20462
            "lb" to "kg" -> v / 2.20462
            "m" to "ft" -> v * 3.28084
            "ft" to "m" -> v / 3.28084
            "cm" to "in" -> v * 0.393701
            "in" to "cm" -> v / 0.393701
            "c" to "f" -> v * 9.0 / 5.0 + 32.0
            "f" to "c" -> (v - 32.0) * 5.0 / 9.0
            else -> return null
        }
        return CommandResult(numText(v) + " " + unitLabel(src) + " равно " + numText(r) + " " + unitLabel(dst))
    }

    private fun worldTime(t: String): CommandResult? {
        val m = Regex("^(?:сколько времени|который час|время) в ([\\p{L}-]+)$").find(t) ?: return null
        val word = m.groupValues[1]
        val city = cities.firstOrNull { word.startsWith(it.first) }
            ?: return CommandResult("Не знаю такой город. Могу: Москва, Лондон, Нью-Йорк, Токио, Париж, Берлин, Пекин, Дубай, Стамбул, Киев, Минск, Сидней.")
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        fmt.timeZone = TimeZone.getTimeZone(city.second)
        return CommandResult("В " + city.third + " сейчас " + fmt.format(Date()))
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

    private fun newYear(t: String): CommandResult? {
        if (!(t.contains("до нового года") && t.contains("сколько"))) return null
        val now = Calendar.getInstance()
        val ny = Calendar.getInstance()
        ny.set(now.get(Calendar.YEAR) + 1, Calendar.JANUARY, 1, 0, 0, 0)
        val days = ((ny.timeInMillis - now.timeInMillis) / 86_400_000L).toInt()
        return CommandResult("До Нового года осталось $days " + daysWord(days))
    }

    private fun entertainment(t: String): CommandResult? {
        if (t.contains("шутку") || t.contains("анекдот") || t == "пошути") {
            return CommandResult(jokes.random())
        }
        if (t.contains("интересный факт") || t == "расскажи факт" || t == "удиви меня") {
            return CommandResult(facts.random())
        }
        return null
    }
}
