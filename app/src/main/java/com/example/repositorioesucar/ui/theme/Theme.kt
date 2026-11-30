package com.example.repositorioesucar.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ColorSurfaceAlt = Color(0xFFEDF1F4)

private val LightColorScheme = lightColorScheme(
    primary = VerdeInstitucional,
    onPrimary = Blanco,
    primaryContainer = VerdeSuave,
    onPrimaryContainer = VerdeOscuro,
    secondary = DoradoCarabinero,
    onSecondary = TextoOscuro,
    secondaryContainer = DoradoSuave,
    onSecondaryContainer = TextoOscuro,
    tertiary = VerdeClaro,
    background = FondoGris,
    onBackground = TextoOscuro,
    surface = Blanco,
    onSurface = TextoOscuro,
    surfaceVariant = ColorSurfaceAlt,
    onSurfaceVariant = TextoSecundario,
    outline = BordeSuave
)

@Composable
fun RepositorioESUCARTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        content = content
    )
}
