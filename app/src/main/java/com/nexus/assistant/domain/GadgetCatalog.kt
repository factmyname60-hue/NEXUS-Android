package com.nexus.assistant.domain

val GadgetCatalog: List<CommandGroup> = listOf(
    CommandGroup(
        "ГАДЖЕТЫ",
        listOf(
            CommandItem("Найти телефон (громкий сигнал!)", "где ты"),
            CommandItem("Компас", "где север"),
            CommandItem("Шумомер", "насколько шумно"),
            CommandItem("Начать считать шаги", "начни считать шаги"),
            CommandItem("Сколько шагов", "сколько шагов")
        )
    ),
    CommandGroup(
        "НОВЫЕ ИГРЫ",
        listOf(
            CommandItem("Виселица", "виселица"),
            CommandItem("Крестики-нолики", "крестики нолики"),
            CommandItem("Счёт в уме", "счёт в уме")
        )
    )
)
