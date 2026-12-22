package cl.horasextra.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class FormattersTest {

    @Test
    fun `duracion con signo igual a la app web`() {
        assertEquals("+1h 05m", Formatters.formatSignedDuration(65))
        assertEquals("-0h 30m", Formatters.formatSignedDuration(-30))
        assertEquals("0h 00m", Formatters.formatSignedDuration(0))
        assertEquals("0h 00m", Formatters.formatSignedDuration(null))
        assertEquals("+12h 00m", Formatters.formatSignedDuration(720))
    }

    @Test
    fun `minutos a HH-mm`() {
        assertEquals("18:00", Formatters.minutesToHHMM(1080))
        assertEquals("08:05", Formatters.minutesToHHMM(485))
    }

    @Test
    fun `fechas en espanol`() {
        val d = LocalDate.of(2026, 12, 21)
        assertEquals("2026-12-21", Formatters.dateKey(d))
        assertEquals("lunes, 21 de diciembre", Formatters.dateLabel(d))
        assertEquals("Lunes, 21 de diciembre", Formatters.dateLabelCapitalized(d))
        assertEquals("lunes, 21 de diciembre de 2026", Formatters.reportDate(d))
        assertEquals("miércoles, 2 de septiembre", Formatters.dateLabel(LocalDate.of(2026, 9, 2)))
    }

    @Test
    fun `hora actual con dos digitos`() {
        assertEquals("07:05", Formatters.nowHHMM(LocalTime.of(7, 5, 59)))
    }

    @Test
    fun `texto de estado`() {
        assertEquals("Sin marcar entrada", Formatters.statusText(null))
        assertEquals("Trabajando desde 08:30", Formatters.statusText(WorkRecord(entrada = "08:30")))
        assertEquals(
            "Jornada completada (08:30 – 18:10)",
            Formatters.statusText(WorkRecord(entrada = "08:30", salida = "18:10")),
        )
    }

    @Test
    fun `detalle del historial`() {
        assertEquals("--:-- - --:--", Formatters.historyDetail(WorkRecord()))
        assertEquals("08:30 - 18:10 · +1h adicional", Formatters.historyDetail(WorkRecord("08:30", "18:10", 1)))
        assertEquals("08:30 - --:-- · +3h adicionales", Formatters.historyDetail(WorkRecord("08:30", null, 3)))
    }
}

class EstadoJornadaAbiertaTest {
    @Test
    fun `muestra la jornada de ayer abierta`() {
        assertEquals(
            "Trabajando desde ayer a las 22:00",
            Formatters.statusText(null, openYesterday = WorkRecord(entrada = "22:00")),
        )
        assertEquals("21 dic 2026", Formatters.shortDate(LocalDate.of(2026, 12, 21)))
    }
}
