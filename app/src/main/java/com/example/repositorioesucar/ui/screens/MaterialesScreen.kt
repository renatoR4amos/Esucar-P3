package com.example.repositorioesucar.ui.screens

import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.repositorioesucar.data.local.*
import com.example.repositorioesucar.model.AsignaturaMock
import com.example.repositorioesucar.model.MaterialEstudio
import com.example.repositorioesucar.ui.components.*
import com.example.repositorioesucar.ui.theme.*
import com.example.repositorioesucar.viewmodel.ProgresoViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialesScreen(
    asignaturaId: Int,
    onNavigateBack: () -> Unit,
    progresoViewModel: ProgresoViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val asignatura = remember(asignaturaId) { AsignaturaMock.listaAsignaturas.find { it.id == asignaturaId } }
    val progresoState by progresoViewModel.uiState.collectAsState()
    val descargas by remember { AppDatabase.getDatabase(context).descargaDao().observarTodas() }.collectAsState(emptyList())
    val mapaDescargas = remember(descargas) { descargas.associateBy { it.materialId } }

    var descargandoKey by remember { mutableStateOf<String?>(null) }
    var visorAbierto by remember { mutableStateOf<DescargaEntity?>(null) }

    LaunchedEffect(asignaturaId) { progresoViewModel.sincronizar() }
    visorAbierto?.let { OfflineViewerDialog(it.titulo, it.rutaLocal) { visorAbierto = null } }

    val colorBanner = asignatura?.let { colorPorArea(it.area) } ?: VerdeOscuro
    val esReprobado = progresoState.estadoAcademico.estaReprobado(asignaturaId)
    val esAprobadoDoc = progresoState.estadoAcademico.estaAprobadoDocente(asignaturaId)
    val bloqueado = esReprobado || esAprobadoDoc

    val remotosCurso = remember(progresoState.materialesRemotos, asignaturaId) {
        progresoState.materialesRemotos.filter { it.asignaturaId == asignaturaId }.map {
            MaterialEstudio(it.id.toInt(), it.asignaturaId, it.titulo, it.tipo, it.unidadNumero, it.contenido, it.docenteNombre, "rem_${it.id}", true)
        }
    }
    val todosMateriales = remember(asignatura, remotosCurso) {
        (asignatura?.unidades?.flatMap { it.materiales } ?: emptyList()) + remotosCurso
    }
    val completados = when {
        esReprobado -> 0
        esAprobadoDoc -> todosMateriales.size
        else -> todosMateriales.count { it.materialKey in progresoState.completadosKeys }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(asignatura?.codigo ?: "Curso", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
                colors = TopAppBarDefaults.topAppBarColors(colorBanner, titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)) {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(asignatura?.nombre ?: "Asignatura", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${asignatura?.area ?: ""}  ·  Semestre ${asignatura?.semestre ?: 1}  ·  ${AsignaturaMock.docenteDeArea(asignatura?.area ?: "")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    ProgressBarEstudio(completados, todosMateriales.size, "Avance en esta asignatura", colorBarra = if (esReprobado) MaterialTheme.colorScheme.error else colorBanner)

                    if (bloqueado) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (esReprobado) MaterialTheme.colorScheme.errorContainer else VerdeSuave,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Lock, null, tint = if (esReprobado) MaterialTheme.colorScheme.error else VerdeOscuro, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (esReprobado) "Asignatura cerrada como REPROBADA por el docente. El avance está bloqueado."
                                    else "Asignatura cerrada como APROBADA por el docente (100%).",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (esReprobado) MaterialTheme.colorScheme.onErrorContainer else VerdeOscuro
                                )
                            }
                        }
                    }
                }
            }

            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                asignatura?.unidades?.forEachIndexed { idx, unidad ->
                    val numUnidad = idx + 1
                    val materialesUnidad = unidad.materiales + remotosCurso.filter { it.unidadNumero == numUnidad }

                    item(key = "unidad_$numUnidad") {
                        Card(
                            modifier = Modifier.fillMaxWidth().animateContentSize(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(unidad.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colorBanner)
                                Text(unidad.descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(8.dp))
                                HorizontalDivider()

                                materialesUnidad.forEach { mat ->
                                    val estudiado = if (esReprobado) false else if (esAprobadoDoc) true else mat.materialKey in progresoState.completadosKeys
                                    val descargaLocal = mapaDescargas[mat.materialKey]
                                    val descargando = descargandoKey == mat.materialKey

                                    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(
                                                checked = estudiado,
                                                enabled = !bloqueado,
                                                onCheckedChange = { progresoViewModel.toggleMaterialEstudiado(mat.materialKey, asignaturaId) }
                                            )
                                            Column(Modifier.weight(1f)) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    EstadoBadge(mat.tipo, VerdeSuave, VerdeOscuro)
                                                    if (mat.esRemoto) EstadoBadge("Cargado por Docente", DoradoCarabinero.copy(alpha = 0.25f), TextoOscuro)
                                                }
                                                Spacer(Modifier.height(3.dp))
                                                Text(mat.titulo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    when {
                                                        esReprobado -> "Bloqueado por cierre de asignatura"
                                                        esAprobadoDoc -> "Validado por docente"
                                                        estudiado -> "Estado: Estudiado"
                                                        else -> "Marca la casilla al finalizar la lectura"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Row(Modifier.fillMaxWidth().padding(start = 44.dp, top = 4.dp), horizontalArrangement = Arrangement.End) {
                                            if (descargaLocal != null) {
                                                FilledTonalButton(onClick = { visorAbierto = descargaLocal }, shape = RoundedCornerShape(8.dp)) {
                                                    Icon(Icons.AutoMirrored.Filled.MenuBook, null, Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Abrir Offline", maxLines = 1)
                                                }
                                            } else {
                                                OutlinedButton(
                                                    enabled = !descargando,
                                                    shape = RoundedCornerShape(8.dp),
                                                    onClick = {
                                                        scope.launch {
                                                            descargandoKey = mat.materialKey
                                                            val res = OfflineFileManager.descargarMaterial(
                                                                context, mat.materialKey, asignaturaId, asignatura.nombre,
                                                                numUnidad, mat.titulo, mat.tipo, mat.contenido, mat.docenteNombre
                                                            )
                                                            descargandoKey = null
                                                            res.onSuccess {
                                                                NotificationHelper.mostrarNotificacion(context, "Material disponible sin conexión", "${mat.titulo} guardado en tu dispositivo.")
                                                                Toast.makeText(context, "Descargado para lectura offline", Toast.LENGTH_SHORT).show()
                                                            }.onFailure {
                                                                Toast.makeText(context, it.message ?: "Error al descargar", Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    }
                                                ) {
                                                    if (descargando) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                                    else Icon(Icons.Default.Download, null, Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Descargar Offline", maxLines = 1)
                                                }
                                            }
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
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
