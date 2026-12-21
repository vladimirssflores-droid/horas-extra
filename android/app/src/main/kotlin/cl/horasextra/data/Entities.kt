package cl.horasextra.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Un registro por día. fecha = "yyyy-MM-dd"; horas = "HH:mm" o null. */
@Entity(tableName = "registros")
data class RegistroEntity(
    @PrimaryKey val fecha: String,
    val entrada: String?,
    val salida: String?,
    val adicionales: Int,
)

/** Horario de un día de la semana. dia = 1 (lunes) ... 7 (domingo), como java.time.DayOfWeek. */
@Entity(tableName = "horario")
data class HorarioEntity(
    @PrimaryKey val dia: Int,
    val habilitado: Boolean,
    val inicio: String,
    val fin: String,
)
