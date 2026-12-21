package cl.horasextra.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ReportTest {

    private val schedule = Schedules.default()

    @Test
    fun `filas ordenadas por fecha con total a pagar`() {
        val records = mapOf(
            LocalDate.of(2026, 12, 21) to WorkRecord("08:30", "19:15", 1), // lunes: +1h15 +1h
            LocalDate.of(2026, 12, 19) to WorkRecord("10:00", "14:00", 0), // sábado libre: +4h
            LocalDate.of(2026, 12, 22) to WorkRecord("09:00", null, 2),    // martes sin salida
        )
        val rows = Report.buildRows(records, schedule)

        assertEquals(Report.HEADER, rows.first())
        assertEquals(
            listOf("sábado, 19 de diciembre de 2026", "10:00", "14:00", "", "+4h 00m", "0h 00m", "+4h 00m"),
            rows[1],
        )
        assertEquals(
            listOf("lunes, 21 de diciembre de 2026", "08:30", "19:15", "18:00", "+1h 15m", "+1h 00m", "+2h 15m"),
            rows[2],
        )
        assertEquals(
            listOf("martes, 22 de diciembre de 2026", "09:00", "", "18:00", "", "+2h 00m", ""),
            rows[3],
        )
        // Como en la web: el total suma diferencias existentes + todas las adicionales.
        assertEquals(
            listOf("TOTAL A PAGAR", "", "", "", "+5h 15m", "+3h 00m", "+8h 15m"),
            rows.last(),
        )
        assertEquals(5, rows.size)
    }

    @Test
    fun `nombre del archivo`() {
        assertEquals("horas-extra-2026-12-21.xlsx", Report.fileName(LocalDate.of(2026, 12, 21)))
    }
}
