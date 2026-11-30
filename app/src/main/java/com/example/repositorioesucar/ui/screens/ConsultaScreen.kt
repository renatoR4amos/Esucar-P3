package com.example.repositorioesucar.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.repositorioesucar.ui.components.*
import com.example.repositorioesucar.ui.theme.*
import com.example.repositorioesucar.viewmodel.ConsultaViewModel

@Composable
fun ConsultaContent(
    asignaturasActivas: List<String>,
    modifier: Modifier = Modifier,
    viewModel: ConsultaViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val misConsultas by viewModel.misConsultas.collectAsState()

    LaunchedEffect(Unit) { viewModel.sincronizarConsultasAlumno() }
    LaunchedEffect(asignaturasActivas) {
        if (uiState.asignaturaSeleccionada.isBlank() && asignaturasActivas.isNotEmpty()) {
            viewModel.onAsignaturaChange(asignaturasActivas.first())
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Nueva Consulta al Docente", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    SelectorDesplegable("Destinatario (Docente o General)", uiState.docenteDestinatario, uiState.docentesDisponibles, viewModel::onDocenteChange)
                    SelectorDesplegable("Asignatura", uiState.asignaturaSeleccionada, asignaturasActivas, viewModel::onAsignaturaChange)

                    OutlinedTextField(
                        value = uiState.asunto,
                        onValueChange = viewModel::onAsuntoChange,
                        label = { Text("Asunto o unidad temática") },
                        isError = uiState.asuntoError != null,
                        supportingText = { uiState.asuntoError?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
                        trailingIcon = { if (uiState.asuntoError != null) Icon(Icons.Default.Error, null, tint = MaterialTheme.colorScheme.error) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = uiState.mensaje,
                        onValueChange = viewModel::onMensajeChange,
                        label = { Text("Detalle de la consulta") },
                        isError = uiState.mensajeError != null,
                        supportingText = { uiState.mensajeError?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    AnimatedVisibility(visible = uiState.errorRed != null) {
                        Text(uiState.errorRed.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        enabled = !uiState.enviando,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            viewModel.enviarConsulta { asunto ->
                                NotificationHelper.mostrarNotificacion(context, "Consulta enviada", "Tu mensaje sobre \"$asunto\" fue enviado.")
                                Toast.makeText(context, "Consulta enviada", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        if (uiState.enviando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else {
                            Icon(Icons.AutoMirrored.Filled.Send, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Enviar Consulta")
                        }
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Historial de Consultas (${misConsultas.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = { viewModel.sincronizarConsultasAlumno() }) { Text("Actualizar") }
            }
        }

        if (misConsultas.isEmpty()) {
            item { Text("No has enviado consultas todavía.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(misConsultas, key = { it.id }) { consulta ->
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
                        Text(consulta.asignaturaNombre, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        Text(consulta.asunto, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(consulta.mensaje, style = MaterialTheme.typography.bodyMedium)

                        if (respondida && cuerpo.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Surface(shape = RoundedCornerShape(8.dp), color = VerdeSuave, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(10.dp)) {
                                    Text("Respuesta de $autor", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = VerdeOscuro)
                                    Text(cuerpo, style = MaterialTheme.typography.bodySmall, color = VerdeOscuro)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
