package cl.horasextra.reminder

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cl.horasextra.HorasExtraApp
import cl.horasextra.MainActivity
import cl.horasextra.R
import cl.horasextra.core.Reminders
import java.time.LocalDate
import java.time.LocalDateTime

/** Se ejecuta a la hora del aviso: si ese día hay entrada sin salida, muestra la notificación. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as HorasExtraApp
        val date = inputData.getString(ReminderScheduler.KEY_DATE)?.let(LocalDate::parse) ?: LocalDate.now()

        if (ReminderSettings(app).enabled && Reminders.shouldNotify(app.repository.getRecord(date))) {
            notify(app)
        }
        // Deja programado el siguiente aviso.
        ReminderScheduler.reschedule(app, LocalDateTime.now().plusMinutes(1))
        return Result.success()
    }

    private fun notify(context: Context) {
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!allowed) return

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("¿Ya saliste?")
            .setContentText("Pasó tu hora de salida y aún no la marcas.")
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private companion object {
        const val NOTIFICATION_ID = 1001
    }
}
