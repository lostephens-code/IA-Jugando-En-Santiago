package com.ejemplos.bars.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Perfil local de un jugador. Las cuentas de staff se configuran en código. */
@Entity(tableName = "usuarios", indices = [Index(value = ["correo"], unique = true)])
data class Usuario(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val correo: String,
    val contrasena: String,
    @ColumnInfo(defaultValue = "") val telefono: String = "",
    @ColumnInfo(defaultValue = "") val direccion: String = "",
    @ColumnInfo(defaultValue = "0") val avatar: Int = 0,
    @ColumnInfo(defaultValue = "") val temaUno: String = "",
    @ColumnInfo(defaultValue = "") val temaDos: String = "",
    @ColumnInfo(defaultValue = "1") val notificaciones: Boolean = true,
    /** Backend account id; null means this profile is local only. */
    val backendId: Long? = null,
)

/** Punto de Santiago con el código que identifica su QR y su cápsula. */
@Entity(tableName = "puntos", indices = [Index(value = ["codigoQr"], unique = true)])
data class Punto(
    @PrimaryKey val id: String,
    val codigoQr: String,
    val nombre: String,
    val barrio: String,
    val descripcion: String,
    val categoria: String,
    val latitud: Double,
    val longitud: Double,
    val turistico: Boolean,
    val videoTitulo: String,
    val videoUrl: String,
)

/** Cápsula corta publicada por el rol Generador de Contenido. */
@Entity(tableName = "contenidos", indices = [Index(value = ["puntoId"]), Index(value = ["jugadorId"])])
data class Contenido(
    @PrimaryKey val id: String,
    val puntoId: String?,
    val tema: String,
    val titulo: String,
    val autor: String,
    val duracion: String,
    val descripcion: String,
    val videoUrl: String,
    val introEstandar: Boolean = true,
    @ColumnInfo(defaultValue = "0") val publicacionAutorizada: Boolean = false,
    val jugadorId: Long? = null,
)

/** Registro de escaneos, videos, selfies y avisos que forman el historial. */
@Entity(
    tableName = "actividades",
    indices = [Index(value = ["usuarioId"]), Index(value = ["puntoId"])],
)
data class Actividad(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Long,
    val puntoId: String?,
    val tipo: String,
    val titulo: String,
    val detalle: String,
    val puntos: Int,
    val fecha: Long,
    val fotoUri: String? = null,
)

