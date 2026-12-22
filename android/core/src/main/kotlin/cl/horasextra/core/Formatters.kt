package cl.horasextra.core

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/** Formatos de texto de la app (mismos textos que la versión web). */
object Formatters {

    private val SPANISH: Locale = Locale.forLanguageTag("es-ES")
    private val DATE_LABEL: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", SPANISH)
    private val HH_MM: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val SHORT_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", SPANISH)

    private fun pad2(n: Int): String = n.toString().padStart(2, '0')

    /** 65 -> "+1h 05m", -30 -> "-0h 30m", 0 o null -> "0h 00m". */
    fun formatSignedDuration(totalMinutes: Int?): String {
        val minutes = totalMinutes ?: 0
        val sign = when {
            minutes > 0 -> "+"
            minutes < 0 -> "-"
            else -> ""
        }
        val a = abs(minutes)
        return "$sign${a / 60}h ${pad2(a % 60)}m"
    }

    /** 1080 -> "18:00". */
    fun minutesToHHMM(totalMinutes: Int): String = "${pad2(totalMinutes / 60)}:${pad2(totalMinutes % 60)}"

    /** Clave de fecha "yyyy-MM-dd" (igual que la app web). */
    fun dateKey(date: LocalDate): String = date.toString()

    fun parseDateKey(key: String): LocalDate = LocalDate.parse(key)

    /** Hora actual en "HH:mm". */
    fun nowHHMM(time: LocalTime = LocalTime.now()): String = time.format(HH_MM)

    /** "lunes, 21 de diciembre". */
    fun dateLabel(date: LocalDate): String = date.format(DATE_LABEL)

    /** "Lunes, 21 de diciembre" (con mayúscula inicial, para títulos). */
    fun dateLabelCapitalized(date: LocalDate): String =
        dateLabel(date).replaceFirstChar { it.titlecase(SPANISH) }

    /** "lunes, 21 de diciembre de 2026" (columna Día del reporte). */
    fun reportDate(date: LocalDate): String = "${dateLabel(date)} de ${date.year}"

    /** "21 dic 2026". */
    fun shortDate(date: LocalDate): String = date.format(SHORT_DATE).replace(".", "")

    /** Texto de estado de hoy en la tarjeta principal. */
    fun statusText(record: WorkRecord?, openYesterday: WorkRecord? = null): String = when {
        record?.entrada == null && openYesterday?.entrada != null ->
            "Trabajando desde ayer a las ${openYesterday.entrada}"
        record?.entrada != null && record.salida != null ->
            "Jornada completada (${record.entrada} – ${record.salida})"
        record?.entrada != null -> "Trabajando desde ${record.entrada}"
        else -> "Sin marcar entrada"
    }

    /** "08:30 - 18:15 · +2h adicionales" (detalle de cada día en el historial). */
    fun historyDetail(record: WorkRecord): String {
        val range = "${record.entrada ?: "--:--"} - ${record.salida ?: "--:--"}"
        val extra = if (record.adicionales != 0) {
            " · +${record.adicionales}h adicional" + if (record.adicionales > 1) "es" else ""
        } else {
            ""
        }
        return range + extra
    }
}
