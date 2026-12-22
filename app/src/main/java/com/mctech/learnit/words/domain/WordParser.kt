package com.mctech.learnit.words.domain

/** [oneWay]: ask only word → meaning. */
data class ParsedWord(val front: String, val back: String, val oneWay: Boolean = false)

data class ParseResult(
    val words: List<ParsedWord>,
    val invalidLines: List<Int>,
    val duplicates: Int,
) {
    val locked: Int get() = words.count { it.oneWay }

    companion object {
        val EMPTY = ParseResult(emptyList(), emptyList(), 0)
    }
}

/** Parses "word, meaning" lines. */
object WordParser {
    const val LOCK = "1"

    fun parse(text: String): ParseResult {
        if (text.isBlank()) return ParseResult.EMPTY
        val words = ArrayList<ParsedWord>()
        val invalid = ArrayList<Int>()
        val seen = HashSet<String>()
        var duplicates = 0

        text.lineSequence().forEachIndexed { index, raw ->
            var line = raw.trim()
            if (line.isEmpty()) return@forEachIndexed
            if (line.startsWith("(") && line.endsWith(")")) line = line.substring(1, line.length - 1).trim()

            val sep = line.indexOf(',').takeIf { it >= 0 }
                ?: line.indexOf('\t').takeIf { it >= 0 }
                ?: line.indexOf(';')
            if (sep <= 0) {
                invalid += index + 1
                return@forEachIndexed
            }
            val front = line.substring(0, sep).trim()
            val meanings = line.substring(sep + 1)
                .split(',', ';', '\t')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            // Lock needs a real meaning first.
            val oneWay = meanings.size >= 2 && meanings.last() == LOCK
            val back = (if (oneWay) meanings.dropLast(1) else meanings).joinToString(", ")
            if (front.isEmpty() || back.isEmpty()) {
                invalid += index + 1
                return@forEachIndexed
            }
            if (!seen.add(front.lowercase())) {
                duplicates++
                return@forEachIndexed
            }
            words += ParsedWord(front, back, oneWay)
        }
        return ParseResult(words, invalid, duplicates)
    }
}
