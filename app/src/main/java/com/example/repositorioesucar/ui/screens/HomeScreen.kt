package com.example.repositorioesucar.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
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
import com.example.repositorioesucar.ui.components.*
import com.example.repositorioesucar.ui.theme.*
import com.example.repositorioesucar.viewmodel.ProgresoCurso
import com.example.repositorioesucar.viewmodel.ProgresoViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToMateriales: (Int) -> Unit,
    onNavigateToProfile: () -> Unit,
    progresoViewModel: ProgresoViewModel = viewModel()
) {
    val context = LocalContext.current
    val sesion = remember { SessionManager(context).obtenerSesion() }
    val progresoState by progresoViewModel.uiState.collectAsState()
    var currentTab by remember { mutableStateOf(0) } // 0: Cursos, 1: Progreso, 2: Consultas, 3: Offline
    var filtroCursos by remember { mutableStateOf(0) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        progresoViewModel.sincronizar()
    }

    val tituloBarra = listOf("ESUCAR · Mis Cursos", "ESUCAR · Progreso", "ESUCAR · Consultas", "ESUCAR · Modo Offline")[currentTab]

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tituloBarra, fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(VerdeOscuro, titleContentColor = Color.White, actionIconContentColor = Color.White),
                actions = {
                    IconButton(onClick = { progresoViewModel.sincronizar() }) { Icon(Icons.Default.Refresh, "Actualizar") }
                    IconButton(onClick = onNavigateToProfile) { Icon(Icons.Default.Person, "Perfil") }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(currentTab == 0, { currentTab = 0 }, { Icon(Icons.AutoMirrored.Filled.MenuBook, "Cursos") }, label = { Text("Cursos") })
                NavigationBarItem(currentTab == 1, { currentTab = 1 }, { Icon(Icons.Default.BarChart, "Progreso") }, label = { Text("Progreso") })
                NavigationBarItem(currentTab == 2, { currentTab = 2 }, { Icon(Icons.Default.Email, "Consultas") }, label = { Text("Consultas") })
                NavigationBarItem(currentTab == 3, { currentTab = 3 }, { Icon(Icons.Default.DownloadDone, "Offline") }, label = { Text("Offline") })
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background).animateContentSize()) {
            when (currentTab) {
                0 -> Column(modifier = Modifier.fillMaxSize()) {
                    Surface(color = VerdeInstitucional, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sesion?.nombre ?: "Estudiante ESUCAR", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Semestre ${progresoState.semestreActual} en curso  |  Avance global ${progresoState.porcentajeGeneral}%", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD5E6DD))
                            }
                            Spacer(Modifier.width(8.dp))
                            EstadoBadge("SEM ${progresoState.semestreActual}", DoradoCarabinero, TextoOscuro)
                        }
                    }

                    PrimaryTabRow(selectedTabIndex = filtroCursos, containerColor = MaterialTheme.colorScheme.surface) {
                        Tab(filtroCursos == 0, { filtroCursos = 0 }, text = { Text("En curso (${progresoState.cursosEnCurso.size})") })
                        Tab(filtroCursos == 1, { filtroCursos = 1 }, text = { Text("Aprobados (${progresoState.cursosAprobados.size})") })
                    }

                    when {
                        progresoState.cargando && progresoState.cursosEnCurso.isEmpty() ->
                            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }

                        filtroCursos == 0 -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(progresoState.cursosEnCurso, key = { it.asignatura.id }) { item ->
                                TarjetaCursoAva(item) { onNavigateToMateriales(item.asignatura.id) }
                            }
                        }

                        progresoState.cursosAprobados.isEmpty() ->
                            Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
                                Text("Aún no registras asignaturas de semestres anteriores.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                        else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(progresoState.cursosAprobados, key = { it.id }) { asig ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().clickable { onNavigateToMateriales(asig.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("${asig.codigo}  |  Semestre ${asig.semestre}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(asig.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        EstadoBadge("Aprobado 100%", VerdeSuave, VerdeOscuro)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> ProgresoContent(uiState = progresoState)
                2 -> ConsultaContent(asignaturasActivas = progresoState.cursosEnCurso.map { it.asignatura.nombre })
                3 -> OfflineContent()
            }
        }
    }
}

@Composable
private fun TarjetaCursoAva(item: ProgresoCurso, onClick: () -> Unit) {
    val asig = item.asignatura
    val colorBanner = colorPorArea(asig.area)

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().background(colorBanner).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${asig.codigo}  ·  ${asig.area}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                when {
                    item.bloqueadoReprobado -> EstadoBadge("REPROBADO", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error)
                    item.bloqueadoAprobado -> EstadoBadge("APROBADO", VerdeSuave, VerdeOscuro)
                    item.esPendienteAnterior -> EstadoBadge("Pendiente Sem. ${asig.semestre}", FondoPendiente, AlertaPendiente)
                    else -> Text("Semestre ${asig.semestre}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                }
            }
            Column(Modifier.padding(14.dp)) {
                Text(asig.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(AsignaturaMock.docenteDeArea(asig.area), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                ProgressBarEstudio(
                    completados = item.completados,
                    total = item.total,
                    titulo = "Progreso del curso",
                    colorBarra = if (item.bloqueadoReprobado) MaterialTheme.colorScheme.error else colorBanner
                )
            }
        }
    }
}

@Composable
private fun OfflineContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val descargas by remember { AppDatabase.getDatabase(context).descargaDao().observarTodas() }.collectAsState(emptyList())
    var hayRed by remember { mutableStateOf(SessionManager.hayInternet(context)) }
    var archivoAbierto by remember { mutableStateOf<DescargaEntity?>(null) }

    archivoAbierto?.let { OfflineViewerDialog(it.titulo, it.rutaLocal) { archivoAbierto = null } }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (hayRed) VerdeSuave else FondoPendiente,
            modifier = Modifier.fillMaxWidth().clickable { hayRed = SessionManager.hayInternet(context) }
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (hayRed) Icons.Default.Wifi else Icons.Default.WifiOff, null, tint = if (hayRed) VerdeOscuro else AlertaPendiente)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (hayRed) "Conexión activa" else "Modo sin conexión activo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (hayRed) VerdeOscuro else AlertaPendiente)
                    Text("Los materiales descargados se abren localmente sin internet.", style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
                }
                IconButton(onClick = { hayRed = SessionManager.hayInternet(context) }) { Icon(Icons.Default.Refresh, "Comprobar conexión") }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("Biblioteca Descargada (${descargas.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))

        if (descargas.isEmpty()) {
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                Text("Aún no tienes materiales descargados.\nEntra a cualquier curso y presiona Descargar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(descargas, key = { it.materialId }) { item ->
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                EstadoBadge("${item.tipo} · U${item.unidadNumero}", VerdeSuave, VerdeOscuro)
                                Text(item.fechaDescarga, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(item.titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(item.asignaturaNombre, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = {
                                    scope.launch {
                                        OfflineFileManager.eliminarDescarga(context, item)
                                        Toast.makeText(context, "Archivo eliminado", Toast.LENGTH_SHORT).show()
                                    }
                                }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
                                Spacer(Modifier.width(8.dp))
                                Button(onClick = { archivoAbierto = item }, shape = RoundedCornerShape(8.dp)) {
                                    Icon(Icons.Default.Description, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Abrir Offline", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
