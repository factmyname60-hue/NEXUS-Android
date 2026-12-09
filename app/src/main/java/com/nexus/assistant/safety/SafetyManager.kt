package com.nexus.assistant.safety

import com.nexus.assistant.domain.Command

object SafetyManager {
    fun isAllowed(command: Command): Boolean = when (command) {
        is Command.OpenApp -> true
        Command.ShowTime -> true
        Command.ShowDate -> true
    }

    fun sanitizeQuery(raw: String): String =
        raw.filter { it.isLetterOrDigit() || it == ' ' }.trim().take(40)
}
