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

/** "₹" for INR; the code itself if the phone has no symbol for it. */
fun currencySymbol(code: String, locale: Locale = Locale.getDefault()): String =
    runCatching { Currency.getInstance(code).getSymbol(locale) }.getOrDefault(code)

/** "just now", "5 min ago", "3 h ago", "yesterday", "12 Dec" (docs: "how long ago"). */
fun formatAgo(epochMillis: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val minutes = (now - epochMillis) / 60_000
    val day = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "$minutes min ago"
        minutes < 24 * 60 && day == today -> "${minutes / 60} h ago"
        day == today.minusDays(1) -> "yesterday"
        day.year == today.year -> shortDayFormat.format(day)
        else -> dayFormat.format(day)
    }
}

/** "10:02 am" today, otherwise "12 Dec, 10:02 am". */
fun formatWhen(epochMillis: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val time = Instant.ofEpochMilli(epochMillis).atZone(zone)
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val clock = timeFormat.format(time)
    return if (time.toLocalDate() == today) clock else "${shortDayFormat.format(time)}, $clock"
}

private val shortDayFormat = DateTimeFormatter.ofPattern("d MMM")
private val timeFormat = DateTimeFormatter.ofLocalizedTime(java.time.format.FormatStyle.SHORT)

/** "Today", "Yesterday", "12 Dec" or "12 Dec 2025": headings for lists grouped by day. */
fun formatDayLabel(epochMillis: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val day = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    return when {
        day == today -> "Today"
        day == today.minusDays(1) -> "Yesterday"
        day.year == today.year -> shortDayFormat.format(day)
        else -> dayFormat.format(day)
    }
}
