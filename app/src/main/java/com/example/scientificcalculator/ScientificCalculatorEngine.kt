package com.example.scientificcalculator

import kotlin.math.*

/**
 * Pure Kotlin recursive-descent parser & evaluator for basic and scientific expressions.
 * Supports: +, -, *, /, ^, %, parentheses, !, π, e, sin, cos, tan, asin, acos, atan, log, ln, sqrt.
 */
object ScientificCalculatorEngine {

    fun evaluate(expression: String, isDegreeMode: Boolean = true): Double {
        val sanitized = expression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("√(", "sqrt(")
            .replace("π", PI.toString())
            .replace(Regex("(?<![a-zA-Z])e(?![a-zA-Z])"), E.toString())
            .replace(" ", "")

        require(sanitized.isNotEmpty()) { "Empty expression" }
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
                    eat('%'.code) -> x % parseFactor()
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

            if (eat('!'.code)) {
                x = factorial(x)
            }

            if (eat('^'.code)) {
                x = x.pow(parseFactor())
            }

            return x
        }

        private fun applyFunction(func: String, value: Double): Double {
            val angle = if (isDegreeMode) Math.toRadians(value) else value
            return when (func) {
                "sqrt" -> {
                    if (value < 0) throw ArithmeticException("Invalid input for sqrt")
                    sqrt(value)
                }
                "sin" -> sin(angle)
                "cos" -> cos(angle)
                "tan" -> tan(angle)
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
