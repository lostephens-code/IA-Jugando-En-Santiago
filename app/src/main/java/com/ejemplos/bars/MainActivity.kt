package com.ejemplos.bars

import android.app.NotificationChannel
import android.app.NotificationManager
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.ejemplos.bars.database.AppDatabase
import com.ejemplos.bars.ui.components.AppViewModel
import com.ejemplos.bars.ui.components.Rol
import com.ejemplos.bars.ui.screens.AccesoStaffScreen
import com.ejemplos.bars.ui.screens.AdministracionScreen
import com.ejemplos.bars.ui.screens.BienvenidaScreen
import com.ejemplos.bars.ui.screens.BackendGateScreen
import com.ejemplos.bars.ui.screens.ColeccionScreen
import com.ejemplos.bars.ui.screens.DashboardScreen
import com.ejemplos.bars.ui.screens.DetallePuntoScreen
import com.ejemplos.bars.ui.screens.EscanerQrScreen
import com.ejemplos.bars.ui.screens.GestionContenidoScreen
import com.ejemplos.bars.ui.screens.HistorialScreen
import com.ejemplos.bars.ui.screens.MapaScreen
import com.ejemplos.bars.ui.screens.NotificacionesScreen
import com.ejemplos.bars.ui.screens.PerfilScreen
import com.ejemplos.bars.ui.screens.ProgresoScreen
import com.ejemplos.bars.ui.screens.RegistroJugadorScreen
import com.ejemplos.bars.ui.screens.ResultadoQrScreen
import com.ejemplos.bars.ui.screens.SeleccionJugadorScreen
import com.ejemplos.bars.ui.screens.SelfieTuristicaScreen
import com.ejemplos.bars.ui.screens.VideoEducativoScreen
import com.ejemplos.bars.ui.theme.BarsTheme

/** Rutas visibles de la app; las pantallas siguen siendo funciones Compose independientes. */
private enum class Ruta {
    INICIO, SELECCION, REGISTRO, ACCESO_STAFF, DASHBOARD, MAPA, DETALLE, ESCANER,
    RESULTADO_QR, VIDEO, SELFIE, COLECCION, PROGRESO, HISTORIAL, NOTIFICACIONES,
    PERFIL, ADMINISTRACION, GESTION_CONTENIDO,
}

/** Activity única: conecta SQLite, permisos/cámara y navegación de las pantallas. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getDatabase(applicationContext)
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AppViewModel(
                    applicationContext,
                    database.usuarioDao(),
                    database.puntoDao(),
                    database.contenidoDao(),
                    database.actividadDao(),
                ) as T
            }
        }
        val viewModel = ViewModelProvider(this, factory)[AppViewModel::class.java]

        setContent { BarsTheme { AprendoIAApp(viewModel) } }
    }
}

/** Router sencillo en Compose para que cada destino se pueda previsualizar por separado. */
@Composable
private fun AprendoIAApp(viewModel: AppViewModel) {
    val jugadores by viewModel.jugadores.collectAsState()
    val puntos by viewModel.puntos.collectAsState()
    val contenidos by viewModel.contenidos.collectAsState()
    val todasLasActividades by viewModel.todasLasActividades.collectAsState()
    val jugador = viewModel.jugadorActivo
    var ruta by rememberSaveable { mutableStateOf(Ruta.INICIO) }
    var rolSolicitado by rememberSaveable { mutableStateOf(Rol.ADMINISTRADOR) }
    var puntoElegidoId by rememberSaveable { mutableStateOf("") }
    var videoVuelveA by rememberSaveable { mutableStateOf(Ruta.RESULTADO_QR) }
    val puntoElegido = puntos.firstOrNull { it.id == puntoElegidoId } ?: puntos.firstOrNull()
    val actividades = viewModel.historial(todasLasActividades)
    val resumen = viewModel.resumen(todasLasActividades)
    val visitados = actividades.filter { it.tipo == "QR" }.mapNotNull { it.puntoId }.toSet()
    val context = LocalContext.current
    val contenidoElegido = puntoElegido?.let { punto ->
        contenidos.firstOrNull { it.puntoId == punto.id && it.jugadorId == jugador?.id }
            ?: contenidos.firstOrNull { it.puntoId == punto.id && it.jugadorId == null }
            ?: contenidos.firstOrNull { it.puntoId == punto.id }
    }
    val mostrarBarraJugador = ruta in setOf(
        Ruta.DASHBOARD, Ruta.MAPA, Ruta.DETALLE, Ruta.ESCANER, Ruta.RESULTADO_QR,
        Ruta.VIDEO, Ruta.SELFIE, Ruta.COLECCION, Ruta.PROGRESO, Ruta.HISTORIAL,
        Ruta.NOTIFICACIONES, Ruta.PERFIL,
    )

    BackHandler(enabled = ruta !in setOf(Ruta.INICIO, Ruta.DASHBOARD, Ruta.MAPA, Ruta.ADMINISTRACION, Ruta.GESTION_CONTENIDO)) {
        ruta = when (ruta) {
            Ruta.SELECCION, Ruta.ACCESO_STAFF -> Ruta.INICIO
            Ruta.REGISTRO -> Ruta.SELECCION
            Ruta.DETALLE, Ruta.ESCANER -> Ruta.MAPA
            Ruta.RESULTADO_QR -> if (viewModel.resultadoEscaneo?.punto != null) Ruta.DETALLE else Ruta.ESCANER
            Ruta.VIDEO -> videoVuelveA
            Ruta.SELFIE -> Ruta.RESULTADO_QR
            Ruta.COLECCION, Ruta.PROGRESO, Ruta.HISTORIAL, Ruta.NOTIFICACIONES, Ruta.PERFIL -> Ruta.DASHBOARD
            else -> Ruta.INICIO
        }
    }

    Scaffold(
        bottomBar = {
            if (viewModel.backendDisponible && mostrarBarraJugador && jugador != null) {
                BarraJugador(ruta) { destino -> ruta = destino }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (!viewModel.backendDisponible) {
                BackendGateScreen(viewModel.estadoBackend, viewModel.comprobandoBackend) { viewModel.comprobarBackend() }
            } else when (ruta) {
                Ruta.INICIO -> BienvenidaScreen(
                    alComenzar = { viewModel.limpiarMensaje(); ruta = Ruta.SELECCION },
                    alAdmin = { rolSolicitado = Rol.ADMINISTRADOR; ruta = Ruta.ACCESO_STAFF },
                    alGenerador = { rolSolicitado = Rol.GENERADOR; ruta = Ruta.ACCESO_STAFF },
                )
                Ruta.SELECCION -> SeleccionJugadorScreen(
                    jugadores = jugadores,
                    mensaje = viewModel.mensaje,
                    alCrearJugador = { viewModel.limpiarMensaje(); ruta = Ruta.REGISTRO },
                    alEntrar = { correo, clave -> viewModel.iniciarSesionJugador(correo, clave) { ruta = Ruta.DASHBOARD } },
                    alVolver = { ruta = Ruta.INICIO },
                )
                Ruta.REGISTRO -> RegistroJugadorScreen(
                    mensaje = viewModel.mensaje,
                    alVolver = { viewModel.limpiarMensaje(); ruta = Ruta.SELECCION },
                    alRegistrar = { nombre, correo, telefono, clave, direccion, avatar ->
                        viewModel.registrar(nombre, correo, telefono, clave, direccion, avatar) { ruta = Ruta.SELECCION }
                    },
                )
                Ruta.ACCESO_STAFF -> AccesoStaffScreen(
                    rol = rolSolicitado,
                    mensaje = viewModel.mensaje,
                    alVolver = { viewModel.limpiarMensaje(); ruta = Ruta.INICIO },
                    alEntrar = { alias, clave ->
                        viewModel.iniciarSesionStaff(rolSolicitado, alias, clave) {
                            ruta = if (rolSolicitado == Rol.ADMINISTRADOR) Ruta.ADMINISTRACION else Ruta.GESTION_CONTENIDO
                        }
                    },
                )
                Ruta.DASHBOARD -> jugador?.let {
                    DashboardScreen(
                        it, resumen, 2 + actividades.count { actividad -> actividad.tipo == "QR" },
                        alMapa = { ruta = Ruta.MAPA }, alEscanear = { ruta = Ruta.ESCANER },
                        alColeccion = { ruta = Ruta.COLECCION }, alProgreso = { ruta = Ruta.PROGRESO },
                        alHistorial = { ruta = Ruta.HISTORIAL }, alNotificaciones = { ruta = Ruta.NOTIFICACIONES },
                        clima = viewModel.clima,
                    )
                }
                Ruta.MAPA -> MapaScreen(puntos, visitados, { puntoElegidoId = it.id; ruta = Ruta.DETALLE }, { ruta = Ruta.ESCANER })
                Ruta.DETALLE -> puntoElegido?.let { punto ->
                    DetallePuntoScreen(
                        punto, punto.id in visitados,
                        alEscanear = { ruta = Ruta.ESCANER }, alVerVideo = { videoVuelveA = Ruta.DETALLE; ruta = Ruta.VIDEO },
                        alVolver = { ruta = Ruta.MAPA },
                    )
                } ?: EstadoDatosBackend("El backend no tiene ubicaciones QR publicadas.")
                Ruta.ESCANER -> EscanerQrScreen(
                    alLeer = { codigo -> viewModel.escanearCodigo(codigo) {
                        viewModel.resultadoEscaneo?.punto?.let { puntoElegidoId = it.id }
                        viewModel.resultadoEscaneo?.takeIf { it.esNuevo }?.let { resultado ->
                            if (viewModel.jugadorActivo?.notificaciones != false) {
                                enviarAvisoLocal(context, "¡Punto descubierto!", "${resultado.punto?.nombre} · ganaste 10 puntos")
                            }
                        }
                        ruta = Ruta.RESULTADO_QR
                    } },
                    alVolver = { ruta = Ruta.MAPA },
                )
                Ruta.RESULTADO_QR -> ResultadoQrScreen(
                    viewModel.resultadoEscaneo,
                    alVerVideo = { viewModel.resultadoEscaneo?.punto?.let { puntoElegidoId = it.id }; videoVuelveA = Ruta.RESULTADO_QR; ruta = Ruta.VIDEO },
                    alSelfie = { viewModel.resultadoEscaneo?.punto?.let { puntoElegidoId = it.id; ruta = Ruta.SELFIE } },
                    alMapa = { ruta = Ruta.MAPA },
                )
                Ruta.VIDEO -> puntoElegido?.let { punto ->
                    VideoEducativoScreen(
                        punto, contenidos, jugador?.id, jugador?.nombre ?: "estudiante",
                        alReproducir = {
                            viewModel.registrarVideo(punto)
                            try {
                                val enlace = contenidoElegido?.videoUrl?.ifBlank { null } ?: punto.videoUrl
                                if (enlace.startsWith("http")) {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(enlace)))
                                } else if (enlace.startsWith("content://")) {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(enlace), "video/*")
                                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                                    )
                                } else Toast.makeText(context, "El backend no ha publicado un enlace de video.", Toast.LENGTH_SHORT).show()
                            } catch (_: Exception) {
                                Toast.makeText(context, "No hay una aplicación disponible para reproducir este enlace.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        alVolver = { ruta = videoVuelveA },
                    )
                } ?: EstadoDatosBackend("El backend no tiene cápsulas asociadas a una ubicación.")
                Ruta.SELFIE -> puntoElegido?.let { punto ->
                    SelfieTuristicaScreen(
                        punto,
                        alGuardar = { bitmap -> viewModel.registrarSelfie(punto, bitmap) { _, premio ->
                            Toast.makeText(context, if (premio > 0) "Selfie guardada: +$premio puntos" else "Selfie guardada", Toast.LENGTH_LONG).show()
                            ruta = Ruta.RESULTADO_QR
                        } },
                        alVolver = { ruta = Ruta.RESULTADO_QR },
                    )
                } ?: EstadoDatosBackend("La ubicación asociada ya no está disponible en el backend.")
                Ruta.COLECCION -> ColeccionScreen(puntos, visitados, actividades, { punto ->
                    puntoElegidoId = punto.id; videoVuelveA = Ruta.COLECCION; ruta = Ruta.VIDEO
                })
                Ruta.PROGRESO -> ProgresoScreen(resumen) { ruta = Ruta.DASHBOARD }
                Ruta.HISTORIAL -> HistorialScreen(actividades) { ruta = Ruta.DASHBOARD }
                Ruta.NOTIFICACIONES -> NotificacionesScreen(actividades) { ruta = Ruta.DASHBOARD }
                Ruta.PERFIL -> jugador?.let {
                    PerfilScreen(
                        it, resumen, viewModel.mensaje,
                        alGuardar = { nombre, telefono, direccion, avatar -> viewModel.actualizarPerfil(nombre, telefono, direccion, avatar) },
                        alCambiarJugador = { viewModel.cerrarSesion(); ruta = Ruta.SELECCION },
                        alCerrarSesion = { viewModel.cerrarSesion(); ruta = Ruta.INICIO },
                        alCambiarNotificaciones = { viewModel.guardarPreferenciaNotificaciones(it) },
                    )
                }
                Ruta.ADMINISTRACION -> AdministracionScreen(
                    jugadores, puntos, contenidos, viewModel.mensaje,
                    alCrearPunto = { n, b, d, c, latitud, longitud, turistico, titulo, url ->
                        viewModel.crearPunto(n, b, d, c, latitud, longitud, turistico, titulo, url)
                    },
                    alCerrarSesion = { viewModel.cerrarSesion(); ruta = Ruta.INICIO },
                )
                Ruta.GESTION_CONTENIDO -> GestionContenidoScreen(
                    jugadores, puntos, contenidos, viewModel.mensaje,
                    alAsignarTemas = { id, uno, dos -> viewModel.asignarTemas(id, uno, dos) },
                    alCrearContenido = { jugadorId, punto, tema, titulo, descripcion, url, autoriza ->
                        viewModel.crearContenido(jugadorId, punto, tema, titulo, descripcion, url, autoriza)
                    },
                    alCerrarSesion = { viewModel.cerrarSesion(); ruta = Ruta.INICIO },
                    temasDisponibles = viewModel.temasDisponibles,
                )
            }
        }
    }
}

/** Emite un aviso del dispositivo cuando el jugador descubre un nuevo QR. */
private fun enviarAvisoLocal(context: android.content.Context, titulo: String, texto: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) return
    val channelId = "aprendo-ia-novedades"
    val manager = context.getSystemService(NotificationManager::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        manager.createNotificationChannel(NotificationChannel(channelId, "Novedades del recorrido", NotificationManager.IMPORTANCE_DEFAULT))
    }
    try {
        NotificationManagerCompat.from(context).notify(
            System.currentTimeMillis().toInt(),
            NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(titulo)
                .setContentText(texto)
                .setAutoCancel(true)
                .build(),
        )
    } catch (_: SecurityException) {
        // El permiso puede revocarse entre la comprobación y el envío.
    }
}

/** Cinco accesos principales para el jugador; las pantallas secundarias vuelven a estas pestañas. */
@Composable
private fun BarraJugador(actual: Ruta, alNavegar: (Ruta) -> Unit) {
    val activa = when (actual) {
        Ruta.MAPA, Ruta.DETALLE, Ruta.ESCANER, Ruta.RESULTADO_QR, Ruta.SELFIE -> Ruta.MAPA
        Ruta.COLECCION, Ruta.VIDEO -> Ruta.COLECCION
        Ruta.PERFIL -> Ruta.PERFIL
        else -> Ruta.DASHBOARD
    }
    val destinos = listOf(Ruta.DASHBOARD, Ruta.MAPA, Ruta.ESCANER, Ruta.COLECCION, Ruta.PERFIL)
    val etiquetas = listOf("Inicio", "Mapa", "Escanear", "Colección", "Perfil")
    val iconos = listOf("⌂", "⌖", "▦", "▤", "☺")
    NavigationBar {
        destinos.forEachIndexed { index, destino ->
            NavigationBarItem(
                selected = activa == destino,
                onClick = { alNavegar(destino) },
                icon = { Text(iconos[index]) },
                label = { Text(etiquetas[index]) },
            )
        }
    }
}

/** Explains that this screen has no server data instead of substituting demo content. */
@Composable
private fun EstadoDatosBackend(mensaje: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(mensaje, modifier = Modifier.padding(24.dp))
    }
}






