package com.mctech.learnit.words.domain

import java.text.Normalizer
import java.util.Locale

/** Forgiving answer check. */
object AnswerChecker {
    enum class Verdict { CORRECT, ALMOST, WRONG }

    private val separators = charArrayOf(',', ';', '/')
    private val parentheses = Regex("\\(.*?\\)")
    private val marks = Regex("\\p{Mn}+")
    private val nonAlphaNum = Regex("[^\\p{L}\\p{N}]+")

    fun check(input: String, meaning: String): Verdict {
        val answer = normalize(input)
        if (answer.isEmpty()) return Verdict.WRONG
        val candidates = candidates(meaning)
        if (candidates.isEmpty()) return Verdict.WRONG

        // Also check each typed part.
        val parts = buildSet {
            add(answer)
            input.split(*separators).map(::normalize).filterTo(this) { it.isNotEmpty() }
        }
        if (parts.any { it in candidates }) return Verdict.CORRECT

        val almost = parts.any { p ->
            candidates.any { c ->
                val allowed = when {
                    c.length >= 10 -> 2
                    c.length >= 5 -> 1
                    else -> 0
                }
                allowed > 0 && kotlin.math.abs(c.length - p.length) <= allowed && distance(c, p, allowed) <= allowed
            }
        }
        return if (almost) Verdict.ALMOST else Verdict.WRONG
    }

    private fun candidates(meaning: String): Set<String> {
        val set = HashSet<String>()
        set += normalize(meaning)
        set += normalize(meaning.replace(parentheses, " "))
        for (raw in meaning.split(*separators)) {
            set += normalize(raw)
            set += normalize(raw.replace(parentheses, " "))
        }
        set.remove("")
        return set
    }

    fun normalize(s: String): String {
        val lower = s.trim().lowercase(Locale.ROOT)
        val mapped = buildString(lower.length) {
            for (ch in lower) {
                append(
                    when (ch) {
                        'ı' -> 'i'
                        'ş' -> 's'
                        'ğ' -> 'g'
                        'ç' -> 'c'
                        'ö' -> 'o'
                        'ü' -> 'u'
                        'ß' -> 's'
                        else -> ch
                    }
                )
            }
        }
        val noMarks = Normalizer.normalize(mapped, Normalizer.Form.NFD).replace(marks, "")
        return noMarks.replace(nonAlphaNum, " ").trim()
    }

    /** Levenshtein with early exit. */
    private fun distance(a: String, b: String, limit: Int): Int {
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            var rowMin = cur[0]
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
                if (cur[j] < rowMin) rowMin = cur[j]
            }
            if (rowMin > limit) return limit + 1
            val t = prev; prev = cur; cur = t
        }
        return prev[b.length]
    }
}
