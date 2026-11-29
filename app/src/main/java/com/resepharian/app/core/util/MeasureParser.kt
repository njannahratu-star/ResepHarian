package com.resepharian.app.core.util

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Utilitas murni untuk mengalikan takaran bahan yang diawali angka (BR-20).
 */
object MeasureParser {

    private val MIXED_FRACTION_REGEX = Regex("""^(\s*)(\d+)\s+(\d+)\s*/\s*(\d+)(.*)$""")
    private val FRACTION_REGEX = Regex("""^(\s*)(\d+)\s*/\s*(\d+)(.*)$""")
    private val NUMBER_REGEX = Regex("""^(\s*)(\d+(?:\.\d+)?)(.*)$""")
    private val RANGE_SUFFIX_REGEX = Regex(
        """^\s*(?:-|–|~|\b(?:to|or)\b\s*\d)""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Mengalikan angka di awal [measure] dengan [multiplier].
     * Takaran yang tidak diawali angka tunggal/pecahan/campuran/desimal atau berupa rentang dibiarkan apa adanya.
     */
    fun scale(measure: String, multiplier: Double): String {
        if (measure.isBlank() || !multiplier.isFinite() || multiplier <= 0.0 || multiplier == 1.0) {
            return measure
        }

        val parsed = parseLeadingAmount(measure) ?: return measure
        if (parsed.suffix.startsWith("/") || RANGE_SUFFIX_REGEX.containsMatchIn(parsed.suffix)) {
            return measure
        }

        val scaled = parsed.amount * multiplier
        if (!scaled.isFinite()) return measure

        return "${parsed.leadingSpaces}${formatAmount(scaled)}${parsed.suffix}"
    }

    private fun parseLeadingAmount(measure: String): ParsedAmount? {
        MIXED_FRACTION_REGEX.matchEntire(measure)?.let { match ->
            val whole = match.groupValues[2].toLongOrNull() ?: return null
            val numerator = match.groupValues[3].toLongOrNull() ?: return null
            val denominator = match.groupValues[4].toLongOrNull() ?: return null
            if (denominator == 0L) return null
            val value = whole.toDouble() + (numerator.toDouble() / denominator.toDouble())
            return ParsedAmount(
                leadingSpaces = match.groupValues[1],
                amount = value,
                suffix = match.groupValues[5]
            )
        }

        FRACTION_REGEX.matchEntire(measure)?.let { match ->
            val numerator = match.groupValues[2].toLongOrNull() ?: return null
            val denominator = match.groupValues[3].toLongOrNull() ?: return null
            if (denominator == 0L) return null
            val value = numerator.toDouble() / denominator.toDouble()
            return ParsedAmount(
                leadingSpaces = match.groupValues[1],
                amount = value,
                suffix = match.groupValues[4]
            )
        }

        NUMBER_REGEX.matchEntire(measure)?.let { match ->
            val value = match.groupValues[2].toDoubleOrNull() ?: return null
            return ParsedAmount(
                leadingSpaces = match.groupValues[1],
                amount = value,
                suffix = match.groupValues[3]
            )
        }

        return null
    }

    private fun formatAmount(value: Double): String {
        val rounded = BigDecimal.valueOf(value)
            .setScale(2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        return if (rounded.compareTo(BigDecimal.ZERO) == 0) {
            "0"
        } else {
            rounded.toPlainString()
        }
    }

    private data class ParsedAmount(
        val leadingSpaces: String,
        val amount: Double,
        val suffix: String
    )
}
