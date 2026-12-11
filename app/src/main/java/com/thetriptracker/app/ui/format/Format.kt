package com.thetriptracker.app.ui.format

import com.thetriptracker.app.domain.money.MinorUnits
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale

/*
 * Display-only formatting. Amounts stay Long minor units everywhere else; BigDecimal keeps this
 * exact (no floating point).
 */

/** ₹50,000 / ₹1,234.50: whole amounts drop the zero paise. */
fun formatMoney(minor: Long, currencyCode: String, locale: Locale = Locale.getDefault()): String {
    val decimals = MinorUnits.decimalsFor(currencyCode)
    val format = NumberFormat.getCurrencyInstance(locale)
    runCatching { format.currency = Currency.getInstance(currencyCode) }
    val whole = decimals == 0 || minor % pow10(decimals) == 0L
    format.minimumFractionDigits = if (whole) 0 else decimals
    format.maximumFractionDigits = if (whole) 0 else decimals
    return format.format(BigDecimal.valueOf(minor, decimals))
}

/** The currency of the phone's region (the trip creator's region, docs/trip-lifecycle.md). */
fun regionCurrency(locale: Locale = Locale.getDefault()): String =
    runCatching { Currency.getInstance(Locale.Builder().setRegion(locale.country).build()).currencyCode }
        .getOrNull() ?: "INR"

fun currencyName(code: String, locale: Locale = Locale.getDefault()): String =
    runCatching { Currency.getInstance(code).getDisplayName(locale) }.getOrDefault(code)

private val dayFormat = DateTimeFormatter.ofPattern("d MMM yyyy")

/** "12 Dec 2026". */
fun formatDay(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    dayFormat.format(Instant.ofEpochMilli(epochMillis).atZone(zone))

private fun pow10(n: Int): Long {
    var r = 1L
    repeat(n) { r *= 10 }
    return r
}
