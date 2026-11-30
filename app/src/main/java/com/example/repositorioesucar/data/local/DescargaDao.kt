package com.example.repositorioesucar.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DescargaDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(descarga: DescargaEntity)

    @Query("SELECT * FROM descargas ORDER BY fechaDescarga DESC")
    fun observarTodas(): Flow<List<DescargaEntity>>

    @Query("DELETE FROM descargas WHERE materialId = :materialId")
    suspend fun eliminar(materialId: String)
}
