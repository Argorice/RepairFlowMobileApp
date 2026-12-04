package com.argorice.repairflow.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.argorice.repairflow.R
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Currency
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/** .NET writes UTC timestamps with a "Z" and up to seven fraction digits; tolerate a missing offset too. */
fun parseInstant(raw: String?): Instant? {
    if (raw.isNullOrBlank()) return null
    return runCatching { OffsetDateTime.parse(raw).toInstant() }
        .recoverCatching { LocalDateTime.parse(raw).toInstant(ZoneOffset.UTC) }
        .getOrNull()
}

fun parseDate(raw: String?): LocalDate? = raw?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }

@Composable
@ReadOnlyComposable
fun appLocale(): Locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()

object Format {
    private val zone: ZoneId get() = ZoneId.systemDefault()

    fun money(value: Double, locale: Locale): String {
        val format = NumberFormat.getCurrencyInstance(locale)
        format.currency = Currency.getInstance("USD")
        val whole = abs(value - value.roundToLong()) < 0.005
        format.minimumFractionDigits = if (whole) 0 else 2
        format.maximumFractionDigits = if (whole) 0 else 2
        return format.format(value)
    }

    fun number(value: Double, locale: Locale): String {
        val format = NumberFormat.getNumberInstance(locale)
        format.maximumFractionDigits = 2
        return format.format(value)
    }

    fun date(instant: Instant, locale: Locale): String {
        val local = instant.atZone(zone)
        val pattern = if (local.year == LocalDate.now(zone).year) "d MMM" else "d MMM yyyy"
        return DateTimeFormatter.ofPattern(pattern, locale).format(local)
    }

    fun dateTime(instant: Instant, locale: Locale): String {
        val local = instant.atZone(zone)
        val pattern = if (local.year == LocalDate.now(zone).year) "d MMM, HH:mm" else "d MMM yyyy, HH:mm"
        return DateTimeFormatter.ofPattern(pattern, locale).format(local)
    }

    fun time(instant: Instant, locale: Locale): String =
        DateTimeFormatter.ofPattern("HH:mm", locale).format(instant.atZone(zone))

    fun dayMonth(date: LocalDate, locale: Locale): String = DateTimeFormatter.ofPattern("d MMM", locale).format(date)

    fun weekdayShort(date: LocalDate, locale: Locale): String = DateTimeFormatter.ofPattern("EEEEE", locale).format(date)

    fun isToday(instant: Instant): Boolean = instant.atZone(zone).toLocalDate() == LocalDate.now(zone)

    fun localDate(instant: Instant): LocalDate = instant.atZone(zone).toLocalDate()

    fun daysAgo(date: LocalDate): Long = ChronoUnit.DAYS.between(date, LocalDate.now(zone))
}

@Composable
fun relativeTime(raw: String?): String {
    val instant = parseInstant(raw) ?: return ""
    val locale = appLocale()
    val minutes = ChronoUnit.MINUTES.between(instant, Instant.now()).coerceAtLeast(0)
    return when {
        minutes < 1 -> stringResource(R.string.time_just_now)
        minutes < 60 -> stringResource(R.string.time_minutes, minutes.toInt())
        minutes < 24 * 60 -> stringResource(R.string.time_hours, (minutes / 60).toInt())
        minutes < 7 * 24 * 60 -> stringResource(R.string.time_days, (minutes / (24 * 60)).toInt())
        else -> Format.date(instant, locale)
    }
}

@Composable
fun fileSize(bytes: Long): String {
    val locale = appLocale()
    return when {
        bytes < 1024 -> stringResource(R.string.size_bytes, bytes.toString())
        bytes < 1024 * 1024 -> stringResource(R.string.size_kb, (bytes / 1024).toString())
        else -> stringResource(R.string.size_mb, String.format(locale, "%.1f", bytes / 1024.0 / 1024.0))
    }
}

@Composable
fun repairDuration(hours: Double): String {
    val locale = appLocale()
    return if (hours < 48) {
        stringResource(R.string.duration_hours, String.format(locale, "%.0f", hours))
    } else {
        stringResource(R.string.duration_days, String.format(locale, "%.1f", hours / 24))
    }
}
