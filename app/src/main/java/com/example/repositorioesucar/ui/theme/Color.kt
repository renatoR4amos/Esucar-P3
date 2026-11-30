package com.example.repositorioesucar.ui.theme

import androidx.compose.ui.graphics.Color

val VerdeInstitucional = Color(0xFF005A36)
val VerdeOscuro = Color(0xFF003B23)
val VerdeClaro = Color(0xFF2D6A4F)
val VerdeSuave = Color(0xFFE6F2EC)
val DoradoCarabinero = Color(0xFFC9A227)
val DoradoSuave = Color(0xFFFFF8E1)
val FondoGris = Color(0xFFF3F5F7)
val BordeSuave = Color(0xFFDDE3E8)
val TextoOscuro = Color(0xFF16201B)
val TextoSecundario = Color(0xFF5A6861)
val Blanco = Color(0xFFFFFFFF)
val AlertaPendiente = Color(0xFFB45309)
val FondoPendiente = Color(0xFFFEF3C7)

fun colorPorArea(area: String): Color = when (area) {
    "Administración" -> Color(0xFF005A36)
    "Jurídica" -> Color(0xFF1B4965)
    "Doctrinaria" -> Color(0xFF5C4738)
    "Operativa" -> Color(0xFF2D6A4F)
    "Investigación" -> Color(0xFF3A506B)
    "Tecnológica" -> Color(0xFF264653)
    "Técnica" -> Color(0xFF6C584C)
    else -> VerdeInstitucional
}
