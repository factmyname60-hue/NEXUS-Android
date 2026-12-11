package com.nexus.assistant.domain

import java.util.Locale

fun normalizeCommand(raw: String): String {
    val cleaned = raw.lowercase(Locale.ROOT)
        .replace(Regex(",(?!\\d)"), " ")
        .replace(Regex("\\.(?!\\d)"), " ")
        .replace(Regex("[^\\p{L}\\p{N}\\s.,:%+-]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
    return cleaned
        .replace(Regex("^(эй |хей )?(нексус |nexus )?"), "")
        .replace(" пожалуйста", "")
        .trim()
}
