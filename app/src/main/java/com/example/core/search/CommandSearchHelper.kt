package com.example.core.search

import android.net.Uri
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

enum class CommandResultKind {
    MATH,
    UNIT_CONVERSION,
    DIRECT_URL
}

data class InstantCommandResult(
    val title: String,
    val answerText: String,
    val copyValue: String,
    val kind: CommandResultKind
)

object CommandSearchHelper {

    private val unitConversionRegex = Regex(
        """^\s*(-?\d+(?:\.\d+)?)\s*([a-zA-Z°]+)\s+(?:to|in|as)\s+([a-zA-Z°]+)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val percentOfRegex = Regex(
        """^\s*(-?\d+(?:\.\d+)?)\s*%\s+of\s+(-?\d+(?:\.\d+)?)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val directUrlRegex = Regex(
        """^(https?://)?([a-zA-Z0-9-]+\.)+[a-zA-Z]{2,}(:\d+)?(/[^\s]*)?$""",
        RegexOption.IGNORE_CASE
    )

    fun evaluateInstantCommand(raw: String): InstantCommandResult? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        evaluateUnitConversion(trimmed)?.let { return it }
        evaluatePercentOf(trimmed)?.let { return it }
        evaluateMathExpression(trimmed)?.let { formatted ->
            return InstantCommandResult(
                title = "INSTANT CALCULATION",
                answerText = formatted,
                copyValue = formatted,
                kind = CommandResultKind.MATH
            )
        }
        looksLikeUrl(trimmed)?.let { normalizedUrl ->
            return InstantCommandResult(
                title = "OPEN DIRECT URL",
                answerText = normalizedUrl,
                copyValue = normalizedUrl,
                kind = CommandResultKind.DIRECT_URL
            )
        }
        return null
    }

    fun looksLikeUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.contains(' ')) return null
        if (!directUrlRegex.matches(trimmed)) return null
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun buildSearchUrl(engineId: String, query: String): String {
        val encoded = Uri.encode(query.trim())
        return when (engineId.uppercase()) {
            "DUCKDUCKGO" -> "https://duckduckgo.com/?q=$encoded"
            "GITHUB" -> "https://github.com/search?q=$encoded"
            else -> "https://www.google.com/search?q=$encoded"
        }
    }

    private fun evaluatePercentOf(raw: String): InstantCommandResult? {
        val match = percentOfRegex.matchEntire(raw) ?: return null
        val pct = match.groupValues[1].toDoubleOrNull() ?: return null
        val base = match.groupValues[2].toDoubleOrNull() ?: return null
        val value = (pct / 100.0) * base
        val formatted = formatNumber(value) ?: return null
        return InstantCommandResult(
            title = "PERCENTAGE",
            answerText = formatted,
            copyValue = formatted,
            kind = CommandResultKind.MATH
        )
    }

    fun evaluateUnitConversion(raw: String): InstantCommandResult? {
        val match = unitConversionRegex.matchEntire(raw.trim()) ?: return null
        val inputVal = match.groupValues[1].toDoubleOrNull() ?: return null
        val fromUnit = canonicalUnit(match.groupValues[2]) ?: return null
        val toUnit = canonicalUnit(match.groupValues[3]) ?: return null
        if (fromUnit == toUnit) return null

        val converted = convertUnits(inputVal, fromUnit, toUnit) ?: return null
        val formatted = formatNumber(converted) ?: return null
        val display = "$formatted ${displayUnitSuffix(toUnit)}"
        return InstantCommandResult(
            title = "UNIT CONVERSION (${fromUnit.uppercase()} → ${toUnit.uppercase()})",
            answerText = display,
            copyValue = formatted,
            kind = CommandResultKind.UNIT_CONVERSION
        )
    }

    fun evaluateMathExpression(raw: String): String? {
        val expr = raw.trim()
        if (expr.isEmpty()) return null
        // Require at least one mathematical operator or function/percentage so plain numbers like "2026" don't pop up
        val hasOperator = expr.any { it in charArrayOf('+', '*', '/', '^', '%') } ||
            expr.indexOf('-', startIndex = 1) > 0
        if (!hasOperator) return null

        val parser = MathParser(expr)
        val result = parser.parse() ?: return null
        return formatNumber(result)
    }

    private fun formatNumber(value: Double): String? {
        if (value.isNaN() || value.isInfinite()) return null
        val roundedInt = value.roundToLong()
        if (abs(value - roundedInt.toDouble()) < 1e-9 && abs(value) < 1e15) {
            return roundedInt.toString()
        }
        val rounded = (value * 1_000_000.0).roundToLong() / 1_000_000.0
        val text = rounded.toString()
        return if (text.contains('.')) {
            text.trimEnd('0').trimEnd('.')
        } else {
            text
        }
    }

    private fun canonicalUnit(raw: String): String? {
        return when (raw.lowercase().trimStart('°')) {
            "c", "celsius", "degc" -> "c"
            "f", "fahrenheit", "degf" -> "f"
            "k", "kelvin" -> "k"
            "mm" -> "mm"
            "cm" -> "cm"
            "m", "meter", "meters" -> "m"
            "km", "kilometer", "kilometers" -> "km"
            "in", "inch", "inches" -> "in"
            "ft", "foot", "feet" -> "ft"
            "yd", "yard", "yards" -> "yd"
            "mi", "mile", "miles" -> "mi"
            "g", "gram", "grams" -> "g"
            "kg", "kilogram", "kilograms" -> "kg"
            "oz", "ounce", "ounces" -> "oz"
            "lb", "lbs", "pound", "pounds" -> "lb"
            "kb" -> "kb"
            "mb" -> "mb"
            "gb" -> "gb"
            "tb" -> "tb"
            "s", "sec", "secs", "second", "seconds" -> "s"
            "min", "mins", "minute", "minutes" -> "min"
            "h", "hr", "hrs", "hour", "hours" -> "hr"
            "d", "day", "days" -> "day"
            else -> null
        }
    }

    private fun displayUnitSuffix(canonical: String): String {
        return when (canonical) {
            "c" -> "°C"
            "f" -> "°F"
            "k" -> "K"
            else -> canonical
        }
    }

    private fun convertUnits(value: Double, from: String, to: String): Double? {
        // Temperature
        val tempUnits = setOf("c", "f", "k")
        if (from in tempUnits && to in tempUnits) {
            val celsius = when (from) {
                "c" -> value
                "f" -> (value - 32.0) * 5.0 / 9.0
                "k" -> value - 273.15
                else -> return null
            }
            return when (to) {
                "c" -> celsius
                "f" -> celsius * 9.0 / 5.0 + 32.0
                "k" -> celsius + 273.15
                else -> null
            }
        }

        // Length (base: meters)
        val lengthToMeters = mapOf(
            "mm" to 0.001,
            "cm" to 0.01,
            "m" to 1.0,
            "km" to 1000.0,
            "in" to 0.0254,
            "ft" to 0.3048,
            "yd" to 0.9144,
            "mi" to 1609.344
        )
        if (from in lengthToMeters && to in lengthToMeters) {
            return value * lengthToMeters[from]!! / lengthToMeters[to]!!
        }

        // Mass (base: grams)
        val massToGrams = mapOf(
            "g" to 1.0,
            "kg" to 1000.0,
            "oz" to 28.349523125,
            "lb" to 453.59237
        )
        if (from in massToGrams && to in massToGrams) {
            return value * massToGrams[from]!! / massToGrams[to]!!
        }

        // Data (decimal/SI or binary? Use standard 1024 binary steps commonly expected on Android/PC)
        val dataToKb = mapOf(
            "kb" to 1.0,
            "mb" to 1024.0,
            "gb" to 1024.0 * 1024.0,
            "tb" to 1024.0 * 1024.0 * 1024.0
        )
        if (from in dataToKb && to in dataToKb) {
            return value * dataToKb[from]!! / dataToKb[to]!!
        }

        // Time (base: seconds)
        val timeToSeconds = mapOf(
            "s" to 1.0,
            "min" to 60.0,
            "hr" to 3600.0,
            "day" to 86400.0
        )
        if (from in timeToSeconds && to in timeToSeconds) {
            return value * timeToSeconds[from]!! / timeToSeconds[to]!!
        }

        return null
    }

    private class MathParser(private val input: String) {
        private var pos = 0

        fun parse(): Double? {
            return try {
                val value = parseExpression() ?: return null
                skipWhitespace()
                if (pos < input.length) null else value
            } catch (_: Exception) {
                null
            }
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun peek(): Char? {
            skipWhitespace()
            return if (pos < input.length) input[pos] else null
        }

        private fun parseExpression(): Double? {
            var left = parseTerm() ?: return null
            while (true) {
                val ch = peek()
                if (ch == '+' || ch == '-') {
                    pos++
                    val right = parseTerm() ?: return null
                    left = if (ch == '+') left + right else left - right
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): Double? {
            var left = parsePower() ?: return null
            while (true) {
                val ch = peek()
                if (ch == '*' || ch == '/' || ch == '%') {
                    // Distinguish modulo `a % b` vs unary percent suffix `a%`
                    if (ch == '%') {
                        val lookaheadIdx = pos + 1
                        var nextNonSpace = lookaheadIdx
                        while (nextNonSpace < input.length && input[nextNonSpace].isWhitespace()) {
                            nextNonSpace++
                        }
                        val nextChar = input.getOrNull(nextNonSpace)
                        val isBinaryModulo = nextChar != null && (nextChar.isDigit() || nextChar == '(' || nextChar == '.')
                        if (!isBinaryModulo) break
                    }
                    pos++
                    val right = parsePower() ?: return null
                    left = when (ch) {
                        '*' -> left * right
                        '/' -> {
                            if (abs(right) < 1e-15) return null
                            left / right
                        }
                        '%' -> {
                            if (abs(right) < 1e-15) return null
                            left % right
                        }
                        else -> left
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parsePower(): Double? {
            val base = parseUnary() ?: return null
            if (peek() == '^') {
                pos++
                val exp = parsePower() ?: return null
                return base.pow(exp)
            }
            return base
        }

        private fun parseUnary(): Double? {
            return when (peek()) {
                '+' -> {
                    pos++
                    parseUnary()
                }
                '-' -> {
                    pos++
                    parseUnary()?.let { -it }
                }
                else -> parsePostfix()
            }
        }

        private fun parsePostfix(): Double? {
            var value = parsePrimary() ?: return null
            while (peek() == '%') {
                pos++
                value /= 100.0
            }
            return value
        }

        private fun parsePrimary(): Double? {
            val ch = peek() ?: return null
            if (ch == '(') {
                pos++
                val inner = parseExpression() ?: return null
                if (peek() != ')') return null
                pos++
                return inner
            }
            if (ch.isDigit() || ch == '.') {
                val start = pos
                var hasDigit = false
                var hasDot = false
                while (pos < input.length) {
                    val c = input[pos]
                    if (c.isDigit()) {
                        hasDigit = true
                        pos++
                    } else if (c == '.' && !hasDot) {
                        hasDot = true
                        pos++
                    } else {
                        break
                    }
                }
                if (!hasDigit) return null
                return input.substring(start, pos).toDoubleOrNull()
            }
            return null
        }
    }
}
