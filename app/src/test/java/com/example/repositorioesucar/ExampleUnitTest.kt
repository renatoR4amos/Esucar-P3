package com.example.repositorioesucar

import com.example.repositorioesucar.data.remote.SupabaseClient
import com.example.repositorioesucar.model.AsignaturaMock
import com.example.repositorioesucar.model.EstadoAcademico
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun hashClave_coincideConSemillaSql() {
        assertEquals(
            "a8d7bdef9a1a80b5a3be7893d5ca60c8819128eb9db4b83d1df70ff4666e5bc9",
            SupabaseClient.hashClave("esucar123")
        )
        assertEquals(
            "9228105f4ea40ae4b70fde55ee2caf4495c1f188333c41ef566417ab04819f56",
            SupabaseClient.hashClave("docente123")
        )
    }

    @Test
    fun mallaSemestre3ConPendiente_separaEnCursoYAprobadas() {
        val enCurso = AsignaturaMock.asignaturasEnCurso(semestreActual = 3, pendientes = setOf(8))
        val aprobadas = AsignaturaMock.asignaturasAprobadas(semestreActual = 3, pendientes = setOf(8))

        assertEquals(7, enCurso.size)
        assertTrue(enCurso.any { it.id == 8 })
        assertEquals(11, aprobadas.size)
        assertTrue(aprobadas.none { it.id == 8 })
    }

    @Test
    fun estadoAcademico_parseaYBloqueaReprobadosYAprobados() {
        val estado = EstadoAcademico.parse("8,R:13,A:14")
        assertEquals(setOf(8), estado.pendientesAnteriores)
        assertTrue(estado.estaReprobado(13))
        assertTrue(estado.estaBloqueado(13))
        assertTrue(estado.estaAprobadoDocente(14))
        assertTrue(estado.estaBloqueado(14))
        assertFalse(estado.estaBloqueado(8))
        assertEquals("8,R:13,A:14", estado.serializar())
    }
}
