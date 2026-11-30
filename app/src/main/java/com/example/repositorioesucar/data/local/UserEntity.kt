package com.example.repositorioesucar.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "usuarios")
data class UserEntity(
    @PrimaryKey val correo: String,
    val nombre: String,
    val clave: String,
    val rol: String, // "ESTUDIANTE" o "DOCENTE"
    val semestreActual: Int = 1,
    val ramosPendientes: String = "" // IDs separados por coma, ej: "8"
)
