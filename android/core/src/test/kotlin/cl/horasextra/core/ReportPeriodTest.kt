package cl.horasextra.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ReportPeriodTest {

    private val schedule = Schedules.default()
    private val records = mapOf(
        LocalDate.of(2026, 11, 30) to WorkRecord("09:00", "19:00"), // lunes nov: +1h
        LocalDate.of(2026, 12, 1) to WorkRecord("09:00", "18:30"),  // martes dic: +30m
        LocalDate.of(2026, 12, 21) to WorkRecord("09:00", "20:00"), // lunes dic: +2h
    )

    @Test
    fun `mes actual y anterior`() {
        val today = LocalDate.of(2026, 12, 21)
        assertEquals(ReportPeriod.Month(YearMonth.of(2026, 12)), ReportPeriod.currentMonth(today))
        assertEquals(ReportPeriod.Month(YearMonth.of(2026, 11)), ReportPeriod.previousMonth(today))
        assertEquals(ReportPeriod.Month(YearMonth.of(2025, 12)), ReportPeriod.previousMonth(LocalDate.of(2026, 1, 5)))
    }

    @Test
    fun `reporte de un mes solo incluye ese mes y su total`() {
        val rows = Report.buildRows(records, schedule, ReportPeriod.Month(YearMonth.of(2026, 12)))
        assertEquals(4, rows.size) // encabezado + 2 días + total
        assertEquals(listOf("TOTAL A PAGAR", "", "", "", "+2h 30m", "0h 00m", "+2h 30m"), rows.last())
    }

    @Test
    fun `rango incluye ambos extremos aunque vengan al reves`() {
        val range = ReportPeriod.Range(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 11, 30))
        assertTrue(range.contains(LocalDate.of(2026, 11, 30)))
        assertTrue(range.contains(LocalDate.of(2026, 12, 1)))
        assertFalse(range.contains(LocalDate.of(2026, 12, 2)))
        assertEquals(2, Report.filter(records, range).size)
    }

    @Test
    fun `nombres de archivo y etiquetas`() {
        val today = LocalDate.of(2026, 12, 21)
        assertEquals("horas-extra-2026-12-21.xlsx", Report.fileName(today, ReportPeriod.All))
        assertEquals("horas-extra-2026-12.xlsx", Report.fileName(today, ReportPeriod.Month(YearMonth.of(2026, 12))))
        assertEquals(
            "horas-extra-2026-12-01_a_2026-12-15.xlsx",
            Report.fileName(today, ReportPeriod.Range(LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 1))),
        )
        assertEquals("diciembre 2026", ReportPeriod.label(ReportPeriod.Month(YearMonth.of(2026, 12))))
        assertEquals(
            "1 dic 2026 al 15 dic 2026",
            ReportPeriod.label(ReportPeriod.Range(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15))),
        )
    }
}
