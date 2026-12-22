package com.mctech.learnit.knowledges.data

import kotlinx.serialization.Serializable

/** Formatting over details[start, end). */
@Serializable
data class TextMark(
    val start: Int,
    val end: Int,
    val b: Boolean = false,
    val i: Boolean = false,
    val u: Boolean = false,
    /** ARGB; null = default ink. */
    val color: Long? = null,
    /** Relative size (em); null = normal. */
    val size: Float? = null,
)

/** Style of one character. */
data class CharStyle(
    val b: Boolean = false,
    val i: Boolean = false,
    val u: Boolean = false,
    val color: Long? = null,
    val size: Float? = null,
) {
    val isPlain: Boolean get() = this == PLAIN

    companion object {
        val PLAIN = CharStyle()
    }
}

object RichText {
    /** One style per character. */
    fun styles(text: String, marks: List<TextMark>): List<CharStyle> {
        val out = MutableList(text.length) { CharStyle.PLAIN }
        for (m in marks) {
            val s = m.start.coerceIn(0, text.length)
            val e = m.end.coerceIn(s, text.length)
            val st = CharStyle(m.b, m.i, m.u, m.color, m.size)
            for (k in s until e) out[k] = st
        }
        return out
    }

    /** Merge runs; plain runs dropped. */
    fun marks(styles: List<CharStyle>): List<TextMark> {
        val out = ArrayList<TextMark>()
        var k = 0
        while (k < styles.size) {
            val st = styles[k]
            var e = k + 1
            while (e < styles.size && styles[e] == st) e++
            if (!st.isPlain) out += TextMark(k, e, st.b, st.i, st.u, st.color, st.size)
            k = e
        }
        return out
    }

    /** Trim whitespace, shifting marks. */
    fun trim(text: String, marks: List<TextMark>): Pair<String, List<TextMark>> {
        val start = text.indexOfFirst { !it.isWhitespace() }
        if (start < 0) return "" to emptyList()
        val end = text.indexOfLast { !it.isWhitespace() } + 1
        val st = styles(text, marks).subList(start, end)
        return text.substring(start, end) to marks(st)
    }
}
