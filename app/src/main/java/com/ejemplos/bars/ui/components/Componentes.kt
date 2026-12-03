package com.ejemplos.bars.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ejemplos.bars.database.Punto
import com.ejemplos.bars.database.Usuario

/** Cabecera reutilizable; el botón de regreso aparece en pantallas secundarias. */
@Composable
fun Encabezado(titulo: String, subtitulo: String = "", alVolver: (() -> Unit)? = null) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
        if (alVolver != null) TextButton(onClick = alVolver) { Text("‹  Volver") }
        Text(titulo, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        if (subtitulo.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(subtitulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Tarjeta con espaciado y color comunes que se puede reutilizar en cualquier pantalla. */
@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    alTocar: (() -> Unit)? = null,
    contenido: @Composable () -> Unit,
) {
    val foreground = if (color.luminance() > 0.48f) MaterialTheme.colorScheme.onSurface else Color.White
    val colores = CardDefaults.cardColors(containerColor = color, contentColor = foreground)
    if (alTocar == null) {
        Card(modifier = modifier.fillMaxWidth(), colors = colores) {
            ContenidoTarjeta(contenido)
        }
    } else {
        Card(modifier = modifier.fillMaxWidth(), onClick = alTocar, colors = colores) {
            ContenidoTarjeta(contenido)
        }
    }
}

@Composable
private fun ContenidoTarjeta(contenido: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { contenido() }
}

/** Muestra un mensaje de validación o resultado con énfasis visual. */
@Composable
fun MensajeEstado(texto: String, error: Boolean = false) {
    if (texto.isNotBlank()) {
        Text(
            text = texto,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** Avatar sencillo con cuatro variantes; el índice se guarda en el perfil SQLite. */
@Composable
fun AvatarJugador(indice: Int, modifier: Modifier = Modifier) {
    val caritas = listOf("👩🏻", "👨🏽", "👩🏽", "🧑🏻")
    val fondos = listOf(Color(0xFFE3F2FD), Color(0xFFFFE0B2), Color(0xFFF3E5F5), Color(0xFFE8F5E9))
    Box(
        modifier = modifier.size(52.dp).background(fondos[indice.mod(caritas.size)], CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(caritas[indice.mod(caritas.size)], style = MaterialTheme.typography.headlineSmall)
    }
}

/** Fila compacta para mostrar nombre, subtítulo y avatar de un jugador. */
@Composable
fun FilaJugador(usuario: Usuario, alTocar: () -> Unit) {
    Tarjeta(alTocar = alTocar) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            AvatarJugador(usuario.avatar)
            Column(Modifier.weight(1f)) {
                Text(usuario.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${usuario.correo} · perfil local", style = MaterialTheme.typography.bodySmall)
            }
            Text("›", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/** Tarjeta de punto que comparte el diseño entre mapa, colección y panel staff. */
@Composable
fun FilaPunto(punto: Punto, detalle: String = punto.barrio, alTocar: (() -> Unit)? = null) {
    Tarjeta(alTocar = alTocar) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (punto.turistico) "📍" else "🧠", style = MaterialTheme.typography.headlineMedium)
            Column(Modifier.weight(1f)) {
                Text(punto.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}


