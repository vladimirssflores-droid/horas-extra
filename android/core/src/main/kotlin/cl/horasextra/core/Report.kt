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

    fun fileName(today: LocalDate): String = "horas-extra-${Formatters.dateKey(today)}.xlsx"

    fun buildRows(records: Map<LocalDate, WorkRecord>, schedule: Schedule): List<List<String>> {
        val rows = mutableListOf(HEADER)
        var sumDiff = 0
        var sumAdicional = 0
        for ((date, record) in records.toSortedMap()) {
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
