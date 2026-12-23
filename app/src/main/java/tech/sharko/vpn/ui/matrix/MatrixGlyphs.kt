package tech.sharko.vpn.ui.matrix

object MatrixGlyphs {
    const val DIGITS = "0123456789"
    const val LATIN = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
    const val CYRILLIC = "АБВГДЕЖЗИЙКЛМНОПРСТУФХЦЧШЩЭЮЯ"
    const val SPECIALS = "!@#$%^&*()_+-=<>[]{}|/\\:;.,?"

    val pool: List<Char> = (DIGITS + LATIN + CYRILLIC + SPECIALS).toList()

    /** Классический дождь «Матрицы»: только двоичные цифры. */
    val rainPool: List<Char> = listOf('0', '1')

    fun cells(text: String): List<String> {
        val result = ArrayList<String>(text.length)
        var index = 0
        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            result.add(String(Character.toChars(codePoint)))
            index += Character.charCount(codePoint)
        }
        return result
    }

    fun cellCount(text: String): Int = cells(text).size

    const val BOT_HANDLE = "@sobaka_zlo_bot"

    val wordPhrases: List<String> = listOf(
        "РКН НЕ ПРОЙДЕТ 🔥",
        "РКН НЕГОДУЕТ 😤",
        "ТСПУ В ШОКЕ 💀",
        "ПАКЕТЫ ПОТЕРЯНЫ 📦",
        "DPI НЕ ПРОЙДЕТ ✊",
        "НЕТ ЦЕНЗУРЕ ✊",
        "ДОСТУП ОГРАНИЧЕН",
        "СВОБОДА СЛОВА 📢",
        "ГЛУБОКИЙ ОБХОД 🕳",
        "ТРАФИК ВОЗВРАЩЕН ♻",
        "ОБХОД DPI ⚡",
        "ШИФРОВАННЫЙ КАНАЛ 🔒",
        "ПИНГ В НОРМЕ 📶",
        "SOBAKA_ZLO 🐶"
    )

    val glitchPhrases: List<String> = listOf(
        "РКН НЕГОДУЕТ",
        "ТСПУ В ШОКЕ",
        "ПАКЕТЫ ПОТЕРЯНЫ",
        "ДОСТУП ОГРАНИЧЕН? НЕ СЕГОДНЯ",
        "DPI НЕ ПРОЙДЕТ"
    )

    fun glyph(seed: Int, cycle: Int, row: Int): Char = rainPool[index(mix(seed, cycle, row), rainPool.size)]

    fun headGlyph(seed: Int, cycle: Int, row: Int, tick: Int): Char =
        rainPool[index(mix(seed xor HEAD_SALT, cycle + tick, row), rainPool.size)]

    internal fun mix(seed: Int, cycle: Int, row: Int): Int {
        var hash = seed * 0x9E3779B1.toInt() xor (cycle * 0x85EBCA6B.toInt()) xor (row * 0xC2B2AE35.toInt())
        hash = hash xor (hash ushr 16)
        hash *= 0x7FEB352D
        hash = hash xor (hash ushr 15)
        hash *= 0x846CA68B.toInt()
        return hash xor (hash ushr 16)
    }

    private fun index(hash: Int, size: Int): Int = ((hash % size) + size) % size

    private const val HEAD_SALT = 0x5F356495
}
