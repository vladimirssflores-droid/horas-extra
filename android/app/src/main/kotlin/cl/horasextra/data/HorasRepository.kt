package cl.horasextra.data

import androidx.room.withTransaction
import cl.horasextra.core.DaySchedule
import cl.horasextra.core.Formatters
import cl.horasextra.core.Schedule
import cl.horasextra.core.Schedules
import cl.horasextra.core.WorkRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Único punto de acceso a los datos. Equivale a localStorage en la app web:
 * todo queda guardado solo en el teléfono (base de datos Room), sin servidor ni cuentas.
 */
class HorasRepository(private val db: AppDatabase) {

    private val dao = db.horasDao()

    /** Registros por fecha. */
    val records: Flow<Map<LocalDate, WorkRecord>> = dao.observeRegistros().map { list ->
        list.associate { Formatters.parseDateKey(it.fecha) to it.toModel() }
    }

    /** Horario guardado, o null si aún no se hizo la configuración inicial. */
    val schedule: Flow<Schedule?> = dao.observeHorario().map { list ->
        if (list.isEmpty()) null else Schedules.withDefaults(list.associate { it.toModel() })
    }

    suspend fun saveSchedule(schedule: Schedule) {
        dao.upsertHorario(
            schedule.map { (day, s) -> HorarioEntity(day.value, s.enabled, s.start, s.end) },
        )
    }

    suspend fun getRecord(date: LocalDate): WorkRecord? = dao.getRegistro(Formatters.dateKey(date))?.toModel()

    suspend fun getAllRecords(): Map<LocalDate, WorkRecord> =
        dao.getRegistros().associate { Formatters.parseDateKey(it.fecha) to it.toModel() }

    suspend fun getSchedule(): Schedule {
        val list = dao.getHorario()
        return if (list.isEmpty()) Schedules.default() else Schedules.withDefaults(list.associate { it.toModel() })
    }

    suspend fun saveRecord(date: LocalDate, record: WorkRecord) {
        dao.upsertRegistro(record.toEntity(date))
    }

    /** Lee, modifica y guarda el registro de un día dentro de una transacción. Devuelve el resultado. */
    suspend fun updateRecord(date: LocalDate, change: (WorkRecord) -> WorkRecord): WorkRecord =
        db.withTransaction {
            val updated = change(getRecord(date) ?: WorkRecord())
            saveRecord(date, updated)
            updated
        }

    suspend fun clearRecords() = dao.deleteAllRegistros()

    private fun RegistroEntity.toModel() = WorkRecord(entrada, salida, adicionales)

    private fun WorkRecord.toEntity(date: LocalDate) =
        RegistroEntity(Formatters.dateKey(date), entrada, salida, adicionales)

    private fun HorarioEntity.toModel(): Pair<DayOfWeek, DaySchedule> =
        DayOfWeek.of(dia) to DaySchedule(habilitado, inicio, fin)
}
