package com.example.repositorioesucar.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.repositorioesucar.data.local.SessionManager
import com.example.repositorioesucar.data.remote.MaterialRemoto
import com.example.repositorioesucar.data.remote.SupabaseClient
import com.example.repositorioesucar.model.AsignaturaMock
import com.example.repositorioesucar.ui.components.EstadoBadge
import com.example.repositorioesucar.ui.components.NotificationHelper
import com.example.repositorioesucar.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocenteCursoScreen(asignaturaId: Int, onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sesion = remember { SessionManager(context).obtenerSesion() }
    val asignatura = remember(asignaturaId) { AsignaturaMock.listaAsignaturas.find { it.id == asignaturaId } }
    val colorBanner = asignatura?.let { colorPorArea(it.area) } ?: VerdeOscuro

    var materialesRemotos by remember { mutableStateOf<List<MaterialRemoto>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var mostrarDialogo by remember { mutableStateOf(false) }

    fun recargar() {
        scope.launch {
            cargando = true
            SupabaseClient.obtenerMateriales(asignaturaId).onSuccess { materialesRemotos = it }
            cargando = false
        }
    }

    LaunchedEffect(asignaturaId) { recargar() }

    if (mostrarDialogo && asignatura != null) {
        DialogoCargarMaterial(asignatura.id, sesion?.nombre ?: "Docente ESUCAR", onDismiss = { mostrarDialogo = false }) { titulo ->
            mostrarDialogo = false
            NotificationHelper.mostrarNotificacion(context, "Material publicado", "Se cargó \"$titulo\" en ${asignatura.nombre}.")
            Toast.makeText(context, "Material publicado en la unidad", Toast.LENGTH_SHORT).show()
            recargar()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(asignatura?.codigo ?: "Cátedra", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
                actions = { IconButton(onClick = { recargar() }) { Icon(Icons.Default.Refresh, "Actualizar") } },
                colors = TopAppBarDefaults.topAppBarColors(colorBanner, titleContentColor = Color.White, navigationIconContentColor = Color.White, actionIconContentColor = Color.White)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { mostrarDialogo = true },
                containerColor = colorBanner,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("Cargar Material") }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)) {
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(asignatura?.nombre ?: "Asignatura", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Semestre ${asignatura?.semestre ?: 1}  ·  ${materialesRemotos.size} recursos cargados online", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (cargando && materialesRemotos.isEmpty()) {
                Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    asignatura?.unidades?.forEachIndexed { idx, unidad ->
                        val numUnidad = idx + 1
                        val subidos = materialesRemotos.filter { it.unidadNumero == numUnidad }
                        item(key = "doc_u_$numUnidad") {
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(unidad.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colorBanner)
                                    Text(unidad.descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(8.dp))
                                    HorizontalDivider()

                                    unidad.materiales.forEach { base ->
                                        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                            Text(base.titulo, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text("Recurso base · ${base.tipo}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                    }

                                    subidos.forEach { rem ->
                                        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                EstadoBadge(rem.tipo, VerdeSuave, VerdeOscuro)
                                                EstadoBadge("Online", DoradoCarabinero.copy(alpha = 0.25f), TextoOscuro)
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(rem.titulo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                            Text("Por ${rem.docenteNombre} · ${rem.fecha}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogoCargarMaterial(asignaturaId: Int, docenteNombre: String, onDismiss: () -> Unit, onPublicado: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var unidadNumero by remember { mutableStateOf(1) }
    var titulo by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf("PDF") }
    var contenidoTexto by remember { mutableStateOf("") }
    var archivoUri by remember { mutableStateOf<Uri?>(null) }
    var nombreArchivo by remember { mutableStateOf<String?>(null) }
    var subiendo by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val selectorArchivo = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        archivoUri = uri
        if (uri != null) {
            var nombre = "documento.pdf"
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && idx >= 0) nombre = c.getString(idx)
            }
            nombreArchivo = nombre
            if (titulo.isBlank()) titulo = nombre.substringBeforeLast(".")
        }
    }

    AlertDialog(
        onDismissRequest = { if (!subiendo) onDismiss() },
        title = { Text("Cargar Material a Unidad", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Unidad:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(unidadNumero == 1, { unidadNumero = 1 }, label = { Text("Unidad 1") })
                    FilterChip(unidadNumero == 2, { unidadNumero = 2 }, label = { Text("Unidad 2") })
                }
                Text("Tipo de recurso:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PDF", "GUIA", "VIDEO").forEach { t -> FilterChip(tipo == t, { tipo = t }, label = { Text(t) }) }
                }
                OutlinedTextField(titulo, { titulo = it; error = null }, label = { Text("Título del material") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { selectorArchivo.launch("*/*") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                    Icon(Icons.Default.AttachFile, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(nombreArchivo ?: "Adjuntar PDF o imagen (opcional)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedTextField(contenidoTexto, { contenidoTexto = it; error = null }, label = { Text("Contenido / instrucciones") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(enabled = !subiendo, onClick = {
                if (titulo.trim().length < 3) { error = "Ingresa un título válido"; return@Button }
                if (archivoUri == null && contenidoTexto.trim().isEmpty()) { error = "Adjunta un archivo o escribe el contenido"; return@Button }
                scope.launch {
                    subiendo = true; error = null
                    var contenidoFinal = contenidoTexto.trim()
                    if (archivoUri != null) {
                        val bytes = withContext(Dispatchers.IO) { runCatching { context.contentResolver.openInputStream(archivoUri!!)?.use { it.readBytes() } }.getOrNull() }
                        val mime = context.contentResolver.getType(archivoUri!!) ?: "application/pdf"
                        val base = nombreArchivo ?: "recurso"
                        val nombreExt = when {
                            mime.contains("pdf", true) && !base.lowercase().endsWith(".pdf") -> "$base.pdf"
                            mime.contains("png", true) && !base.lowercase().endsWith(".png") -> "$base.png"
                            (mime.contains("jpeg", true) || mime.contains("jpg", true)) && !base.lowercase().endsWith(".jpg") && !base.lowercase().endsWith(".jpeg") -> "$base.jpg"
                            else -> base
                        }
                        if (bytes == null || bytes.isEmpty()) { subiendo = false; error = "No se pudo leer el archivo"; return@launch }
                        val subida = SupabaseClient.subirArchivoStorage(nombreExt, bytes, mime)
                        if (subida.isSuccess) contenidoFinal = subida.getOrThrow()
                        else { subiendo = false; error = subida.exceptionOrNull()?.message ?: "Error al subir archivo"; return@launch }
                    }
                    val fecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
                    val res = SupabaseClient.crearMaterial(asignaturaId, unidadNumero, titulo, tipo, contenidoFinal, docenteNombre, fecha)
                    subiendo = false
                    res.onSuccess { onPublicado(titulo.trim()) }.onFailure { error = it.message ?: "No se pudo publicar" }
                }
            }) { Text(if (subiendo) "Publicando..." else "Publicar") }
        },
        dismissButton = { TextButton(enabled = !subiendo, onClick = onDismiss) { Text("Cancelar") } }
    )
}
