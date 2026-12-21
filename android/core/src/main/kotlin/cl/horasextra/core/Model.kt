package cl.horasextra.core

import java.time.DayOfWeek

/** Horario de un día de la semana. Horas en formato "HH:mm". */
data class DaySchedule(
    val enabled: Boolean,
    val start: String = DEFAULT_START,
    val end: String = DEFAULT_END,
) {
    companion object {
        const val DEFAULT_START = "09:00"
        const val DEFAULT_END = "18:00"
    }
}

/**
 * Registro de un día: hora de entrada, hora de salida ("HH:mm", null si no se marcó)
 * y cantidad de horas adicionales (cada una suma 1 hora fija).
 */
data class WorkRecord(
    val entrada: String? = null,
    val salida: String? = null,
    val adicionales: Int = 0,
)

typealias Schedule = Map<DayOfWeek, DaySchedule>

object Schedules {
    /** Orden en que se muestran los días (igual que la app web: lunes a domingo). */
    val DAY_ORDER: List<DayOfWeek> = listOf(
        DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY,
    )

    fun dayLabel(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "Lunes"
        DayOfWeek.TUESDAY -> "Martes"
        DayOfWeek.WEDNESDAY -> "Miércoles"
        DayOfWeek.THURSDAY -> "Jueves"
        DayOfWeek.FRIDAY -> "Viernes"
        DayOfWeek.SATURDAY -> "Sábado"
        DayOfWeek.SUNDAY -> "Domingo"
    }

    /** Horario por defecto: lunes a viernes de 09:00 a 18:00, fin de semana libre. */
    fun default(): Schedule = DAY_ORDER.associateWith { day ->
        DaySchedule(enabled = day.value in 1..5)
    }

    /** Completa los días que falten con el valor por defecto (como el merge de la app web). */
    fun withDefaults(partial: Schedule): Schedule = default() + partial
}
