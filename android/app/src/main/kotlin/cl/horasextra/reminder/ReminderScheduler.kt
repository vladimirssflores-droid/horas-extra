package cl.horasextra.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import cl.horasextra.HorasExtraApp
import cl.horasextra.core.Reminders
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Programa el próximo aviso con WorkManager. Siempre hay como máximo un aviso pendiente:
 * cada vez que se reprograma, reemplaza al anterior. WorkManager lo mantiene aunque se reinicie el teléfono.
 */
object ReminderScheduler {

    const val CHANNEL_ID = "recordatorio_salida"
    private const val WORK_NAME = "recordatorio-salida"
    const val KEY_DATE = "fecha"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Recordatorio de salida",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = "Aviso cuando pasó tu hora de salida y no la has marcado" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /**
     * Vuelve a calcular y programar el próximo aviso (o lo cancela si está desactivado).
     * [keepPending] = true solo deja el aviso si no había uno pendiente; se usa al abrir la app para no
     * reemplazar un aviso que justo se está ejecutando.
     */
    suspend fun reschedule(
        context: Context,
        now: LocalDateTime = LocalDateTime.now(),
        keepPending: Boolean = false,
    ) {
        val app = context.applicationContext as HorasExtraApp
        val settings = ReminderSettings(app)
        val workManager = WorkManager.getInstance(app)

        val next = if (settings.enabled) {
            Reminders.next(now, app.repository.getSchedule(), settings.delayMinutes)
        } else {
            null
        }
        if (next == null) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }
        val delay = Duration.between(now, next.at).toMillis().coerceAtLeast(0)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(KEY_DATE to next.forDate.toString()))
            .build()
        val policy = if (keepPending) ExistingWorkPolicy.KEEP else ExistingWorkPolicy.REPLACE
        workManager.enqueueUniqueWork(WORK_NAME, policy, request)
    }
}
