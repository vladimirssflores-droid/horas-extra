package cl.horasextra.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class HorasCalcTest {

    private val schedule = Schedules.default() // lunes a viernes 09:00-18:00
    private val monday = LocalDate.of(2026, 12, 21)
    private val saturday = LocalDate.of(2026, 12, 19)

    @Test
    fun `timeToMinutes convierte HH-mm y rechaza vacios`() {
        assertEquals(0, HorasCalc.timeToMinutes("00:00"))
        assertEquals(1080, HorasCalc.timeToMinutes("18:00"))
        assertEquals(510, HorasCalc.timeToMinutes("08:30"))
        assertNull(HorasCalc.timeToMinutes(null))
        assertNull(HorasCalc.timeToMinutes(""))
    }

    @Test
    fun `diferencia es salida menos salida programada, sin importar la entrada`() {
        val tarde = WorkRecord(entrada = "10:45", salida = "19:15")
        assertEquals(75, HorasCalc.diffMinutes(tarde, monday, schedule))
        val temprano = WorkRecord(entrada = "08:00", salida = "17:30")
        assertEquals(-30, HorasCalc.diffMinutes(temprano, monday, schedule))
    }

    @Test
    fun `dia libre cuenta toda la jornada trabajada`() {
        val r = WorkRecord(entrada = "10:00", salida = "14:00")
        assertEquals(240, HorasCalc.diffMinutes(r, saturday, schedule))
    }

    @Test
    fun `jornada que cruza medianoche en dia libre`() {
        val r = WorkRecord(entrada = "22:00", salida = "02:00")
        assertEquals(240, HorasCalc.workedMinutes(r))
        assertEquals(240, HorasCalc.diffMinutes(r, saturday, schedule))
    }

    @Test
    fun `sin entrada o sin salida no hay diferencia ni total`() {
        assertNull(HorasCalc.diffMinutes(WorkRecord(entrada = "09:00"), monday, schedule))
        assertNull(HorasCalc.diffMinutes(WorkRecord(salida = "18:00"), monday, schedule))
        assertNull(HorasCalc.totalDeltaMinutes(WorkRecord(entrada = "09:00", adicionales = 2), monday, schedule))
        assertNull(HorasCalc.diffMinutes(null, monday, schedule))
    }

    @Test
    fun `total suma una hora fija por cada adicional`() {
        val r = WorkRecord(entrada = "09:00", salida = "19:15", adicionales = 2)
        assertEquals(120, HorasCalc.additionalMinutes(r))
        assertEquals(75 + 120, HorasCalc.totalDeltaMinutes(r, monday, schedule))
    }

    @Test
    fun `dia deshabilitado en el horario no tiene salida programada`() {
        assertNull(HorasCalc.scheduledEndMinutes(saturday, schedule))
        assertEquals(1080, HorasCalc.scheduledEndMinutes(monday, schedule))
        val custom = schedule + (monday.dayOfWeek to DaySchedule(enabled = true, start = "08:00", end = "17:00"))
        assertEquals(1020, HorasCalc.scheduledEndMinutes(monday, custom))
    }
}
