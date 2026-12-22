package cl.horasextra.core

import java.time.LocalDate
import java.time.LocalDateTime

/** Cuándo avisar para marcar la salida. */
object Reminders {

    /** Opciones de aviso, en minutos después de la salida programada. */
    val DELAY_OPTIONS = listOf(0, 15, 30, 60)
    const val DEFAULT_DELAY = 15

    /** Próximo aviso: salida programada + [delayMinutes], en el primer día laboral que aún no haya pasado. */
    data class Next(val forDate: LocalDate, val at: LocalDateTime)

    fun next(now: LocalDateTime, schedule: Schedule, delayMinutes: Int): Next? {
        for (offset in -1L..7L) { // -1: un aviso de ayer que cae pasada la medianoche
            val date = now.toLocalDate().plusDays(offset)
            val end = HorasCalc.scheduledEndMinutes(date, schedule) ?: continue
            val at = date.atStartOfDay().plusMinutes((end + delayMinutes).toLong())
            if (at.isAfter(now)) return Next(date, at)
        }
        return null
    }

    /** Hay que avisar si ese día se marcó entrada y todavía no salida. */
    fun shouldNotify(record: WorkRecord?): Boolean = record?.entrada != null && record.salida == null

    fun delayLabel(minutes: Int): String = when (minutes) {
        0 -> "A la hora"
        60 -> "+1 h"
        else -> "+$minutes min"
    }
}
