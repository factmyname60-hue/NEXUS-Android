package com.nexus.assistant.domain

import kotlin.random.Random

object Games2 {
    private enum class Mode { NONE, HANG, MATH, TTT }

    private var mode = Mode.NONE

    private val exitWords = setOf(
        "хватит", "стоп", "стоп игра", "выход", "сдаюсь", "я сдаюсь",
        "закончить игру", "не хочу играть", "выйти из игры"
    )

    private val words = listOf(
        "программа", "телефон", "клавиатура", "самолет", "холодильник", "шоколад",
        "библиотека", "велосипед", "компьютер", "динозавр", "апельсин", "светофор",
        "радуга", "кофейник", "дорога", "музыка", "планета", "космос", "подушка", "гитара"
    )
    private var secret = ""
    private val guessed = HashSet<Char>()
    private var wrong = 0
    private const val MAX_WRONG = 7

    private var mathAnswer = 0
    private var mathScore = 0
    private var mathDone = 0
    private const val MATH_TOTAL = 5

    private val board = CharArray(9) { ' ' }
    private val lines = listOf(
        listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
        listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
        listOf(0, 4, 8), listOf(2, 4, 6)
    )

    fun handle(raw: String): CommandResult? {
        val t = normalizeCommand(raw)
        if (t.isEmpty()) return null
        if (mode == Mode.NONE) return start(t)
        if (t in exitWords) return quit()
        return when (mode) {
            Mode.HANG -> hang(t)
            Mode.MATH -> math(t)
            Mode.TTT -> ttt(t)
            Mode.NONE -> null
        }
    }

    private fun start(t: String): CommandResult? {
        if (t.contains("виселиц")) {
            Games.cancel()
            mode = Mode.HANG
            secret = words.random()
            guessed.clear()
            wrong = 0
            return CommandResult(
                "Играем в виселицу. Я загадал слово из " + secret.length +
                    " букв. Называйте буквы по одной или слово целиком. Для выхода скажите «хватит».\n" +
                    hangBoard(),
                speak = false
            )
        }
        if (t.contains("крестики")) {
            Games.cancel()
            mode = Mode.TTT
            board.fill(' ')
            return CommandResult(
                "Играем в крестики-нолики. Вы X, я O. Назовите номер клетки от 1 до 9. " +
                    "Для выхода скажите «хватит».\n" + draw(),
                speak = false
            )
        }
        val mathStart = t.contains("счет в уме") || t.contains("счёт в уме") ||
            t.contains("считать в уме") || t.contains("тренировка счета") ||
            t.contains("тренировка счёта") || t == "давай примеры"
        if (mathStart) {
            Games.cancel()
            mode = Mode.MATH
            mathScore = 0
            mathDone = 0
            return CommandResult(
                "Тренировка: $MATH_TOTAL примеров. Для выхода скажите «хватит». Первый пример: " +
                    nextQuestion()
            )
        }
        return null
    }

    private fun hangBoard(): String {
        val shown = secret.map { if (it in guessed) it.toString() else "_" }.joinToString(" ")
        val bad = guessed.filter { secret.indexOf(it) < 0 }.joinToString(" ")
        val tail = if (bad.isNotEmpty()) " ($bad)" else ""
        return "$shown\nОшибок: $wrong из $MAX_WRONG$tail"
    }

    private fun failOrContinue(prefix: String): CommandResult {
        if (wrong >= MAX_WRONG) {
            mode = Mode.NONE
            return CommandResult("$prefix Вы проиграли. Слово было: $secret")
        }
        return CommandResult(prefix + "\n" + hangBoard(), speak = false)
    }

    private fun hang(t: String): CommandResult? {
        var letter: Char? = null
        if (t.length == 1) {
            letter = t[0]
        } else if (t.startsWith("буква ") && t.length == 7) {
            letter = t[6]
        }
        if (letter != null) {
            val ch = letter.lowercaseChar()
            if (!ch.isLetter()) return null
            if (ch in guessed) {
                return CommandResult("Эта буква уже была.\n" + hangBoard(), speak = false)
            }
            guessed.add(ch)
            if (secret.indexOf(ch) >= 0) {
                if (secret.all { it in guessed }) {
                    mode = Mode.NONE
                    return CommandResult("Победа! Слово: $secret")
                }
                return CommandResult("Есть такая буква!\n" + hangBoard(), speak = false)
            }
            wrong++
            return failOrContinue("Такой буквы нет.")
        }
        if (t.length == secret.length && t.all { it.isLetter() }) {
            if (t == secret) {
                mode = Mode.NONE
                return CommandResult("Верно! Это слово «$secret». Победа!")
            }
            wrong++
            return failOrContinue("Нет, это не то слово.")
        }
        return null
    }

    private fun nextQuestion(): String {
        var a = 0
        var b = 0
        val sign: String
        when (Random.nextInt(3)) {
            0 -> {
                a = Random.nextInt(10, 100)
                b = Random.nextInt(10, 100)
                mathAnswer = a + b
                sign = "плюс"
            }
            1 -> {
                a = Random.nextInt(20, 100)
                b = Random.nextInt(1, a)
                mathAnswer = a - b
                sign = "минус"
            }
            else -> {
                a = Random.nextInt(2, 13)
                b = Random.nextInt(2, 13)
                mathAnswer = a * b
                sign = "умножить на"
            }
        }
        return "$a $sign $b"
    }

    private fun advance(ok: Boolean, verdict: String): CommandResult {
        if (ok) mathScore++
        mathDone++
        if (mathDone >= MATH_TOTAL) {
            mode = Mode.NONE
            return CommandResult("$verdict Тренировка окончена. Ваш счёт: $mathScore из $MATH_TOTAL.")
        }
        return CommandResult("$verdict Следующий пример: " + nextQuestion())
    }

    private fun math(t: String): CommandResult? {
        if (t == "не знаю" || t == "пропусти") {
            return advance(false, "Правильный ответ: $mathAnswer.")
        }
        val m = Regex("^(?:это |ответ |будет )?(-?\\d+)$").find(t) ?: return null
        val num = m.groupValues[1].toIntOrNull() ?: return null
        return if (num == mathAnswer) {
            advance(true, "Верно!")
        } else {
            advance(false, "Неверно. Ответ: $mathAnswer.")
        }
    }

    private fun cell(i: Int): String =
        if (board[i] == ' ') (i + 1).toString() else board[i].toString()

    private fun draw(): String =
        cell(0) + " | " + cell(1) + " | " + cell(2) + "\n" +
            cell(3) + " | " + cell(4) + " | " + cell(5) + "\n" +
            cell(6) + " | " + cell(7) + " | " + cell(8)

    private fun outcome(): String? {
        for (l in lines) {
            val a = board[l[0]]
            if (a != ' ' && a == board[l[1]] && a == board[l[2]]) {
                return if (a == 'X') "Вы победили!" else "Я победил!"
            }
        }
        return if (board.all { it != ' ' }) "Ничья." else null
    }

    private fun findMove(p: Char): Int {
        for (l in lines) {
            val vals = l.map { board[it] }
            if (vals.count { it == p } == 2 && vals.count { it == ' ' } == 1) {
                return l[vals.indexOf(' ')]
            }
        }
        return -1
    }

    private fun botMove(): Int {
        var m = findMove('O')
        if (m >= 0) return m
        m = findMove('X')
        if (m >= 0) return m
        if (board[4] == ' ') return 4
        val corners = listOf(0, 2, 6, 8).filter { board[it] == ' ' }
        if (corners.isNotEmpty()) return corners.random()
        return (0..8).filter { board[it] == ' ' }.random()
    }

    private fun ttt(t: String): CommandResult? {
        val m = Regex("^(?:клетка |номер |в |на |ход )?([1-9])$").find(t) ?: return null
        val i = m.groupValues[1].toInt() - 1
        if (board[i] != ' ') {
            return CommandResult("Эта клетка занята.\n" + draw(), speak = false)
        }
        board[i] = 'X'
        var end = outcome()
        if (end == null) {
            board[botMove()] = 'O'
            end = outcome()
        }
        if (end != null) {
            val d = draw()
            mode = Mode.NONE
            return CommandResult(d + "\n" + end, speak = false)
        }
        return CommandResult(draw() + "\nВаш ход.", speak = false)
    }

    private fun quit(): CommandResult {
        val msg = when (mode) {
            Mode.HANG -> "Сдаётесь? Слово было: $secret."
            Mode.MATH -> "Тренировка окончена. Ваш счёт: $mathScore из $mathDone."
            Mode.TTT -> "Игра остановлена."
            Mode.NONE -> ""
        }
        mode = Mode.NONE
        return CommandResult(msg)
    }
}
