package com.ejemplos.bars.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Tonos del modo claro, compartidos por formularios, tarjetas y navegación. */
private val EsquemaClaro = lightColorScheme(
    primary = AzulSantiago,
    onPrimary = Blanco,
    primaryContainer = AzulSuave,
    onPrimaryContainer = AzulOscuro,
    secondary = Turquesa,
    tertiary = Naranja,
    background = FondoClaro,
    surface = Blanco,
    onSurface = AzulOscuro,
)

/** Tonos del modo oscuro para conservar contraste si el teléfono usa ese tema. */
private val EsquemaOscuro = darkColorScheme(
    primary = Color(0xFFAAC7FF),
    onPrimary = AzulOscuro,
    primaryContainer = Color(0xFF244A83),
    onPrimaryContainer = Color(0xFFDDEAFF),
    secondary = Color(0xFF7BD3C7),
    tertiary = Color(0xFFFFC56C),
    background = FondoOscuro,
    surface = Color(0xFF1B2638),
    onSurface = Color(0xFFE6ECF7),
)

/** Tema principal. Todos los colores de la interfaz salen de la paleta común. */
@Composable
fun BarsTheme(
    modoOscuro: Boolean = isSystemInDarkTheme(),
    contenido: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (modoOscuro) EsquemaOscuro else EsquemaClaro,
        content = contenido,
    )
}
