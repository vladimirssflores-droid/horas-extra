package cl.horasextra.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class TodayProgressTest {

    private val schedule = Schedules.default() // salida 18:00
    private val monday = LocalDate.of(2026, 12, 21)
    private val saturday = LocalDate.of(2026, 12, 19)
    private fun at(h: Int, m: Int) = h * 60 + m

    @Test
    fun `sin entrada el anillo esta vacio`() {
        val p = TodayProgress.of(null, monday, schedule, at(10, 0))
        assertEquals(TodayProgress.State.NotStarted, p.state)
        assertEquals(0f, p.fraction)
    }

    @Test
    fun `trabajando antes de la salida`() {
        val p = TodayProgress.of(WorkRecord(entrada = "08:52"), monday, schedule, at(17, 48))
        assertEquals(TodayProgress.State.Working, p.state)
        assertEquals(536, p.workedMinutes)
        assertEquals(12, p.minutesToEnd)
        assertEquals(536f / 548f, p.fraction, 0.001f)
    }

    @Test
    fun `pasada la salida cuenta horas extra`() {
        val p = TodayProgress.of(WorkRecord(entrada = "08:52"), monday, schedule, at(18, 25))
        assertEquals(TodayProgress.State.Overtime, p.state)
        assertEquals(25, p.overtimeMinutes)
        assertNull(p.minutesToEnd)
        assertEquals(1f, p.fraction)
    }

    @Test
    fun `salida marcada pasada la medianoche`() {
        val p = TodayProgress.of(WorkRecord("09:00", "01:00"), monday, schedule, at(2, 0))
        assertEquals(TodayProgress.State.Done, p.state)
        assertEquals(16 * 60, p.workedMinutes)
        assertEquals(7 * 60, p.overtimeMinutes)
    }

    @Test
    fun `dia libre todo es extra`() {
        val p = TodayProgress.of(WorkRecord(entrada = "10:00"), saturday, schedule, at(14, 0))
        assertEquals(TodayProgress.State.Overtime, p.state)
        assertEquals(240, p.overtimeMinutes)
        assertEquals(0.5f, p.fraction, 0.001f)
    }

    @Test
    fun `totales de un periodo`() {
        val records = mapOf(
            LocalDate.of(2026, 12, 18) to WorkRecord("08:47", "19:30", 1),
            LocalDate.of(2026, 12, 17) to WorkRecord("08:55", "17:40"),
            LocalDate.of(2026, 11, 30) to WorkRecord("09:00", "20:00"),
        )
        val t = Report.totals(records, schedule, ReportPeriod.Month(YearMonth.of(2026, 12)))
        assertEquals(90 - 20, t.diffMinutes)
        assertEquals(60, t.additionalMinutes)
        assertEquals(130, t.totalMinutes)
        assertEquals(2, t.days)
    }
}
