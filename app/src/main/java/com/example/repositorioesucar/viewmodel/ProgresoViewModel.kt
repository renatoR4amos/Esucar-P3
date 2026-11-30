package com.example.repositorioesucar.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.repositorioesucar.data.local.AppDatabase
import com.example.repositorioesucar.data.local.ProgresoEntity
import com.example.repositorioesucar.data.local.SessionManager
import com.example.repositorioesucar.data.remote.MaterialRemoto
import com.example.repositorioesucar.data.remote.SupabaseClient
import com.example.repositorioesucar.model.Asignatura
import com.example.repositorioesucar.model.AsignaturaMock
import com.example.repositorioesucar.model.EstadoAcademico
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProgresoCurso(
    val asignatura: Asignatura,
    val completados: Int,
    val total: Int,
    val esPendienteAnterior: Boolean,
    val bloqueadoReprobado: Boolean = false,
    val bloqueadoAprobado: Boolean = false
) {
    val porcentaje: Int
        get() = when {
            bloqueadoReprobado -> 0
            bloqueadoAprobado -> 100
            total > 0 -> ((completados.toFloat() / total.toFloat()) * 100).toInt().coerceIn(0, 100)
            else -> 0
        }
}

data class ProgresoUiState(
    val semestreActual: Int = 1,
    val estadoAcademico: EstadoAcademico = EstadoAcademico(),
    val completadosKeys: Set<String> = emptySet(),
    val materialesRemotos: List<MaterialRemoto> = emptyList(),
    val cursosEnCurso: List<ProgresoCurso> = emptyList(),
    val cursosAprobados: List<Asignatura> = emptyList(),
    val completadosSemestre: Int = 0,
    val totalSemestre: Int = 0,
    val porcentajeGeneral: Int = 0,
    val cargando: Boolean = false
)

class ProgresoViewModel(application: Application) : AndroidViewModel(application) {
    private val progresoDao = AppDatabase.getDatabase(application).progresoDao()
    private val sessionManager = SessionManager(application)

    private val _uiState = MutableStateFlow(ProgresoUiState())
    val uiState: StateFlow<ProgresoUiState> = _uiState
    private var observandoLocal = false

    fun sincronizar() {
        val sesion = sessionManager.obtenerSesion() ?: return
        if (!observandoLocal) {
            observandoLocal = true
            viewModelScope.launch {
                progresoDao.observarPorAlumno(sesion.correo).collect { lista ->
                    val s = sessionManager.obtenerSesion() ?: return@collect
                    val keys = lista.map { it.materialId }.toSet()
                    recalcular(s.semestreActual, s.estadoAcademico(), keys, _uiState.value.materialesRemotos)
                }
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true) }

            val locales = progresoDao.obtenerPorAlumno(sesion.correo).map { it.materialId }.toSet()
            recalcular(sesion.semestreActual, sesion.estadoAcademico(), locales, _uiState.value.materialesRemotos)

            // Sincronizamos estado académico actualizado (semestre / aprobados / reprobados bloqueados)
            val perfilRemoto = SupabaseClient.obtenerUsuarioPorCorreo(sesion.correo).getOrNull()
            val semestreActualizado = perfilRemoto?.semestreActual ?: sesion.semestreActual
            val pendientesStr = perfilRemoto?.ramosPendientes ?: sesion.ramosPendientes
            if (perfilRemoto != null) {
                sessionManager.guardarSesion(
                    correo = perfilRemoto.correo,
                    nombre = perfilRemoto.nombre,
                    rol = perfilRemoto.rol,
                    semestreActual = semestreActualizado,
                    ramosPendientes = pendientesStr
                )
            }
            val estadoActualizado = EstadoAcademico.parse(pendientesStr)

            val matRes = SupabaseClient.obtenerMateriales()
            val remotosMat = matRes.getOrElse { _uiState.value.materialesRemotos }

            val progRes = SupabaseClient.obtenerProgreso(sesion.correo)
            val keysFinales = if (progRes.isSuccess) {
                val listaRemota = progRes.getOrDefault(emptyList())
                progresoDao.limpiarPorAlumno(sesion.correo)
                progresoDao.guardarTodos(
                    listaRemota.map { ProgresoEntity(it.correoAlumno, it.materialId, it.asignaturaId) }
                )
                listaRemota.map { it.materialId }.toSet()
            } else {
                locales
            }

            recalcular(semestreActualizado, estadoActualizado, keysFinales, remotosMat)
            _uiState.update { it.copy(cargando = false) }
        }
    }

    fun toggleMaterialEstudiado(materialKey: String, asignaturaId: Int) {
        val sesion = sessionManager.obtenerSesion() ?: return
        val estado = _uiState.value.estadoAcademico
        // Barrera de bloqueo docente: si fue reprobado o aprobado oficialmente, el alumno no puede editar
        if (estado.estaBloqueado(asignaturaId)) return

        val actuales = _uiState.value.completadosKeys
        val marcar = materialKey !in actuales
        val nuevos = if (marcar) actuales + materialKey else actuales - materialKey

        recalcular(sesion.semestreActual, estado, nuevos, _uiState.value.materialesRemotos)

        viewModelScope.launch {
            if (marcar) {
                progresoDao.guardar(ProgresoEntity(sesion.correo, materialKey, asignaturaId))
                SupabaseClient.guardarProgreso(sesion.correo, materialKey, asignaturaId)
            } else {
                progresoDao.eliminar(sesion.correo, materialKey)
                SupabaseClient.eliminarProgreso(sesion.correo, materialKey)
            }
        }
    }

    private fun recalcular(
        semestre: Int,
        estado: EstadoAcademico,
        completadosKeys: Set<String>,
        remotos: List<MaterialRemoto>
    ) {
        val enCurso = AsignaturaMock.asignaturasEnCurso(semestre, estado.pendientesAnteriores)
        val aprobadas = AsignaturaMock.asignaturasAprobadas(semestre, estado.pendientesAnteriores)

        var sumaCompSem = 0
        var sumaTotalSem = 0
        var fraccionCursosActivos = 0f

        val detallesEnCurso = enCurso.map { asig ->
            val keysBase = asig.unidades.flatMap { it.materiales }.map { it.materialKey }
            val keysRem = remotos.filter { it.asignaturaId == asig.id }.map { "rem_${it.id}" }
            val todosKeys = keysBase + keysRem
            val total = todosKeys.size
            val esReprobado = estado.estaReprobado(asig.id)
            val esAprobadoDoc = estado.estaAprobadoDocente(asig.id)

            val comp = when {
                esReprobado -> 0
                esAprobadoDoc -> total
                else -> todosKeys.count { it in completadosKeys }
            }

            sumaCompSem += comp
            sumaTotalSem += total
            if (total > 0) fraccionCursosActivos += (comp.toFloat() / total.toFloat())

            ProgresoCurso(
                asignatura = asig,
                completados = comp,
                total = total,
                esPendienteAnterior = asig.semestre < semestre,
                bloqueadoReprobado = esReprobado,
                bloqueadoAprobado = esAprobadoDoc
            )
        }

        val totalAsignaturasCarrera = AsignaturaMock.listaAsignaturas.size.toFloat()
        val progresoGeneralFloat = ((aprobadas.size.toFloat() + fraccionCursosActivos) / totalAsignaturasCarrera)
            .coerceIn(0f, 1f)

        _uiState.update {
            it.copy(
                semestreActual = semestre,
                estadoAcademico = estado,
                completadosKeys = completadosKeys,
                materialesRemotos = remotos,
                cursosEnCurso = detallesEnCurso,
                cursosAprobados = aprobadas,
                completadosSemestre = sumaCompSem,
                totalSemestre = sumaTotalSem,
                porcentajeGeneral = (progresoGeneralFloat * 100).toInt()
            )
        }
    }
}
