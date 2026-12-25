package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object ExpressionEvaluator {

    sealed interface EvalResult {
        data class Success(val value: Double, val formatted: String) : EvalResult
        data object Error : EvalResult
    }

    fun evaluate(rawExpression: String, isDegreeMode: Boolean = true): EvalResult {
        if (rawExpression.isBlank()) return EvalResult.Error
        return try {
            val normalized = preprocessExpression(rawExpression)
            val parser = Parser(normalized, isDegreeMode)
            val value = parser.parseExpression()
            if (parser.hasMoreTokens() || value.isNaN() || value.isInfinite()) {
                EvalResult.Error
            } else {
                val cleaned = if (kotlin.math.abs(value) < 1e-12) 0.0 else value
                EvalResult.Success(cleaned, formatNumber(cleaned))
            }
        } catch (_: Exception) {
            EvalResult.Error
        }
    }

    fun formatNumber(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "Error"
        val absVal = kotlin.math.abs(value)
        if (absVal != 0.0 && (absVal >= 1e12 || absVal < 1e-9)) {
            val sci = DecimalFormat("0.######E0", DecimalFormatSymbols(Locale.US))
            return sci.format(value)
        }
        val bd = BigDecimal(value).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros()
        val plain = bd.toPlainString()
        return addThousandsCommas(plain)
    }

    fun formatInputString(raw: String): String {
        if (raw == "Error" || raw.isEmpty()) return raw
        // Format numbers inside an expression while keeping operators intact
        val regex = Regex("""\d+(\.\d*)?""")
        return regex.replace(raw) { match ->
            val token = match.value
            if (token.length > 14 && !token.contains('.')) return@replace token
            addThousandsCommas(token)
        }
    }

    fun addThousandsCommas(numeric: String): String {
        val isNeg = numeric.startsWith("-") || numeric.startsWith("−")
        val body = if (isNeg) numeric.substring(1) else numeric
        val dotIndex = body.indexOf('.')
        val intPart = if (dotIndex >= 0) body.substring(0, dotIndex) else body
        val decPart = if (dotIndex >= 0) body.substring(dotIndex) else ""
        if (intPart.isEmpty()) return numeric
        val grouped = buildString {
            for (i in intPart.indices) {
                if (i > 0 && (intPart.length - i) % 3 == 0) append(',')
                append(intPart[i])
            }
        }
        val prefix = if (numeric.startsWith("−")) "−" else if (numeric.startsWith("-")) "-" else ""
        return prefix + grouped + decPart
    }

    private fun preprocessExpression(raw: String): String {
        var s = raw.trim()
            .replace(",", "")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("√(", "sqrt(")
            .replace("√", "sqrt")
            .replace(" ", "")

        // Auto-close unmatched parentheses
        val openCount = s.count { it == '(' }
        val closeCount = s.count { it == ')' }
        if (openCount > closeCount) {
            s += ")".repeat(openCount - closeCount)
        }
        return s
    }

    private class Parser(
        private val input: String,
        private val isDegreeMode: Boolean
    ) {
        private var pos = 0

        fun hasMoreTokens(): Boolean = pos < input.length

        private fun peek(): Char? = if (pos < input.length) input[pos] else null

        private fun consume(): Char = input[pos++]

        fun parseExpression(): Double {
            var left = parseTerm()
            while (true) {
                when (peek()) {
                    '+' -> {
                        consume()
                        left += parseTerm()
                    }
                    '-' -> {
                        consume()
                        left -= parseTerm()
                    }
                    else -> return left
                }
            }
        }

        private fun parseTerm(): Double {
            var left = parsePower()
            while (true) {
                when (peek()) {
                    '*' -> {
                        consume()
                        left *= parsePower()
                    }
                    '/' -> {
                        consume()
                        val right = parsePower()
                        if (right == 0.0) throw ArithmeticException("Division by zero")
                        left /= right
                    }
                    '(', 'π', 'e' -> {
                        // Implicit multiplication: e.g. 2(3), 2π, (2)(3)
                        left *= parsePower()
                    }
                    else -> {
                        val next = peek()
                        if (next != null && next.isLetter()) {
                            left *= parsePower()
                        } else {
                            return left
                        }
                    }
                }
            }
        }

        private fun parsePower(): Double {
            val base = parseUnary()
            return if (peek() == '^') {
                consume()
                val exponent = parsePower()
                base.pow(exponent)
            } else {
                base
            }
        }

        private fun parseUnary(): Double {
            return when (peek()) {
                '+' -> {
                    consume()
                    parseUnary()
                }
                '-' -> {
                    consume()
                    -parseUnary()
                }
                else -> parsePostfix()
            }
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (true) {
                when (peek()) {
                    '%' -> {
                        consume()
                        value /= 100.0
                    }
                    '!' -> {
                        consume()
                        value = factorial(value)
                    }
                    else -> return value
                }
            }
        }

        private fun parsePrimary(): Double {
            val ch = peek() ?: throw IllegalArgumentException("Unexpected end of expression")
            if (ch == '(') {
                consume()
                val value = parseExpression()
                if (peek() != ')') throw IllegalArgumentException("Expected )")
                consume()
                return value
            }
            if (ch == 'π') {
                consume()
                return PI
            }
            if (ch.isDigit() || ch == '.') {
                return parseNumber()
            }
            if (ch.isLetter()) {
                val start = pos
                while (peek()?.isLetter() == true) consume()
                val ident = input.substring(start, pos)
                if (ident == "e" && peek() != '(') {
                    return Math.E
                }
                if (ident == "pi" && peek() != '(') {
                    return PI
                }
                val arg = if (peek() == '(') {
                    consume()
                    val v = parseExpression()
                    if (peek() != ')') throw IllegalArgumentException("Expected ) after function")
                    consume()
                    v
                } else {
                    parseUnary()
                }
                return applyFunction(ident, arg)
            }
            throw IllegalArgumentException("Unexpected character: $ch")
        }

        private fun parseNumber(): Double {
            val start = pos
            var hasDot = false
            while (true) {
                val c = peek() ?: break
                if (c.isDigit()) {
                    consume()
                } else if (c == '.' && !hasDot) {
                    hasDot = true
                    consume()
                } else {
                    break
                }
            }
            // Scientific notation e.g. 1.5E-4
            if ((peek() == 'E' || peek() == 'e') && pos + 1 < input.length &&
                (input[pos + 1].isDigit() || input[pos + 1] == '+' || input[pos + 1] == '-')
            ) {
                consume()
                if (peek() == '+' || peek() == '-') consume()
                while (peek()?.isDigit() == true) consume()
            }
            return input.substring(start, pos).toDouble()
        }

        private fun applyFunction(name: String, arg: Double): Double {
            val rad = if (isDegreeMode) Math.toRadians(arg) else arg
            return when (name) {
                "sin" -> sin(rad)
                "cos" -> cos(rad)
                "tan" -> {
                    val c = cos(rad)
                    if (kotlin.math.abs(c) < 1e-15) throw ArithmeticException("Undefined tan")
                    tan(rad)
                }
                "asin" -> {
                    val r = asin(arg)
                    if (isDegreeMode) Math.toDegrees(r) else r
                }
                "acos" -> {
                    val r = acos(arg)
                    if (isDegreeMode) Math.toDegrees(r) else r
                }
                "atan" -> {
                    val r = atan(arg)
                    if (isDegreeMode) Math.toDegrees(r) else r
                }
                "lg", "log" -> {
                    if (arg <= 0.0) throw ArithmeticException("Log of non-positive")
                    log10(arg)
                }
                "ln" -> {
                    if (arg <= 0.0) throw ArithmeticException("Ln of non-positive")
                    ln(arg)
                }
                "sqrt" -> {
                    if (arg < 0.0) throw ArithmeticException("Sqrt of negative")
                    sqrt(arg)
                }
                "exp" -> exp(arg)
                else -> throw IllegalArgumentException("Unknown function: $name")
            }
        }

        private fun factorial(n: Double): Double {
            if (n < 0.0 || n > 170.0 || n != kotlin.math.floor(n)) {
                throw ArithmeticException("Invalid factorial")
            }
            var res = 1.0
            val limit = n.toInt()
            for (i in 2..limit) {
                res *= i
            }
            return res
        }
    }
}
