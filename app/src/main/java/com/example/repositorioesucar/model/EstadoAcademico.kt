package com.example.repositorioesucar.model

/**
 * Interpreta la cadena académica almacenada en usuarios.ramos_pendientes:
 *  - "8"    -> Ramo pendiente de semestre anterior (en curso)
 *  - "R:13" -> Ramo cerrado como REPROBADO por el docente (0%, bloqueado para el alumno)
 *  - "A:13" -> Ramo cerrado como APROBADO por el docente (100%, bloqueado para el alumno)
 */
data class EstadoAcademico(
    val pendientesAnteriores: Set<Int> = emptySet(),
    val reprobadosBloqueados: Set<Int> = emptySet(),
    val aprobadosBloqueados: Set<Int> = emptySet()
) {
    fun estaReprobado(asignaturaId: Int): Boolean = asignaturaId in reprobadosBloqueados
    fun estaAprobadoDocente(asignaturaId: Int): Boolean = asignaturaId in aprobadosBloqueados
    fun estaBloqueado(asignaturaId: Int): Boolean = estaReprobado(asignaturaId) || estaAprobadoDocente(asignaturaId)

    fun serializar(): String {
        val tokens = mutableListOf<String>()
        pendientesAnteriores.sorted().forEach { tokens.add(it.toString()) }
        reprobadosBloqueados.sorted().forEach { tokens.add("R:$it") }
        aprobadosBloqueados.sorted().forEach { tokens.add("A:$it") }
        return tokens.joinToString(",")
    }

    companion object {
        fun parse(raw: String): EstadoAcademico {
            val pend = mutableSetOf<Int>()
            val rep = mutableSetOf<Int>()
            val apr = mutableSetOf<Int>()
            raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { token ->
                when {
                    token.startsWith("R:", ignoreCase = true) -> token.substring(2).toIntOrNull()?.let(rep::add)
                    token.startsWith("A:", ignoreCase = true) -> token.substring(2).toIntOrNull()?.let(apr::add)
                    else -> token.toIntOrNull()?.let(pend::add)
                }
            }
            return EstadoAcademico(pend, rep, apr)
        }
    }
}
