package com.example.repositorioesucar.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "descargas")
data class DescargaEntity(
    @PrimaryKey val materialId: String,
    val asignaturaId: Int,
    val asignaturaNombre: String,
    val unidadNumero: Int,
    val titulo: String,
    val tipo: String,
    val rutaLocal: String,
    val fechaDescarga: String
)
