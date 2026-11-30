package com.example.repositorioesucar.model

data class MaterialEstudio(
    val id: Int,
    val asignaturaId: Int,
    val titulo: String,
    val tipo: String, // "PDF", "GUIA", "VIDEO"
    val unidadNumero: Int = 1,
    val contenido: String = "",
    val docenteNombre: String = "Docente ESUCAR",
    val materialKey: String = "base_$id",
    val esRemoto: Boolean = false
)
