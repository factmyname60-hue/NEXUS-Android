package com.nexus.assistant.domain

val ExtraCatalog: List<CommandGroup> = listOf(
    CommandGroup(
        "ЕЩЁ КОМАНДЫ",
        listOf(
            CommandItem("День недели", "какой сегодня день недели"),
            CommandItem("Месяц", "какой сейчас месяц"),
            CommandItem("Год", "какой сейчас год"),
            CommandItem("Сделать фото", "сделай фото"),
            CommandItem("Записать видео", "запиши видео"),
            CommandItem("Авиарежим", "включи авиарежим"),
            CommandItem("Не беспокоить", "включи режим не беспокоить"),
            CommandItem("Открыть сайт", "открой сайт wikipedia.org")
        )
    ),
    CommandGroup(
        "ПОХОЖИЕ ФРАЗЫ (понимаю по смыслу)",
        listOf(
            CommandItem("Открыть приложение", "зайди в телеграм"),
            CommandItem("Открыть приложение", "включи ютуб"),
            CommandItem("Громче", "сделай погромче"),
            CommandItem("Время", "скажи время"),
            CommandItem("Таймер", "заведи таймер на 3 минуты"),
            CommandItem("Будильник", "разбуди меня в 7 30"),
            CommandItem("Маршрут", "покажи дорогу до вокзала"),
            CommandItem("Что умею", "что ты можешь")
        )
    )
)
