package cl.horasextra.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HorasDao {

    @Query("SELECT * FROM registros ORDER BY fecha DESC")
    fun observeRegistros(): Flow<List<RegistroEntity>>

    @Query("SELECT * FROM registros")
    suspend fun getRegistros(): List<RegistroEntity>

    @Query("SELECT * FROM registros WHERE fecha = :fecha")
    suspend fun getRegistro(fecha: String): RegistroEntity?

    @Upsert
    suspend fun upsertRegistro(registro: RegistroEntity)

    @Query("DELETE FROM registros")
    suspend fun deleteAllRegistros()

    @Query("SELECT * FROM horario")
    fun observeHorario(): Flow<List<HorarioEntity>>

    @Query("SELECT * FROM horario")
    suspend fun getHorario(): List<HorarioEntity>

    @Upsert
    suspend fun upsertHorario(dias: List<HorarioEntity>)
}
