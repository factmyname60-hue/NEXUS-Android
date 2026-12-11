package com.nexus.assistant.domain

import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import com.nexus.assistant.safety.SafetyManager

class AppLauncher(private val context: Context) {

    private data class Found(val packageName: String, val label: String)

    fun open(rawQuery: String): CommandResult {
        val query = SafetyManager.sanitizeQuery(rawQuery)
        if (query.isEmpty()) return CommandResult("Какое приложение открыть?")
        val found = find(query, strict = false)
            ?: return CommandResult("Не нашёл приложение «$query».")
        return launch(found)
    }

    fun openIfName(rawQuery: String): CommandResult? {
        val query = SafetyManager.sanitizeQuery(rawQuery)
        if (query.length < 3 || query.split(" ").size > 3) return null
        val found = find(query, strict = true) ?: return null
        return launch(found)
    }

    private fun variants(query: String): List<String> {
        val out = LinkedHashSet<String>()
        out.add(query)
        for (e in Fuzzy.endings) {
            if (query.endsWith(e) && query.length - e.length >= 4) {
                out.add(query.dropLast(e.length))
            }
        }
        return out.toList()
    }

    private fun find(query: String, strict: Boolean): Found? {
        val pm = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps: List<ResolveInfo> = pm.queryIntentActivities(launcher, 0)

        val wanted = LinkedHashMap<String, Boolean>()
        for (v in variants(query)) {
            wanted[v] = false
            for ((key, list) in aliases) {
                if (key == v || (v.length >= 5 && Fuzzy.similarity(key, v) >= 0.8)) {
                    for (a in list) wanted[a] = true
                }
            }
        }

        var best: Found? = null
        var bestScore = 0
        for (ri in apps) {
            val rawLabel = ri.loadLabel(pm).toString()
            val label = rawLabel.lowercase()
            val pkg = ri.activityInfo.packageName.lowercase()
            val words = label.split(" ", "-", "_")
            for ((w, fromAlias) in wanted) {
                if (w.length < 3) continue
                var score = when {
                    label == w -> 5
                    label.startsWith(w) -> 4
                    label.contains(w) -> 2
                    pkg.contains(w) -> 1
                    else -> 0
                }
                if (score < 3 && w.length >= 5) {
                    val sim = maxOf(
                        Fuzzy.similarity(label, w),
                        words.maxOf { Fuzzy.similarity(it, w) }
                    )
                    if (sim >= 0.8) {
                        score = 3
                    } else if (sim >= 0.7 && !strict) {
                        score = maxOf(score, 1)
                    }
                }
                val accepted = if (strict) {
                    score >= 3 || (fromAlias && score >= 2)
                } else {
                    score >= 1
                }
                if (accepted && score > bestScore) {
                    bestScore = score
                    best = Found(ri.activityInfo.packageName, rawLabel)
                }
            }
        }
        return best
    }

    private fun launch(found: Found): CommandResult {
        val intent = context.packageManager.getLaunchIntentForPackage(found.packageName)
            ?: return CommandResult("Не могу открыть «${found.label}».")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            CommandResult("Открываю ${found.label}", speak = false)
        } catch (e: Exception) {
            CommandResult("Не удалось открыть «${found.label}».")
        }
    }

    private val aliases: Map<String, List<String>> = mapOf(
        "телеграм" to listOf("telegram"),
        "телеграмм" to listOf("telegram"),
        "телега" to listOf("telegram"),
        "ватсап" to listOf("whatsapp"),
        "ватсапп" to listOf("whatsapp"),
        "вацап" to listOf("whatsapp"),
        "вотсап" to listOf("whatsapp"),
        "ютуб" to listOf("youtube"),
        "ютьюб" to listOf("youtube"),
        "хром" to listOf("chrome"),
        "гугл" to listOf("google"),
        "инстаграм" to listOf("instagram"),
        "тикток" to listOf("tiktok"),
        "вайбер" to listOf("viber"),
        "опера" to listOf("opera"),
        "вконтакте" to listOf("vk", "вконтакте"),
        "яндекс" to listOf("yandex", "яндекс"),
        "нетфликс" to listOf("netflix"),
        "спотифай" to listOf("spotify"),
        "дискорд" to listOf("discord"),
        "фейсбук" to listOf("facebook"),
        "скайп" to listOf("skype"),
        "зум" to listOf("zoom"),
        "озон" to listOf("ozon"),
        "авито" to listOf("avito"),
        "алиэкспресс" to listOf("aliexpress"),
        "тинькофф" to listOf("tinkoff"),
        "сбербанк" to listOf("sber"),
        "сбер" to listOf("sber"),
        "твиттер" to listOf("twitter"),
        "плеймаркет" to listOf("play", "маркет"),
        "браузер" to listOf("browser", "chrome", "opera"),
        "настройки" to listOf("settings", "настройки"),
        "камера" to listOf("camera", "камера"),
        "галерея" to listOf("gallery", "галерея", "photos"),
        "калькулятор" to listOf("calculator", "калькулятор"),
        "часы" to listOf("clock", "часы"),
        "карты" to listOf("maps", "карты"),
        "почта" to listOf("gmail", "mail", "почта"),
        "контакты" to listOf("contacts", "контакты"),
        "телефон" to listOf("dialer", "phone", "телефон"),
        "сообщения" to listOf("messages", "сообщения"),
        "музыка" to listOf("music", "музыка")
    )
}
