package com.example.repositorioesucar.data.local

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Base64

import com.example.repositorioesucar.model.EstadoAcademico

data class SesionActiva(
    val token: String,
    val correo: String,
    val nombre: String,
    val rol: String,
    val semestreActual: Int,
    val ramosPendientes: String
) {
    fun estadoAcademico(): EstadoAcademico = EstadoAcademico.parse(ramosPendientes)
    fun pendientesIds(): Set<Int> = estadoAcademico().pendientesAnteriores

    fun esDocente(): Boolean = rol.equals("DOCENTE", ignoreCase = true)
}

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("esucar_sesion", Context.MODE_PRIVATE)

    fun guardarSesion(
        correo: String,
        nombre: String,
        rol: String,
        semestreActual: Int,
        ramosPendientes: String
    ) {
        val payload = "$correo|$rol|${System.currentTimeMillis()}"
        val token = Base64.encodeToString(payload.toByteArray(), Base64.NO_WRAP)
        prefs.edit()
            .putString("token", token)
            .putString("correo", correo.trim().lowercase())
            .putString("nombre", nombre)
            .putString("rol", rol.uppercase())
            .putInt("semestre", semestreActual)
            .putString("pendientes", ramosPendientes)
            .apply()
    }

    fun obtenerSesion(): SesionActiva? {
        val token = prefs.getString("token", null) ?: return null
        val correo = prefs.getString("correo", null) ?: return null
        val nombre = prefs.getString("nombre", "") ?: ""
        val rol = prefs.getString("rol", "") ?: ""
        if (token.isBlank() || correo.isBlank() || rol.isBlank()) return null
        return SesionActiva(
            token = token,
            correo = correo,
            nombre = nombre,
            rol = rol,
            semestreActual = prefs.getInt("semestre", 1),
            ramosPendientes = prefs.getString("pendientes", "") ?: ""
        )
    }

    fun estaAutenticado(): Boolean = obtenerSesion() != null

    fun cerrarSesion() {
        prefs.edit().clear().apply()
    }

    companion object {
        fun hayInternet(context: Context): Boolean {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
    }
}
