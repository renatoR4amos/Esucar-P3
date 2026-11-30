package com.example.repositorioesucar.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ConsultaDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodas(consultas: List<ConsultaEntity>)

    @Query("SELECT * FROM consultas WHERE LOWER(correoAlumno) = LOWER(:correo) ORDER BY id DESC")
    fun obtenerPorAlumno(correo: String): Flow<List<ConsultaEntity>>
}
