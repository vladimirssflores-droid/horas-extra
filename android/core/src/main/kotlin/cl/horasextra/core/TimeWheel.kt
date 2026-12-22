package cl.horasextra.core

/**
 * Cálculos del selector de hora con ruedas (horas y minutos).
 * Las ruedas son listas que se repiten, así que siempre se puede seguir girando en ambos sentidos.
 */
object TimeWheel {

    const val MINUTES_PER_DAY = 1440

    /** Lleva cualquier cantidad de minutos al rango 00:00–23:59 (por ejemplo, 00:10 − 15 min = 23:55). */
    fun wrap(minutes: Int): Int = ((minutes % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY

    /**
     * Paso de la rueda de minutos: de 5 en 5, salvo que alguna hora dada no calce (por ejemplo,
     * una entrada marcada a las 08:47). Ahí la rueda va de 1 en 1, para no cambiar la hora sin aviso.
     */
    fun minuteStep(vararg times: Int?): Int = if (times.all { it == null || it % 5 == 0 }) 5 else 1

    /**
     * Posición de la rueda más cercana a [center] que muestra [value].
     * Así la rueda gira por el camino más corto (de 23 a 00 avanza una fila, no 23 hacia atrás).
     */
    fun nearestIndex(center: Int, count: Int, value: Int): Int {
        var d = ((value - center % count) % count + count) % count
        if (d > count / 2) d -= count
        return center + d
    }

    /** Duración de una jornada de [start] a [end]; si la salida es menor, cuenta como el día siguiente. */
    fun lengthBetween(start: Int, end: Int): Int {
        val length = end - start
        return if (length <= 0) length + MINUTES_PER_DAY else length
    }

    /** 540 -> "9h 00m". */
    fun lengthLabel(minutes: Int): String = "${minutes / 60}h ${(minutes % 60).toString().padStart(2, '0')}m"
}
