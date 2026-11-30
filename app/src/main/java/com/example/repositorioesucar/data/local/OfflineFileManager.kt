package com.example.repositorioesucar.data.local

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object OfflineFileManager {

    private fun carpeta(context: Context): File =
        File(context.filesDir, "offline_materiales").apply { if (!exists()) mkdirs() }

    suspend fun descargarMaterial(
        context: Context,
        materialId: String,
        asignaturaId: Int,
        asignaturaNombre: String,
        unidadNumero: Int,
        titulo: String,
        tipo: String,
        contenido: String,
        docenteNombre: String
    ): Result<DescargaEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = carpeta(context)
            val base = materialId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val urlLower = contenido.lowercase()
            val esUrl = urlLower.startsWith("http://") || urlLower.startsWith("https://")

            val archivo = when {
                esUrl && urlLower.contains(".pdf") ->
                    File(dir, "$base.pdf").also { descargarBinario(contenido, it) }
                esUrl && (urlLower.endsWith(".png") || urlLower.endsWith(".jpg") || urlLower.endsWith(".jpeg")) ->
                    File(dir, "$base.${urlLower.substringAfterLast(".", "jpg").take(4)}")
                        .also { descargarBinario(contenido, it) }
                else ->
                    File(dir, "$base.pdf").also {
                        generarPdf(it, asignaturaNombre, unidadNumero, titulo, tipo, docenteNombre, contenido)
                    }
            }

            val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            val entidad = DescargaEntity(
                materialId, asignaturaId, asignaturaNombre, unidadNumero,
                titulo, tipo, archivo.absolutePath, fecha
            )
            AppDatabase.getDatabase(context).descargaDao().guardar(entidad)
            entidad
        }
    }

    private fun descargarBinario(urlStr: String, destino: File) {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 20000
        }
        try {
            if (conn.responseCode !in 200..299) error("Error de descarga (${conn.responseCode})")
            val tmp = File(destino.parentFile, "${destino.name}.tmp")
            conn.inputStream.use { inp -> FileOutputStream(tmp).use { inp.copyTo(it) } }
            if (destino.exists()) destino.delete()
            if (!tmp.renameTo(destino)) {
                tmp.copyTo(destino, overwrite = true)
                tmp.delete()
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun generarPdf(
        archivo: File, asignatura: String, unidad: Int, titulo: String,
        tipo: String, docente: String, contenido: String
    ) {
        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val c = page.canvas

        c.drawRect(0f, 0f, 595f, 90f, Paint().apply { color = Color.parseColor("#005A36") })
        c.drawText("ESCUELA DE SUBOFICIALES DE CARABINEROS - ESUCAR", 36f, 42f, Paint().apply {
            color = Color.WHITE; textSize = 17f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true
        })
        c.drawText("Material de Estudio Offline", 36f, 66f, Paint().apply {
            color = Color.parseColor("#E6F2EC"); textSize = 11f; isAntiAlias = true
        })

        val pTitulo = Paint().apply { color = Color.parseColor("#16201B"); textSize = 15f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val pMeta = Paint().apply { color = Color.parseColor("#5A6861"); textSize = 11f; isAntiAlias = true }
        val pBody = Paint().apply { color = Color.parseColor("#222222"); textSize = 12f; isAntiAlias = true }

        var y = 130f
        c.drawText(titulo, 36f, y, pTitulo); y += 20f
        c.drawText("Asignatura: $asignatura | Unidad $unidad | $tipo", 36f, y, pMeta); y += 16f
        c.drawText("Docente: $docente", 36f, y, pMeta); y += 14f
        c.drawLine(36f, y, 559f, y, Paint().apply { color = Color.parseColor("#C9A227"); strokeWidth = 2f }); y += 26f

        val texto = contenido.ifBlank { "Documento oficial de la Unidad $unidad - $asignatura." }
        for (parrafo in texto.split("\n")) {
            var linea = ""
            for (palabra in parrafo.split(" ")) {
                val next = if (linea.isEmpty()) palabra else "$linea $palabra"
                if (next.length > 76) {
                    if (y < 795f) c.drawText(linea, 36f, y, pBody)
                    y += 18f; linea = palabra
                } else linea = next
            }
            if (linea.isNotEmpty() && y < 795f) c.drawText(linea, 36f, y, pBody)
            y += 20f
        }

        pdf.finishPage(page)
        FileOutputStream(archivo).use { pdf.writeTo(it) }
        pdf.close()
    }

    fun abrirExterno(context: Context, rutaLocal: String): Boolean {
        val file = File(rutaLocal)
        if (!file.exists()) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val mime = when (file.extension.lowercase()) {
                "pdf" -> "application/pdf"
                "png" -> "image/png"
                "jpg", "jpeg" -> "image/jpeg"
                else -> "*/*"
            }
            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }, "Abrir material"))
            true
        }.getOrDefault(false)
    }

    suspend fun eliminarDescarga(context: Context, descarga: DescargaEntity) = withContext(Dispatchers.IO) {
        runCatching { File(descarga.rutaLocal).delete() }
        AppDatabase.getDatabase(context).descargaDao().eliminar(descarga.materialId)
    }
}
