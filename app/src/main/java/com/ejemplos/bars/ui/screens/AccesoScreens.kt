package com.ejemplos.bars.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ejemplos.bars.database.Usuario
import com.ejemplos.bars.ui.components.AvatarJugador
import com.ejemplos.bars.ui.components.Encabezado
import com.ejemplos.bars.ui.components.FilaJugador
import com.ejemplos.bars.ui.components.MensajeEstado
import com.ejemplos.bars.ui.components.Rol
import com.ejemplos.bars.ui.components.Tarjeta
import com.ejemplos.bars.ui.theme.BarsTheme

/** Pantalla 1: bienvenida y entrada separada para jugadores y personal. */
@Composable
fun BienvenidaScreen(
    alComenzar: () -> Unit,
    alAdmin: () -> Unit,
    alGenerador: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("🤖", style = MaterialTheme.typography.displayLarge)
        Text("TRISKELEDU", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text("Aprendo IA Jugando en Santiago", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text("Descubre la ciudad, aprende Inteligencia Artificial y gana puntos en cada recorrido.", textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Tarjeta(color = MaterialTheme.colorScheme.primaryContainer) {
            Text("Aprende con videos cortos", fontWeight = FontWeight.SemiBold)
            Text("Recorre lugares icónicos y desbloquea desafíos con códigos QR.")
        }
        Spacer(Modifier.height(18.dp))
        Button(onClick = alComenzar, modifier = Modifier.fillMaxWidth()) { Text("Comenzar como jugador") }
        OutlinedButton(onClick = alAdmin, modifier = Modifier.fillMaxWidth()) { Text("Acceso administrador") }
        OutlinedButton(onClick = alGenerador, modifier = Modifier.fillMaxWidth()) { Text("Acceso generador de contenido") }
    }
}

/** Pantalla 3: elige un perfil local e ingresa su clave individual. */
@Composable
fun SeleccionJugadorScreen(
    jugadores: List<Usuario>,
    mensaje: String,
    alCrearJugador: () -> Unit,
    alEntrar: (Long, String) -> Unit,
    alVolver: () -> Unit,
) {
    var jugadorElegido by rememberSaveable { mutableLongStateOf(-1L) }
    var clave by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Encabezado("Selecciona tu jugador", "Cada perfil conserva sus puntos, fotos e historial.", alVolver)
        if (jugadores.isEmpty()) {
            Tarjeta(Modifier.padding(horizontal = 20.dp)) { Text("Aún no hay jugadores registrados en este teléfono.") }
        } else {
            jugadores.forEach { jugador ->
                FilaJugador(jugador) {
                    jugadorElegido = jugador.id
                    clave = ""
                }
            }
        }
        if (jugadorElegido != -1L) {
            OutlinedTextField(
                value = clave,
                onValueChange = { clave = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                label = { Text("Contraseña del perfil") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
            )
            Button(onClick = { alEntrar(jugadorElegido, clave) }, modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Text("Entrar con este perfil")
            }
        }
        MensajeEstado(mensaje, error = mensaje.contains("no coincide", true) || mensaje.contains("contraseña incorrecta", true))
        OutlinedButton(onClick = alCrearJugador, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text("＋  Crear nuevo jugador")
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Pantalla 2: formulario sencillo para guardar un nuevo cliente en SQLite. */
@Composable
fun RegistroJugadorScreen(
    mensaje: String,
    alVolver: () -> Unit,
    alRegistrar: (String, String, String, String, String, Int) -> Unit,
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    var direccion by rememberSaveable { mutableStateOf("") }
    var avatar by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Encabezado("Crear jugador", "La información se guarda solo en este teléfono.", alVolver)
        Campo("Nombre completo", nombre, { nombre = it })
        Campo("Correo electrónico", correo, { correo = it }, keyboardType = "email")
        Campo("Teléfono", telefono, { telefono = it }, keyboardType = "phone")
        Campo("Contraseña", clave, { clave = it }, password = true)
        Campo("Dirección (opcional)", direccion, { direccion = it })
        Text("Elige un avatar", modifier = Modifier.padding(start = 20.dp, top = 12.dp), fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            (0..3).forEach { index ->
                TextButton(onClick = { avatar = index }) {
                    AvatarJugador(index)
                    if (avatar == index) Text(" ✓")
                }
            }
        }
        MensajeEstado(mensaje, error = mensaje.contains("Completa", true) || mensaje.contains("correo", true))
        Button(
            onClick = { alRegistrar(nombre, correo, telefono, clave, direccion, avatar) },
            modifier = Modifier.fillMaxWidth().padding(20.dp),
        ) { Text("Crear jugador") }
        Text("Al registrarte aceptas los términos y condiciones del caso de estudio.", modifier = Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(20.dp))
    }
}

/** Entrada protegida para las dos cuentas de staff predefinidas por el caso. */
@Composable
fun AccesoStaffScreen(
    rol: Rol,
    mensaje: String,
    alVolver: () -> Unit,
    alEntrar: (String, String) -> Unit,
) {
    var alias by rememberSaveable { mutableStateOf(if (rol == Rol.ADMINISTRADOR) "Admin" else "GenCont") }
    var clave by rememberSaveable { mutableStateOf("") }
    val nombreRol = if (rol == Rol.ADMINISTRADOR) "Administrador" else "Generador de Contenido"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Encabezado("Acceso $nombreRol", "Cuenta del caso de estudio", alVolver)
        Tarjeta(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
            Text("Acceso local de demostración", fontWeight = FontWeight.SemiBold)
            Text("Alias: ${if (rol == Rol.ADMINISTRADOR) "Admin" else "GenCont"} · contraseña: 123")
        }
        Campo("Alias", alias, { alias = it })
        Campo("Contraseña", clave, { clave = it }, password = true)
        MensajeEstado(mensaje, error = true)
        Button(onClick = { alEntrar(alias, clave) }, modifier = Modifier.fillMaxWidth().padding(20.dp)) { Text("Entrar") }
    }
}

/** Campo de formulario compartido para mantener los formularios simples de editar. */
@Composable
fun Campo(
    etiqueta: String,
    valor: String,
    alCambiar: (String) -> Unit,
    password: Boolean = false,
    keyboardType: String = "text",
) {
    val tipo = when (keyboardType) {
        "email" -> androidx.compose.ui.text.input.KeyboardType.Email
        "phone" -> androidx.compose.ui.text.input.KeyboardType.Phone
        else -> androidx.compose.ui.text.input.KeyboardType.Text
    }
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        label = { Text(etiqueta) },
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = tipo),
        singleLine = true,
    )
}

@Preview(showBackground = true, name = "1 · Bienvenida")
@Composable private fun BienvenidaPreview() = BarsTheme { Surface { BienvenidaScreen({}, {}, {}) } }

@Preview(showBackground = true, name = "2 · Registro de jugador")
@Composable private fun RegistroPreview() = BarsTheme { Surface { RegistroJugadorScreen("", {}, { _, _, _, _, _, _ -> }) } }

@Preview(showBackground = true, name = "3 · Selección de jugador")
@Composable private fun SeleccionPreview() = BarsTheme {
    Surface { SeleccionJugadorScreen(listOf(Usuario(1, "Ana González", "ana@email.com", "1234")), "", {}, { _, _ -> }, {}) }
}

@Preview(showBackground = true, name = "Acceso de staff")
@Composable private fun AccesoStaffPreview() = BarsTheme { Surface { AccesoStaffScreen(Rol.ADMINISTRADOR, "", {}, { _, _ -> }) } }
