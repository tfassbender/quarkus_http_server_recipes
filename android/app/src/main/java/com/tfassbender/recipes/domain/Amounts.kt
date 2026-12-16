package com.tfassbender.recipes.domain

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.floor

/**
 * How the amounts of an ingredient section can be changed: by the number of portions if the recipe names exactly
 * one ("~4 Portionen"), otherwise by a factor ("2-3 Portionen", "für eine 30 cm Pizza").
 */
data class Servings(val base: Int, val unit: ServingUnit)

enum class ServingUnit { PORTIONS, PERSONS, PIECES }

private const val FRACTIONS = "½¼¾⅓⅔"
private val FRACTION_VALUES = mapOf('½' to 1.0 / 2, '¼' to 1.0 / 4, '¾' to 3.0 / 4, '⅓' to 1.0 / 3, '⅔' to 2.0 / 3)

/** "1 1/2", "1/2", "1½", "½", "1.000", "1,5", "2". */
private const val NUMBER = "(?:\\d+\\s+\\d+/\\d+|\\d+/\\d+|\\d*\\s?[$FRACTIONS]|\\d{1,3}(?:\\.\\d{3})+(?!\\d)|\\d+(?:[.,]\\d+)?)"
private val AMOUNT = Regex("^((?:ca\\.?|etwa|~)?\\s*)($NUMBER)(?:(\\s*[-–]\\s*)($NUMBER))?(.*)$", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val METRIC_UNIT = Regex("^\\s*(g|kg|mg|ml|cl|dl|l|gramm|liter)\\b.*", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

object Amounts {
    fun isScalable(amount: String): Boolean = AMOUNT.matches(amount.trim())

    /**
     * Multiplies the leading number (or range) of an amount: "250g" → "500g", "1-2" → "2-4". Everything after it stays,
     * so "1 Dose (400g)" becomes "2 Dose (400g)". Amounts without a number and a factor of 1 leave the text unchanged.
     */
    fun scale(amount: String, factor: Double): String {
        if (abs(factor - 1) < 1e-9) return amount
        val match = AMOUNT.matchEntire(amount.trim()) ?: return amount
        val (prefix, from, dash, to, rest) = match.destructured
        val metric = METRIC_UNIT.matches(rest)
        val scaled = format(parse(from) * factor, metric)
        return prefix + scaled + (if (to.isEmpty()) "" else dash + format(parse(to) * factor, metric)) + rest
    }

    internal fun parse(number: String): Double {
        val text = number.trim()
        FRACTION_VALUES[text.last()]?.let { return (text.dropLast(1).trim().toDoubleOrNull() ?: 0.0) + it }
        if ('/' in text) {
            val parts = text.split(Regex("\\s+"))
            val (numerator, denominator) = parts.last().split('/').map { it.toDouble() }
            val whole = if (parts.size > 1) parts[0].toDouble() else 0.0
            return whole + if (denominator == 0.0) 0.0 else numerator / denominator
        }
        if (Regex("\\d{1,3}(\\.\\d{3})+").matches(text)) return text.replace(".", "").toDouble()
        return text.replace(',', '.').toDouble()
    }

    /** Metric amounts as decimals ("187,5" → "188"), everything else with fractions as in a cookbook ("1½"). */
    internal fun format(value: Double, metric: Boolean): String {
        if (!metric) {
            val whole = floor(value + 0.02).toInt()
            val rest = value - whole
            if (abs(rest) < 0.02) return whole.toString()
            FRACTION_VALUES.entries.firstOrNull { abs(rest - it.value) < 0.02 }?.let { return (if (whole == 0) "" else "$whole") + it.key }
        }
        val digits = if (value >= 10) 0 else if (value >= 1) 1 else 2
        return BigDecimal(value).setScale(digits, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')
    }

    /** The factor shown next to the +/- buttons: "1×", "1½×". */
    fun formatFactor(factor: Double): String = format(factor, metric = false) + "×"
}

object ServingsParser {
    private const val COUNT = "(\\d+|einen?|eine)"
    private val SERVINGS = Regex("(?<![\\d,.]|\\d\\s?[-–]\\s?)\\b$COUNT\\s*(?:\\([^)]*\\)\\s*)?(Portion(?:en)?|Person(?:en)?|Stück)\\b", RegexOption.IGNORE_CASE)

    /** Finds e.g. "~4 Portionen", "für eine Portion" or "2 (kleine) Portionen"; null for ranges like "2-3 Portionen". */
    fun parse(text: String): Servings? {
        val match = SERVINGS.find(text) ?: return null
        val base = match.groupValues[1].toIntOrNull() ?: 1
        val unit = when (match.groupValues[2].lowercase().take(4)) {
            "port" -> ServingUnit.PORTIONS
            "pers" -> ServingUnit.PERSONS
            else -> ServingUnit.PIECES
        }
        return if (base in 1..200) Servings(base, unit) else null
    }

    /**
     * The servings of the ingredient section at [index]: named in the text above it, but not above an earlier ingredient
     * section (a recipe can contain an alternative version with its own size).
     */
    fun forSection(recipe: Recipe, index: Int): Servings? {
        val previous = recipe.sections.take(index).indexOfLast { it.kind == SectionKind.INGREDIENTS }
        val blocks = (if (previous < 0) recipe.intro else emptyList()) +
            recipe.sections.subList(previous + 1, index).filter { it.kind == SectionKind.OTHER }.flatMap { it.blocks }
        return blocks.filterIsInstance<Block.Paragraph>().flatMap { it.lines }.firstNotNullOfOrNull { parse(it.text) }
    }
}
