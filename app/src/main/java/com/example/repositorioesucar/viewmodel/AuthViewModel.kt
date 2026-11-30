package com.example.repositorioesucar.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.repositorioesucar.data.local.*
import com.example.repositorioesucar.data.remote.SupabaseClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val correo: String = "",
    val clave: String = "",
    val nombre: String = "",
    val mensajeError: String? = null,
    val estaCargando: Boolean = false
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val userDao = AppDatabase.getDatabase(application).userDao()
    private val sessionManager = SessionManager(application)

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState

    fun onCorreoChange(v: String) = _uiState.update { it.copy(correo = v, mensajeError = null) }
    fun onClaveChange(v: String) = _uiState.update { it.copy(clave = v, mensajeError = null) }
    fun onNombreChange(v: String) = _uiState.update { it.copy(nombre = v, mensajeError = null) }

    fun login(onSuccess: (SesionActiva) -> Unit) {
        val correo = _uiState.value.correo.trim().lowercase()
        val clave = _uiState.value.clave.trim()
        if (correo.isEmpty() || clave.isEmpty()) {
            _uiState.update { it.copy(mensajeError = "Ingresa tu correo institucional y contraseña") }
            return
        }
        if (!correo.contains("@")) {
            _uiState.update { it.copy(mensajeError = "Formato de correo inválido") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(estaCargando = true, mensajeError = null) }
            val hash = SupabaseClient.hashClave(clave)
            val remoto = SupabaseClient.login(correo, clave)

            if (remoto.isSuccess) {
                val user = remoto.getOrNull()
                if (user != null) {
                    userDao.guardarUsuario(UserEntity(user.correo, user.nombre, hash, user.rol, user.semestreActual, user.ramosPendientes))
                    sessionManager.guardarSesion(user.correo, user.nombre, user.rol, user.semestreActual, user.ramosPendientes)
                    _uiState.update { it.copy(estaCargando = false) }
                    sessionManager.obtenerSesion()?.let(onSuccess)
                } else {
                    _uiState.update { it.copy(estaCargando = false, mensajeError = "Correo o contraseña incorrectos") }
                }
            } else {
                // Respaldo offline contra Room si no hay conexión a internet
                val local = userDao.login(correo, hash)
                if (local != null) {
                    sessionManager.guardarSesion(local.correo, local.nombre, local.rol, local.semestreActual, local.ramosPendientes)
                    _uiState.update { it.copy(estaCargando = false) }
                    sessionManager.obtenerSesion()?.let(onSuccess)
                } else {
                    _uiState.update { it.copy(estaCargando = false, mensajeError = "Sin conexión. Conéctate a internet para validar tus credenciales.") }
                }
            }
        }
    }

    fun registrarDocente(onSuccess: () -> Unit) {
        val nombre = _uiState.value.nombre.trim()
        val correo = _uiState.value.correo.trim().lowercase()
        val clave = _uiState.value.clave.trim()
        when {
            nombre.length < 3 -> { _uiState.update { it.copy(mensajeError = "Ingresa tu nombre completo") }; return }
            !correo.contains("@") -> { _uiState.update { it.copy(mensajeError = "Ingresa un correo institucional válido") }; return }
            clave.length < 6 -> { _uiState.update { it.copy(mensajeError = "La contraseña debe tener al menos 6 caracteres") }; return }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(estaCargando = true, mensajeError = null) }
            SupabaseClient.registrarUsuario(nombre, correo, clave, "DOCENTE", 1, "")
                .onSuccess { user ->
                    userDao.guardarUsuario(UserEntity(user.correo, user.nombre, SupabaseClient.hashClave(clave), user.rol, 1, ""))
                    _uiState.value = AuthUiState()
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(estaCargando = false, mensajeError = err.message ?: "No se pudo registrar") }
                }
        }
    }
}
