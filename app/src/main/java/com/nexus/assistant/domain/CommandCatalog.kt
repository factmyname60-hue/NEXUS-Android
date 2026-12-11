package com.nexus.assistant.domain

data class CommandItem(val title: String, val example: String)

data class CommandGroup(val title: String, val items: List<CommandItem>)

val CommandCatalog: List<CommandGroup> = listOf(
    CommandGroup(
        "ПРИЛОЖЕНИЯ И СИСТЕМА",
        listOf(
            CommandItem("Открыть приложение", "открой телеграм"),
            CommandItem("Включить фонарик", "включи фонарик"),
            CommandItem("Выключить фонарик", "выключи фонарик"),
            CommandItem("Настройки Wi-Fi", "открой настройки вайфай"),
            CommandItem("Настройки Bluetooth", "открой настройки блютуз"),
            CommandItem("Настройки экрана", "открой настройки экрана"),
            CommandItem("Настройки звука", "открой настройки звука"),
            CommandItem("Настройки батареи", "открой настройки батареи"),
            CommandItem("Настройки геолокации", "открой настройки геолокации"),
            CommandItem("Заряд батареи", "сколько заряда")
        )
    ),
    CommandGroup(
        "ВРЕМЯ И ДАТА",
        listOf(
            CommandItem("Время", "который час"),
            CommandItem("Дата", "какое сегодня число"),
            CommandItem("Время в другом городе", "сколько времени в Токио"),
            CommandItem("До Нового года", "сколько дней до нового года"),
            CommandItem("Показать будильники", "покажи будильники"),
            CommandItem("Показать таймеры", "покажи таймеры")
        )
    ),
    CommandGroup(
        "ТАЙМЕРЫ И НАПОМИНАНИЯ",
        listOf(
            CommandItem("Таймер", "поставь таймер на 5 минут"),
            CommandItem("Будильник", "поставь будильник на 7 30"),
            CommandItem("Напомнить через время", "напомни через 10 минут проверить суп"),
            CommandItem("Напомнить в час", "напомни в 18 30 позвонить маме")
        )
    ),
    CommandGroup(
        "ЗВУК И МУЗЫКА",
        listOf(
            CommandItem("Громче", "громче"),
            CommandItem("Тише", "тише"),
            CommandItem("Громкость в процентах", "громкость на 50"),
            CommandItem("Максимальная громкость", "максимальная громкость"),
            CommandItem("Пауза", "пауза"),
            CommandItem("Продолжить", "включи музыку"),
            CommandItem("Следующий трек", "следующий трек"),
            CommandItem("Предыдущий трек", "предыдущий трек")
        )
    ),
    CommandGroup(
        "ИНТЕРНЕТ И КАРТЫ",
        listOf(
            CommandItem("Поиск в интернете", "найди рецепт борща"),
            CommandItem("Маршрут на карте", "проложи маршрут до вокзала"),
            CommandItem("Погода", "погода в Москве"),
            CommandItem("Курс валюты", "курс доллара"),
            CommandItem("Поиск на YouTube", "включи на ютубе котики"),
            CommandItem("Перевод", "переведи на английский привет")
        )
    ),
    CommandGroup(
        "РАСЧЁТЫ",
        listOf(
            CommandItem("Калькулятор", "сколько будет 12 умножить на 7"),
            CommandItem("Проценты", "15 процентов от 200"),
            CommandItem("Километры в мили", "переведи 5 км в мили"),
            CommandItem("Градусы", "20 градусов цельсия в фаренгейты"),
            CommandItem("Случайное число", "случайное число от 1 до 100")
        )
    ),
    CommandGroup(
        "РАЗВЛЕЧЕНИЯ",
        listOf(
            CommandItem("Монетка", "брось монетку"),
            CommandItem("Кубик", "брось кубик"),
            CommandItem("Выбор", "выбери чай или кофе"),
            CommandItem("Шутка", "расскажи шутку"),
            CommandItem("Интересный факт", "расскажи факт")
        )
    ),
    CommandGroup(
        "ПАМЯТЬ И БУФЕР",
        listOf(
            CommandItem("Запомнить", "запомни что ключи в синей сумке"),
            CommandItem("Вспомнить", "что ты помнишь"),
            CommandItem("Скопировать текст", "скопируй привет мир"),
            CommandItem("Открыть набор номера", "набери номер 12345")
        )
    ),
    CommandGroup(
        "ПОМОЩЬ",
        listOf(
            CommandItem("Что я умею", "что ты умеешь")
        )
    )
)
