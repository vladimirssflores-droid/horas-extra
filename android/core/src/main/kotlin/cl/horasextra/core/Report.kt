package cl.horasextra.core

import java.time.LocalDate

/** Construye las filas del reporte Excel, igual que buildReportRows() de la app web. */
object Report {

    const val SHEET_NAME = "Horas extra"

    val HEADER = listOf(
        "Día", "Entrada", "Salida", "Salida programada", "Diferencia", "Horas adicionales", "Total horas",
    )

    /** Anchos de columna en caracteres (los mismos "wch" de la app web). */
    val COLUMN_WIDTHS = listOf(20.0, 9.0, 9.0, 16.0, 12.0, 16.0, 12.0)

    /** Nombre del archivo. Para todo el historial es igual que en la web: horas-extra-AAAA-MM-DD.xlsx. */
    fun fileName(today: LocalDate, period: ReportPeriod = ReportPeriod.All): String = when (period) {
        ReportPeriod.All -> "horas-extra-${Formatters.dateKey(today)}.xlsx"
        is ReportPeriod.Month -> "horas-extra-${period.month}.xlsx"
        is ReportPeriod.Range ->
            "horas-extra-${Formatters.dateKey(period.from)}_a_${Formatters.dateKey(period.to)}.xlsx"
    }

    /** Totales de un período, en minutos (lo mismo que la fila TOTAL A PAGAR). */
    data class Totals(val diffMinutes: Int, val additionalMinutes: Int, val days: Int) {
        val totalMinutes: Int get() = diffMinutes + additionalMinutes
    }

    fun totals(records: Map<LocalDate, WorkRecord>, schedule: Schedule, period: ReportPeriod): Totals {
        val inPeriod = filter(records, period)
        return Totals(
            diffMinutes = inPeriod.entries.sumOf { (d, r) -> HorasCalc.diffMinutes(r, d, schedule) ?: 0 },
            additionalMinutes = inPeriod.values.sumOf { HorasCalc.additionalMinutes(it) },
            days = inPeriod.size,
        )
    }

    /** Registros que caen dentro del período. */
    fun filter(records: Map<LocalDate, WorkRecord>, period: ReportPeriod): Map<LocalDate, WorkRecord> =
        records.filterKeys { period.contains(it) }

    fun buildRows(
        records: Map<LocalDate, WorkRecord>,
        schedule: Schedule,
        period: ReportPeriod = ReportPeriod.All,
    ): List<List<String>> {
        val rows = mutableListOf(HEADER)
        var sumDiff = 0
        var sumAdicional = 0
        for ((date, record) in filter(records, period).toSortedMap()) {
            val scheduledEnd = HorasCalc.scheduledEndMinutes(date, schedule)
            val diff = HorasCalc.diffMinutes(record, date, schedule)
            val total = HorasCalc.totalDeltaMinutes(record, date, schedule)
            val adicional = HorasCalc.additionalMinutes(record)
            sumDiff += diff ?: 0
            sumAdicional += adicional
            rows += listOf(
                Formatters.reportDate(date),
                record.entrada.orEmpty(),
                record.salida.orEmpty(),
                scheduledEnd?.let { Formatters.minutesToHHMM(it) }.orEmpty(),
                diff?.let { Formatters.formatSignedDuration(it) }.orEmpty(),
                Formatters.formatSignedDuration(adicional),
                total?.let { Formatters.formatSignedDuration(it) }.orEmpty(),
            )
        }
        rows += listOf(
            "TOTAL A PAGAR", "", "", "",
            Formatters.formatSignedDuration(sumDiff),
            Formatters.formatSignedDuration(sumAdicional),
            Formatters.formatSignedDuration(sumDiff + sumAdicional),
        )
        return rows
    }
}
