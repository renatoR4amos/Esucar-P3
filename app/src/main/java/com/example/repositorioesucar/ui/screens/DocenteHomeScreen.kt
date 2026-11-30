package com.example.repositorioesucar.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import com.example.repositorioesucar.data.local.SessionManager
import com.example.repositorioesucar.data.remote.*
import com.example.repositorioesucar.model.AsignaturaMock
import com.example.repositorioesucar.model.EstadoAcademico
import com.example.repositorioesucar.ui.components.*
import com.example.repositorioesucar.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocenteHomeScreen(
    onNavigateToCurso: (Int) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val sesion = remember { SessionManager(context).obtenerSesion() }
    var currentTab by remember { mutableStateOf(0) } // 0: Cátedras, 1: Consultas, 2: Alumnos, 3: Perfil
    var semestreFiltro by remember { mutableStateOf(1) }

    val tituloBarra = listOf("ESUCAR · Portal Docente", "ESUCAR · Bandeja Consultas", "ESUCAR · Nómina Alumnos", "ESUCAR · Perfil Docente")[currentTab]

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tituloBarra, fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(VerdeOscuro, titleContentColor = Color.White, actionIconContentColor = Color.White),
                actions = { IconButton(onClick = onLogout) { Icon(Icons.AutoMirrored.Filled.Logout, "Cerrar sesión") } }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(currentTab == 0, { currentTab = 0 }, { Icon(Icons.AutoMirrored.Filled.MenuBook, "Cátedras") }, label = { Text("Cátedras") })
                NavigationBarItem(currentTab == 1, { currentTab = 1 }, { Icon(Icons.Default.Mail, "Consultas") }, label = { Text("Consultas") })
                NavigationBarItem(currentTab == 2, { currentTab = 2 }, { Icon(Icons.Default.GroupAdd, "Alumnos") }, label = { Text("Alumnos") })
                NavigationBarItem(currentTab == 3, { currentTab = 3 }, { Icon(Icons.Default.Person, "Perfil") }, label = { Text("Perfil") })
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)) {
            when (currentTab) {
                0 -> {
                    val asignaturas = remember(semestreFiltro) { AsignaturaMock.listaAsignaturas.filter { it.semestre == semestreFiltro } }
                    Column(Modifier.fillMaxSize()) {
                        Surface(color = VerdeInstitucional, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Text(sesion?.nombre ?: "Docente ESUCAR", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Selecciona una asignatura para cargar material por unidad", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD5E6DD))
                            }
                        }
                        PrimaryTabRow(selectedTabIndex = semestreFiltro - 1, containerColor = MaterialTheme.colorScheme.surface) {
                            for (s in 1..4) Tab(semestreFiltro == s, { semestreFiltro = s }, text = { Text("Sem $s") })
                        }
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(asignaturas, key = { it.id }) { asig ->
                                val colorBanner = colorPorArea(asig.area)
                                Card(
                                    modifier = Modifier.fillMaxWidth().clickable { onNavigateToCurso(asig.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                ) {
                                    Column {
                                        Box(Modifier.fillMaxWidth().background(colorBanner).padding(horizontal = 14.dp, vertical = 8.dp)) {
                                            Text("${asig.codigo}  ·  ${asig.area}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                                        }
                                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(asig.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                Text("Semestre ${asig.semestre}  ·  ${asig.unidades.size} unidades", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            FilledTonalButton(onClick = { onNavigateToCurso(asig.id) }, shape = RoundedCornerShape(8.dp)) {
                                                Icon(Icons.Default.UploadFile, null, Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Gestionar", maxLines = 1, softWrap = false)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> DocenteConsultasContent()
                2 -> DocenteAlumnosContent()
                3 -> {
                    var photoUri by remember { mutableStateOf<Uri?>(null) }
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ImagenInteligente(photoUri, onImageSelected = { photoUri = it })
                        Spacer(Modifier.height(16.dp))
                        Text(sesion?.nombre ?: "Docente ESUCAR", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(sesion?.correo ?: "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        EstadoBadge("CUERPO DOCENTE ESUCAR", VerdeSuave, VerdeOscuro)
                        Spacer(Modifier.height(28.dp))
                        Button(
                            onClick = onLogout,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Cerrar Sesión")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DocenteAlumnosContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var usuarios by remember { mutableStateOf<List<UsuarioRemoto>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var mostrarMatricula by remember { mutableStateOf(false) }
    var alumnoSeleccionado by remember { mutableStateOf<UsuarioRemoto?>(null) }

    fun recargar() {
        scope.launch {
            cargando = true
            SupabaseClient.listarUsuarios().onSuccess { usuarios = it }
            cargando = false
        }
    }

    LaunchedEffect(Unit) { recargar() }

    if (mostrarMatricula) {
        DialogoMatricularAlumno(onDismiss = { mostrarMatricula = false }) {
            mostrarMatricula = false
            Toast.makeText(context, "Estudiante matriculado", Toast.LENGTH_SHORT).show()
            recargar()
        }
    }

    alumnoSeleccionado?.let { alumno ->
        DialogoSeguimientoAlumno(alumno, onDismiss = { alumnoSeleccionado = null }) {
            Toast.makeText(context, "Situación académica actualizada", Toast.LENGTH_SHORT).show()
            alumnoSeleccionado = null
            recargar()
        }
    }

    val alumnos = remember(usuarios) { usuarios.filter { !it.rol.equals("DOCENTE", true) } }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Estudiantes (${alumnos.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Toca un estudiante para ver avance o cerrar ramos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(12.dp))
            Button(
                onClick = { mostrarMatricula = true },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Default.PersonAdd, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Matricular", maxLines = 1, softWrap = false)
            }
        }
        Spacer(Modifier.height(12.dp))

        when {
            cargando && alumnos.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            alumnos.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) { Text("No hay estudiantes matriculados.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(alumnos, key = { it.correo }) { u ->
                    val estado = remember(u.ramosPendientes) { EstadoAcademico.parse(u.ramosPendientes) }
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { alumnoSeleccionado = u },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(u.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(u.correo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val info = buildList {
                                    add("Semestre ${u.semestreActual}")
                                    if (estado.pendientesAnteriores.isNotEmpty()) add("${estado.pendientesAnteriores.size} pendiente")
                                    if (estado.reprobadosBloqueados.isNotEmpty()) add("${estado.reprobadosBloqueados.size} reprobado")
                                    if (estado.aprobadosBloqueados.isNotEmpty()) add("${estado.aprobadosBloqueados.size} aprobado")
                                }.joinToString(" · ")
                                Text(info, style = MaterialTheme.typography.labelSmall, color = VerdeInstitucional)
                            }
                            Spacer(Modifier.width(8.dp))
                            EstadoBadge("SEM ${u.semestreActual}", VerdeSuave, VerdeOscuro)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogoSeguimientoAlumno(alumno: UsuarioRemoto, onDismiss: () -> Unit, onActualizado: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var semestre by remember(alumno.correo) { mutableStateOf(alumno.semestreActual) }
    var estado by remember(alumno.correo) { mutableStateOf(EstadoAcademico.parse(alumno.ramosPendientes)) }
    var completadosKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var remotosMat by remember { mutableStateOf<List<MaterialRemoto>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var procesando by remember { mutableStateOf(false) }

    LaunchedEffect(alumno.correo) {
        cargando = true
        SupabaseClient.obtenerMateriales().onSuccess { remotosMat = it }
        SupabaseClient.obtenerProgreso(alumno.correo).onSuccess { lista -> completadosKeys = lista.map { it.materialId }.toSet() }
        cargando = false
    }

    val cursosActivos = remember(semestre, estado) { AsignaturaMock.asignaturasEnCurso(semestre, estado.pendientesAnteriores) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(alumno.nombre, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(alumno.correo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            if (cargando) {
                Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() }
            } else {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Semestre asignado:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (s in 1..4) {
                            FilterChip(semestre == s, onClick = {
                                semestre = s
                                estado = estado.copy(pendientesAnteriores = estado.pendientesAnteriores.filter { id ->
                                    (AsignaturaMock.listaAsignaturas.find { it.id == id }?.semestre ?: 99) < s
                                }.toSet())
                            }, label = { Text("S$s") })
                        }
                    }
                    HorizontalDivider()
                    Text("Ramos en curso (${cursosActivos.size}):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)

                    cursosActivos.forEach { asig ->
                        val todosKeys = asig.unidades.flatMap { it.materiales }.map { it.materialKey } +
                            remotosMat.filter { it.asignaturaId == asig.id }.map { "rem_${it.id}" }
                        val esRep = estado.estaReprobado(asig.id)
                        val esApr = estado.estaAprobadoDocente(asig.id)
                        val pct = when {
                            esRep -> 0
                            esApr -> 100
                            todosKeys.isNotEmpty() -> (todosKeys.count { it in completadosKeys } * 100) / todosKeys.size
                            else -> 0
                        }

                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(Modifier.padding(10.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${asig.codigo} · ${asig.nombre}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        when { esRep -> "REPROBADO"; esApr -> "APROBADO"; else -> "$pct%" },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when { esRep -> MaterialTheme.colorScheme.error; esApr -> VerdeOscuro; else -> AlertaPendiente }
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        enabled = !procesando && !esApr,
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            scope.launch {
                                                procesando = true
                                                todosKeys.forEach { SupabaseClient.guardarProgreso(alumno.correo, it, asig.id) }
                                                completadosKeys = completadosKeys + todosKeys
                                                estado = estado.copy(
                                                    reprobadosBloqueados = estado.reprobadosBloqueados - asig.id,
                                                    aprobadosBloqueados = estado.aprobadosBloqueados + asig.id
                                                )
                                                procesando = false
                                            }
                                        }
                                    ) { Text("Aprobar", style = MaterialTheme.typography.labelSmall, maxLines = 1) }

                                    OutlinedButton(
                                        enabled = !procesando && !esRep,
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            scope.launch {
                                                procesando = true
                                                SupabaseClient.limpiarProgresoCurso(alumno.correo, asig.id)
                                                completadosKeys = completadosKeys - todosKeys.toSet()
                                                estado = estado.copy(
                                                    aprobadosBloqueados = estado.aprobadosBloqueados - asig.id,
                                                    reprobadosBloqueados = estado.reprobadosBloqueados + asig.id
                                                )
                                                procesando = false
                                            }
                                        }
                                    ) { Text("Reprobar", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, maxLines = 1) }

                                    if (esRep || esApr) {
                                        TextButton(
                                            enabled = !procesando,
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                            onClick = {
                                                estado = estado.copy(
                                                    aprobadosBloqueados = estado.aprobadosBloqueados - asig.id,
                                                    reprobadosBloqueados = estado.reprobadosBloqueados - asig.id
                                                )
                                            }
                                        ) { Text("Reabrir", style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = !procesando, onClick = {
                scope.launch {
                    procesando = true
                    val res = SupabaseClient.actualizarAcademicoUsuario(alumno.correo, semestre, estado.serializar())
                    procesando = false
                    res.onSuccess { onActualizado() }
                        .onFailure { Toast.makeText(context, it.message ?: "Error al guardar", Toast.LENGTH_SHORT).show() }
                }
            }) { Text(if (procesando) "Guardando..." else "Guardar Cambios") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}

@Composable
private fun DialogoMatricularAlumno(onDismiss: () -> Unit, onCreado: () -> Unit) {
    val scope = rememberCoroutineScope()
    var nombre by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var semestre by remember { mutableStateOf(1) }
    var pendienteSeleccionado by remember { mutableStateOf("Ninguno") }
    var error by remember { mutableStateOf<String?>(null) }
    var guardando by remember { mutableStateOf(false) }

    val ramosAnteriores = remember(semestre) { AsignaturaMock.listaAsignaturas.filter { it.semestre < semestre } }
    val opcionesPend = remember(ramosAnteriores) { listOf("Ninguno") + ramosAnteriores.map { "S${it.semestre} · ${it.nombre}" } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Matricular Estudiante", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(nombre, { nombre = it; error = null }, label = { Text("Nombre completo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    correo, { correo = it; error = null }, label = { Text("Correo institucional") }, placeholder = { Text("alumno@esucar.cl") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, capitalization = KeyboardCapitalization.None), modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    clave, { clave = it; error = null }, label = { Text("Contraseña inicial") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, capitalization = KeyboardCapitalization.None), modifier = Modifier.fillMaxWidth()
                )
                Text("Semestre asignado:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (s in 1..4) {
                        FilterChip(semestre == s, onClick = { semestre = s; pendienteSeleccionado = "Ninguno" }, label = { Text("S$s") })
                    }
                }
                if (ramosAnteriores.isNotEmpty()) {
                    SelectorDesplegable("Ramo pendiente anterior (opcional)", pendienteSeleccionado, opcionesPend, onSeleccionar = { pendienteSeleccionado = it })
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(enabled = !guardando, onClick = {
                when {
                    nombre.trim().length < 3 -> error = "Ingresa un nombre válido"
                    !correo.contains("@") -> error = "Correo inválido"
                    clave.trim().length < 6 -> error = "Clave mínima de 6 caracteres"
                    else -> scope.launch {
                        guardando = true
                        val pendId = ramosAnteriores.find { "S${it.semestre} · ${it.nombre}" == pendienteSeleccionado }?.id?.toString() ?: ""
                        val res = SupabaseClient.registrarUsuario(nombre, correo, clave, "ESTUDIANTE", semestre, pendId)
                        guardando = false
                        res.onSuccess { onCreado() }.onFailure { error = it.message ?: "Error al matricular" }
                    }
                }
            }) { Text(if (guardando) "Guardando..." else "Matricular") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
