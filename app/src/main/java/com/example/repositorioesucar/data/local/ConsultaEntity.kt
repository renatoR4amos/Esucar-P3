package com.example.repositorioesucar.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "consultas")
data class ConsultaEntity(
    @PrimaryKey val id: Long,
    val alumnoNombre: String,
    val correoAlumno: String,
    val asignaturaNombre: String,
    val asunto: String,
    val mensaje: String,
    val respuesta: String = "",
    val estado: String = "PENDIENTE",
    val fecha: String
)
