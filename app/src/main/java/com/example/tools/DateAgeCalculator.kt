package com.example.tools

import java.time.LocalDate
import java.time.Period
import java.time.Year
import java.time.temporal.ChronoUnit

data class DateDifference(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalDays: Long,
    val totalWeeks: Long,
    val remainingWeekDays: Long,
    val isEndBeforeStart: Boolean
)

data class AgeResult(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalDaysLived: Long,
    val daysUntilNextBirthday: Long,
    val nextBirthdayDate: LocalDate,
    val isBirthdayToday: Boolean
)

object DateAgeCalculator {

    fun calculateDateDifference(start: LocalDate, end: LocalDate): DateDifference {
        val isReversed = end.isBefore(start)
        val from = if (isReversed) end else start
        val to = if (isReversed) start else end

        val period = Period.between(from, to)
        val totalDays = ChronoUnit.DAYS.between(from, to)
        val totalWeeks = totalDays / 7L
        val remainingDays = totalDays % 7L

        return DateDifference(
            years = period.years,
            months = period.months,
            days = period.days,
            totalDays = totalDays,
            totalWeeks = totalWeeks,
            remainingWeekDays = remainingDays,
            isEndBeforeStart = isReversed
        )
    }

    fun addOrSubtract(
        start: LocalDate,
        years: Long,
        months: Long,
        days: Long,
        add: Boolean
    ): LocalDate {
        val safeYears = years.coerceIn(0L, 10_000L)
        val safeMonths = months.coerceIn(0L, 120_000L)
        val safeDays = days.coerceIn(0L, 3_650_000L)
        return if (add) {
            start.plusYears(safeYears).plusMonths(safeMonths).plusDays(safeDays)
        } else {
            start.minusYears(safeYears).minusMonths(safeMonths).minusDays(safeDays)
        }
    }

    /**
     * Computes exact age and next birthday countdown.
     * Returns null if [birthDate] is after [asOfDate].
     */
    fun calculateAge(birthDate: LocalDate, asOfDate: LocalDate): AgeResult? {
        if (birthDate.isAfter(asOfDate)) return null

        val period = Period.between(birthDate, asOfDate)
        val totalDaysLived = ChronoUnit.DAYS.between(birthDate, asOfDate)

        val birthdayThisYear = birthdayInYear(birthDate, asOfDate.year)
        val isBirthdayToday = birthdayThisYear == asOfDate
        val nextBirthday = if (birthdayThisYear.isAfter(asOfDate)) {
            birthdayThisYear
        } else if (isBirthdayToday) {
            asOfDate
        } else {
            birthdayInYear(birthDate, asOfDate.year + 1)
        }

        val daysUntilNext = if (isBirthdayToday) {
            0L
        } else {
            ChronoUnit.DAYS.between(asOfDate, nextBirthday)
        }

        return AgeResult(
            years = period.years,
            months = period.months,
            days = period.days,
            totalDaysLived = totalDaysLived,
            daysUntilNextBirthday = daysUntilNext,
            nextBirthdayDate = nextBirthday,
            isBirthdayToday = isBirthdayToday
        )
    }

    private fun birthdayInYear(birthDate: LocalDate, year: Int): LocalDate {
        return if (birthDate.monthValue == 2 && birthDate.dayOfMonth == 29 && !Year.isLeap(year.toLong())) {
            LocalDate.of(year, 2, 28)
        } else {
            LocalDate.of(year, birthDate.monthValue, birthDate.dayOfMonth)
        }
    }
}
