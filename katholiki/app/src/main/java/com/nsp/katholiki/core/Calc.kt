/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.core

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * The arithmetic behind the disguise calculator: + − × ÷ %, brackets and decimals, evaluated
 * with operator precedence. It is a real, working calculator.
 */
object Calc {
    class CalcError(message: String) : Exception(message)

    private val mc = MathContext(16, RoundingMode.HALF_EVEN)

    fun evaluate(expression: String): BigDecimal {
        val p = Parser(expression.replace('×', '*').replace('÷', '/').replace('−', '-').replace(" ", ""))
        val v = p.expr()
        if (p.pos != p.s.length) throw CalcError("Unexpected '${p.s[p.pos]}'")
        return v
    }

    /** Result for the display: no trailing zeros, no exponent for ordinary numbers. */
    fun format(value: BigDecimal): String {
        val v = value.round(mc).stripTrailingZeros()
        return if (v.abs() >= BigDecimal("1e15") || (v.signum() != 0 && v.abs() < BigDecimal("1e-9"))) v.toString() else v.toPlainString()
    }

    private class Parser(val s: String) {
        var pos = 0

        fun expr(): BigDecimal {
            var v = term()
            while (pos < s.length && (s[pos] == '+' || s[pos] == '-')) {
                val op = s[pos++]
                val r = term()
                v = if (op == '+') v.add(r, mc) else v.subtract(r, mc)
            }
            return v
        }

        fun term(): BigDecimal {
            var v = factor()
            while (pos < s.length && (s[pos] == '*' || s[pos] == '/')) {
                val op = s[pos++]
                val r = factor()
                v = if (op == '*') v.multiply(r, mc) else {
                    if (r.signum() == 0) throw CalcError("Can't divide by 0")
                    v.divide(r, mc)
                }
            }
            return v
        }

        fun factor(): BigDecimal {
            if (pos < s.length && s[pos] == '-') { pos++; return factor().negate() }
            if (pos < s.length && s[pos] == '+') { pos++; return factor() }
            var v: BigDecimal
            if (pos < s.length && s[pos] == '(') {
                pos++
                v = expr()
                if (pos >= s.length || s[pos] != ')') throw CalcError("Missing )")
                pos++
            } else {
                val start = pos
                while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                if (start == pos) throw CalcError(if (pos < s.length) "Unexpected '${s[pos]}'" else "Incomplete")
                v = s.substring(start, pos).toBigDecimalOrNull() ?: throw CalcError("Bad number")
            }
            while (pos < s.length && s[pos] == '%') { pos++; v = v.divide(BigDecimal(100), mc) }
            return v
        }
    }
}
