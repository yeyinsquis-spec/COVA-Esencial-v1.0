package com.cova.esencial.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.cova.esencial.data.local.dao.*
import com.cova.esencial.data.local.entities.*

@Database(
    entities = [
        CasetaEntity::class,
        ConsignaEntity::class,
        PlantillaRecorridoEntity::class,
        RecorridoEntity::class,
        ReporteEntity::class,
        ConfiguracionEntity::class,
        DestinatarioEntity::class,
        DistribucionEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class CovaDatabase : RoomDatabase() {
    abstract fun casetaDao(): CasetaDao
    abstract fun consignaDao(): ConsignaDao
    abstract fun plantillaRecorridoDao(): PlantillaRecorridoDao
    abstract fun recorridoDao(): RecorridoDao
    abstract fun reporteDao(): ReporteDao
    abstract fun configuracionDao(): ConfiguracionDao
    abstract fun destinatarioDao(): DestinatarioDao
    abstract fun distribucionDao(): DistribucionDao

    companion object {
        const val DATABASE_NAME = "cova_esencial.db"

        @Volatile
        private var INSTANCE: CovaDatabase? = null

        /**
         * Migración v1 -> v2 (COVA 2.0) sin pérdida de datos:
         * agrega texto original y ubicación a reportes, estado a recorridos
         * y crea las tablas de distribución. Nunca se usa
         * fallbackToDestructiveMigration() para proteger el historial.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reportes ADD COLUMN textoOriginal TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE reportes ADD COLUMN ubicacion TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE recorridos_realizados ADD COLUMN estado TEXT NOT NULL DEFAULT 'REALIZADO'")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `destinatarios` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nombre` TEXT NOT NULL, `recibeRutinarios` INTEGER NOT NULL, `recibeDelicados` INTEGER NOT NULL, `activo` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `distribuciones` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `tipoReporte` TEXT NOT NULL, `destinatarioNombre` TEXT NOT NULL, `mensaje` TEXT NOT NULL, `estado` TEXT NOT NULL, `fechaHora` TEXT NOT NULL, `timestamp` INTEGER NOT NULL)"
                )
            }
        }

        fun getInstance(context: Context): CovaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    CovaDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
