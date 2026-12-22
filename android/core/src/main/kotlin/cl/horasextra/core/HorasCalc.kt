package cl.horasextra.core

import java.time.LocalDate

/**
 * Cálculos de la jornada. Replican exactamente la lógica de js/app.js:
 *
 * - Diferencia = salida marcada - salida programada del horario (la hora de entrada no influye).
 * - Si ese día no tiene horario (día libre), toda la jornada trabajada (salida - entrada) cuenta como diferencia.
 * - Total del día = diferencia + horas adicionales * 60.
 * - Si falta la entrada o la salida, la diferencia y el total no existen (null).
 * - Mejora respecto a la web: si la salida es anterior a la entrada (la jornada cruzó la medianoche),
 *   la salida se cuenta como del día siguiente. Así salir a la 01:00 da horas extra y no un negativo.
 */
object HorasCalc {

    const val MINUTES_PER_DAY = 24 * 60

    /** "HH:mm" -> minutos desde medianoche. Vacío o null -> null. */
    fun timeToMinutes(t: String?): Int? {
        if (t.isNullOrBlank()) return null
        val parts = t.split(":")
        val h = parts.getOrNull(0)?.trim()?.toIntOrNull() ?: return null
        val m = parts.getOrNull(1)?.trim()?.take(2)?.toIntOrNull() ?: return null
        return h * 60 + m
    }

    /** Minutos de salida programada para la fecha, o null si ese día no se trabaja. */
    fun scheduledEndMinutes(date: LocalDate, schedule: Schedule): Int? {
        val day = schedule[date.dayOfWeek] ?: return null
        if (!day.enabled || day.end.isBlank()) return null
        return timeToMinutes(day.end)
    }

    /** Minutos entre entrada y salida. Si la salida es "menor" que la entrada, se asume que cruzó la medianoche. */
    fun workedMinutes(record: WorkRecord?): Int {
        val start = timeToMinutes(record?.entrada) ?: return 0
        val end = timeToMinutes(record?.salida) ?: return 0
        var diff = end - start
        if (diff < 0) diff += MINUTES_PER_DAY
        return diff
    }

    fun additionalMinutes(record: WorkRecord?): Int = (record?.adicionales ?: 0) * 60

    /** Diferencia entre la salida marcada y la programada (null si falta entrada o salida). */
    fun diffMinutes(record: WorkRecord?, date: LocalDate, schedule: Schedule): Int? {
        if (record == null) return null
        val salida = timeToMinutes(record.salida) ?: return null
        val entrada = timeToMinutes(record.entrada) ?: return null
        val scheduledEnd = scheduledEndMinutes(date, schedule) ?: return workedMinutes(record)
        val salidaReal = if (salida < entrada) salida + MINUTES_PER_DAY else salida
        return salidaReal - scheduledEnd
    }

    /** Diferencia + horas adicionales (null si falta entrada o salida). */
    fun totalDeltaMinutes(record: WorkRecord?, date: LocalDate, schedule: Schedule): Int? {
        val diff = diffMinutes(record, date, schedule) ?: return null
        return diff + additionalMinutes(record)
    }
}
