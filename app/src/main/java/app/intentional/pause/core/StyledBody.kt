package app.intentional.pause.core

/** One three-bit style per UTF-16 offset, matching Android text selections. Plain bodies omit the mask. */
data class StyledBody(val text: String, val styles: String = "") {
    fun styleAt(index: Int) = styles.getOrNull(index)?.digitToIntOrNull()?.and(7) ?: 0

    fun hasStyle(bit: Int, start: Int, end: Int): Boolean =
        if (start == end) styleAt(start - 1) and bit != 0
        else (start until end).all { styleAt(it) and bit != 0 }

    fun toggle(bit: Int, start: Int, end: Int): StyledBody {
        val remove = hasStyle(bit, start, end)
        val mask = buildString {
            for (i in text.indices) {
                val old = styleAt(i)
                append(if (i !in start until end) old else if (remove) old and bit.inv() else old or bit)
            }
        }
        return copy(styles = mask.trimEnd('0'))
    }

    fun edited(next: String, cursor: Int, typingStyle: Int): StyledBody {
        if (next == text) return this
        // Anchor the common prefix at the new caret so repeated letters keep the correct styles.
        var start = 0
        while (start < minOf(cursor, text.length, next.length) && text[start] == next[start]) start++
        var suffix = 0
        while (suffix < minOf(text.length, next.length) - start &&
            text[text.lastIndex - suffix] == next[next.lastIndex - suffix]) suffix++
        val mask = styles.padEnd(text.length, '0').take(start) +
            typingStyle.toString().repeat(next.length - start - suffix) +
            styles.padEnd(text.length, '0').takeLast(suffix)
        return StyledBody(next, mask.trimEnd('0'))
    }

    fun substitute(app: String, choice: String): StyledBody {
        val result = StringBuilder()
        val mask = StringBuilder()
        var offset = 0
        fun appendOriginal(end: Int) {
            result.append(text, offset, end)
            for (i in offset until end) mask.append(styleAt(i))
        }
        for (match in tokens.findAll(text)) {
            appendOriginal(match.range.first)
            val replacement = if (match.value == "[app]") app else choice
            result.append(replacement)
            mask.append(styleAt(match.range.first).toString().repeat(replacement.length))
            offset = match.range.last + 1
        }
        appendOriginal(text.length)
        return StyledBody(result.toString(), mask.toString().trimEnd('0'))
    }

    companion object {
        const val BOLD = 1
        const val ITALIC = 2
        const val UNDERLINE = 4
        private val tokens = Regex("""\[app]|\[your choice]""")
    }
}
