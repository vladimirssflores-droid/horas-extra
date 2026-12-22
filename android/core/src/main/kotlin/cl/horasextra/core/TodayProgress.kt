package cl.horasextra.core

import java.time.LocalDate

/**
 * Lo que muestra el anillo de la pantalla Hoy: cuánto se lleva de la jornada hasta la salida programada.
 */
data class TodayProgress(
    /** 0..1: avance del anillo. */
    val fraction: Float,
    /** Minutos trabajados hasta ahora (o hasta la salida, si ya se marcó). */
    val workedMinutes: Int,
    /** Minutos que faltan para la salida programada; null si no hay horario o ya pasó. */
    val minutesToEnd: Int?,
    /** Minutos trabajados después de la salida programada (o todo, en un día libre). */
    val overtimeMinutes: Int,
    val state: State,
) {
    enum class State { NotStarted, Working, Overtime, Done }

    companion object {
        /** Día libre: el anillo se llena con una jornada de referencia de 8 horas. */
        private const val DAY_OFF_REFERENCE = 8 * 60

        /**
         * @param nowMinutes minutos desde la medianoche de [date] (puede pasar de 1440 si ya es el día siguiente).
         */
        fun of(record: WorkRecord?, date: LocalDate, schedule: Schedule, nowMinutes: Int): TodayProgress {
            val entrada = HorasCalc.timeToMinutes(record?.entrada)
                ?: return TodayProgress(0f, 0, null, 0, State.NotStarted)
            val salidaMarcada = HorasCalc.timeToMinutes(record?.salida)?.let { if (it < entrada) it + HorasCalc.MINUTES_PER_DAY else it }
            val end = salidaMarcada ?: nowMinutes.coerceAtLeast(entrada)
            val worked = end - entrada
            val scheduledEnd = HorasCalc.scheduledEndMinutes(date, schedule)

            if (scheduledEnd == null) {
                val fraction = (worked.toFloat() / DAY_OFF_REFERENCE).coerceIn(0f, 1f)
                val state = if (salidaMarcada != null) State.Done else State.Overtime
                return TodayProgress(fraction, worked, null, worked, state)
            }
            val span = (scheduledEnd - entrada).coerceAtLeast(1)
            val fraction = ((end - entrada).toFloat() / span).coerceIn(0f, 1f)
            val toEnd = (scheduledEnd - end).takeIf { it > 0 }
            val overtime = (end - scheduledEnd).coerceAtLeast(0)
            val state = when {
                salidaMarcada != null -> State.Done
                overtime > 0 -> State.Overtime
                else -> State.Working
            }
            return TodayProgress(fraction, worked, toEnd, overtime, state)
        }
    }
}
