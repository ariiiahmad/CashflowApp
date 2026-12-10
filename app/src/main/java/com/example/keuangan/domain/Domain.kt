package com.example.keuangan.domain

import com.example.keuangan.data.model.TransactionWithCategory
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

data class DateRange(val start: LocalDate, val end: LocalDate)

enum class Period {
    DAY, WEEK, MONTH;

    /** Inclusive range containing [anchor]. Weeks run Monday to Sunday. */
    fun range(anchor: LocalDate): DateRange = when (this) {
        DAY -> DateRange(anchor, anchor)
        WEEK -> {
            val start = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            DateRange(start, start.plusDays(6))
        }
        MONTH -> DateRange(anchor.withDayOfMonth(1), anchor.with(TemporalAdjusters.lastDayOfMonth()))
    }

    fun shift(anchor: LocalDate, steps: Int): LocalDate = when (this) {
        DAY -> anchor.plusDays(steps.toLong())
        WEEK -> anchor.plusWeeks(steps.toLong())
        MONTH -> anchor.plusMonths(steps.toLong())
    }
}

data class Summary(val income: Long, val expense: Long) {
    val balance: Long get() = income - expense
}

/** [closingBalance] is accumulated from all months up to and including [month]. */
data class MonthSummary(val month: YearMonth, val summary: Summary, val closingBalance: Long)

data class DayGroup(val date: LocalDate, val items: List<TransactionWithCategory>)

/** Input must already be ordered by date; group order follows the input. */
fun List<TransactionWithCategory>.groupByDate(): List<DayGroup> =
    groupBy { it.transaction.date }.map { (date, items) -> DayGroup(date, items) }

fun YearMonth.toDateRange(): DateRange = DateRange(atDay(1), atEndOfMonth())
