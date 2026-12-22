package cl.horasextra

import android.app.Application
import cl.horasextra.data.AppDatabase
import cl.horasextra.data.HorasRepository
import cl.horasextra.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Punto de entrada de la app: crea la base de datos y el repositorio una sola vez. */
class HorasExtraApp : Application() {

    /** Para tareas en segundo plano que no dependen de una pantalla. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val repository: HorasRepository by lazy {
        HorasRepository(AppDatabase.get(this))
    }

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.createChannel(this)
        appScope.launch { ReminderScheduler.reschedule(this@HorasExtraApp, keepPending = true) }
    }

    /** Recalcula el aviso de salida (después de marcar, editar o cambiar el horario). */
    fun rescheduleReminder() {
        appScope.launch { ReminderScheduler.reschedule(this@HorasExtraApp) }
    }
}
