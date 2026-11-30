package com.example.repositorioesucar.data.local

import androidx.room.Entity

@Entity(
    tableName = "progreso_estudio",
    primaryKeys = ["correoAlumno", "materialId"]
)
data class ProgresoEntity(
    val correoAlumno: String,
    val materialId: String,
    val asignaturaId: Int
)
