package com.ejemplos.bars.ui.components

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ejemplos.bars.database.Actividad
import com.ejemplos.bars.database.ActividadDao
import com.ejemplos.bars.database.Contenido
import com.ejemplos.bars.database.ContenidoDao
import com.ejemplos.bars.database.Punto
import com.ejemplos.bars.database.PuntoDao
import com.ejemplos.bars.database.Usuario
import com.ejemplos.bars.database.UsuarioDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

/** Roles disponibles; los perfiles de jugador se guardan en SQLite. */
enum class Rol { JUGADOR, ADMINISTRADOR, GENERADOR }

/** Resultado que guía la pantalla después de leer un código. */
data class ResultadoEscaneo(
    val punto: Punto? = null,
    val esNuevo: Boolean = false,
    val mensaje: String? = null,
)

/** Métricas calculadas a partir del historial persistente del jugador. */
data class ResumenJugador(
    val puntos: Int = 0,
    val qr: Int = 0,
    val videos: Int = 0,
    val selfies: Int = 0,
    val lugares: Int = 0,
)

/**
 * Coordina autenticación local, datos de ejemplo y acciones de juego.
 * Las consultas Room se exponen como StateFlow para que Compose se actualice.
 */
class AppViewModel(
    private val context: Context,
    private val usuarios: UsuarioDao,
    private val puntosDao: PuntoDao,
    private val contenidosDao: ContenidoDao,
    private val actividadesDao: ActividadDao,
) : ViewModel() {

    val jugadores: StateFlow<List<Usuario>> = usuarios.observarJugadores()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val puntos: StateFlow<List<Punto>> = puntosDao.observarPuntos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val contenidos: StateFlow<List<Contenido>> = contenidosDao.observarContenidos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val todasLasActividades: StateFlow<List<Actividad>> = actividadesDao.observarTodas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var jugadorActivo by mutableStateOf<Usuario?>(null)
        private set
    var rolActivo by mutableStateOf<Rol?>(null)
        private set
    var mensaje by mutableStateOf("")
        private set
    var resultadoEscaneo by mutableStateOf<ResultadoEscaneo?>(null)
        private set

    init {
        viewModelScope.launch(Dispatchers.IO) { insertarDatosIniciales() }
    }

    /** Valida y crea un perfil de cliente con correo normalizado. */
    fun registrar(
        nombre: String,
        correo: String,
        telefono: String,
        contrasena: String,
        direccion: String,
        avatar: Int,
        alTerminar: () -> Unit,
    ) {
        val correoLimpio = correo.trim().lowercase(Locale.ROOT)
        if (nombre.isBlank() || !correoLimpio.matches(Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) ||
            telefono.isBlank() || contrasena.length < 4
        ) {
            mensaje = "Completa nombre, correo válido, teléfono y una contraseña de 4 caracteres o más."
            return
        }
        viewModelScope.launch {
            try {
                usuarios.insertarJugador(
                    Usuario(
                        nombre = nombre.trim(), correo = correoLimpio, contrasena = contrasena,
                        telefono = telefono.trim(), direccion = direccion.trim(), avatar = avatar,
                    ),
                )
                mensaje = "Perfil creado. Selecciónalo e ingresa tu contraseña."
                alTerminar()
            } catch (_: Exception) {
                mensaje = "Ese correo ya tiene un perfil en este dispositivo."
            }
        }
    }

    /** Comprueba la contraseña del perfil elegido antes de abrir el juego. */
    fun iniciarSesionJugador(id: Long, contrasena: String, alEntrar: () -> Unit) {
        viewModelScope.launch {
            val jugador = usuarios.obtenerJugador(id)
            if (jugador != null && jugador.contrasena == contrasena) {
                jugadorActivo = jugador
                rolActivo = Rol.JUGADOR
                mensaje = ""
                alEntrar()
            } else {
                mensaje = "La contraseña no coincide con el perfil seleccionado."
            }
        }
    }

    /** Acceso de demostración para las dos cuentas fijas descritas en el caso. */
    fun iniciarSesionStaff(rol: Rol, alias: String, contrasena: String, alEntrar: () -> Unit) {
        val aliasEsperado = if (rol == Rol.ADMINISTRADOR) "Admin" else "GenCont"
        if (alias.trim().equals(aliasEsperado, ignoreCase = true) && contrasena == "123") {
            rolActivo = rol
            jugadorActivo = null
            mensaje = ""
            alEntrar()
        } else {
            mensaje = "Alias o contraseña incorrectos. Usa $aliasEsperado y 123."
        }
    }

    fun cerrarSesion() {
        jugadorActivo = null
        rolActivo = null
        mensaje = ""
        resultadoEscaneo = null
    }

    fun limpiarMensaje() { mensaje = "" }

    /** Busca el QR y acredita los 10 puntos solo la primera vez. */
    fun escanearCodigo(codigo: String, alResolver: () -> Unit) {
        val jugadorId = jugadorActivo?.id ?: return
        viewModelScope.launch {
            val punto = puntosDao.buscarPorCodigo(codigo.trim().uppercase(Locale.ROOT))
            if (punto == null) {
                resultadoEscaneo = ResultadoEscaneo(mensaje = "El QR no pertenece a un punto disponible.")
            } else {
                val yaVisto = actividadesDao.contar(jugadorId, punto.id, "QR") > 0
                if (!yaVisto) {
                    actividadesDao.insertar(
                        Actividad(
                            usuarioId = jugadorId, puntoId = punto.id, tipo = "QR",
                            titulo = "QR escaneado", detalle = punto.nombre, puntos = 10,
                            fecha = System.currentTimeMillis(),
                        ),
                    )
                }
                resultadoEscaneo = ResultadoEscaneo(
                    punto = punto,
                    esNuevo = !yaVisto,
                    mensaje = if (yaVisto) "Este jugador ya descubrió este código." else null,
                )
            }
            alResolver()
        }
    }

    /** Guarda la reproducción en el historial, sin acreditar puntos repetibles. */
    fun registrarVideo(punto: Punto) {
        val jugadorId = jugadorActivo?.id ?: return
        viewModelScope.launch {
            val primeraVez = actividadesDao.contar(jugadorId, punto.id, "VIDEO") == 0
            if (primeraVez) actividadesDao.insertar(
                Actividad(
                    usuarioId = jugadorId, puntoId = punto.id, tipo = "VIDEO",
                    titulo = "Video visto", detalle = punto.videoTitulo, puntos = 0,
                    fecha = System.currentTimeMillis(),
                ),
            )
        }
    }

    /** Guarda la selfie en la galería cuando es posible y registra el bono una sola vez. */
    fun registrarSelfie(punto: Punto, foto: Bitmap, alGuardar: (String, Int) -> Unit) {
        val jugadorId = jugadorActivo?.id ?: return
        viewModelScope.launch {
            val uri = withContext(Dispatchers.IO) { guardarFoto(foto) }
            val primeraVez = actividadesDao.contar(jugadorId, punto.id, "SELFIE") == 0
            val premio = if (primeraVez && punto.turistico) 100 else 0
            actividadesDao.insertar(
                Actividad(
                    usuarioId = jugadorId, puntoId = punto.id, tipo = "SELFIE",
                    titulo = "Selfie turística", detalle = punto.nombre, puntos = premio,
                    fecha = System.currentTimeMillis(), fotoUri = uri,
                ),
            )
            alGuardar(uri, premio)
        }
    }

    /** Resumen del usuario activo a partir de los eventos de SQLite. */
    fun resumen(todas: List<Actividad> = todasLasActividades.value): ResumenJugador {
        val jugadorId = jugadorActivo?.id ?: return ResumenJugador()
        val eventos = todas.filter { it.usuarioId == jugadorId }
        val qrs = eventos.filter { it.tipo == "QR" }
        return ResumenJugador(
            puntos = eventos.sumOf { it.puntos },
            qr = qrs.size,
            videos = eventos.count { it.tipo == "VIDEO" },
            selfies = eventos.count { it.tipo == "SELFIE" },
            lugares = qrs.mapNotNull { evento -> puntos.value.find { it.id == evento.puntoId }?.id }.distinct().size,
        )
    }

    fun historial(todas: List<Actividad> = todasLasActividades.value): List<Actividad> {
        val jugadorId = jugadorActivo?.id ?: return emptyList()
        return todas.filter { it.usuarioId == jugadorId }.sortedByDescending { it.fecha }
    }

    /** Completa los dos temas obligatorios evitando que se repitan. */
    fun asignarTemas(usuarioId: Long, primero: String, segundo: String) {
        viewModelScope.launch {
            val usuario = usuarios.obtenerJugador(usuarioId) ?: return@launch
            if (primero == segundo) {
                mensaje = "Cada jugador debe recibir dos temas distintos."
                return@launch
            }
            val temasDeCompaneros = usuarios.observarJugadores().first()
                .filter { it.id != usuarioId }
                .flatMap { listOf(it.temaUno, it.temaDos) }
                .filter { it.isNotBlank() }
                .toSet()
            if (primero in temasDeCompaneros || segundo in temasDeCompaneros) {
                mensaje = "Ese tema ya está asignado a otro jugador; elige temas disponibles."
                return@launch
            }
            usuarios.actualizarJugador(usuario.copy(temaUno = primero, temaDos = segundo))
            mensaje = "Temas asignados a ${usuario.nombre}."
        }
    }

    /** Crea un punto local con identificador único para imprimir o asociar a un QR. */
    fun crearPunto(
        nombre: String, barrio: String, descripcion: String, categoria: String,
        latitudTexto: String, longitudTexto: String, turistico: Boolean,
        videoTitulo: String, videoUrl: String,
    ) {
        val latitud = latitudTexto.toDoubleOrNull()
        val longitud = longitudTexto.toDoubleOrNull()
        if (nombre.isBlank() || barrio.isBlank() || latitud == null || longitud == null || latitud !in -90.0..90.0 || longitud !in -180.0..180.0) {
            mensaje = "Ingresa nombre, barrio y coordenadas válidas (latitud -90 a 90; longitud -180 a 180)."
            return
        }
        val codigo = "SCL-${UUID.randomUUID().toString().take(8).uppercase(Locale.ROOT)}"
        val punto = Punto(
            id = UUID.randomUUID().toString(), codigoQr = codigo, nombre = nombre.trim(),
            barrio = barrio.trim(), descripcion = descripcion.trim(), categoria = categoria.trim().ifBlank { "Cultural" },
            latitud = latitud, longitud = longitud, turistico = turistico,
            videoTitulo = videoTitulo.trim().ifBlank { "Cápsula de Inteligencia Artificial" },
            videoUrl = videoUrl.trim(),
        )
        viewModelScope.launch {
            try {
                puntosDao.insertar(punto)
                mensaje = "Punto creado. Código para asociar al QR: $codigo"
            } catch (_: Exception) {
                mensaje = "No se pudo guardar el punto. Intenta con otro nombre."
            }
        }
    }

    /** Publica una cápsula vinculada a un punto y conserva la introducción de marca. */
    fun crearContenido(
        jugadorId: Long,
        punto: Punto,
        tema: String,
        titulo: String,
        descripcion: String,
        url: String,
        autorizaPublicacion: Boolean,
    ) {
        if (titulo.isBlank() || tema.isBlank()) {
            mensaje = "El título y el tema de la cápsula son obligatorios."
            return
        }
        viewModelScope.launch {
            val jugador = usuarios.obtenerJugador(jugadorId)
            if (jugador == null || tema !in listOf(jugador.temaUno, jugador.temaDos)) {
                mensaje = "Asigna dos temas a este jugador y elige uno de ellos para su cápsula."
                return@launch
            }
            try {
                contenidosDao.insertar(
                    Contenido(
                        id = UUID.randomUUID().toString(), puntoId = punto.id, tema = tema,
                        titulo = titulo.trim(), autor = jugador.nombre, duracion = "2 min",
                        descripcion = descripcion.trim(), videoUrl = url.trim(),
                        publicacionAutorizada = autorizaPublicacion,
                        jugadorId = jugador.id,
                    ),
                )
                mensaje = "Cápsula guardada para ${punto.nombre}."
            } catch (_: Exception) {
                mensaje = "No se pudo guardar la cápsula. Revisa el punto asociado y vuelve a intentarlo."
            }
        }
    }

    /** Actualiza los datos editables del perfil activo. */
    fun actualizarPerfil(nombre: String, telefono: String, direccion: String, avatar: Int) {
        val actual = jugadorActivo ?: return
        if (nombre.isBlank() || telefono.isBlank()) {
            mensaje = "El nombre y el teléfono no pueden quedar vacíos."
            return
        }
        viewModelScope.launch {
            val actualizado = actual.copy(
                nombre = nombre.trim(), telefono = telefono.trim(), direccion = direccion.trim(), avatar = avatar,
            )
            usuarios.actualizarJugador(actualizado)
            jugadorActivo = actualizado
            mensaje = "Perfil actualizado."
        }
    }

    /** Guarda la preferencia para que los avisos sigan como el jugador los dejó. */
    fun guardarPreferenciaNotificaciones(activadas: Boolean) {
        val actual = jugadorActivo ?: return
        viewModelScope.launch {
            val actualizado = actual.copy(notificaciones = activadas)
            usuarios.actualizarJugador(actualizado)
            jugadorActivo = actualizado
        }
    }

    private suspend fun insertarDatosIniciales() {
        if (puntosDao.contarPuntos() == 0) puntosDao.insertarTodos(puntosDeMuestra)
        if (contenidosDao.contarContenidos() == 0) contenidosDao.insertarTodos(contenidosDeMuestra)
    }

    /** Conserva la foto en MediaStore (Android 10+) o en archivos privados como respaldo. */
    private fun guardarFoto(bitmap: Bitmap): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "AprendoIA-${System.currentTimeMillis()}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Aprendo IA Jugando")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                try {
                    val output = resolver.openOutputStream(uri)
                    if (output != null) {
                        output.use { stream -> bitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream) }
                        resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
                        return uri.toString()
                    }
                } catch (_: Exception) {
                    // Sigue con el respaldo privado si MediaStore no acepta la foto.
                }
                runCatching { resolver.delete(uri, null, null) }
            }
        }
        val directory = File(context.filesDir, "selfies").apply { mkdirs() }
        val photo = File(directory, "selfie-${System.currentTimeMillis()}.jpg")
        FileOutputStream(photo).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        return photo.absolutePath
    }

    companion object {
        val temas = listOf(
            "Fundamentos de IA", "IA en la vida diaria", "Robótica e IA",
            "IA y medio ambiente", "Futuro de la IA", "Ética y sesgos en IA",
            "Datos y aprendizaje automático", "Visión por computador", "Lenguaje natural",
            "IA en la educación", "IA y creatividad", "Privacidad digital",
            "Algoritmos de recomendación", "Automatización responsable", "IA y salud",
        )

        /** Sitios precargados para que la experiencia funcione también sin conexión. */
        val puntosDeMuestra = listOf(
            Punto("plaza-armas", "SCL-PLAZA-001", "Plaza de Armas", "Centro Histórico", "Centro histórico y cultural de Santiago. Aquí aprenderás sobre IA y la historia de este lugar.", "Hito histórico", -33.4372, -70.6506, true, "Introducción a la Inteligencia Artificial", "https://www.youtube.com/results?search_query=introduccion+a+la+inteligencia+artificial"),
            Punto("santa-lucia", "SCL-SANTALUCIA-002", "Cerro Santa Lucía", "Lastarria", "Un mirador histórico del centro de Santiago.", "Parque", -33.4378, -70.6417, true, "IA en la vida diaria", "https://www.youtube.com/results?search_query=inteligencia+artificial+vida+diaria"),
            Punto("parque-forestal", "SCL-FORESTAL-003", "Parque Forestal", "Bellavista", "Un recorrido verde junto al río Mapocho.", "Parque", -33.4348, -70.6425, true, "Robótica e IA", "https://www.youtube.com/results?search_query=robotica+inteligencia+artificial"),
            Punto("la-moneda", "SCL-MONEDA-004", "Palacio de La Moneda", "Centro Histórico", "Edificio cívico emblemático de Chile.", "Arquitectura", -33.4429, -70.6536, true, "IA y el medio ambiente", "https://www.youtube.com/results?search_query=inteligencia+artificial+medio+ambiente"),
            Punto("museo-bellas-artes", "SCL-MUSEO-005", "Museo de Bellas Artes", "Parque Forestal", "Museo nacional de arte ubicado en el Parque Forestal.", "Museo", -33.4350, -70.6434, true, "El futuro de la IA", "https://www.youtube.com/results?search_query=futuro+de+la+inteligencia+artificial"),
            Punto("gam", "SCL-GAM-006", "Centro Cultural GAM", "Lastarria", "Espacio cultural dedicado a las artes y la ciudadanía.", "Cultura", -33.4381, -70.6390, false, "Fundamentos de IA", "https://www.youtube.com/results?search_query=fundamentos+de+ia"),
        )

        private val contenidosDeMuestra = puntosDeMuestra.mapIndexed { indice, punto ->
            Contenido(
                id = "capsula-${punto.id}", puntoId = punto.id, tema = temas[indice % temas.size],
                titulo = punto.videoTitulo, autor = "Triskeledu", duracion = "2 min",
                descripcion = "Una cápsula breve para aprender ${temas[indice % temas.size].lowercase(Locale.ROOT)} mientras recorres Santiago.",
                videoUrl = punto.videoUrl,
            )
        }
    }
}
