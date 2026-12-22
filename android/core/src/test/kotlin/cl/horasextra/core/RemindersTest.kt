package cl.horasextra.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class RemindersTest {

    private val schedule = Schedules.default() // lunes a viernes, salida 18:00

    @Test
    fun `aviso de hoy si aun no pasa`() {
        val next = Reminders.next(LocalDateTime.of(2026, 12, 21, 10, 0), schedule, 15)!!
        assertEquals(LocalDate.of(2026, 12, 21), next.forDate)
        assertEquals(LocalDateTime.of(2026, 12, 21, 18, 15), next.at)
    }

    @Test
    fun `si ya paso, el siguiente dia laboral`() {
        // viernes 25 a las 19:00 -> lunes 28 a las 18:00
        val next = Reminders.next(LocalDateTime.of(2026, 12, 25, 19, 0), schedule, 0)!!
        assertEquals(LocalDateTime.of(2026, 12, 28, 18, 0), next.at)
    }

    @Test
    fun `aviso que cae pasada la medianoche pertenece al dia anterior`() {
        val late = schedule + (DayOfWeek.MONDAY to DaySchedule(true, "15:00", "23:30"))
        val next = Reminders.next(LocalDateTime.of(2026, 12, 22, 0, 10), late, 60)!!
        assertEquals(LocalDate.of(2026, 12, 21), next.forDate)
        assertEquals(LocalDateTime.of(2026, 12, 22, 0, 30), next.at)
    }

    @Test
    fun `sin dias laborales no hay aviso`() {
        val none = Schedules.DAY_ORDER.associateWith { DaySchedule(enabled = false) }
        assertNull(Reminders.next(LocalDateTime.of(2026, 12, 21, 10, 0), none, 15))
    }

    @Test
    fun `solo avisa con entrada y sin salida`() {
        assertTrue(Reminders.shouldNotify(WorkRecord(entrada = "09:00")))
        assertFalse(Reminders.shouldNotify(WorkRecord(entrada = "09:00", salida = "18:00")))
        assertFalse(Reminders.shouldNotify(WorkRecord()))
        assertFalse(Reminders.shouldNotify(null))
    }
}
