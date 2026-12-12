package com.nexus.assistant.domain

import kotlin.random.Random

object Games {
    private enum class Mode { NONE, GUESS, QUIZ }

    private class Question(val text: String, val answers: List<String>, val show: String)

    private val questions = listOf(
        Question("Какая столица Франции?", listOf("париж"), "Париж"),
        Question("Сколько планет в Солнечной системе?", listOf("8", "восемь"), "восемь"),
        Question("Какая планета Солнечной системы самая большая?", listOf("юпитер"), "Юпитер"),
        Question("Сколько дней в високосном году?", listOf("366"), "триста шестьдесят шесть"),
        Question("Какой океан самый большой?", listOf("тихий"), "Тихий"),
        Question("Кто написал роман «Война и мир»?", listOf("толстой"), "Лев Толстой"),
        Question("Сколько континентов на Земле?", listOf("7", "семь"), "семь"),
        Question("Как называется наша галактика?", listOf("млечный"), "Млечный Путь")
    )

    private val exitWords = setOf(
        "хватит", "стоп игра", "выход", "закончить игру", "сдаюсь", "я сдаюсь",
        "не хочу играть", "стоп"
    )

    private val guessRegex = Regex("^(?:это |число |наверное |может |думаю )?(\\d{1,3})$")

    private var mode = Mode.NONE
    private var secret = 0
    private var tries = 0
    private var quizIndex = 0
    private var score = 0
    private var order: List<Int> = emptyList()
    fun cancel() {
        mode = Mode.NONE
    }

    fun handle(raw: String): CommandResult? {
        val t = normalizeCommand(raw)
        if (t.isEmpty()) return null
        if (mode == Mode.NONE) return start(t)
        if (t in exitWords) {
            val msg = if (mode == Mode.GUESS) {
                "Сдаётесь? Я загадал $secret. Сыграем ещё — скажите «угадай число»."
            } else {
                "Игра окончена. Ваш счёт: $score из $quizIndex."
            }
            mode = Mode.NONE
            return CommandResult(msg)
        }
        return if (mode == Mode.GUESS) guess(t) else answer(t)
    }

    private fun start(t: String): CommandResult? {
        if (t == "давай поиграем" || t == "поиграем" || t == "во что поиграем" ||
            t == "давай поиграем в игру" || t == "сыграем"
        ) {
            return CommandResult("Могу сыграть в «угадай число», «викторину», «виселицу», «крестики-нолики» или «счёт в уме». Что выбираете?")
        }
        if (t == "угадай число" || t == "загадай число" || t == "давай угадаю число" ||
            t == "давай играть в угадай число" || t == "игра угадай число"
        ) {
            mode = Mode.GUESS
            secret = Random.nextInt(1, 101)
            tries = 0
            return CommandResult("Я загадал число от 1 до 100. Назовите свою догадку. Чтобы выйти, скажите «хватит».")
        }
        if (t == "викторина" || t == "давай викторину" || t == "запусти викторину" ||
            t == "давай играть в викторину" || t == "начни викторину"
        ) {
            mode = Mode.QUIZ
            order = questions.indices.shuffled()
            quizIndex = 0
            score = 0
            return CommandResult(
                "Начинаем викторину из " + order.size + " вопросов. Чтобы выйти, скажите «хватит». Первый вопрос. " +
                    questions[order[0]].text
            )
        }
        return null
    }

    private fun guess(t: String): CommandResult? {
        val m = guessRegex.find(t) ?: return null
        val n = m.groupValues[1].toIntOrNull() ?: return null
        tries++
        return when {
            n < secret -> CommandResult("Больше.")
            n > secret -> CommandResult("Меньше.")
            else -> {
                mode = Mode.NONE
                CommandResult("Верно! Вы угадали число $secret за $tries попыток.")
            }
        }
    }

    private fun answer(t: String): CommandResult {
        val q = questions[order[quizIndex]]
        val ok = q.answers.any { t.contains(it) }
        if (ok) score++
        quizIndex++
        val verdict = if (ok) "Верно!" else "Неверно. Правильный ответ: " + q.show + "."
        if (quizIndex >= order.size) {
            mode = Mode.NONE
            return CommandResult(verdict + " Викторина окончена. Ваш счёт: " + score + " из " + order.size + ".")
        }
        return CommandResult(verdict + " Следующий вопрос. " + questions[order[quizIndex]].text)
    }
}
