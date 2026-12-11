package com.thetriptracker.app.domain.money

import java.util.Currency

/** Turning typed text into minor units and back, with no floating point anywhere. */
object MinorUnits {

    /** Largest whole-unit part accepted when typing an amount (12 digits). */
    private const val MAX_WHOLE_DIGITS = 12

    /** Minor digits for an ISO 4217 code (INR 2, JPY 0, KWD 3); 2 if the code is unknown. */
    fun decimalsFor(currencyCode: String): Int =
        runCatching { Currency.getInstance(currencyCode).defaultFractionDigits }
            .getOrNull()
            ?.takeIf { it >= 0 }
            ?: 2

    /**
     * "1,234.5" → 123450 (with 2 decimals). Commas and spaces are ignored. Returns null for
     * anything that is not a plain non-negative amount with at most [decimals] decimal digits.
     */
    fun parse(text: String, decimals: Int): Long? {
        val cleaned = text.filterNot { it == ',' || it.isWhitespace() }
        val dot = cleaned.indexOf('.')
        val whole = if (dot < 0) cleaned else cleaned.substring(0, dot)
        val fraction = if (dot < 0) "" else cleaned.substring(dot + 1)
        val valid = (whole.isNotEmpty() || fraction.isNotEmpty()) &&
            whole.all { it in '0'..'9' } && fraction.all { it in '0'..'9' } &&
            whole.length <= MAX_WHOLE_DIGITS && fraction.length <= decimals
        if (!valid) return null
        val scale = pow10(decimals)
        val wholePart = if (whole.isEmpty()) 0 else whole.toLong()
        val fractionPart = if (fraction.isEmpty()) 0 else fraction.padEnd(decimals, '0').toLong()
        return wholePart * scale + fractionPart
    }

    /** 10050 → "100.50" (with 2 decimals). Plain digits; grouping and currency symbol are the UI's job. */
    fun format(minor: Long, decimals: Int): String {
        val sign = if (minor < 0) "-" else ""
        require(minor != Long.MIN_VALUE) { "Amount out of range" }
        val abs = kotlin.math.abs(minor)
        if (decimals == 0) return sign + abs
        val scale = pow10(decimals)
        return sign + (abs / scale) + "." + (abs % scale).toString().padStart(decimals, '0')
    }

    private fun pow10(n: Int): Long {
        var r = 1L
        repeat(n) { r *= 10 }
        return r
    }
}
