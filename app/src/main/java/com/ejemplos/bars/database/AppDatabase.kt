package com.ejemplos.bars.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Base SQLite de la aplicación y migración desde la versión inicial. */
@Database(
    entities = [Usuario::class, Punto::class, Contenido::class, Actividad::class],
    version = 5,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun usuarioDao(): UsuarioDao
    abstract fun puntoDao(): PuntoDao
    abstract fun contenidoDao(): ContenidoDao
    abstract fun actividadDao(): ActividadDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        /** Crea una única base por proceso y conserva los jugadores antiguos. */
        fun getDatabase(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "auth_database.db",
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5).build().also { instance = it }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE usuarios ADD COLUMN telefono TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE usuarios ADD COLUMN direccion TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE usuarios ADD COLUMN avatar INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE usuarios ADD COLUMN temaUno TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE usuarios ADD COLUMN temaDos TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE usuarios ADD COLUMN notificaciones INTEGER NOT NULL DEFAULT 1")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS puntos (
                        id TEXT NOT NULL PRIMARY KEY, codigoQr TEXT NOT NULL, nombre TEXT NOT NULL,
                        barrio TEXT NOT NULL, descripcion TEXT NOT NULL, categoria TEXT NOT NULL,
                        latitud REAL NOT NULL, longitud REAL NOT NULL, turistico INTEGER NOT NULL,
                        videoTitulo TEXT NOT NULL, videoUrl TEXT NOT NULL)""".trimIndent(),
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_puntos_codigoQr ON puntos(codigoQr)")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS contenidos (
                        id TEXT NOT NULL PRIMARY KEY, puntoId TEXT, tema TEXT NOT NULL, titulo TEXT NOT NULL,
                        autor TEXT NOT NULL, duracion TEXT NOT NULL, descripcion TEXT NOT NULL,
                        videoUrl TEXT NOT NULL, introEstandar INTEGER NOT NULL)""".trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_contenidos_puntoId ON contenidos(puntoId)")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS actividades (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, usuarioId INTEGER NOT NULL,
                        puntoId TEXT, tipo TEXT NOT NULL, titulo TEXT NOT NULL, detalle TEXT NOT NULL,
                        puntos INTEGER NOT NULL, fecha INTEGER NOT NULL, fotoUri TEXT)""".trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_actividades_usuarioId ON actividades(usuarioId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_actividades_puntoId ON actividades(puntoId)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE contenidos ADD COLUMN publicacionAutorizada INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE usuarios ADD COLUMN backendId INTEGER")
                db.execSQL("UPDATE usuarios SET contrasena = " + "''")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE contenidos ADD COLUMN jugadorId INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_contenidos_jugadorId ON contenidos(jugadorId)")
            }
        }
    }
}


