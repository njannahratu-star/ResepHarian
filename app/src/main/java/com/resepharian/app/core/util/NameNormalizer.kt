package com.resepharian.app.core.util

import java.util.Locale

/**
 * Utilitas murni untuk menormalisasi nama bahan menjadi `nameKey` yang konsisten (BR-12).
 */
object NameNormalizer {

    private val MULTI_SPACE_REGEX = Regex("\\s+")

    private val SINGULARIZE_EXCEPTIONS: Set<String> = setOf(
        "molasses",
        "asparagus"
    )

    internal val ALIASES: Map<String, String> = mapOf(
        "green onion" to "spring onion",
        "scallion" to "spring onion",
        "cilantro" to "coriander",
        "garbanzo bean" to "chickpea",
        "cornstarch" to "cornflour",
        "bicarbonate of soda" to "baking soda",
        "eggplant" to "aubergine",
        "zucchini" to "courgette",
        "confectioners sugar" to "icing sugar"
    )

    /**
     * Menghasilkan kunci normalisasi `nameKey` dari [name] bahan masakan.
     */
    fun normalize(name: String): String {
        val trimmedLower = name.lowercase(Locale.ROOT).trim()
        if (trimmedLower.isEmpty()) return ""

        val withoutPunctuation = buildString(trimmedLower.length) {
            for (ch in trimmedLower) {
                when {
                    ch.isLetterOrDigit() -> append(ch)
                    ch.isWhitespace() -> append(' ')
                }
            }
        }

        val singleSpaced = withoutPunctuation.trim().replace(MULTI_SPACE_REGEX, " ")
        if (singleSpaced.isEmpty()) return ""

        val singularized = singleSpaced
            .split(' ')
            .joinToString(" ") { singularizeWord(it) }

        return ALIASES[singularized] ?: singularized
    }

    private fun singularizeWord(word: String): String {
        if (word in SINGULARIZE_EXCEPTIONS) return word
        return when {
            word.length > 3 && word.endsWith("ies") -> word.dropLast(3) + "y"
            word.length > 3 && word.endsWith("oes") -> word.dropLast(3) + "o"
            word.length > 2 &&
                word.endsWith("s") &&
                !word.endsWith("ss") &&
                !word.endsWith("us") -> word.dropLast(1)

            else -> word
        }
    }
}
