package com.nexus.assistant.domain

val ChatCatalog: List<CommandGroup> = listOf(
    CommandGroup(
        "ПОГОВОРИТЬ",
        listOf(
            CommandItem("Поздороваться", "привет"),
            CommandItem("Как дела", "как дела"),
            CommandItem("Познакомиться", "меня зовут Иван"),
            CommandItem("Рассказать, что люблю", "я люблю кофе"),
            CommandItem("Что он обо мне знает", "что я люблю"),
            CommandItem("О нём", "расскажи о себе"),
            CommandItem("Поболтать", "давай поговорим"),
            CommandItem("Когда скучно", "мне скучно"),
            CommandItem("Когда тревожно", "я волнуюсь"),
            CommandItem("Подышать вместе", "давай подышим"),
            CommandItem("Загадка", "загадай загадку"),
            CommandItem("Скороговорка", "скажи скороговорку"),
            CommandItem("Сказка", "расскажи сказку"),
            CommandItem("Комплимент", "сделай комплимент"),
            CommandItem("Совет", "дай совет"),
            CommandItem("Мотивация", "мотивируй меня"),
            CommandItem("Что приготовить", "что приготовить"),
            CommandItem("Фильм", "посоветуй фильм"),
            CommandItem("Книга", "посоветуй книгу"),
            CommandItem("Предсказание", "предскажи будущее"),
            CommandItem("Повторить сказанное", "повтори")
        )
    )
)
