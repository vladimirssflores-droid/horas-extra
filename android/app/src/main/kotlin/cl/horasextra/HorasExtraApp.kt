package cl.horasextra

import android.app.Application
import cl.horasextra.data.AppDatabase
import cl.horasextra.data.HorasRepository

/** Punto de entrada de la app: crea la base de datos y el repositorio una sola vez. */
class HorasExtraApp : Application() {
    val repository: HorasRepository by lazy {
        HorasRepository(AppDatabase.get(this))
    }
}
