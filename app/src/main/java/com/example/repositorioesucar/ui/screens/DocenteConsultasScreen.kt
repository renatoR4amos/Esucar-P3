package com.example.repositorioesucar.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.repositorioesucar.data.local.SessionManager
import com.example.repositorioesucar.data.remote.MensajeRemoto
import com.example.repositorioesucar.data.remote.SupabaseClient
import com.example.repositorioesucar.ui.components.EstadoBadge
import com.example.repositorioesucar.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun DocenteConsultasContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val nombreDocente = remember { SessionManager(context).obtenerSesion()?.nombre ?: "Docente ESUCAR" }

    var mensajes by remember { mutableStateOf<List<MensajeRemoto>>(emptyList()) }
    var filtro by remember { mutableStateOf("PARA_MI") }
    var cargando by remember { mutableStateOf(true) }
    var mensajeAResponder by remember { mutableStateOf<MensajeRemoto?>(null) }

    fun recargar() {
        scope.launch {
            cargando = true
            SupabaseClient.obtenerMensajes().onSuccess { mensajes = it }
            cargando = false
        }
    }

    LaunchedEffect(Unit) { recargar() }

    mensajeAResponder?.let { consulta ->
        val partes = consulta.respuesta.split("||", limit = 2)
        var textoRespuesta by remember(consulta.id) { mutableStateOf(if (partes.size == 2) partes[1].trim() else consulta.respuesta) }
        var enviando by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!enviando) mensajeAResponder = null },
            title = { Text("Responder Consulta", fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${consulta.nombreAlumno} · ${consulta.asignaturaNombre}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(consulta.mensaje, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(textoRespuesta, { textoRespuesta = it }, label = { Text("Respuesta de $nombreDocente") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(enabled = !enviando && textoRespuesta.trim().length >= 3, onClick = {
                    scope.launch {
                        enviando = true
                        val res = SupabaseClient.responderMensaje(consulta.id, "$nombreDocente||${textoRespuesta.trim()}")
                        enviando = false
                        res.onSuccess {
                            Toast.makeText(context, "Respuesta enviada", Toast.LENGTH_SHORT).show()
                            mensajeAResponder = null
                            recargar()
                        }.onFailure { Toast.makeText(context, it.message ?: "Error al responder", Toast.LENGTH_SHORT).show() }
                    }
                }) { Text(if (enviando) "Enviando..." else "Enviar Respuesta") }
            },
            dismissButton = { TextButton(enabled = !enviando, onClick = { mensajeAResponder = null }) { Text("Cancelar") } }
        )
    }

    val filtrados = remember(mensajes, filtro, nombreDocente) {
        when (filtro) {
            "PARA_MI" -> mensajes.filter { m ->
                val d = m.asignaturaNombre
                !d.contains("Para:", true) || d.contains("Consulta General", true) || d.contains(nombreDocente, true)
            }
            "PENDIENTE" -> mensajes.filter { it.estado.equals("PENDIENTE", true) }
            "RESPONDIDA" -> mensajes.filter { it.estado.equals("RESPONDIDA", true) }
            else -> mensajes
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { FilterChip(filtro == "PARA_MI", { filtro = "PARA_MI" }, label = { Text("Para mí / General") }) }
                item { FilterChip(filtro == "TODAS", { filtro = "TODAS" }, label = { Text("Todas (${mensajes.size})") }) }
                item { FilterChip(filtro == "PENDIENTE", { filtro = "PENDIENTE" }, label = { Text("Pendientes") }) }
                item { FilterChip(filtro == "RESPONDIDA", { filtro = "RESPONDIDA" }, label = { Text("Respondidas") }) }
            }
            IconButton(onClick = { recargar() }) { Icon(Icons.Default.Refresh, "Actualizar") }
        }
        Spacer(Modifier.height(10.dp))

        when {
            cargando && mensajes.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            filtrados.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) { Text("No hay consultas en esta categoría.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtrados, key = { it.id }) { consulta ->
                    val respondida = consulta.estado.equals("RESPONDIDA", true)
                    val partes = consulta.respuesta.split("||", limit = 2)
                    val autor = if (partes.size == 2) partes[0].trim() else "Docente ESUCAR"
                    val cuerpo = if (partes.size == 2) partes[1].trim() else consulta.respuesta

                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                EstadoBadge(if (respondida) "Respondida" else "Pendiente", if (respondida) VerdeSuave else FondoPendiente, if (respondida) VerdeOscuro else AlertaPendiente)
                                Text(consulta.fecha, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(consulta.nombreAlumno, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${consulta.asignaturaNombre}  ·  ${consulta.correoAlumno}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(6.dp))
                            Text(consulta.asunto, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(consulta.mensaje, style = MaterialTheme.typography.bodyMedium)

                            if (respondida && cuerpo.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Surface(shape = RoundedCornerShape(8.dp), color = VerdeSuave, modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(10.dp)) {
                                        Text("Respondido por $autor", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = VerdeOscuro)
                                        Text(cuerpo, style = MaterialTheme.typography.bodySmall, color = VerdeOscuro)
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(onClick = { mensajeAResponder = consulta }, shape = RoundedCornerShape(8.dp), modifier = Modifier.align(Alignment.End)) {
                                Icon(Icons.AutoMirrored.Filled.Reply, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (respondida) "Editar Respuesta" else "Responder", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
