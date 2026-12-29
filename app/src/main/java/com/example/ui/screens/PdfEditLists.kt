package com.example.ui.screens

/**
 * Bulleted and numbered lists for Edit PDF, ported from PdfCraft for Android (`EditLists.kt`).
 * Each non-blank line of a paragraph becomes an item with a standard PDF-safe marker prefix.
 */
enum class PdfListStyle(private val sample: String?) {
    None(null),
    Bullet("•"),
    Dash("–"),
    Number("1."),
    Lower("a."),
    Upper("A."),
    Roman("i.");

    val label: String get() = sample ?: "None"

    val contentDescription: String
        get() = when (this) {
            None -> "No list"
            Bullet -> "Bulleted list"
            Dash -> "Dashed list"
            Number -> "Numbered list"
            Lower -> "Lowercase letter list"
            Upper -> "Uppercase letter list"
            Roman -> "Roman numeral list"
        }

    /** The marker of item [n] (0-based). */
    fun marker(n: Int): String = when (this) {
        None -> ""
        Bullet -> "•"
        Dash -> "–"
        Number -> "${n + 1}."
        Lower -> "${letters(n, 'a')}."
        Upper -> "${letters(n, 'A')}."
        Roman -> "${roman(n + 1)}."
    }

    companion object {
        private val patterns = mapOf(
            Bullet to Regex("^•\\s+"),
            Dash to Regex("^–\\s+"),
            Number to Regex("^\\d{1,3}\\.\\s+"),
            Roman to Regex("^[ivxlcdm]{1,7}\\.\\s+"),
            Lower to Regex("^[a-z]{1,2}\\.\\s+"),
            Upper to Regex("^[A-Z]{1,2}\\.\\s+")
        )

        /** Detect the list style every non-blank line of [text] already has, or [None]. */
        fun of(text: String): PdfListStyle {
            val lines = text.split('\n').filter { it.isNotBlank() }
            if (lines.isEmpty()) return None
            // Check Roman before Lower because "i." matches both patterns.
            for (style in listOf(Bullet, Dash, Number, Roman, Lower, Upper)) {
                val p = patterns.getValue(style)
                val allMatch = lines.all { p.containsMatchIn(it) } &&
                    lines.withIndex().all { (i, line) ->
                        style == Bullet || style == Dash || line.startsWith(style.marker(i) + " ")
                    }
                if (allMatch) return style
            }
            return None
        }

        /** Convert [text] to [style] (or plain text when [style] is [None]), replacing any existing list. */
        fun apply(text: String, style: PdfListStyle): String {
            val current = of(text)
            val lines = text.split('\n')
            val plain = if (current == None) {
                lines
            } else {
                lines.map { line -> patterns.getValue(current).replaceFirst(line, "") }
            }
            if (style == None) return plain.joinToString("\n")
            var index = 0
            return plain.joinToString("\n") { line ->
                if (line.isBlank()) line else "${style.marker(index++)} $line"
            }
        }

        private fun letters(n: Int, a: Char): String {
            return if (n < 26) "${a + n}" else "${a + (n / 26 - 1)}${a + n % 26}"
        }

        private fun roman(v: Int): String {
            val parts = listOf(
                1000 to "m", 900 to "cm", 500 to "d", 400 to "cd",
                100 to "c", 90 to "xc", 50 to "l", 40 to "xl",
                10 to "x", 9 to "ix", 5 to "v", 4 to "iv", 1 to "i"
            )
            var rest = v
            val sb = StringBuilder()
            for ((k, s) in parts) {
                while (rest >= k) {
                    sb.append(s)
                    rest -= k
                }
            }
            return sb.toString()
        }
    }
}
