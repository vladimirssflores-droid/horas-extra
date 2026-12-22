package cl.horasextra.core

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Período que abarca un reporte Excel. */
sealed interface ReportPeriod {
    fun contains(date: LocalDate): Boolean

    /** Todo el historial (lo que hacía la app web). */
    data object All : ReportPeriod {
        override fun contains(date: LocalDate) = true
    }

    /** Un mes calendario completo. */
    data class Month(val month: YearMonth) : ReportPeriod {
        override fun contains(date: LocalDate) = YearMonth.from(date) == month
    }

    /** Rango de fechas, ambos extremos incluidos (el orden de los extremos no importa). */
    data class Range(val start: LocalDate, val end: LocalDate) : ReportPeriod {
        val from: LocalDate get() = minOf(start, end)
        val to: LocalDate get() = maxOf(start, end)
        override fun contains(date: LocalDate) = !date.isBefore(from) && !date.isAfter(to)
    }

    companion object {
        private val SPANISH: Locale = Locale.forLanguageTag("es-ES")
        private val MONTH_LABEL: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", SPANISH)

        fun currentMonth(today: LocalDate) = Month(YearMonth.from(today))
        fun previousMonth(today: LocalDate) = Month(YearMonth.from(today).minusMonths(1))

        /** "diciembre 2026". */
        fun monthLabel(month: YearMonth): String = month.format(MONTH_LABEL)

        /** Texto corto para mostrar el período en pantalla. */
        fun label(period: ReportPeriod): String = when (period) {
            All -> "Todo el historial"
            is Month -> monthLabel(period.month)
            is Range -> "${Formatters.shortDate(period.from)} al ${Formatters.shortDate(period.to)}"
        }
    }
}
