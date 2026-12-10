package com.nexus.assistant.domain

sealed interface Command {
    data class OpenApp(val query: String) : Command
    data class OpenSettings(val kind: String) : Command
    data object ShowTime : Command
    data object ShowDate : Command
    data object Battery : Command
    data object Help : Command
    data class Timer(val seconds: Int) : Command
    data class Alarm(val hour: Int, val minute: Int) : Command
    data class Flashlight(val on: Boolean) : Command
    data class Volume(val up: Boolean) : Command
    data class WebSearch(val query: String) : Command
    data class Navigate(val place: String) : Command
    data class Calc(val a: Double, val op: Char, val b: Double) : Command
    data object Coin : Command
    data class Dice(val sides: Int) : Command
    data class Remember(val text: String) : Command
    data object Recall : Command
}

object CommandParser {
    private val fillers = setOf(
        "нексус", "nexus", "эй", "хей", "hey", "пожалуйста", "мне", "приложение", "app"
    )
    private val openVerbs = setOf("открой", "открыть", "запусти", "запустить", "open", "launch")
    private val timePhrases = listOf(
        "сколько времени", "который час", "сколько сейчас времени", "what time"
    )
    private val datePhrases = listOf(
        "какое число", "какое сегодня число", "какая дата", "какая сегодня дата",
        "какой сегодня день", "what date"
    )
    private val numberWords = mapOf(
        "ноль" to 0, "один" to 1, "одну" to 1, "одна" to 1, "два" to 2, "две" to 2,
        "три" to 3, "четыре" to 4, "пять" to 5, "шесть" to 6, "семь" to 7, "восемь" to 8,
        "девять" to 9, "десять" to 10, "одиннадцать" to 11, "двенадцать" to 12,
        "тринадцать" to 13, "четырнадцать" to 14, "пятнадцать" to 15, "шестнадцать" to 16,
        "семнадцать" to 17, "восемнадцать" to 18, "девятнадцать" to 19, "двадцать" to 20,
        "тридцать" to 30, "сорок" to 40, "пятьдесят" to 50, "шестьдесят" to 60
    )
    private val calcRegex = Regex(
        """(-?\d+(?:[.,]\d+)?)\s*(\+|-|\*|/|:|x|х|плюс|минус|умножить на|помножить на|умножить|разделить на|поделить на|разделить|поделить)\s*(-?\d+(?:[.,]\d+)?)"""
    )
    private val durationRegex =
        Regex("""(\d+)\s*(секунд\p{L}*|сек\p{L}*|минут\p{L}*|мин\p{L}*|час\p{L}*)""")

    private fun digitize(tokens: List<String>): List<String> {
        val out = ArrayList<String>()
        var i = 0
        while (i < tokens.size) {
            val n = numberWords[tokens[i]]
            if (n != null) {
                var value = n
                if (n >= 20 && n % 10 == 0 && i + 1 < tokens.size) {
                    val next = numberWords[tokens[i + 1]]
                    if (next != null && next in 1..9) {
                        value = n + next
                        i++
                    }
                }
                out.add(value.toString())
            } else {
                out.add(tokens[i])
            }
            i++
        }
        return out
    }

    private fun opOf(s: String): Char = when (s) {
        "+", "плюс" -> '+'
        "-", "минус" -> '-'
        "*", "x", "х", "умножить на", "умножить", "помножить на" -> '*'
        else -> '/'
    }

    private fun parseCalc(lower: String): Command? {
        val prepared = digitize(lower.replace(Regex("\\s+"), " ").split(" ")).joinToString(" ")
        val m = calcRegex.find(prepared) ?: return null
        val a = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val b = m.groupValues[3].replace(',', '.').toDoubleOrNull() ?: return null
        return Command.Calc(a, opOf(m.groupValues[2]), b)
    }

    private fun parseDurationSeconds(text: String): Int? {
        if (text.contains("полчаса")) return 1800
        var total = 0
        var found = false
        for (m in durationRegex.findAll(text)) {
            val n = m.groupValues[1].toIntOrNull() ?: continue
            val unit = m.groupValues[2]
            total += when {
                unit.startsWith("сек") -> n
                unit.startsWith("мин") -> n * 60
                else -> n * 3600
            }
            found = true
        }
        return if (found && total in 1..86400) total else null
    }

    private fun parseAlarm(text: String): Command? {
        val numbers = Regex("\\d+").findAll(text).map { it.value.toInt() }.toList()
        if (numbers.isEmpty()) return null
        var hour = numbers[0]
        val minute = numbers.getOrNull(1) ?: 0
        val pm = text.contains("вечера") || text.contains("дня") || text.contains("после обеда")
        if (pm && hour in 1..11) hour += 12
        if (text.contains("утра") && hour == 12) hour = 0
        if (hour > 23 || minute > 59) return null
        return Command.Alarm(hour, minute)
    }

    fun parse(raw: String): Command? {
        val lower = raw.lowercase().trim()
        val cleaned = lower.replace(Regex("[^\\p{L}\\p{N} ]"), " ")
            .replace(Regex("\\s+"), " ").trim()
        val tokens = digitize(cleaned.split(" ").filter { it.isNotEmpty() && it !in fillers })
        if (tokens.isEmpty()) return null
        val text = tokens.joinToString(" ")

        if (Regex("сколько будет|посчитай|реши|вычисли|calculate").containsMatchIn(lower)) {
            parseCalc(lower)?.let { return it }
        }

        Regex("(?i)запомни(?:ть)?\\s*(?:что\\s+)?(.+)").find(raw.trim())?.let {
            val t = it.groupValues[1].trim()
            if (t.isNotEmpty()) return Command.Remember(t)
        }

        if (text.contains("что ты умеешь") || text == "помощь" || text == "команды") {
            return Command.Help
        }
        if (timePhrases.any { text.contains(it) } || text == "время") return Command.ShowTime
        if (datePhrases.any { text.contains(it) } || text == "дата") return Command.ShowDate
        if (text.contains("заряд") || text.contains("батаре")) return Command.Battery

        if (text.contains("фонарик") || text.contains("фонарь")) {
            val off = listOf("выключи", "выключить", "погаси", "отключи", "отключить")
                .any { text.contains(it) }
            return Command.Flashlight(!off)
        }

        if (tokens.contains("громче") || text.contains("прибавь звук") ||
            text.contains("увеличь громкость") || text.contains("добавь громкость")
        ) return Command.Volume(true)
        if (tokens.contains("тише") || text.contains("убавь звук") ||
            text.contains("уменьши громкость")
        ) return Command.Volume(false)

        if (text.contains("таймер")) {
            parseDurationSeconds(text)?.let { return Command.Timer(it) }
        }
        if (text.contains("будильник")) {
            parseAlarm(text)?.let { return it }
        }

        if (text.contains("что ты помнишь") || text.contains("что ты запомнил") ||
            text.contains("что запомнил") || text.contains("мои заметки")
        ) return Command.Recall

        val searchVerbs = listOf(
            "найди в интернете", "найди в гугле", "поищи в интернете", "поищи в гугле",
            "найди", "поищи", "загугли", "гугли"
        )
        for (v in searchVerbs) {
            if (text.startsWith("$v ")) {
                val q = text.removePrefix("$v ").trim()
                if (q.isNotEmpty()) return Command.WebSearch(q)
            }
        }

        val navPrefixes = listOf(
            "проложи маршрут до ", "проложи маршрут в ", "построй маршрут до ",
            "маршрут до ", "как доехать до ", "как добраться до ", "навигация до "
        )
        for (p in navPrefixes) {
            if (text.startsWith(p)) {
                val place = text.removePrefix(p).trim()
                if (place.isNotEmpty()) return Command.Navigate(place)
            }
        }

        if (text.contains("монетк") || text.contains("орел или решка") ||
            text.contains("орёл или решка")
        ) return Command.Coin
        if (text.contains("кубик")) return Command.Dice(6)

        val wantsSettings = tokens.any {
            it in openVerbs || it == "включи" || it == "выключи" ||
                it == "настрой" || it == "настройки"
        }
        if (wantsSettings) {
            if (text.contains("вайфай") || text.contains("wifi") ||
                text.contains("вай фай") || text.contains("wi fi")
            ) return Command.OpenSettings("wifi")
            if (text.contains("блютуз") || text.contains("блютус") || text.contains("bluetooth")) {
                return Command.OpenSettings("bluetooth")
            }
        }

        if (tokens.size >= 2 && tokens[0] in openVerbs) {
            return Command.OpenApp(tokens.drop(1).joinToString(" "))
        }
        return null
    }
}
