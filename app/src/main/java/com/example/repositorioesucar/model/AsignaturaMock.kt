package com.example.repositorioesucar.model

object AsignaturaMock {
    val listaAsignaturas: List<Asignatura> = listOf(
        // SEMESTRE 1 (6 Asignaturas)
        Asignatura(1, "ADM-101", "Administración Policial I", 1, "Administración", generarUnidades(1, "Administración Policial I")),
        Asignatura(2, "DER-101", "Derecho Procesal Penal I", 1, "Jurídica", generarUnidades(2, "Derecho Procesal Penal I")),
        Asignatura(3, "ETI-101", "Ética y Doctrina Institucional", 1, "Doctrinaria", generarUnidades(3, "Ética y Doctrina Institucional")),
        Asignatura(4, "LID-101", "Liderazgo Operativo", 1, "Operativa", generarUnidades(4, "Liderazgo Operativo")),
        Asignatura(5, "MET-101", "Metodología de la Investigación Policial", 1, "Investigación", generarUnidades(5, "Metodología de la Investigación Policial")),
        Asignatura(6, "TIC-101", "Tecnologías de la Información Policial", 1, "Tecnológica", generarUnidades(6, "Tecnologías de la Información Policial")),

        // SEMESTRE 2 (6 Asignaturas)
        Asignatura(7, "ADM-201", "Administración de Recursos Logísticos", 2, "Administración", generarUnidades(7, "Administración de Recursos Logísticos")),
        Asignatura(8, "DER-201", "Derechos Humanos Aplicados a la Función", 2, "Jurídica", generarUnidades(8, "Derechos Humanos Aplicados a la Función")),
        Asignatura(9, "OPE-201", "Tácticas Policiales de Intervención", 2, "Operativa", generarUnidades(9, "Tácticas Policiales de Intervención")),
        Asignatura(10, "CRI-201", "Criminología y Control del Delito", 2, "Investigación", generarUnidades(10, "Criminología y Control del Delito")),
        Asignatura(11, "SEG-201", "Seguridad Pública y Comunitaria", 2, "Operativa", generarUnidades(11, "Seguridad Pública y Comunitaria")),
        Asignatura(12, "COM-201", "Comunicación Estratégica Institucional", 2, "Doctrinaria", generarUnidades(12, "Comunicación Estratégica Institucional")),

        // SEMESTRE 3 (6 Asignaturas)
        Asignatura(13, "PER-301", "Gestión de Personal Policial", 3, "Administración", generarUnidades(13, "Gestión de Personal Policial")),
        Asignatura(14, "DER-301", "Derecho Administrativo Policial", 3, "Jurídica", generarUnidades(14, "Derecho Administrativo Policial")),
        Asignatura(15, "INT-301", "Inteligencia Policial Básica", 3, "Investigación", generarUnidades(15, "Inteligencia Policial Básica")),
        Asignatura(16, "PRO-301", "Procedimientos Policiales Complejos", 3, "Operativa", generarUnidades(16, "Procedimientos Policiales Complejos")),
        Asignatura(17, "TRA-301", "Investigación de Accidentes de Tránsito", 3, "Técnica", generarUnidades(17, "Investigación de Accidentes de Tránsito")),
        Asignatura(18, "ANA-301", "Análisis Criminal y Georreferenciación", 3, "Tecnológica", generarUnidades(18, "Análisis Criminal y Georreferenciación")),

        // SEMESTRE 4 (6 Asignaturas)
        Asignatura(19, "PLA-401", "Planificación Operativa y Mando", 4, "Operativa", generarUnidades(19, "Planificación Operativa y Mando")),
        Asignatura(20, "AUD-401", "Control de Gestión y Auditoría Policial", 4, "Administración", generarUnidades(20, "Control de Gestión y Auditoría Policial")),
        Asignatura(21, "CRI-401", "Criminalística de Campo", 4, "Investigación", generarUnidades(21, "Criminalística de Campo")),
        Asignatura(22, "GES-401", "Gestión del Riesgo y Desastres", 4, "Operativa", generarUnidades(22, "Gestión del Riesgo y Desastres")),
        Asignatura(23, "RES-401", "Resolución de Conflictos y Negociación", 4, "Doctrinaria", generarUnidades(23, "Resolución de Conflictos y Negociación")),
        Asignatura(24, "PRO-401", "Seminario de Integración Profesional", 4, "Investigación", generarUnidades(24, "Seminario de Integración Profesional"))
    )

    fun asignaturasEnCurso(semestreActual: Int, pendientes: Set<Int>): List<Asignatura> {
        val delSemestre = listaAsignaturas.filter { it.semestre == semestreActual }
        val atrasadas = listaAsignaturas.filter { it.id in pendientes && it.semestre < semestreActual }
        return atrasadas + delSemestre
    }

    fun asignaturasAprobadas(semestreActual: Int, pendientes: Set<Int>): List<Asignatura> {
        return listaAsignaturas.filter { it.semestre < semestreActual && it.id !in pendientes }
    }

    fun docenteDeArea(area: String): String = when (area) {
        "Administración" -> "Prof. Carlos Mendoza"
        "Jurídica" -> "Prof. Claudia Rojas"
        "Doctrinaria" -> "Prof. Roberto Silva"
        "Operativa" -> "Prof. Patricio Vega"
        "Investigación" -> "Prof. Andrea Fuentes"
        "Tecnológica" -> "Prof. Felipe Araya"
        else -> "Prof. Marcos Díaz"
    }

    private fun generarUnidades(asigId: Int, nombreAsig: String): List<UnidadTematica> {
        return listOf(
            UnidadTematica(
                id = asigId * 10 + 1,
                nombre = "Unidad 1: Fundamentos y Marco Normativo",
                descripcion = "Introducción doctrinaria y bases legales de $nombreAsig.",
                materiales = listOf(
                    MaterialEstudio(
                        id = asigId * 100 + 1,
                        asignaturaId = asigId,
                        titulo = "Guía de Lectura Oficial U1",
                        tipo = "PDF",
                        unidadNumero = 1,
                        contenido = "Guía oficial de la Unidad 1 para $nombreAsig.\n\n" +
                            "Temario principal:\n" +
                            "1. Marco institucional y alcance normativo.\n" +
                            "2. Principios de actuación y responsabilidad administrativa.\n" +
                            "3. Criterios de evaluación formativa de la unidad.\n\n" +
                            "Lectura obligatoria previa al control parcial.",
                        materialKey = "base_${asigId * 100 + 1}"
                    ),
                    MaterialEstudio(
                        id = asigId * 100 + 2,
                        asignaturaId = asigId,
                        titulo = "Presentación Magistral U1",
                        tipo = "GUIA",
                        unidadNumero = 1,
                        contenido = "Resumen de clases Unidad 1 - $nombreAsig.\n\n" +
                            "Puntos revisados en cátedra:\n" +
                            "- Definiciones operativas base.\n" +
                            "- Ejemplos de documentación institucional.\n" +
                            "- Preguntas frecuentes de aplicación práctica.",
                        materialKey = "base_${asigId * 100 + 2}"
                    )
                )
            ),
            UnidadTematica(
                id = asigId * 10 + 2,
                nombre = "Unidad 2: Procedimientos y Aplicación Operativa",
                descripcion = "Protocolos vigentes y resolución de casos prácticos en servicio.",
                materiales = listOf(
                    MaterialEstudio(
                        id = asigId * 100 + 3,
                        asignaturaId = asigId,
                        titulo = "Manual de Procedimientos U2",
                        tipo = "PDF",
                        unidadNumero = 2,
                        contenido = "Manual práctico Unidad 2 - $nombreAsig.\n\n" +
                            "Secuencia operativa:\n" +
                            "1. Recepción y verificación de antecedentes.\n" +
                            "2. Registro formal en bitácora y cadena de mando.\n" +
                            "3. Cierre del procedimiento y reporte a jefatura.",
                        materialKey = "base_${asigId * 100 + 3}"
                    ),
                    MaterialEstudio(
                        id = asigId * 100 + 4,
                        asignaturaId = asigId,
                        titulo = "Caso Práctico Guiado U2",
                        tipo = "GUIA",
                        unidadNumero = 2,
                        contenido = "Estudio de caso Unidad 2 - $nombreAsig.\n\n" +
                            "Situación operativa planteada para análisis individual del alumno. " +
                            "Identifique la normativa aplicable, los plazos involucrados y el procedimiento correcto.",
                        materialKey = "base_${asigId * 100 + 4}"
                    )
                )
            )
        )
    }
}
