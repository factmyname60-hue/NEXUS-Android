package com.nexus.assistant.domain

import android.content.Context

class SmartCommands(context: Context) {
    private val more = MoreCommands(context)
    private val gadgets = GadgetCommands(context)
    private val chat = ChatEngine(context)
    private val organizer = OrganizerCommands(context)
    private val device = DeviceCommands(context)
    private val exact = CommandExecutor(context)
    private val launcher = AppLauncher(context)

    private val strongOpen = Regex(
        "^(?:стартуй|зайди в|зайди на|войди в|перейди в|перейди на|хочу открыть|хочу запустить|" +
            "можешь открыть|можешь запустить|покажи приложение|включи приложение|" +
            "открой приложение|запусти приложение) (.+)$"
    )

    private val weakOpen = Regex(
        "^(?:включи|давай|вруби|покажи|вызови|мне нужен|мне нужна|мне нужно|нужен|нужна) (.+)$"
    )

    private val rules: List<Pair<Regex, String>> = listOf(
        Regex("^(?:скажи |подскажи |скажи мне )?(?:который сейчас час|сколько сейчас времени|сколько сейчас время|сколько время|время сейчас|текущее время|скажи время|подскажи время)$") to "который час",
        Regex("^(?:сделай |сделайте )?(?:погромче|звук погромче)$") to "громче",
        Regex("^(?:сделай |сделайте )?(?:потише|звук потише)$") to "тише",
        Regex("^(?:прибавь|добавь|увеличь) (?:громкость|звук)(?: погромче)?$") to "громче",
        Regex("^(?:убавь|уменьши) (?:громкость|звук)(?: потише)?$") to "тише",
        Regex("^(?:заведи|установи|запусти|включи|сделай|засеки) (?:мне )?таймер (.+)$") to "поставь таймер $1",
        Regex("^засеки (\\d+ .+)$") to "поставь таймер на $1",
        Regex("^(?:заведи|установи|сделай|включи) (?:мне )?будильник (.+)$") to "поставь будильник $1",
        Regex("^разбуди(?: меня)? (?:в|на) (.+)$") to "поставь будильник на $1",
        Regex("^(?:покажи дорогу|как проехать|как доехать|веди|навигация|проложи путь|построй путь) (?:до|в|на|к) (.+)$") to "проложи маршрут до $1",
        Regex("^(?:что ты можешь|что умеешь|чем ты можешь помочь|чем ты занимаешься|какие у тебя команды|какие есть команды)$") to "что ты умеешь",
        Regex("^(?:выруби|погаси) (?:фонарик|вспышку|свет)$") to "выключи фонарик",
        Regex("^(?:засвети|зажги|вруби) (?:фонарик|вспышку|свет)$") to "включи фонарик",
        Regex("^(?:стоп музыка|останови|стоп)$") to "пауза",
        Regex("^(?:продолжай|играй дальше|плей)$") to "продолжи",
        Regex("^(?:переключи|включи) (?:трек|песню)$") to "следующий трек",
        Regex("^(?:прошлый трек|прошлую песню|назад)$") to "предыдущий трек"
    )

    fun handle(raw: String): CommandResult? {
        gadgets.handle(raw)?.let { return it }
        Games2.handle(raw)?.let { return it }
        Games.handle(raw)?.let { return it }
        chat.consumeYes(raw)?.let { cmd -> handle(cmd)?.let { return it } }
        chat.handle(raw)?.let { return it }
        organizer.handle(raw)?.let { return it }
        device.handle(raw)?.let { return it }
        more.handle(raw)?.let { return it }
        exact.handle(raw)?.let { return it }
        val t = normalizeCommand(raw)
        if (t.length < 3) return null

        strongOpen.matchEntire(t)?.let { m ->
            return launcher.open(m.groupValues[1])
        }
        weakOpen.matchEntire(t)?.let { m ->
            launcher.openIfName(m.groupValues[1])?.let { return it }
        }
        rewrite(t)?.let { r ->
            exact.handle(r)?.let { return it }
        }
        fuzzyExample(t)?.let { ex ->
            exact.handle(ex)?.let { return it }
        }
        if (t.split(" ").size <= 2) {
            launcher.openIfName(t)?.let { return it }
        }
        return null
    }

    private fun rewrite(t: String): String? {
        for (rule in rules) {
            if (rule.first.matches(t)) {
                return rule.first.replace(t, rule.second)
            }
        }
        return null
    }

    private fun fuzzyExample(t: String): String? {
        if (t.length < 6 || t.any { it.isDigit() }) return null
        var best: String? = null
        var bestScore = 0.0
        for (group in CommandCatalog + ExtraCatalog) {
            for (item in group.items) {
                val ex = normalizeCommand(item.example)
                if (ex.any { it.isDigit() }) continue
                val s = Fuzzy.similarity(t, ex)
                if (s > bestScore) {
                    bestScore = s
                    best = item.example
                }
            }
        }
        return if (bestScore >= 0.8) best else null
    }
}
