package com.example.repositorioesucar.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.repositorioesucar.data.local.SessionManager
import com.example.repositorioesucar.ui.components.EstadoBadge
import com.example.repositorioesucar.ui.components.ImagenInteligente
import com.example.repositorioesucar.ui.theme.VerdeOscuro
import com.example.repositorioesucar.ui.theme.VerdeSuave

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(onNavigateBack: () -> Unit, onLogout: () -> Unit) {
    val context = LocalContext.current
    val sesion = SessionManager(context).obtenerSesion()
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Perfil Institucional", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
                colors = TopAppBarDefaults.topAppBarColors(VerdeOscuro, titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ImagenInteligente(photoUri, onImageSelected = { photoUri = it })
            Spacer(Modifier.height(16.dp))
            Text(sesion?.nombre ?: "Usuario ESUCAR", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(sesion?.correo ?: "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            val rolTexto = if (sesion?.esDocente() == true) "DOCENTE ESUCAR" else "ESTUDIANTE · SEMESTRE ${sesion?.semestreActual ?: 1}"
            EstadoBadge(rolTexto, VerdeSuave, VerdeOscuro)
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
