package com.example.scientificcalculator

import kotlin.math.*

/**
 * Pure Kotlin recursive-descent parser & evaluator for basic and scientific expressions.
 * Fixes included:
 * - Implicit multiplication: 2π, 2(3+4), (2)(3), 2sin(30)
 * - Postfix percentage: 100% -> 1, 50% -> 0.5, 200*10% -> 20
 * - Clean trig precision: sin(180) = 0, cos(90) = 0, tan(90) = ArithmeticException
 * - Auto-close unmatched opening parentheses
 * - Strip trailing binary operators (e.g. 23+23+ -> 23+23)
 */
object ScientificCalculatorEngine {

    fun evaluate(expression: String, isDegreeMode: Boolean = true): Double {
        var sanitized = expression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("√(", "sqrt(")
            .replace("π", "(${PI})")
            .replace(Regex("(?<![a-zA-Z])e(?![a-zA-Z])"), "(${E})")
            .replace(" ", "")

        // Strip trailing binary operators (e.g., 23+23+ -> 23+23)
        sanitized = sanitized.replace(Regex("[+\\-*/^]+$"), "")
        if (sanitized.isEmpty()) return 0.0

        // Auto-close unmatched opening parentheses
        val openCount = sanitized.count { it == '(' }
        val closeCount = sanitized.count { it == ')' }
        if (openCount > closeCount) {
            sanitized += ")".repeat(openCount - closeCount)
        }

        // Implicit multiplication: 2(, )(, )2, 2sqrt, etc.
        sanitized = sanitized
            .replace(Regex("(\\d|\\)|!|%)\\("), "$1*(")
            .replace(Regex("\\)(\\d)"), ")*$1")
            .replace(Regex("(\\d|\\)|!|%)([a-zA-Z])"), "$1*$2")

        return Parser(sanitized, isDegreeMode).parse()
    }

    private class Parser(
        private val input: String,
        private val isDegreeMode: Boolean
    ) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < input.length) input[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val result = parseExpression()
            if (pos < input.length) {
                throw IllegalArgumentException("Unexpected character: ${ch.toChar()}")
            }
            return result
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> {
                        val divisor = parseFactor()
                        if (divisor == 0.0) throw ArithmeticException("Division by zero")
                        x / divisor
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return +parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            val startPos = pos

            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing closing parenthesis")
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = input.substring(startPos, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) {
                while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) nextChar()
                val func = input.substring(startPos, pos).lowercase()
                x = parseFactor()
                x = applyFunction(func, x)
            } else {
                throw IllegalArgumentException("Unexpected: ${ch.toChar()}")
            }

            while (true) {
                when {
                    eat('!'.code) -> x = factorial(x)
                    eat('%'.code) -> x /= 100.0
                    else -> break
                }
            }

            if (eat('^'.code)) {
                x = x.pow(parseFactor())
            }

            return x
        }

        private fun cleanZero(v: Double): Double = if (abs(v) < 1e-12) 0.0 else v

        private fun applyFunction(func: String, value: Double): Double {
            val angle = if (isDegreeMode) Math.toRadians(value) else value
            return when (func) {
                "sqrt" -> {
                    if (value < 0) throw ArithmeticException("Invalid input for sqrt")
                    sqrt(value)
                }
                "sin" -> cleanZero(sin(angle))
                "cos" -> cleanZero(cos(angle))
                "tan" -> {
                    val c = cos(angle)
                    if (abs(c) < 1e-12) throw ArithmeticException("Undefined")
                    cleanZero(sin(angle) / c)
                }
                "asin" -> if (isDegreeMode) Math.toDegrees(asin(value)) else asin(value)
                "acos" -> if (isDegreeMode) Math.toDegrees(acos(value)) else acos(value)
                "atan" -> if (isDegreeMode) Math.toDegrees(atan(value)) else atan(value)
                "log" -> {
                    if (value <= 0) throw ArithmeticException("Invalid input for log")
                    log10(value)
                }
                "ln" -> {
                    if (value <= 0) throw ArithmeticException("Invalid input for ln")
                    ln(value)
                }
                else -> throw IllegalArgumentException("Unknown function: $func")
            }
        }

        private fun factorial(n: Double): Double {
            if (n < 0 || n != floor(n)) throw ArithmeticException("Invalid factorial")
            var result = 1.0
            for (i in 2..n.toInt()) {
                result *= i
            }
            return result
        }
    }
}
