package com.kelotra.app.core.date

import com.kelotra.app.core.time.currentEpochMillis

data class KelotraDate(
    val year: Int,
    val month: Int,
    val day: Int,
) {
    fun toIsoString(): String =
        "${year.pad4()}-${month.pad2()}-${day.pad2()}"

    fun toDisplayString(): String =
        "${day.pad2()}-${month.pad2()}-${year.pad4()}"
}

fun parseDisplayDateToIso(display: String): String? =
    parseDisplayDate(display)?.toIsoString()

fun formatIsoDateToDisplay(iso: String): String =
    parseIsoDate(iso)?.toDisplayString() ?: iso

fun isValidDisplayDate(display: String): Boolean =
    parseDisplayDate(display) != null

fun displayDateValidationError(
    display: String,
    requiredMessage: String,
): String? {
    val value = display.trim()
    if (value.isBlank()) return requiredMessage
    if (!value.hasDisplayDatePattern()) return "Format tanggal harus dd-MM-yyyy."
    return if (parseDisplayDate(value) == null) "Tanggal tidak valid." else null
}

fun parseDisplayDate(display: String): KelotraDate? {
    val value = display.trim()
    if (!value.hasDisplayDatePattern()) return null
    val day = value.substring(0, 2).toIntOrNull() ?: return null
    val month = value.substring(3, 5).toIntOrNull() ?: return null
    val year = value.substring(6, 10).toIntOrNull() ?: return null
    return KelotraDate(year = year, month = month, day = day).takeIf { it.isValid() }
}

fun parseIsoDate(iso: String): KelotraDate? {
    val value = iso.trim().take(10)
    if (!value.hasIsoDatePattern()) return null
    val year = value.substring(0, 4).toIntOrNull() ?: return null
    val month = value.substring(5, 7).toIntOrNull() ?: return null
    val day = value.substring(8, 10).toIntOrNull() ?: return null
    return KelotraDate(year = year, month = month, day = day).takeIf { it.isValid() }
}

fun isValidIsoDate(iso: String): Boolean =
    parseIsoDate(iso) != null

fun daysInMonth(year: Int, month: Int): Int =
    when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 0
    }

fun previousMonth(year: Int, month: Int): Pair<Int, Int> =
    if (month == 1) year - 1 to 12 else year to month - 1

fun nextMonth(year: Int, month: Int): Pair<Int, Int> =
    if (month == 12) year + 1 to 1 else year to month + 1

fun monthNameId(month: Int): String =
    listOf(
        "Januari",
        "Februari",
        "Maret",
        "April",
        "Mei",
        "Juni",
        "Juli",
        "Agustus",
        "September",
        "Oktober",
        "November",
        "Desember",
    ).getOrElse(month - 1) { "-" }

fun dayOfWeekIndexMondayFirst(
    year: Int,
    month: Int,
    day: Int,
): Int {
    val offsets = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
    var adjustedYear = year
    if (month < 3) adjustedYear -= 1
    val sundayFirst = (
        adjustedYear +
            adjustedYear / 4 -
            adjustedYear / 100 +
            adjustedYear / 400 +
            offsets[month - 1] +
            day
        ) % 7
    return (sundayFirst + 6) % 7
}

fun currentKelotraDate(): KelotraDate {
    val epochDay = floorDiv(currentEpochMillis(), MILLIS_PER_DAY)
    val zeroDay = epochDay + DAYS_FROM_CIVIL_TO_UNIX_EPOCH
    val era = floorDiv(zeroDay, DAYS_PER_ERA)
    val dayOfEra = zeroDay - era * DAYS_PER_ERA
    val yearOfEra = (
        dayOfEra -
            dayOfEra / 1460 +
            dayOfEra / 36524 -
            dayOfEra / 146096
        ) / 365
    var year = yearOfEra + era * 400
    val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
    val monthPrime = (5 * dayOfYear + 2) / 153
    val day = dayOfYear - (153 * monthPrime + 2) / 5 + 1
    val month = monthPrime + if (monthPrime < 10) 3 else -9
    year += if (month <= 2) 1 else 0
    return KelotraDate(year = year.toInt(), month = month.toInt(), day = day.toInt())
}

private fun KelotraDate.isValid(): Boolean =
    year in 1..9999 &&
        month in 1..12 &&
        day in 1..daysInMonth(year, month)

private fun isLeapYear(year: Int): Boolean =
    year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)

private fun String.hasDisplayDatePattern(): Boolean =
    length == 10 &&
        this[2] == '-' &&
        this[5] == '-' &&
        take(2).all { it.isDigit() } &&
        substring(3, 5).all { it.isDigit() } &&
        substring(6, 10).all { it.isDigit() }

private fun String.hasIsoDatePattern(): Boolean =
    length >= 10 &&
        this[4] == '-' &&
        this[7] == '-' &&
        take(4).all { it.isDigit() } &&
        substring(5, 7).all { it.isDigit() } &&
        substring(8, 10).all { it.isDigit() }

private fun Int.pad2(): String =
    toString().padStart(2, '0')

private fun Int.pad4(): String =
    toString().padStart(4, '0')

private fun floorDiv(
    dividend: Long,
    divisor: Long,
): Long {
    val quotient = dividend / divisor
    val remainder = dividend % divisor
    return if (remainder != 0L && (dividend xor divisor) < 0L) quotient - 1 else quotient
}

private const val MILLIS_PER_DAY = 86_400_000L
private const val DAYS_FROM_CIVIL_TO_UNIX_EPOCH = 719_468L
private const val DAYS_PER_ERA = 146_097L
