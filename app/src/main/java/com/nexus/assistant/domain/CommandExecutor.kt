package com.nexus.assistant.domain

import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import com.nexus.assistant.safety.SafetyManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CommandResult(val text: String, val speak: Boolean = true)

class CommandExecutor(private val context: Context) {

    fun handle(text: String): CommandResult? {
        val command = CommandParser.parse(text) ?: return null
        if (!SafetyManager.isAllowed(command)) {
            return CommandResult("Это действие запрещено правилами безопасности.")
        }
        return when (command) {
            is Command.OpenApp -> openApp(command.query)
            Command.ShowTime -> CommandResult(
                "Сейчас " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            )
            Command.ShowDate -> CommandResult(
                "Сегодня " + SimpleDateFormat("d MMMM yyyy, EEEE", Locale.getDefault()).format(Date())
            )
        }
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
            for (w in wanted) {
                if (w.length < 3) continue
                val score = when {
                    label == w -> 4
                    label.startsWith(w) -> 3
                    label.contains(w) -> 2
                    packageName.lowercase().contains(w) -> 1
                    else -> 0
                }
                if (score > bestScore) {
                    bestScore = score
                    bestPackage = packageName
                    bestLabel = rawLabel
                }
            }
        }

        val target = bestPackage ?: return CommandResult("Не нашёл приложение «$query».")
        val intent = pm.getLaunchIntentForPackage(target)
            ?: return CommandResult("Не могу открыть «$bestLabel».")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            CommandResult("Открываю $bestLabel", speak = false)
        } catch (e: Exception) {
            CommandResult("Не удалось открыть «$bestLabel».")
        }
    }

    private fun expand(query: String): List<String> {
        val aliases = mapOf(
            "телеграм" to listOf("telegram"),
            "телеграмм" to listOf("telegram"),
            "ватсап" to listOf("whatsapp"),
            "ватсапп" to listOf("whatsapp"),
            "вацап" to listOf("whatsapp"),
            "вотсап" to listOf("whatsapp"),
            "ютуб" to listOf("youtube"),
            "хром" to listOf("chrome"),
            "гугл" to listOf("google"),
            "инстаграм" to listOf("instagram"),
            "тикток" to listOf("tiktok"),
            "вайбер" to listOf("viber"),
            "опера" to listOf("opera"),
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
        return listOf(query) + (aliases[query] ?: emptyList())
    }
}
