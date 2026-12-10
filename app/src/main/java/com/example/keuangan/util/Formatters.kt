package com.example.keuangan.util

import com.example.keuangan.domain.Period
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val ID_LOCALE: Locale = Locale.forLanguageTag("id-ID")

object CurrencyFormatter {
    /** 1500000 -> "Rp 1.500.000" */
    fun format(amount: Long): String {
        val symbols = DecimalFormatSymbols(ID_LOCALE).apply { groupingSeparator = '.' }
        val digits = DecimalFormat("#,##0", symbols).format(abs(amount))
        return if (amount < 0) "-Rp $digits" else "Rp $digits"
    }
}

object DateFormatter {
    private val dayFmt = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", ID_LOCALE)
    private val shortFmt = DateTimeFormatter.ofPattern("d MMM yyyy", ID_LOCALE)
    private val monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy", ID_LOCALE)

    fun day(date: LocalDate): String = dayFmt.format(date)

    fun short(date: LocalDate): String = shortFmt.format(date)

    fun month(month: YearMonth): String = monthFmt.format(month)

    fun periodLabel(period: Period, anchor: LocalDate): String {
        val range = period.range(anchor)
        return when (period) {
            Period.DAY -> day(anchor)
            Period.WEEK -> "${short(range.start)} – ${short(range.end)}"
            Period.MONTH -> month(YearMonth.from(anchor))
        }
    }
}
