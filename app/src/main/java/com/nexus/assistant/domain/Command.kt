package com.nexus.assistant.domain

sealed interface Command {
    data class OpenApp(val query: String) : Command
    data object ShowTime : Command
    data object ShowDate : Command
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

    fun parse(raw: String): Command? {
        val cleaned = raw.lowercase()
            .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        val tokens = cleaned.split(" ").filter { it.isNotEmpty() && it !in fillers }
        if (tokens.isEmpty()) return null
        val text = tokens.joinToString(" ")
        if (timePhrases.any { text.contains(it) } || text == "время") return Command.ShowTime
        if (datePhrases.any { text.contains(it) } || text == "дата") return Command.ShowDate
        if (tokens.size >= 2 && tokens[0] in openVerbs) {
            return Command.OpenApp(tokens.drop(1).joinToString(" "))
        }
        return null
    }
}
