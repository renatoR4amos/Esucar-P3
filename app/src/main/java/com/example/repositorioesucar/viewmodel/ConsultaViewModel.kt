package com.example.repositorioesucar.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.repositorioesucar.data.local.AppDatabase
import com.example.repositorioesucar.data.local.ConsultaEntity
import com.example.repositorioesucar.data.local.SessionManager
import com.example.repositorioesucar.data.remote.SupabaseClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ConsultaUiState(
    val asignaturaSeleccionada: String = "",
    val docenteDestinatario: String = "Consulta General",
    val docentesDisponibles: List<String> = listOf("Consulta General"),
    val asunto: String = "",
    val mensaje: String = "",
    val asuntoError: String? = null,
    val mensajeError: String? = null,
    val errorRed: String? = null,
    val enviando: Boolean = false,
    val enviado: Boolean = false
)

class ConsultaViewModel(application: Application) : AndroidViewModel(application) {
    private val consultaDao = AppDatabase.getDatabase(application).consultaDao()
    private val sessionManager = SessionManager(application)

    private val _uiState = MutableStateFlow(ConsultaUiState())
    val uiState: StateFlow<ConsultaUiState> = _uiState

    private val _misConsultas = MutableStateFlow<List<ConsultaEntity>>(emptyList())
    val misConsultas: StateFlow<List<ConsultaEntity>> = _misConsultas
    private var observando = false

    fun onAsignaturaChange(valor: String) = _uiState.update { it.copy(asignaturaSeleccionada = valor) }
    fun onDocenteChange(valor: String) = _uiState.update { it.copy(docenteDestinatario = valor) }
    fun onAsuntoChange(valor: String) = _uiState.update {
        it.copy(asunto = valor, asuntoError = null, enviado = false, errorRed = null)
    }
    fun onMensajeChange(valor: String) = _uiState.update {
        it.copy(mensaje = valor, mensajeError = null, enviado = false, errorRed = null)
    }

    fun sincronizarConsultasAlumno() {
        val sesion = sessionManager.obtenerSesion() ?: return
        if (!observando) {
            observando = true
            viewModelScope.launch {
                consultaDao.obtenerPorAlumno(sesion.correo).collect { _misConsultas.value = it }
            }
        }
        viewModelScope.launch {
            // Cargamos lista real de docentes registrados en Supabase para el selector
            SupabaseClient.listarUsuarios().onSuccess { usuarios ->
                val docentes = usuarios
                    .filter { it.rol.equals("DOCENTE", ignoreCase = true) }
                    .map { it.nombre }
                    .distinct()
                _uiState.update {
                    it.copy(docentesDisponibles = listOf("Consulta General") + docentes)
                }
            }
            val res = SupabaseClient.obtenerMensajes(correoAlumno = sesion.correo)
            res.onSuccess { lista ->
                consultaDao.guardarTodas(
                    lista.map {
                        ConsultaEntity(
                            id = it.id,
                            alumnoNombre = it.nombreAlumno,
                            correoAlumno = it.correoAlumno,
                            asignaturaNombre = it.asignaturaNombre,
                            asunto = it.asunto,
                            mensaje = it.mensaje,
                            respuesta = it.respuesta,
                            estado = it.estado,
                            fecha = it.fecha
                        )
                    }
                )
            }
        }
    }

    fun enviarConsulta(onSuccess: (String) -> Unit) {
        val sesion = sessionManager.obtenerSesion() ?: return
        val asuntoActual = _uiState.value.asunto.trim()
        val mensajeActual = _uiState.value.mensaje.trim()
        val asignatura = _uiState.value.asignaturaSeleccionada.ifBlank { "General" }
        val destinatario = _uiState.value.docenteDestinatario.ifBlank { "Consulta General" }
        val destinoFormateado = "$asignatura · Para: $destinatario"

        var errorAsunto: String? = null
        var errorMensaje: String? = null
        if (asuntoActual.isEmpty()) errorAsunto = "Ingresa el asunto o unidad"
        if (mensajeActual.length < 5) errorMensaje = "Escribe al menos 5 caracteres"

        if (errorAsunto != null || errorMensaje != null) {
            _uiState.update { it.copy(asuntoError = errorAsunto, mensajeError = errorMensaje) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(enviando = true, errorRed = null) }
            val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            val res = SupabaseClient.enviarMensaje(
                correoAlumno = sesion.correo,
                nombreAlumno = sesion.nombre,
                asignaturaNombre = destinoFormateado,
                asunto = asuntoActual,
                mensaje = mensajeActual,
                fecha = fecha
            )
            res.onSuccess {
                _uiState.update {
                    it.copy(
                        asunto = "",
                        mensaje = "",
                        enviando = false,
                        enviado = true
                    )
                }
                sincronizarConsultasAlumno()
                onSuccess(asuntoActual)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        enviando = false,
                        errorRed = err.message ?: "Sin conexión para enviar la consulta"
                    )
                }
            }
        }
    }
}
