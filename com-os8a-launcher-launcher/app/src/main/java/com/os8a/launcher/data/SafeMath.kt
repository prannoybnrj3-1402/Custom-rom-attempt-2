package com.os8a.launcher.data

import kotlin.math.abs
import kotlin.math.roundToLong

object SafeMath {
    fun evaluate(raw: String): Double? {
        val expr = raw.replace(" ", "")
        if (expr.isEmpty()) return null
        if (!expr.all { it in "0123456789+-*/().%" }) return null

        var pos = 0

        fun peek(): Char = if (pos < expr.length) expr[pos] else '\u0000'

        lateinit var parseExpr: () -> Double
        lateinit var parseTerm: () -> Double
        lateinit var parseFactor: () -> Double

        parseFactor = {
            when (peek()) {
                '+' -> {
                    pos++
                    parseFactor()
                }
                '-' -> {
                    pos++
                    -parseFactor()
                }
                '(' -> {
                    pos++
                    val value = parseExpr()
                    if (peek() != ')') throw IllegalArgumentException("Unclosed paren")
                    pos++
                    value
                }
                else -> {
                    val start = pos
                    var seenDot = false
                    while (pos < expr.length) {
                        val c = expr[pos]
                        if (c in '0'..'9') {
                            pos++
                        } else if (c == '.' && !seenDot) {
                            seenDot = true
                            pos++
                        } else {
                            break
                        }
                    }
                    if (pos == start) throw IllegalArgumentException("Expected number")
                    expr.substring(start, pos).toDouble()
                }
            }
        }

        parseTerm = {
            var value = parseFactor()
            while (pos < expr.length) {
                when (peek()) {
                    '*' -> { pos++; value *= parseFactor() }
                    '/' -> {
                        pos++
                        val rhs = parseFactor()
                        if (rhs == 0.0) throw ArithmeticException("Div by zero")
                        value /= rhs
                    }
                    '%' -> {
                        pos++
                        val rhs = parseFactor()
                        if (rhs == 0.0) throw ArithmeticException("Mod by zero")
                        value %= rhs
                    }
                    else -> break
                }
            }
            value
        }

        parseExpr = {
            var value = parseTerm()
            while (pos < expr.length) {
                when (peek()) {
                    '+' -> { pos++; value += parseTerm() }
                    '-' -> { pos++; value -= parseTerm() }
                    else -> break
                }
            }
            value
        }

        return runCatching {
            val result = parseExpr()
            if (pos != expr.length || !result.isFinite()) null
            else (result * 1e10).roundToLong() / 1e10
        }.getOrNull()
    }

    fun format(value: Double): String {
        val asLong = value.toLong()
        return if (abs(value - asLong.toDouble()) < 1e-9) {
            asLong.toString()
        } else {
            value.toString().trimEnd('0').trimEnd('.')
        }
    }
}
