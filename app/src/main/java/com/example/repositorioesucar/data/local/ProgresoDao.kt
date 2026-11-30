package com.example.repositorioesucar.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgresoDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(progreso: ProgresoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodos(lista: List<ProgresoEntity>)

    @Query("DELETE FROM progreso_estudio WHERE correoAlumno = :correo AND materialId = :materialId")
    suspend fun eliminar(correo: String, materialId: String)

    @Query("DELETE FROM progreso_estudio WHERE correoAlumno = :correo")
    suspend fun limpiarPorAlumno(correo: String)

    @Query("SELECT * FROM progreso_estudio WHERE correoAlumno = :correo")
    fun observarPorAlumno(correo: String): Flow<List<ProgresoEntity>>

    @Query("SELECT * FROM progreso_estudio WHERE correoAlumno = :correo")
    suspend fun obtenerPorAlumno(correo: String): List<ProgresoEntity>
}
