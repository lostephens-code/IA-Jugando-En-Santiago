package com.ejemplos.bars.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.ejemplos.bars.database.Contenido
import com.ejemplos.bars.database.Punto
import com.ejemplos.bars.database.Usuario
import com.ejemplos.bars.ui.components.AppViewModel
import com.ejemplos.bars.ui.components.Encabezado
import com.ejemplos.bars.ui.components.FilaJugador
import com.ejemplos.bars.ui.components.FilaPunto
import com.ejemplos.bars.ui.components.MensajeEstado
import com.ejemplos.bars.ui.components.QrCodeView
import com.ejemplos.bars.ui.components.Rol
import com.ejemplos.bars.ui.components.Tarjeta
import com.ejemplos.bars.ui.theme.BarsTheme

/** Panel de rol administrador: da de alta puntos QR y asocia un recurso de video. */
@Composable
fun AdministracionScreen(
    jugadores: List<Usuario>,
    puntos: List<Punto>,
    contenidos: List<Contenido>,
    mensaje: String,
    alCrearPunto: (String, String, String, String, String, String, Boolean, String, String) -> Unit,
    alCerrarSesion: () -> Unit,
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var barrio by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf("Hito histórico") }
    var latitud by rememberSaveable { mutableStateOf("-33.4372") }
    var longitud by rememberSaveable { mutableStateOf("-70.6506") }
    var video by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf("") }
    var turistico by rememberSaveable { mutableStateOf(true) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Encabezado("Administración", "Puntos QR · jugadores · cápsulas")
        Tarjeta(Modifier.fillMaxWidth().then(Modifier), color = MaterialTheme.colorScheme.primaryContainer) {
            Text("Panel local", fontWeight = FontWeight.Bold)
            Text("${jugadores.size} jugadores · ${puntos.size} puntos · ${contenidos.size} cápsulas")
        }
        Encabezado("Crear punto georreferenciado")
        Campo("Nombre del punto", nombre, { nombre = it })
        Campo("Barrio", barrio, { barrio = it })
        Campo("Descripción cultural", descripcion, { descripcion = it })
        Campo("Categoría", categoria, { categoria = it })
        Campo("Latitud", latitud, { latitud = it })
        Campo("Longitud", longitud, { longitud = it })
        Campo("Título del video asociado", video, { video = it })
        Campo("Enlace de video (opcional)", url, { url = it })
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = turistico, onCheckedChange = { turistico = it })
            Text("Lugar turístico (habilita selfie de +100 puntos)")
        }
        Button(
            onClick = { alCrearPunto(nombre, barrio, descripcion, categoria, latitud, longitud, turistico, video, url) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        ) { Text("Crear punto y generar QR") }
        MensajeEstado(mensaje, error = mensaje.contains("obligatorios", true) || mensaje.contains("Ingresa", true) || mensaje.contains("No se pudo", true))
        Encabezado("Códigos QR generados", "Los códigos quedan vinculados a su punto.")
        puntos.forEach { punto ->
            Tarjeta {
                Text(punto.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${punto.barrio} · ${punto.categoria}")
                Text("Código para imprimir: ${punto.codigoQr}", style = MaterialTheme.typography.bodySmall)
                QrCodeView(punto.codigoQr, Modifier.fillMaxWidth(.55f).align(Alignment.CenterHorizontally))
                Text("Contenido: ${punto.videoTitulo}", style = MaterialTheme.typography.bodySmall)
            }
        }
        TextButton(onClick = alCerrarSesion, modifier = Modifier.fillMaxWidth()) { Text("Cerrar sesión de administrador") }
        Spacer(Modifier.height(24.dp))
    }
}

/** Panel de Generador de Contenido: asigna dos temas y registra cápsulas por punto. */
@Composable
fun GestionContenidoScreen(
    jugadores: List<Usuario>,
    puntos: List<Punto>,
    contenidos: List<Contenido>,
    mensaje: String,
    alAsignarTemas: (Long, String, String) -> Unit,
    alCrearContenido: (Long, Punto, String, String, String, String, Boolean) -> Unit,
    alCerrarSesion: () -> Unit,
    temasDisponibles: List<String> = AppViewModel.temas,
) {
    var jugadorIndex by rememberSaveable { mutableIntStateOf(0) }
    var temaUnoIndex by rememberSaveable { mutableIntStateOf(0) }
    var temaDosIndex by rememberSaveable { mutableIntStateOf(1) }
    var puntoIndex by rememberSaveable { mutableIntStateOf(0) }
    var temaCapsulaIndex by rememberSaveable { mutableIntStateOf(0) }
    var titulo by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf("") }
    var autorizaPublicacion by rememberSaveable { mutableStateOf(false) }
    val temas = temasDisponibles
    val estudiante = jugadores.getOrNull(jugadorIndex.coerceIn(0, (jugadores.size - 1).coerceAtLeast(0)))
    val temasDelEstudiante = listOfNotNull(estudiante?.temaUno, estudiante?.temaDos).filter { it.isNotBlank() }
    val temasParaCapsula = temasDelEstudiante.ifEmpty { temas }
    val temaCapsula = temasParaCapsula.getOrNull(temaCapsulaIndex).orEmpty()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Encabezado("Gestión de contenido", "Cápsulas breves de Inteligencia Artificial")
        Tarjeta(color = MaterialTheme.colorScheme.primaryContainer) {
            Text("Guía de producción", fontWeight = FontWeight.Bold)
            Text("Cada estudiante recibe dos temas distintos. Los Shorts deben incluir el logo Triskeledu y una introducción estándar.")
        }
        Encabezado("Asignar temas obligatorios")
        if (jugadores.isEmpty()) {
            Tarjeta { Text("Primero debe existir un jugador en el backend.") }
        } else if (temas.size < 2) {
            Tarjeta { Text("El backend debe publicar al menos dos temas para asignarlos.") }
        } else {
            Selector("Jugador", jugadores[jugadorIndex.coerceIn(jugadores.indices)].nombre, jugadores.map { it.nombre }) { jugadorIndex = it }
            Selector("Tema 1", temas[temaUnoIndex], temas) { temaUnoIndex = it }
            Selector("Tema 2", temas[temaDosIndex], temas) { temaDosIndex = it }
            Text("Los temas de IA deben ser distintos para cada perfil.", modifier = Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = { alAsignarTemas(jugadores[jugadorIndex.coerceIn(jugadores.indices)].id, temas[temaUnoIndex], temas[temaDosIndex]) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                enabled = jugadores.size > 0,
            ) { Text("Guardar temas") }
        }
        Encabezado("Crear cápsula")
        if (puntos.isEmpty()) {
            Tarjeta { Text("El backend no tiene ubicaciones QR para asociar una cápsula.") }
        } else if (temasParaCapsula.isEmpty() || estudiante == null) {
            Tarjeta { Text("El backend debe tener un estudiante con temas asignados antes de crear una cápsula.") }
        } else {
            Selector("Punto asociado", puntos[puntoIndex.coerceIn(puntos.indices)].nombre, puntos.map { it.nombre }) { puntoIndex = it }
            Text("Alumno autor: ${estudiante?.nombre ?: "sin jugador seleccionado"}", modifier = Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.bodyMedium)
            Selector("Tema asignado", temaCapsula, temasParaCapsula) { temaCapsulaIndex = it }
            Campo("Título del video", titulo, { titulo = it })
            Campo("Descripción breve", descripcion, { descripcion = it })
            Campo("Enlace de referencia o video", url, { url = it })
            SelectorArchivoVideo { url = it }
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = autorizaPublicacion, onCheckedChange = { autorizaPublicacion = it })
                Text("Autorizo la publicación pública opcional de esta cápsula")
            }
            Tarjeta(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                Text("Introducción obligatoria", fontWeight = FontWeight.SemiBold)
                Text("Soy ${estudiante?.nombre ?: "el alumno"} y te enseñaré a $temaCapsula.")
                Text("La difusión pública es opcional y solo se considera con esta autorización.", style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    estudiante?.let { alumno ->
                        alCrearContenido(alumno.id, puntos[puntoIndex.coerceIn(puntos.indices)], temaCapsula, titulo, descripcion, url, autorizaPublicacion)
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(20.dp),
            ) { Text("Guardar cápsula") }
        }
        MensajeEstado(mensaje, error = mensaje.contains("distintos", true) || mensaje.contains("obligatorios", true) || mensaje.contains("Asigna", true) || mensaje.contains("No se pudo", true))
        Encabezado("Cápsulas disponibles", "${contenidos.size} elementos sincronizados desde el backend")
        contenidos.forEach { contenido ->
            Tarjeta {
                Text(contenido.titulo, fontWeight = FontWeight.SemiBold)
                Text("${contenido.tema} · ${contenido.duracion}")
                Text("${contenido.autor} · ${puntos.find { it.id == contenido.puntoId }?.nombre ?: "Sin punto"}", style = MaterialTheme.typography.bodySmall)
                if (contenido.publicacionAutorizada) Text("Publicación pública autorizada", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
            }
        }
        TextButton(onClick = alCerrarSesion, modifier = Modifier.fillMaxWidth()) { Text("Cerrar sesión de contenido") }
        Spacer(Modifier.height(24.dp))
    }
}

/** Permite asociar un video local seleccionado con el selector de archivos de Android. */
@Composable
private fun SelectorArchivoVideo(alSeleccionar: (String) -> Unit) {
    if (LocalInspectionMode.current) {
        OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text("Seleccionar video del dispositivo")
        }
        return
    }
    val context = LocalContext.current
    val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            alSeleccionar(uri.toString())
        }
    }
    OutlinedButton(onClick = { selector.launch(arrayOf("video/*")) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Text("Elegir video del dispositivo")
    }
}

/** Selector desplegable simple que deja el estado de cada campo visible en la pantalla. */
@Composable
private fun Selector(etiqueta: String, seleccionado: String, opciones: List<String>, alElegir: (Int) -> Unit) {
    var expandido by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { expandido = true }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)) {
            Text("$etiqueta: $seleccionado", modifier = Modifier.fillMaxWidth())
        }
        DropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
            opciones.forEachIndexed { index, opcion ->
                DropdownMenuItem(text = { Text(opcion) }, onClick = { alElegir(index); expandido = false })
            }
        }
    }
}

@Preview(showBackground = true, name = "Panel de administrador")
@Composable private fun AdminPreview() = BarsTheme { Surface {
            AdministracionScreen(listOf(Usuario(1, "Ana", "ana@email.com", "1234")), AppViewModel.puntosDeMuestra, emptyList(), "", { _, _, _, _, _, _, _, _, _ -> }, {})
} }

@Preview(showBackground = true, name = "Gestión de contenido")
@Composable private fun GestionContenidoPreview() = BarsTheme { Surface {
    GestionContenidoScreen(listOf(Usuario(1, "Ana", "ana@email.com", "1234")), AppViewModel.puntosDeMuestra, emptyList(), "", { _, _, _ -> }, { _, _, _, _, _, _, _ -> }, {})
} }





