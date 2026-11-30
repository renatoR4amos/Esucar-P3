package com.example.repositorioesucar.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.repositorioesucar.model.AsignaturaMock
import com.example.repositorioesucar.ui.components.ProgressBarEstudio
import com.example.repositorioesucar.ui.theme.*
import com.example.repositorioesucar.viewmodel.ProgresoUiState

@Composable
fun ProgresoContent(uiState: ProgresoUiState, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Progreso General de la Carrera", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    ProgressBarEstudio(
                        completados = uiState.porcentajeGeneral,
                        total = 100,
                        titulo = "Plan de Estudios ESUCAR (${AsignaturaMock.listaAsignaturas.size} asignaturas)",
                        subtitulo = "${uiState.cursosAprobados.size} aprobadas  ·  ${uiState.cursosEnCurso.size} en curso",
                        colorBarra = VerdeInstitucional
                    )
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Semestre ${uiState.semestreActual} en Curso", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    ProgressBarEstudio(
                        completados = uiState.completadosSemestre,
                        total = uiState.totalSemestre,
                        titulo = "Avance del período actual",
                        subtitulo = "${uiState.completadosSemestre} de ${uiState.totalSemestre} materiales estudiados",
                        colorBarra = DoradoCarabinero
                    )
                }
            }
        }
        item { Text("Detalle por Asignatura Activa", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(uiState.cursosEnCurso, key = { it.asignatura.id }) { curso ->
            val etiqueta = when {
                curso.bloqueadoReprobado -> "${curso.asignatura.nombre} (Reprobado)"
                curso.bloqueadoAprobado -> "${curso.asignatura.nombre} (Aprobado)"
                curso.esPendienteAnterior -> "${curso.asignatura.nombre} (Pendiente Sem. ${curso.asignatura.semestre})"
                else -> curso.asignatura.nombre
            }
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp)) {
                    ProgressBarEstudio(
                        completados = curso.completados,
                        total = curso.total,
                        titulo = etiqueta,
                        colorBarra = if (curso.bloqueadoReprobado) MaterialTheme.colorScheme.error else colorPorArea(curso.asignatura.area)
                    )
                }
            }
        }
    }
}
