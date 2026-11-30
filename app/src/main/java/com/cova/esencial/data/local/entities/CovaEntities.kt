package com.cova.esencial.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "casetas",
    indices = [Index(value = ["codigo"], unique = true)]
)
data class CasetaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val codigo: String,
    val nombre: String,
    val modulos: String,
    val activa: Boolean = true
)

@Entity(
    tableName = "consignas",
    indices = [Index(value = ["clave"], unique = true)]
)
data class ConsignaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clave: String,
    val casetaCodigo: String,
    val categoria: String,
    val titulo: String,
    val contenido: String
)

@Entity(
    tableName = "plantillas_recorrido",
    indices = [Index(value = ["clave"], unique = true)]
)
data class PlantillaRecorridoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clave: String,
    val casetaCodigo: String,
    val titulo: String,
    val contenido: String
)

@Entity(tableName = "recorridos_realizados")
data class RecorridoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val casetaCodigo: String,
    val casetaNombre: String,
    val modulos: String,
    val contenido: String,
    val fechaHora: String,
    val timestamp: Long,
    // COVA 2.0: estado confirmado por el usuario al registrar (nunca automático sin guardar)
    @ColumnInfo(defaultValue = "REALIZADO")
    val estado: String = "REALIZADO"
)

@Entity(tableName = "reportes")
data class ReporteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tipo: String, // INICIO_TURNO, CIERRE_TURNO, NOVEDADES, INCIDENTES, CONTROL_ACCESO, VISITAS_EVENTOS, PERSONA_SOSPECHOSA, EMERGENCIA, MENOR_EXTRAVIADO
    val casetaCodigo: String,
    val casetaNombre: String,
    val modulos: String,
    val guardiaNombre: String,
    val turno: String,
    val contenidoFormateado: String,
    val fechaHora: String,
    val timestamp: Long,
    // COVA 2.0: texto original del usuario, conservado junto a la versión final
    @ColumnInfo(defaultValue = "")
    val textoOriginal: String = "",
    @ColumnInfo(defaultValue = "")
    val ubicacion: String = ""
)

@Entity(tableName = "configuracion")
data class ConfiguracionEntity(
    @PrimaryKey val id: Int = 1,
    val casetaSeleccionadaCodigo: String = "SUR",
    val nombreGuardiaDefault: String = "",
    val turnoDefault: String = "Nocturno",
    val seedVersionAplicada: Int = 0
)

// COVA 2.0: destinatario habitual de distribución por WhatsApp
@Entity(tableName = "destinatarios")
data class DestinatarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val recibeRutinarios: Boolean = true,
    val recibeDelicados: Boolean = false,
    val activo: Boolean = true
)

// COVA 2.0: historial de distribución (preparado / pendiente / enviado / error)
@Entity(tableName = "distribuciones")
data class DistribucionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tipoReporte: String,
    val destinatarioNombre: String,
    val mensaje: String,
    val estado: String = "PREPARADO",
    val fechaHora: String,
    val timestamp: Long
)
