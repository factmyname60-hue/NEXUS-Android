package com.nexus.assistant.safety

import com.nexus.assistant.domain.Command

object SafetyManager {
    fun isAllowed(command: Command): Boolean = when (command) {
        is Command.OpenApp,
        is Command.OpenSettings,
        Command.ShowTime,
        Command.ShowDate,
        Command.Battery,
        Command.Help,
        is Command.Timer,
        is Command.Alarm,
        is Command.Flashlight,
        is Command.Volume,
        is Command.WebSearch,
        is Command.Navigate,
        is Command.Calc,
        Command.Coin,
        is Command.Dice,
        is Command.Remember,
        Command.Recall -> true
    }

    fun sanitizeQuery(raw: String): String =
        raw.filter { it.isLetterOrDigit() || it == ' ' }.trim().take(40)

    fun sanitizeFree(raw: String, max: Int): String =
        raw.filter { !it.isISOControl() }.trim().take(max)

    fun isSensitive(text: String): Boolean {
        val t = text.lowercase()
        val words = listOf(
            "пароль", "password", "cvv", "cvc", "пин код", "пин-код", "номер карты", "паспорт"
        )
        if (words.any { t.contains(it) }) return true
        return t.filter { it.isDigit() }.length >= 12
    }
}
