package com.example.core.search

import android.net.Uri
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

import kotlin.random.Random

enum class CommandResultKind {
    MATH,
    UNIT_CONVERSION,
    DIRECT_URL,
    QUICK_NOTE,
    TIP_SPLIT,
    RANDOM
}

data class InstantCommandResult(
    val title: String,
    val answerText: String,
    val copyValue: String,
    val kind: CommandResultKind,
    val extractedUrl: String? = null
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

    private val quickNoteRegex = Regex(
        """^\s*(?:>|note:|shelf:)\s*(.+)$""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val embeddedUrlRegex = Regex("""https?://[^\s]+""", RegexOption.IGNORE_CASE)
    private val tipRegex = Regex(
        """^\s*(?:tip\s+)?(\d+(?:\.\d+)?)\s*%\s*(?:tip\s+)?(?:on|of)\s*\$?(\d+(?:\.\d+)?)(?:\s*(?:/|split)\s*(\d+))?\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val diceRegex = Regex(
        """^\s*(?:roll\s+)?(\d{0,2})d(\d{1,4})(?:\s*([+-])\s*(\d{1,4}))?\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val rangeRandomRegex = Regex(
        """^\s*(?:rand|random)\s+(-?\d+)\s*(?:\.\.|-|to|\s)\s*(-?\d+)\s*$""",
        RegexOption.IGNORE_CASE
    )

    fun evaluateInstantCommand(
        raw: String,
        enableQuickNote: Boolean = true,
        enableExtraTools: Boolean = true,
        randomSeed: Int? = null
    ): InstantCommandResult? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        if (enableQuickNote) {
            evaluateQuickNote(trimmed)?.let { return it }
        }
        if (enableExtraTools) {
            evaluateRandomCommand(trimmed, randomSeed)?.let { return it }
            evaluateTipSplit(trimmed)?.let { return it }
        }
        evaluateUnitConversion(trimmed, includeExtraUnits = enableExtraTools)?.let { return it }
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

    private fun evaluateQuickNote(raw: String): InstantCommandResult? {
        val match = quickNoteRegex.matchEntire(raw) ?: return null
        val body = match.groupValues[1].trim()
        if (body.isEmpty()) return null
        val rawUrl = embeddedUrlRegex.find(body)?.value
        val url = rawUrl?.trimEnd('.', ',', ';', ')')
        val cleanText = if (rawUrl != null && url != null) {
            body.replace(rawUrl, "").replace(Regex("""\s+"""), " ").trim().ifBlank { url }
        } else {
            body
        }
        return InstantCommandResult(
            title = if (url != null) "SAVE NOTE + LINK TO SHELF" else "QUICK-CAPTURE TO SHELF",
            answerText = cleanText,
            copyValue = cleanText,
            kind = CommandResultKind.QUICK_NOTE,
            extractedUrl = url
        )
    }

    private fun evaluateTipSplit(raw: String): InstantCommandResult? {
        if (!raw.contains("tip", ignoreCase = true) && !raw.contains("split", ignoreCase = true)) {
            return null
        }
        val match = tipRegex.matchEntire(raw) ?: return null
        val pct = match.groupValues[1].toDoubleOrNull() ?: return null
        val bill = match.groupValues[2].toDoubleOrNull() ?: return null
        val people = match.groupValues[3].toIntOrNull()?.coerceIn(1, 99) ?: 1
        val tip = bill * (pct / 100.0)
        val total = bill + tip
        val tipStr = formatCurrency(tip)
        val totalStr = formatCurrency(total)
        val answer = if (people > 1) {
            val eachStr = formatCurrency(total / people)
            "$eachStr each • Total $totalStr (tip $tipStr)"
        } else {
            "Total $totalStr (tip $tipStr)"
        }
        return InstantCommandResult(
            title = if (people > 1) "TIP & SPLIT ($people WAYS)" else "TIP CALCULATOR",
            answerText = answer,
            copyValue = if (people > 1) formatCurrency(total / people) else totalStr,
            kind = CommandResultKind.TIP_SPLIT
        )
    }

    private fun evaluateRandomCommand(raw: String, randomSeed: Int?): InstantCommandResult? {
        val rng = if (randomSeed != null) Random(randomSeed) else Random.Default
        val lower = raw.lowercase()
        if (lower == "coin" || lower == "flip" || lower == "flip coin" || lower == "flip a coin" || lower == "coin flip" || lower == "coinflip") {
            val side = if (rng.nextBoolean()) "HEADS" else "TAILS"
            return InstantCommandResult(
                title = "COIN FLIP",
                answerText = side,
                copyValue = side,
                kind = CommandResultKind.RANDOM
            )
        }
        rangeRandomRegex.matchEntire(raw)?.let { m ->
            val a = m.groupValues[1].toIntOrNull() ?: return@let
            val b = m.groupValues[2].toIntOrNull() ?: return@let
            val min = minOf(a, b)
            val max = maxOf(a, b)
            if (max - min > 1_000_000) return@let
            val pick = rng.nextInt(min, max + 1)
            return InstantCommandResult(
                title = "RANDOM ($min..$max)",
                answerText = pick.toString(),
                copyValue = pick.toString(),
                kind = CommandResultKind.RANDOM
            )
        }
        diceRegex.matchEntire(raw)?.let { m ->
            val count = m.groupValues[1].toIntOrNull()?.coerceIn(1, 20) ?: 1
            val sides = m.groupValues[2].toIntOrNull()?.coerceIn(2, 1000) ?: return@let
            val sign = m.groupValues[3]
            val mod = m.groupValues[4].toIntOrNull() ?: 0
            val rolls = List(count) { rng.nextInt(1, sides + 1) }
            val signedMod = when (sign) {
                "+" -> mod
                "-" -> -mod
                else -> 0
            }
            val total = rolls.sum() + signedMod
            val detail = when {
                count == 1 && signedMod == 0 -> "$total"
                signedMod != 0 -> "$total  [${rolls.joinToString("+")}] $sign$mod"
                else -> "$total  [${rolls.joinToString("+")}]"
            }
            val label = buildString {
                append("DICE (${count}d$sides")
                if (signedMod != 0) append("$sign$mod")
                append(")")
            }
            return InstantCommandResult(
                title = label,
                answerText = detail,
                copyValue = total.toString(),
                kind = CommandResultKind.RANDOM
            )
        }
        return null
    }

    private fun formatCurrency(value: Double): String {
        return String.format(java.util.Locale.US, "%.2f", value)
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

    fun evaluateUnitConversion(raw: String, includeExtraUnits: Boolean = true): InstantCommandResult? {
        val match = unitConversionRegex.matchEntire(raw.trim()) ?: return null
        val inputVal = match.groupValues[1].toDoubleOrNull() ?: return null
        val fromUnit = canonicalUnit(match.groupValues[2], includeExtraUnits) ?: return null
        val toUnit = canonicalUnit(match.groupValues[3], includeExtraUnits) ?: return null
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

    private fun canonicalUnit(raw: String, includeExtraUnits: Boolean): String? {
        val base = when (raw.lowercase().trimStart('°')) {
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
        if (base != null || !includeExtraUnits) return base
        return when (raw.lowercase()) {
            "ml", "milliliter", "milliliters" -> "ml"
            "l", "liter", "liters" -> "l"
            "tsp", "teaspoon", "teaspoons" -> "tsp"
            "tbsp", "tablespoon", "tablespoons" -> "tbsp"
            "floz", "fl_oz" -> "floz"
            "cup", "cups" -> "cup"
            "pt", "pint", "pints" -> "pt"
            "qt", "quart", "quarts" -> "qt"
            "gal", "gallon", "gallons" -> "gal"
            "mph" -> "mph"
            "kmh", "kph" -> "kmh"
            "mps" -> "mps"
            "kt", "knot", "knots" -> "knots"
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

        // Volume (base: milliliters)
        val volumeToMl = mapOf(
            "ml" to 1.0,
            "l" to 1000.0,
            "tsp" to 4.92892159375,
            "tbsp" to 14.78676478125,
            "floz" to 29.5735295625,
            "cup" to 236.5882365,
            "pt" to 473.176473,
            "qt" to 946.352946,
            "gal" to 3785.411784
        )
        if (from in volumeToMl && to in volumeToMl) {
            return value * volumeToMl[from]!! / volumeToMl[to]!!
        }

        // Speed (base: meters per second)
        val speedToMps = mapOf(
            "mps" to 1.0,
            "kmh" to 1.0 / 3.6,
            "mph" to 0.44704,
            "knots" to 0.5144444444
        )
        if (from in speedToMps && to in speedToMps) {
            return value * speedToMps[from]!! / speedToMps[to]!!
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
