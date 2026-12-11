package com.example.repositorioesucar.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

data class UsuarioRemoto(
    val id: Long = 0,
    val nombre: String,
    val correo: String,
    val rol: String,
    val semestreActual: Int = 1,
    val ramosPendientes: String = ""
)

data class MaterialRemoto(
    val id: Long = 0,
    val asignaturaId: Int,
    val unidadNumero: Int,
    val titulo: String,
    val tipo: String,
    val contenido: String,
    val docenteNombre: String,
    val fecha: String = ""
)

data class ProgresoRemoto(
    val correoAlumno: String,
    val materialId: String,
    val asignaturaId: Int
)

data class MensajeRemoto(
    val id: Long = 0,
    val correoAlumno: String,
    val nombreAlumno: String,
    val asignaturaNombre: String,
    val asunto: String,
    val mensaje: String,
    val respuesta: String = "",
    val estado: String = "PENDIENTE",
    val fecha: String = ""
)

object SupabaseClient {
    private const val BASE_URL = "https://efmjequfddeheusbjgox.supabase.co"
    private const val API_KEY = "sb_publishable_MUogmazhizZRyPw9c-KcxA_R3AS1npz"
    private const val USER_COLS = "id,nombre,correo,rol,semestre_actual,ramos_pendientes"

    fun hashClave(clave: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(clave.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun enc(v: String) = URLEncoder.encode(v.trim(), "UTF-8").replace("+", "%20")
    private fun JSONObject.str(key: String, def: String = "") = if (isNull(key)) def else optString(key, def)

    private fun request(method: String, path: String, body: String? = null, prefer: String? = null): Pair<Int, String> {
        val conn = (URL("$BASE_URL$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("apikey", API_KEY)
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            if (prefer != null) setRequestProperty("Prefer", prefer)
        }
        return try {
            if (body != null) {
                conn.doOutput = true
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            code to (stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: "")
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun <T> io(block: () -> T): Result<T> = withContext(Dispatchers.IO) { runCatching(block) }

    private fun parseUsuario(o: JSONObject) = UsuarioRemoto(
        o.optLong("id"), o.str("nombre"), o.str("correo"),
        o.str("rol", "ESTUDIANTE"), o.optInt("semestre_actual", 1), o.str("ramos_pendientes")
    )

    // --- Usuarios y Autenticacion ---
    suspend fun login(correo: String, clavePlana: String) = io {
        val c = correo.trim().lowercase()
        val h = hashClave(clavePlana.trim())
        val (code, txt) = request("GET", "/rest/v1/usuarios?correo=eq.${enc(c)}&clave=eq.${enc(h)}&select=$USER_COLS")
        if (code !in 200..299) error("Error servidor ($code)")
        val arr = JSONArray(txt)
        if (arr.length() == 0) null else parseUsuario(arr.getJSONObject(0))
    }

    suspend fun listarUsuarios() = io {
        val (code, txt) = request("GET", "/rest/v1/usuarios?select=$USER_COLS&order=rol.desc,nombre.asc")
        if (code !in 200..299) error("Error al listar usuarios ($code)")
        val arr = JSONArray(txt)
        List(arr.length()) { parseUsuario(arr.getJSONObject(it)) }
    }

    suspend fun obtenerUsuarioPorCorreo(correo: String) = io {
        val c = correo.trim().lowercase()
        val (code, txt) = request("GET", "/rest/v1/usuarios?correo=eq.${enc(c)}&select=$USER_COLS")
        if (code !in 200..299) error("Error al consultar usuario ($code)")
        val arr = JSONArray(txt)
        if (arr.length() == 0) null else parseUsuario(arr.getJSONObject(0))
    }

    suspend fun registrarUsuario(
        nombre: String, correo: String, clavePlana: String, rol: String, semestreActual: Int, ramosPendientes: String
    ) = io {
        val body = JSONObject().apply {
            put("nombre", nombre.trim())
            put("correo", correo.trim().lowercase())
            put("clave", hashClave(clavePlana.trim()))
            put("rol", rol.uppercase())
            put("semestre_actual", semestreActual)
            put("ramos_pendientes", ramosPendientes.trim())
        }.toString()
        val (code, txt) = request("POST", "/rest/v1/usuarios", body, "return=representation")
        if (code !in 200..299) {
            if (txt.contains("duplicate", true) || code == 409) error("El correo ya se encuentra registrado.")
            error("No se pudo registrar ($code)")
        }
        val arr = JSONArray(txt)
        if (arr.length() > 0) parseUsuario(arr.getJSONObject(0))
        else UsuarioRemoto(0, nombre.trim(), correo.trim().lowercase(), rol.uppercase(), semestreActual, ramosPendientes.trim())
    }

    suspend fun actualizarAcademicoUsuario(correo: String, semestreActual: Int, ramosPendientes: String) = io {
        val body = JSONObject().put("semestre_actual", semestreActual).put("ramos_pendientes", ramosPendientes.trim()).toString()
        val (code, _) = request("PATCH", "/rest/v1/usuarios?correo=eq.${enc(correo.lowercase())}", body)
        if (code !in 200..299) error("No se pudo actualizar ($code)")
    }

    // --- Materiales y Storage ---
    suspend fun obtenerMateriales(asignaturaId: Int? = null) = io {
        val filtro = if (asignaturaId != null) "asignatura_id=eq.$asignaturaId&" else ""
        val (code, txt) = request("GET", "/rest/v1/materiales?${filtro}select=*&order=id.desc")
        if (code !in 200..299) error("Error al cargar materiales ($code)")
        val arr = JSONArray(txt)
        List(arr.length()) {
            val o = arr.getJSONObject(it)
            MaterialRemoto(
                o.optLong("id"), o.optInt("asignatura_id"), o.optInt("unidad_numero", 1),
                o.str("titulo"), o.str("tipo", "PDF"), o.str("contenido"),
                o.str("docente_nombre", "Docente ESUCAR"), o.str("fecha")
            )
        }
    }

    suspend fun crearMaterial(
        asignaturaId: Int, unidadNumero: Int, titulo: String, tipo: String,
        contenido: String, docenteNombre: String, fecha: String
    ) = io {
        val body = JSONObject().apply {
            put("asignatura_id", asignaturaId)
            put("unidad_numero", unidadNumero)
            put("titulo", titulo.trim())
            put("tipo", tipo.uppercase())
            put("contenido", contenido.trim())
            put("docente_nombre", docenteNombre)
            put("fecha", fecha)
        }.toString()
        val (code, _) = request("POST", "/rest/v1/materiales", body)
        if (code !in 200..299) error("No se pudo publicar el material ($code)")
    }

    suspend fun subirArchivoStorage(nombreArchivo: String, bytes: ByteArray, mimeType: String) = io {
        val ruta = "${System.currentTimeMillis()}_${nombreArchivo.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
        val conn = (URL("$BASE_URL/storage/v1/object/materiales/$ruta").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 25000
            doOutput = true
            setRequestProperty("apikey", API_KEY)
            setRequestProperty("Content-Type", mimeType)
            setRequestProperty("x-upsert", "true")
        }
        try {
            conn.outputStream.use { it.write(bytes) }
            if (conn.responseCode !in 200..299) error("No se pudo subir el archivo (${conn.responseCode})")
        } finally {
            conn.disconnect()
        }
        "$BASE_URL/storage/v1/object/public/materiales/$ruta"
    }

    // --- Progreso ---
    suspend fun obtenerProgreso(correoAlumno: String) = io {
        val (code, txt) = request("GET", "/rest/v1/progreso?correo_alumno=eq.${enc(correoAlumno.lowercase())}&select=*")
        if (code !in 200..299) error("Error al cargar progreso ($code)")
        val arr = JSONArray(txt)
        List(arr.length()) {
            val o = arr.getJSONObject(it)
            ProgresoRemoto(o.str("correo_alumno"), o.str("material_id"), o.optInt("asignatura_id"))
        }
    }

    suspend fun guardarProgreso(correoAlumno: String, materialId: String, asignaturaId: Int) = io {
        val body = JSONObject()
            .put("correo_alumno", correoAlumno.trim().lowercase())
            .put("material_id", materialId)
            .put("asignatura_id", asignaturaId).toString()
        val (code, _) = request("POST", "/rest/v1/progreso", body, "resolution=ignore-duplicates")
        if (code !in 200..299 && code != 409) error("Error al actualizar progreso ($code)")
    }

    suspend fun eliminarProgreso(correoAlumno: String, materialId: String) = io {
        val c = enc(correoAlumno.lowercase())
        val (code, _) = request("DELETE", "/rest/v1/progreso?correo_alumno=eq.$c&material_id=eq.${enc(materialId)}")
        if (code !in 200..299) error("Error al quitar progreso ($code)")
    }

    suspend fun limpiarProgresoCurso(correoAlumno: String, asignaturaId: Int) = io {
        val c = enc(correoAlumno.lowercase())
        val (code, _) = request("DELETE", "/rest/v1/progreso?correo_alumno=eq.$c&asignatura_id=eq.$asignaturaId")
        if (code !in 200..299) error("Error al reiniciar progreso ($code)")
    }

    // --- Mensajeria ---
    suspend fun obtenerMensajes(correoAlumno: String? = null) = io {
        val filtro = if (!correoAlumno.isNullOrBlank()) "correo_alumno=eq.${enc(correoAlumno.lowercase())}&" else ""
        val (code, txt) = request("GET", "/rest/v1/mensajes?${filtro}select=*&order=id.desc")
        if (code !in 200..299) error("Error al cargar mensajes ($code)")
        val arr = JSONArray(txt)
        List(arr.length()) {
            val o = arr.getJSONObject(it)
            MensajeRemoto(
                o.optLong("id"), o.str("correo_alumno"), o.str("nombre_alumno"),
                o.str("asignatura_nombre"), o.str("asunto"), o.str("mensaje"),
                o.str("respuesta"), o.str("estado", "PENDIENTE"), o.str("fecha")
            )
        }
    }

    suspend fun enviarMensaje(
        correoAlumno: String, nombreAlumno: String, asignaturaNombre: String,
        asunto: String, mensaje: String, fecha: String
    ) = io {
        val body = JSONObject().apply {
            put("correo_alumno", correoAlumno.trim().lowercase())
            put("nombre_alumno", nombreAlumno)
            put("asignatura_nombre", asignaturaNombre)
            put("asunto", asunto.trim())
            put("mensaje", mensaje.trim())
            put("respuesta", "")
            put("estado", "PENDIENTE")
            put("fecha", fecha)
        }.toString()
        val (code, _) = request("POST", "/rest/v1/mensajes", body)
        if (code !in 200..299) error("No se pudo enviar el mensaje ($code)")
    }

    suspend fun responderMensaje(mensajeId: Long, respuesta: String) = io {
        val body = JSONObject().put("respuesta", respuesta.trim()).put("estado", "RESPONDIDA").toString()
        val (code, _) = request("PATCH", "/rest/v1/mensajes?id=eq.$mensajeId", body)
        if (code !in 200..299) error("No se pudo guardar la respuesta ($code)")
    }
}
