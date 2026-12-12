package com.nexus.assistant.domain

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.net.Uri
import android.os.Build
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GadgetCommands(private val context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("nexus_gadgets", Context.MODE_PRIVATE)

    private val stopWords = setOf(
        "стоп", "хватит", "тихо", "замолчи", "выключи", "отбой", "выключи сигнал",
        "выключи звук", "я нашел", "я нашёл", "нашел", "нашёл", "нашел телефон", "нашёл телефон",
        "я нашел телефон", "я нашёл телефон"
    )
    private val findWords = setOf(
        "где ты", "ты где", "найди телефон", "найди мой телефон", "где мой телефон",
        "я потерял телефон", "потерял телефон", "я потеряла телефон", "потеряла телефон",
        "позови телефон", "заставь телефон звонить"
    )
    private val compassWords = setOf(
        "где север", "компас", "покажи компас", "в какую сторону я смотрю",
        "куда смотрит телефон", "куда направлен телефон", "где находится север",
        "определи направление"
    )
    private val noiseWords = setOf(
        "насколько шумно", "насколько тут шумно", "какой уровень шума", "измерь шум",
        "измерь уровень шума", "шумомер", "тут шумно"
    )
    private val stepStart = setOf(
        "начни считать шаги", "начни отсчет шагов", "начни отсчёт шагов", "считай шаги",
        "сбрось шаги", "обнули шаги", "начать считать шаги"
    )
    private val stepAsk = setOf(
        "сколько шагов", "сколько я прошел", "сколько я прошёл", "сколько шагов я прошел",
        "сколько шагов я прошёл", "мои шаги", "шаги"
    )
    private val dirNames = listOf(
        "север", "северо-восток", "восток", "юго-восток",
        "юг", "юго-запад", "запад", "северо-запад"
    )

    fun handle(raw: String): CommandResult? {
        val t = normalizeCommand(raw)
        if (t.isEmpty()) return null
        return try {
            findPhone(t) ?: compass(t) ?: noise(t) ?: steps(t)
        } catch (e: Exception) {
            CommandResult("Не получилось выполнить команду.")
        }
    }

    private fun findPhone(t: String): CommandResult? {
        if (FindPhone.isActive() && t in stopWords) {
            FindPhone.stop()
            return CommandResult("Сигнал выключен.", speak = false)
        }
        if (t in findWords) {
            return if (FindPhone.start(context)) {
                CommandResult(
                    "Я здесь! Включил громкий сигнал и вспышку. Они выключатся сами через минуту, " +
                        "или скажите «стоп», или откройте приложение.",
                    speak = false
                )
            } else {
                CommandResult("Не получилось включить сигнал.")
            }
        }
        return null
    }

    private fun compass(t: String): CommandResult? {
        if (t !in compassWords) return null
        if (!SensorTools.hasSensor(context, Sensor.TYPE_ROTATION_VECTOR)) {
            return CommandResult("На этом телефоне нет датчика ориентации.")
        }
        val az = SensorTools.azimuth(context) ?: return CommandResult("Датчик не ответил.")
        val idx = ((az + 22.5f) / 45f).toInt() % 8
        return CommandResult(
            "Верхний край телефона направлен на " + dirNames[idx] + " (" + az.toInt() +
                "° от магнитного севера). Держите телефон ровно, экраном вверх."
        )
    }

    private fun noise(t: String): CommandResult? {
        if (t !in noiseWords) return null
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return CommandResult(
                "Нужно разрешение на микрофон. Нажмите кнопку микрофона на главном экране и разрешите его."
            )
        }
        val db = SensorTools.noiseDbfs(context)
            ?: return CommandResult("Не удалось измерить: микрофон занят. Попробуйте из приложения.")
        val label = when {
            db < -55.0 -> "тихо"
            db < -40.0 -> "обычный фон"
            db < -28.0 -> "шумно"
            else -> "очень шумно"
        }
        return CommandResult("Вокруг $label (приблизительно, без калибровки).")
    }

    private fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:" + context.packageName)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
        }
    }

    private fun steps(t: String): CommandResult? {
        val isStart = t in stepStart
        if (!isStart && t !in stepAsk) return null
        if (!SensorTools.hasSensor(context, Sensor.TYPE_STEP_COUNTER)) {
            return CommandResult("На этом телефоне нет датчика шагов.")
        }
        if (Build.VERSION.SDK_INT >= 29 &&
            context.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            openAppSettings()
            return CommandResult(
                "Разрешите «Физическая активность» для NEXUS в настройках приложения и повторите команду.",
                speak = false
            )
        }
        val now = SensorTools.stepCounter(context)
        if (now < 0) return CommandResult("Датчик шагов не ответил, попробуйте ещё раз.")
        if (isStart) {
            prefs.edit().putLong("base", now).putLong("since", System.currentTimeMillis()).apply()
            return CommandResult("Отсчёт шагов начат. Спросите «сколько шагов», когда захотите.")
        }
        if (!prefs.contains("base")) {
            return CommandResult("Сначала скажите «начни считать шаги».")
        }
        val base = prefs.getLong("base", 0L)
        if (now < base) {
            prefs.edit().remove("base").apply()
            return CommandResult(
                "Телефон перезагружался, отсчёт сбросился. Скажите «начни считать шаги» заново."
            )
        }
        val since = SimpleDateFormat("d MMMM, HH:mm", Locale.getDefault())
            .format(Date(prefs.getLong("since", System.currentTimeMillis())))
        return CommandResult("Шагов с $since: " + (now - base))
    }
}
