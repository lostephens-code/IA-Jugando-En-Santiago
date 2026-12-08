package com.ejemplos.bars.ui.screens

import android.Manifest
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import com.ejemplos.bars.database.Actividad
import com.ejemplos.bars.database.Contenido
import com.ejemplos.bars.database.Punto
import com.ejemplos.bars.database.Usuario
import com.ejemplos.bars.domain.GameRules
import com.ejemplos.bars.ui.components.AvatarJugador
import com.ejemplos.bars.ui.components.Encabezado
import com.ejemplos.bars.ui.components.FilaPunto
import com.ejemplos.bars.ui.components.MensajeEstado
import com.ejemplos.bars.ui.components.ResumenJugador
import com.ejemplos.bars.ui.components.Tarjeta
import com.ejemplos.bars.ui.theme.BarsTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Pantalla 4: panel del jugador con puntos, recorridos y accesos rápidos. */
@Composable
fun DashboardScreen(
    jugador: Usuario,
    resumen: ResumenJugador,
    pendientes: Int,
    alMapa: () -> Unit,
    alEscanear: () -> Unit,
    alColeccion: () -> Unit,
    alProgreso: () -> Unit,
    alHistorial: () -> Unit,
    alNotificaciones: () -> Unit,
    clima: String = "Clima de Santiago no disponible ahora.",
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AvatarJugador(jugador.avatar, Modifier.size(56.dp))
            Column(Modifier.weight(1f)) {
                Text("¡Hola, ${jugador.nombre.substringBefore(' ')}!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Sigue explorando Santiago", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = alNotificaciones) { Text("🔔 $pendientes") }
        }
        Tarjeta(color = Color(0xFF5544D7)) {
            Text("🏆   ${resumen.puntos} puntos", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Puntaje total", color = Color.White)
        }
        Tarjeta(color = MaterialTheme.colorScheme.surfaceVariant) {
            Text("Clima de Santiago", fontWeight = FontWeight.SemiBold)
            Text(clima, style = MaterialTheme.typography.bodyMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Indicador("${resumen.qr}", "QR", Modifier.weight(1f))
            Indicador("${resumen.videos}", "Videos", Modifier.weight(1f))
            Indicador("${resumen.lugares}", "Lugares", Modifier.weight(1f))
        }
        Tarjeta(color = MaterialTheme.colorScheme.surfaceVariant) {
            Text("Tu progreso", fontWeight = FontWeight.SemiBold)
            Text("${resumen.puntos.coerceAtMost(10_000)} / 10.000 puntos · ${resumen.puntos.coerceAtMost(10_000) / 100}%")
            val progresoAnimado by animateFloatAsState(GameRules.progressFraction(resumen.puntos), animationSpec = tween(900), label = "progreso")
            androidx.compose.material3.LinearProgressIndicator(
                progress = { progresoAnimado },
                modifier = Modifier.fillMaxWidth(),
            )
            val temasAsignados = if (jugador.temaUno.isBlank() || jugador.temaDos.isBlank()) {
                "Temas por asignar"
            } else {
                "${jugador.temaUno}  ·  ${jugador.temaDos}"
            }
            Text(temasAsignados, style = MaterialTheme.typography.bodySmall)
        }
        Text("Desafío actual", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Tarjeta(color = Color(0xFFFFF0D3), alTocar = alMapa) {
            Text("📍  Visita Plaza de Armas", fontWeight = FontWeight.Bold)
            Text("Escanea el QR y gana 10 puntos. Toma una selfie turística para sumar 100 puntos extra.")
        }
        Text("Accesos rápidos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonAcceso("Mapa", "🗺️", alMapa, Modifier.weight(1f))
            BotonAcceso("Escanear QR", "▦", alEscanear, Modifier.weight(1f))
            BotonAcceso("Colección", "📚", alColeccion, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = alProgreso, modifier = Modifier.weight(1f)) { Text("Ver progreso") }
            OutlinedButton(onClick = alHistorial, modifier = Modifier.weight(1f)) { Text("Historial") }
        }
    }
}

@Composable private fun Indicador(valor: String, etiqueta: String, modifier: Modifier = Modifier) {
    Tarjeta(modifier, color = MaterialTheme.colorScheme.surfaceVariant) {
        Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(etiqueta, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
    }
}

@Composable private fun BotonAcceso(titulo: String, emoji: String, alTocar: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(onClick = alTocar, modifier = modifier.height(58.dp)) { Text("$emoji\n$titulo", textAlign = TextAlign.Center) }
}

/** Interactive OpenStreetMap, local QR locations, user location and selectable markers. */
@Composable
fun MapaScreen(
    puntos: List<Punto>,
    visitados: Set<String>,
    alSeleccionar: (Punto) -> Unit,
    alEscanear: () -> Unit,
    alVolver: (() -> Unit)? = null,
) {
    var filtro by rememberSaveable { mutableStateOf("Todos") }
    var consulta by rememberSaveable { mutableStateOf("") }
    var estadoGps by remember { mutableStateOf("Usa el botón para centrar el mapa con el GPS del teléfono.") }
    var webMap by remember { mutableStateOf<WebView?>(null) }
    var mapaListo by remember { mutableStateOf(false) }
    var ultimaUbicacion by remember { mutableStateOf<Location?>(null) }
    var activeListener by remember { mutableStateOf<LocationListener?>(null) }
    val context = LocalContext.current
    val preview = LocalInspectionMode.current
    val pointLookup by rememberUpdatedState(puntos.associateBy { it.id })
    val latestSelect by rememberUpdatedState(alSeleccionar)
    val latestLocation by rememberUpdatedState(ultimaUbicacion)
    val bridge = remember {
        MapSelectionBridge { id ->
            android.os.Handler(Looper.getMainLooper()).post {
                pointLookup[id]?.let(latestSelect)
            }
        }
    }
    val visiblePoints = puntos.filter { point ->
        (consulta.isBlank() || point.nombre.contains(consulta, true) || point.barrio.contains(consulta, true)) &&
            when (filtro) {
                "Pendientes" -> point.id !in visitados
                "Completados" -> point.id in visitados
                else -> true
            }
    }
    val pointsJson = remember(visiblePoints) {
        JSONArray().apply {
            visiblePoints.forEach { point ->
                put(JSONObject().apply {
                    put("id", point.id); put("codigoQr", point.codigoQr)
                    put("nombre", point.nombre); put("barrio", point.barrio)
                    put("latitud", point.latitud); put("longitud", point.longitud)
                })
            }
        }.toString()
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (result.values.any { it }) {
            activeListener?.let { listener ->
                (context.getSystemService(Context.LOCATION_SERVICE) as LocationManager).removeUpdates(listener)
            }
            activeListener = context.mostrarUbicacionEnMapa(
                onStatus = { estadoGps = it },
                onLocation = { ultimaUbicacion = it },
            )
        } else {
            estadoGps = "El permiso de ubicación es necesario para mostrar tu posición."
        }
    }

    val latestListener = rememberUpdatedState(activeListener)
    val latestWebMap = rememberUpdatedState(webMap)
    DisposableEffect(context) {
        onDispose {
            latestListener.value?.let { listener ->
                runCatching { (context.getSystemService(Context.LOCATION_SERVICE) as LocationManager).removeUpdates(listener) }
            }
            latestWebMap.value?.let { map -> map.stopLoading(); map.destroy() }
        }
    }

    // Keep a fix that arrives before Leaflet finishes loading; the location
    // marker can only be drawn after the local map page defines setUserLocation.
    LaunchedEffect(mapaListo, ultimaUbicacion, webMap) {
        val location = latestLocation
        val map = webMap
        if (mapaListo && location != null && map != null) {
            map.evaluateJavascript("setUserLocation(${location.latitude},${location.longitude})", null)
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Encabezado("Mapa de Santiago", "Mapa OpenStreetMap · marcadores de los códigos QR", alVolver)
        Campo("Buscar lugar o barrio", consulta, { consulta = it })
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("Todos", "Pendientes", "Completados").forEach { option ->
                FilterChip(selected = filtro == option, onClick = { filtro = option }, label = { Text(option) })
            }
        }
        if (preview) {
            Box(
                Modifier.fillMaxWidth().padding(16.dp).height(330.dp).clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Text("Vista previa del mapa OpenStreetMap y marcadores QR")
            }
        } else {
            AndroidView(
                factory = { view ->
                    WebView(view).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = true
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView, url: String) {
                                val latest = view.tag as? String ?: "[]"
                                view.evaluateJavascript("renderPoints(" + latest + ")", null)
                                mapaListo = true
                            }
                        }
                        addJavascriptInterface(bridge, "AndroidMap")
                        tag = pointsJson
                        webMap = this
                        loadUrl("file:///android_asset/map.html")
                    }
                },
                update = { view ->
                    view.tag = pointsJson
                    view.evaluateJavascript("if(window.renderPoints) renderPoints(" + pointsJson + ")", null)
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(330.dp)
                    .clip(MaterialTheme.shapes.large),
            )
        }
        Text(estadoGps, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        OutlinedButton(
            onClick = {
                val permissions = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                val granted = permissions.any {
                    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                }
                if (granted) {
                    activeListener?.let { listener ->
                        runCatching { (context.getSystemService(Context.LOCATION_SERVICE) as LocationManager).removeUpdates(listener) }
                    }
                    activeListener = context.mostrarUbicacionEnMapa(
                        onStatus = { estadoGps = it },
                        onLocation = { ultimaUbicacion = it },
                    )
                } else permissionLauncher.launch(permissions)
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            enabled = !preview,
        ) { Text("◎  Mostrar mi ubicación GPS") }
        Tarjeta(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Text("Marcadores QR", fontWeight = FontWeight.SemiBold)
            Text("Toca un marcador para abrir el punto. El mapa muestra los datos descargados del backend.")
        }
        visiblePoints.forEach { point ->
            FilaPunto(point, if (point.id in visitados) "Descubierto · " + point.barrio else "Pendiente · " + point.barrio) {
                alSeleccionar(point)
            }
        }
        Button(onClick = alEscanear, modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Text("▦  Escanear un código QR")
        }
    }
}

/** Passes marker taps from the WebView to Compose. */
private class MapSelectionBridge(private val onSelect: (String) -> Unit) {
    @JavascriptInterface fun seleccionarPunto(id: String) = onSelect(id)
}

/** Requests a location fix and centers the WebView map when it arrives. */
private fun Context.mostrarUbicacionEnMapa(
    onStatus: (String) -> Unit,
    onLocation: (Location) -> Unit,
): LocationListener? {
    val manager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val fineGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val providers = buildList {
        if (fineGranted && manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) add(LocationManager.GPS_PROVIDER)
        if ((fineGranted || coarseGranted) && manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) add(LocationManager.NETWORK_PROVIDER)
    }
    if (providers.isEmpty()) {
        onStatus("Activa la ubicación del teléfono e inténtalo de nuevo.")
        return null
    }
    try {
        // A recent network fix is commonly available indoors while GPS warms up.
        val cached = providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
        if (cached != null) onLocation(cached)
        onStatus(if (cached == null) "Buscando ubicación por GPS o red…" else "Ubicación encontrada; buscando una posición más precisa…")
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                onLocation(location)
                onStatus("Ubicación GPS actualizada.")
                runCatching { manager.removeUpdates(this) }
            }
            @Deprecated("Deprecated by Android")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) { onStatus("La ubicación fue desactivada.") }
        }
        var requested = false
        providers.forEach { provider ->
            try {
                manager.requestLocationUpdates(provider, 1_000L, 0f, listener, Looper.getMainLooper())
                requested = true
            } catch (_: IllegalArgumentException) {
                // A provider can appear enabled without being implemented by the device.
            }
        }
        if (!requested && cached == null) {
            onStatus("No hay un proveedor de ubicación disponible en el teléfono.")
            return null
        }
        return listener
    } catch (_: SecurityException) {
        onStatus("Android no concedió permiso de ubicación.")
        return null
    } catch (_: Exception) {
        onStatus("No se pudo obtener la ubicación GPS.")
        return null
    }
}
/** Pantalla 6: información cultural, QR y recompensas del punto elegido. */
@Composable
fun DetallePuntoScreen(punto: Punto, yaVisitado: Boolean, alEscanear: () -> Unit, alVerVideo: () -> Unit, alVolver: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Encabezado("Detalle del punto", "Santiago · ${punto.barrio}", alVolver)
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(185.dp).clip(MaterialTheme.shapes.large).background(Color(0xFFDCEAF4)), contentAlignment = Alignment.Center) {
            Text("🏛️  ${punto.nombre}", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        }
        Text(punto.nombre, modifier = Modifier.padding(start = 20.dp, top = 12.dp), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("${punto.categoria}  ·  ${punto.barrio}  ·  ${distanciaDesdePlaza(punto)} desde Plaza de Armas", modifier = Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Tarjeta(Modifier.padding(20.dp)) {
            Text("Sobre este lugar", fontWeight = FontWeight.SemiBold)
            Text(punto.descripcion)
        }
        Tarjeta(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Text("Estado del QR", fontWeight = FontWeight.SemiBold)
            Text(if (yaVisitado) "✅ Descubierto" else "🔵 Pendiente por escanear")
        }
        Tarjeta(Modifier.padding(horizontal = 20.dp), color = Color(0xFFFFF0D3)) {
            Text("Recompensas", fontWeight = FontWeight.SemiBold)
            Text("🔴 10 puntos por escanear · 🟡 100 puntos extra por selfie turística")
        }
        Button(onClick = alEscanear, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) { Text("Escanear QR") }
        OutlinedButton(onClick = alVerVideo, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) { Text("Ver cápsula educativa") }
        Spacer(Modifier.height(20.dp))
    }
}

/** Pantalla 8: confirma premio, novedad y opciones posteriores al escaneo. */
@Composable
fun ResultadoQrScreen(resultado: com.ejemplos.bars.ui.components.ResultadoEscaneo?, alVerVideo: () -> Unit, alSelfie: () -> Unit, alMapa: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(if (resultado?.punto == null) "⚠️" else if (resultado.esNuevo) "🏆" else "✅", style = MaterialTheme.typography.displayLarge)
        Text(if (resultado?.punto == null) "No encontramos el QR" else if (resultado.esNuevo) "¡QR encontrado!" else "QR ya descubierto", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        resultado?.mensaje?.let { Text(it, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.error) }
        resultado?.punto?.let { punto ->
            Text(punto.nombre, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
            Text("+" + resultado.puntosGanados + " puntos", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Tarjeta(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Text(punto.videoTitulo, fontWeight = FontWeight.SemiBold)
                Text("Cápsula de aprendizaje · ${punto.categoria}")
            }
            Button(onClick = alVerVideo, modifier = Modifier.fillMaxWidth()) { Text("Ver video") }
            OutlinedButton(onClick = alSelfie, modifier = Modifier.fillMaxWidth()) { Text("Tomar selfie (+100 pts)") }
        }
        OutlinedButton(onClick = alMapa, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Volver al mapa") }
    }
}

/** Pantalla 9: cápsula breve con la frase de introducción de marca requerida. */
@Composable
fun VideoEducativoScreen(punto: Punto, contenidos: List<Contenido>, jugadorId: Long?, nombreJugador: String, alReproducir: () -> Unit, alVolver: () -> Unit) {
    val contenido = contenidos.firstOrNull { it.puntoId == punto.id && it.jugadorId == jugadorId }
        ?: contenidos.firstOrNull { it.puntoId == punto.id && it.jugadorId == null }
        ?: contenidos.firstOrNull { it.puntoId == punto.id }
    val enlace = contenido?.videoUrl?.ifBlank { null } ?: punto.videoUrl
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Encabezado("Video educativo", "Cápsula asociada a ${punto.nombre}", alVolver)
        if (!LocalInspectionMode.current && enlace.startsWith("http")) {
            AndroidView(
                factory = { view -> WebView(view).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = WebViewClient()
                    loadUrl(enlace)
                    tag = enlace
                } },
                update = { view -> if (view.tag != enlace) { view.tag = enlace; view.loadUrl(enlace) } },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(220.dp).clip(MaterialTheme.shapes.large),
            )
        } else if (!LocalInspectionMode.current && enlace.startsWith("content://")) {
            AndroidView(
                factory = { view -> VideoView(view).apply {
                    setVideoURI(Uri.parse(enlace))
                    setMediaController(MediaController(view).also { it.setAnchorView(this) })
                } },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(220.dp).clip(MaterialTheme.shapes.large),
            )
        } else {
            Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(220.dp).clip(MaterialTheme.shapes.large).background(Color(0xFF172337)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🤖", style = MaterialTheme.typography.displayMedium)
                    Text("TRISKELEDU", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("▶", color = Color.White, style = MaterialTheme.typography.displaySmall)
                }
            }
        }
        Text(contenido?.titulo ?: punto.videoTitulo, modifier = Modifier.padding(start = 20.dp, top = 12.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Autor: ${contenido?.autor ?: "Triskeledu"} · Duración: ${contenido?.duracion ?: "2 min"}", modifier = Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.bodySmall)
        Tarjeta(Modifier.padding(20.dp), color = MaterialTheme.colorScheme.primaryContainer) {
            Text("Introducción obligatoria", fontWeight = FontWeight.SemiBold)
            Text("Soy $nombreJugador y te enseñaré a ${contenido?.tema ?: "aprender sobre Inteligencia Artificial"}.")
        }
        Tarjeta(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Text("${contenido?.tema ?: "Tema: Inteligencia Artificial"}", fontWeight = FontWeight.SemiBold)
            Text(contenido?.descripcion ?: "Aprende conceptos de IA con un video breve.")
        }
        Button(onClick = alReproducir, modifier = Modifier.fillMaxWidth().padding(20.dp)) { Text("▶  Abrir enlace externo y marcar como visto") }
        Text("El enlace se muestra dentro de esta pantalla cuando el proveedor lo permite. Al abrirlo, se guarda la actividad en tu historial.", modifier = Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.bodySmall)
    }
}

/** Pantalla 11: galería local de puntos descubiertos y cápsulas. */
@Composable
fun ColeccionScreen(puntos: List<Punto>, visitados: Set<String>, actividades: List<Actividad>, alAbrir: (Punto) -> Unit, alVolver: (() -> Unit)? = null) {
    var filtro by rememberSaveable { mutableStateOf("Todos") }
    val context = LocalContext.current
    val descubiertos = puntos.filter { it.id in visitados }
    val visibles = when (filtro) {
        "Videos" -> descubiertos.filter { punto -> actividades.any { it.tipo == "VIDEO" && it.puntoId == punto.id } }
        "Turísticos" -> descubiertos.filter { it.turistico }
        else -> descubiertos
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Encabezado("Mis descubrimientos", "${descubiertos.size} lugares encontrados", alVolver)
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("Todos", "Videos", "Turísticos").forEach { opcion ->
                FilterChip(selected = filtro == opcion, onClick = { filtro = opcion }, label = { Text(opcion) })
            }
        }
        if (visibles.isEmpty()) Tarjeta(Modifier.padding(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Text("Tu colección empieza con tu primer QR. Abre el mapa para descubrir un punto.")
        }
        visibles.forEach { punto ->
            val qr = actividades.firstOrNull { it.tipo == "QR" && it.puntoId == punto.id }
            val selfie = actividades.firstOrNull { it.tipo == "SELFIE" && it.puntoId == punto.id }
            Tarjeta(alTocar = { alAbrir(punto) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    val foto = selfie?.fotoUri
                    if (foto != null) {
                        FotoActividad(foto, Modifier.size(72.dp), context)
                    } else {
                        Text(if (punto.turistico) "🏛️" else "🧠", style = MaterialTheme.typography.headlineMedium)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(punto.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("${punto.categoria} · ${punto.barrio}", style = MaterialTheme.typography.bodySmall)
                        Text("+${qr?.puntos ?: 0} pts · ${qr?.let { formatearFecha(it.fecha) } ?: "sin fecha"}", style = MaterialTheme.typography.labelSmall)
                        if (selfie != null) Text("Selfie guardada", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                    }
                    Text("›", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** Miniatura de una selfie que se guardó en la galería o en el espacio privado de la app. */
@Composable
private fun FotoActividad(uri: String, modifier: Modifier, context: android.content.Context) {
    val bitmap: Bitmap? = remember(uri) {
        runCatching {
            if (uri.startsWith("content://")) {
                context.contentResolver.openInputStream(Uri.parse(uri))?.use(BitmapFactory::decodeStream)
            } else {
                BitmapFactory.decodeFile(uri)
            }
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(bitmap.asImageBitmap(), contentDescription = "Selfie del descubrimiento", modifier = modifier.clip(MaterialTheme.shapes.medium), contentScale = ContentScale.Crop)
    } else {
        Text("🖼️", modifier = modifier, style = MaterialTheme.typography.headlineMedium)
    }
}

/** Pantalla 12: puntaje, progreso y desglose de puntos por actividad. */
@Composable
fun ProgresoScreen(resumen: ResumenJugador, alVolver: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Encabezado("Mi progreso", "Tu recorrido de aprendizaje", alVolver)
        Tarjeta(Modifier.padding(horizontal = 20.dp), color = Color(0xFFE8E7FF)) {
            Text("${resumen.puntos}", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text("Puntos totales")
            Spacer(Modifier.height(8.dp))
            androidx.compose.material3.LinearProgressIndicator(progress = { (resumen.puntos / 10_000f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
            Text("${resumen.puntos.coerceAtMost(10_000)} de 10.000 puntos · ${(resumen.puntos / 100).coerceAtMost(100)}%")
        }
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Indicador("${resumen.qr}", "QR", Modifier.weight(1f)); Indicador("${resumen.videos}", "Videos", Modifier.weight(1f)); Indicador("${resumen.selfies}", "Selfies", Modifier.weight(1f))
        }
        Encabezado("Tipo de puntos")
        Tarjeta(Modifier.padding(horizontal = 20.dp)) {
            Text("▦  Puntos por QR", fontWeight = FontWeight.SemiBold); Text("${resumen.qr * 10} pts")
            Text("📸  Puntos por selfies", fontWeight = FontWeight.SemiBold); Text("${resumen.selfies * 100} pts")
            Text("🎯  Otros desafíos", fontWeight = FontWeight.SemiBold); Text("${(resumen.puntos - resumen.qr * 10 - resumen.selfies * 100).coerceAtLeast(0)} pts")
        }
    }
}

/** Pantalla 13: línea de tiempo local de escaneos, videos y selfies. */
@Composable
fun HistorialScreen(actividades: List<Actividad>, alVolver: () -> Unit) {
    var filtro by rememberSaveable { mutableStateOf("Todos") }
    val filtradas = actividades.filter {
        when (filtro) {
            "Todos" -> true
            "Videos" -> it.tipo == "VIDEO"
            "Selfies" -> it.tipo == "SELFIE"
            else -> it.tipo == "QR"
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Encabezado("Historial de actividades", "Tu recorrido queda guardado en este dispositivo", alVolver)
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("Todos", "QR", "Videos", "Selfies").forEach { opcion ->
                FilterChip(selected = filtro == opcion, onClick = { filtro = opcion }, label = { Text(opcion) })
            }
        }
        if (filtradas.isEmpty()) Tarjeta(Modifier.padding(16.dp)) { Text("Todavía no hay actividades en este perfil.") }
        filtradas.forEach { evento ->
            val icono = when (evento.tipo) { "QR" -> "▦"; "VIDEO" -> "▶"; else -> "📸" }
            Tarjeta {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(icono, style = MaterialTheme.typography.headlineMedium)
                    Column(Modifier.weight(1f)) {
                        Text(evento.titulo, fontWeight = FontWeight.SemiBold)
                        Text(evento.detalle, style = MaterialTheme.typography.bodySmall)
                        Text(formatearFecha(evento.fecha), style = MaterialTheme.typography.labelSmall)
                    }
                    if (evento.puntos > 0) Text("+${evento.puntos} pts", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

private fun formatearFecha(fecha: Long): String = SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.getDefault()).format(Date(fecha))

/** Distancia lineal orientativa desde el centro del mapa, sin depender de GPS o red. */
private fun distanciaDesdePlaza(punto: Punto): String {
    val radioTierra = 6_371_000.0
    val latBase = Math.toRadians(-33.4372)
    val lonBase = Math.toRadians(-70.6506)
    val lat = Math.toRadians(punto.latitud)
    val lon = Math.toRadians(punto.longitud)
    val deltaLat = lat - latBase
    val deltaLon = lon - lonBase
    val a = kotlin.math.sin(deltaLat / 2).let { it * it } +
        kotlin.math.cos(latBase) * kotlin.math.cos(lat) * kotlin.math.sin(deltaLon / 2).let { it * it }
    val metros = (radioTierra * 2 * kotlin.math.asin(kotlin.math.sqrt(a))).toInt()
    return if (metros < 1_000) "${metros} m aprox." else String.format(Locale.US, "%.1f km aprox.", metros / 1_000.0)
}

/** Pantalla 14: bandeja local de novedades y recordatorios. */
@Composable
fun NotificacionesScreen(actividades: List<Actividad>, alVolver: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Encabezado("Notificaciones", "Novedades del recorrido", alVolver)
        val avisos = buildList {
            add("Nuevo punto cerca" to "Hay puntos QR disponibles en el centro de Santiago.")
            add("Desafío especial" to "Visita un punto histórico y toma una selfie para ganar puntos extra.")
            if (actividades.any { it.tipo == "VIDEO" }) add("Nuevo video disponible" to "Tu historial ya incluye cápsulas de Inteligencia Artificial.")
            actividades.filter { it.tipo == "QR" }.forEach { add("Punto descubierto" to "${it.detalle} · +${it.puntos} puntos") }
        }
        avisos.forEachIndexed { index, aviso ->
            Tarjeta {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (index == 0) "📍" else if (index == 1) "🏆" else "🔔", style = MaterialTheme.typography.titleLarge)
                    Column {
                        Text(aviso.first, fontWeight = FontWeight.SemiBold)
                        Text(aviso.second, style = MaterialTheme.typography.bodySmall)
                        Text(if (index < 2) "Ahora" else "Hoy", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        Tarjeta(Modifier.padding(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Text("Avisos del dispositivo", fontWeight = FontWeight.SemiBold)
            Text("Esta bandeja funciona sin servidor. Las notificaciones push remotas requieren configurar un servicio de mensajería.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Pantalla 15: consulta/edición del perfil y acceso a permisos del dispositivo. */
@Composable
fun PerfilScreen(
    jugador: Usuario,
    resumen: ResumenJugador,
    mensaje: String,
    alGuardar: (String, String, String, Int) -> Unit,
    alCambiarJugador: () -> Unit,
    alCerrarSesion: () -> Unit,
    alVolver: (() -> Unit)? = null,
    alCambiarNotificaciones: (Boolean) -> Unit = {},
) {
    var nombre by rememberSaveable(jugador.id) { mutableStateOf(jugador.nombre) }
    var telefono by rememberSaveable(jugador.id) { mutableStateOf(jugador.telefono) }
    var direccion by rememberSaveable(jugador.id) { mutableStateOf(jugador.direccion) }
    var avatar by rememberSaveable(jugador.id) { mutableStateOf(jugador.avatar) }
    var notificaciones by rememberSaveable(jugador.id) { mutableStateOf(jugador.notificaciones) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Encabezado("Mi perfil", jugador.correo, alVolver)
        Tarjeta(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.primaryContainer) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AvatarJugador(avatar, Modifier.size(64.dp))
                Column {
                    Text(nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${resumen.puntos} puntos · ${jugador.temaUno.ifBlank { "Temas por asignar" }}")
                }
            }
        }
        Encabezado("Editar perfil")
        Campo("Nombre", nombre, { nombre = it })
        Campo("Teléfono", telefono, { telefono = it }, keyboardType = "phone")
        Campo("Dirección", direccion, { direccion = it })
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            (0..3).forEach { TextButton(onClick = { avatar = it }) { AvatarJugador(it, Modifier.size(42.dp)); if (avatar == it) Text("✓") } }
        }
        MensajeEstado(mensaje)
        Button(onClick = { alGuardar(nombre, telefono, direccion, avatar) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) { Text("Guardar cambios") }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Notificaciones", modifier = Modifier.weight(1f))
            androidx.compose.material3.Switch(notificaciones, {
                notificaciones = it
                alCambiarNotificaciones(it)
            })
        }
        AjustesPermisos()
        OutlinedButton(onClick = alCambiarJugador, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) { Text("Cambiar de jugador") }
        TextButton(onClick = alCerrarSesion, modifier = Modifier.fillMaxWidth()) { Text("Cerrar sesión") }
        Spacer(Modifier.height(20.dp))
    }
}

/** Mantiene fuera de la vista previa la integración de permisos del sistema. */
@Composable
private fun AjustesPermisos() {
    if (LocalInspectionMode.current) {
        Tarjeta(Modifier.padding(horizontal = 20.dp)) {
            Text("Permisos", fontWeight = FontWeight.SemiBold)
            Text("La cámara y la ubicación se solicitan al utilizar sus funciones.")
        }
        return
    }
    val context = LocalContext.current
    var estado by rememberSaveable { mutableStateOf("Puedes revisar o concederlos aquí.") }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { resultado ->
        estado = if (resultado.values.all { it }) "Cámara y ubicación concedidas." else "Algunos permisos quedaron denegados. Puedes concederlos desde Ajustes del teléfono."
    }
    Tarjeta(Modifier.padding(horizontal = 20.dp)) {
        Text("Permisos", fontWeight = FontWeight.SemiBold)
        Text("Estado: $estado")
        OutlinedButton(onClick = {
            val permisos = buildList {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.CAMERA)
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.ACCESS_FINE_LOCATION)
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.ACCESS_COARSE_LOCATION)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (permisos.isEmpty()) estado = "Cámara y ubicación concedidas."
            else launcher.launch(permisos.toTypedArray())
        }, modifier = Modifier.fillMaxWidth()) { Text("Revisar permisos de cámara y ubicación") }
    }
}

@Preview(showBackground = true, name = "4 · Dashboard")
@Composable private fun DashboardPreview() = BarsTheme { Surface { DashboardScreen(Usuario(1, "Ana González", "a@b.cl", "1234"), ResumenJugador(1250, 12, 8, 3, 5), 4, {}, {}, {}, {}, {}, {}) } }

@Preview(showBackground = true, name = "5 · Mapa de Santiago")
@Composable private fun MapaPreview() = BarsTheme { Surface { MapaScreen(com.ejemplos.bars.ui.components.AppViewModel.puntosDeMuestra, emptySet(), {}, {}) } }

@Preview(showBackground = true, name = "6 · Detalle de punto")
@Composable private fun DetallePreview() = BarsTheme { Surface { DetallePuntoScreen(com.ejemplos.bars.ui.components.AppViewModel.puntosDeMuestra.first(), false, {}, {}, {}) } }

@Preview(showBackground = true, name = "8 · Resultado QR")
@Composable private fun ResultadoPreview() = BarsTheme { Surface { ResultadoQrScreen(com.ejemplos.bars.ui.components.ResultadoEscaneo(com.ejemplos.bars.ui.components.AppViewModel.puntosDeMuestra.first(), true), {}, {}, {}) } }

@Preview(showBackground = true, name = "9 · Video educativo")
@Composable private fun VideoPreview() = BarsTheme { Surface { VideoEducativoScreen(com.ejemplos.bars.ui.components.AppViewModel.puntosDeMuestra.first(), emptyList(), 1, "Ana", {}, {}) } }

@Preview(showBackground = true, name = "11 · Colección")
@Composable private fun ColeccionPreview() = BarsTheme { Surface { ColeccionScreen(com.ejemplos.bars.ui.components.AppViewModel.puntosDeMuestra, setOf("plaza-armas"), emptyList(), {}) } }

@Preview(showBackground = true, name = "12 · Progreso")
@Composable private fun ProgresoPreview() = BarsTheme { Surface { ProgresoScreen(ResumenJugador(1250, 12, 8, 3, 5), {}) } }

@Preview(showBackground = true, name = "13 · Historial")
@Composable private fun HistorialPreview() = BarsTheme { Surface { HistorialScreen(listOf(Actividad(1, 1, "plaza-armas", "QR", "QR escaneado", "Plaza de Armas", 10, System.currentTimeMillis())), {}) } }

@Preview(showBackground = true, name = "14 · Notificaciones")
@Composable private fun NotificacionesPreview() = BarsTheme { Surface { NotificacionesScreen(emptyList(), {}) } }

@Preview(showBackground = true, name = "15 · Perfil")
@Composable private fun PerfilPreview() = BarsTheme { Surface { PerfilScreen(Usuario(1, "Ana González", "ana@email.com", "1234", "912345678", "Santiago", 0, "Fundamentos de IA", "IA en la vida diaria"), ResumenJugador(1250, 12, 8, 3, 5), "", { _, _, _, _ -> }, {}, {}) } }








