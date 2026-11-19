package com.ejemplos.bars.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Operaciones locales para perfiles, puntos, cápsulas e historial. */
@Dao
interface UsuarioDao {
    @Query("SELECT * FROM usuarios ORDER BY nombre COLLATE NOCASE")
    fun observarJugadores(): Flow<List<Usuario>>

    @Query("SELECT * FROM usuarios WHERE id = :id LIMIT 1")
    suspend fun obtenerJugador(id: Long): Usuario?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarJugador(usuario: Usuario): Long

    @Update
    suspend fun actualizarJugador(usuario: Usuario)
}

@Dao
interface PuntoDao {
    @Query("SELECT * FROM puntos ORDER BY nombre COLLATE NOCASE")
    fun observarPuntos(): Flow<List<Punto>>

    @Query("SELECT * FROM puntos WHERE id = :id LIMIT 1")
    suspend fun obtenerPunto(id: String): Punto?

    @Query("SELECT * FROM puntos WHERE codigoQr = :codigo LIMIT 1")
    suspend fun buscarPorCodigo(codigo: String): Punto?

    @Query("SELECT COUNT(*) FROM puntos")
    suspend fun contarPuntos(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarTodos(puntos: List<Punto>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(punto: Punto)
}

@Dao
interface ContenidoDao {
    @Query("SELECT * FROM contenidos ORDER BY tema COLLATE NOCASE, titulo COLLATE NOCASE")
    fun observarContenidos(): Flow<List<Contenido>>

    @Query("SELECT COUNT(*) FROM contenidos")
    suspend fun contarContenidos(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarTodos(contenidos: List<Contenido>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(contenido: Contenido)
}

@Dao
interface ActividadDao {
    @Query("SELECT * FROM actividades ORDER BY fecha DESC")
    fun observarTodas(): Flow<List<Actividad>>

    @Query("SELECT COUNT(*) FROM actividades WHERE usuarioId = :usuarioId AND puntoId = :puntoId AND tipo = :tipo")
    suspend fun contar(usuarioId: Long, puntoId: String, tipo: String): Int

    @Insert
    suspend fun insertar(actividad: Actividad)
}
