package cl.horasextra.reminder

import android.content.Context
import cl.horasextra.core.Reminders

/** Ajustes del recordatorio de salida, guardados en SharedPreferences. */
class ReminderSettings(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("recordatorio", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    /** Minutos después de la salida programada. */
    var delayMinutes: Int
        get() = prefs.getInt(KEY_DELAY, Reminders.DEFAULT_DELAY)
        set(value) = prefs.edit().putInt(KEY_DELAY, value).apply()

    private companion object {
        const val KEY_ENABLED = "activo"
        const val KEY_DELAY = "minutos_despues"
    }
}
