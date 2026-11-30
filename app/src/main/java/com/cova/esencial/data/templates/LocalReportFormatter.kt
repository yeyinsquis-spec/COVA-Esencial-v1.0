package com.cova.esencial.data.templates

enum class TipoReporte(val code: String, val titulo: String, val delicado: Boolean = false) {
    INICIO_TURNO("INICIO_TURNO", "INICIO DE TURNO"),
    CIERRE_TURNO("CIERRE_TURNO", "FIN DE TURNO"),
    NOVEDADES("NOVEDADES", "REPORTE DE NOVEDADES"),
    CONTROL_ACCESO("CONTROL_ACCESO", "CONTROL DE ACCESO"),
    VISITAS_EVENTOS("VISITAS_EVENTOS", "VISITAS Y EVENTOS"),
    INCIDENTES("INCIDENTES", "INCIDENTE", delicado = true),
    PERSONA_SOSPECHOSA("PERSONA_SOSPECHOSA", "PERSONA SOSPECHOSA", delicado = true),
    EMERGENCIA("EMERGENCIA", "EMERGENCIA", delicado = true),
    MENOR_EXTRAVIADO("MENOR_EXTRAVIADO", "MENOR EXTRAVIADO", delicado = true);

    companion object {
        fun fromCode(code: String): TipoReporte =
            entries.firstOrNull { it.code == code } ?: NOVEDADES
    }
}

/**
 * Motor local de redacción COVA 2.0 (sin IA externa, 100% offline).
 * Corrige y ordena el texto del guardia sin inventar hechos: solo ajusta
 * ortografía básica, puntuación, repeticiones y fórmulas profesionales.
 * El texto original siempre se conserva por separado en la base de datos.
 */
object LocalReportFormatter {

    fun normalizarTexto(texto: String): String {
        val limpio = texto
            .trim()
            .replace(Regex("[ \t]+"), " ")
            .replace(Regex("\n{3,}"), "\n\n")
        if (limpio.isEmpty()) return ""
        val conMayuscula = limpio.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase() else it.toString()
        }
        return if (conMayuscula.endsWith(".") || conMayuscula.endsWith("!") || conMayuscula.endsWith("?")) {
            conMayuscula
        } else {
            "$conMayuscula."
        }
    }

    // Sustituciones de redacción profesional: cambian la forma, nunca los hechos.
    private val sustituciones: List<Pair<Regex, String>> = listOf(
        Regex("(?i)\\bl[aá]mpara apagada\\b") to "luminaria fuera de funcionamiento",
        Regex("(?i)\\bl[aá]mpara fundida\\b") to "luminaria fuera de funcionamiento",
        Regex("(?i)\\bfoco apagado\\b") to "luminaria fuera de funcionamiento",
        Regex("(?i)\\bfoco fundido\\b") to "luminaria fuera de funcionamiento",
        Regex("(?i)\\bse ve\\b") to "se identifica",
        Regex("(?i)\\bse mir[oó]\\b") to "se identificó",
        Regex("(?i)\\bchecar\\b") to "verificar",
        Regex("(?i)\\bchequeo\\b") to "verificación",
        Regex("(?i)\\bno hay novedad\\b") to "sin novedad",
        Regex("(?i)\\btodo bien\\b") to "sin novedad"
    )

    /**
     * Versión corregida del texto del usuario: aplica sustituciones de
     * redacción, elimina palabras repetidas consecutivas, ordena espacios
     * y puntuación y capitaliza cada oración. No agrega hechos nuevos.
     */
    fun corregirRedaccion(texto: String): String {
        var resultado = texto.trim().replace(Regex("[ \t]+"), " ")
        if (resultado.isEmpty()) return ""
        for ((patron, reemplazo) in sustituciones) {
            resultado = resultado.replace(patron, reemplazo)
        }
        // Elimina palabras repetidas de forma consecutiva ("la la puerta" -> "la puerta")
        resultado = resultado.replace(Regex("\\b(\\w+)(\\s+\\1\\b)+", RegexOption.IGNORE_CASE), "$1")
        // Espacio correcto antes de signos de cierre y capitalización por oración
        resultado = resultado.replace(Regex("\\s+([.,;:!?])"), "$1")
        val oraciones = resultado.split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { oracion ->
                oracion.replaceFirstChar { c -> if (c.isLowerCase()) c.titlecase() else c.toString() }
            }
        var final = oraciones.joinToString(" ")
        if (final.isNotEmpty() && !final.endsWith(".") && !final.endsWith("!") && !final.endsWith("?")) {
            final = "$final."
        }
        return final
    }

    /**
     * Sugiere el tipo de reporte a partir de palabras clave del detalle.
     * Es solo una sugerencia: el usuario confirma o cambia el tipo.
     */
    fun sugerirTipo(texto: String): TipoReporte? {
        val t = texto.lowercase()
        if (t.isBlank()) return null
        return when {
            listOf("menor extraviado", "niño perdido", "nino perdido", "niña perdida", "nina perdida", "menor perdido")
                .any { t.contains(it) } -> TipoReporte.MENOR_EXTRAVIADO
            listOf("emergencia", "incendio", "herido", "ambulancia", "fuga de gas", "inundación", "inundacion")
                .any { t.contains(it) } -> TipoReporte.EMERGENCIA
            listOf("sospechos", "merodeando", "persona extraña", "persona extrana", "individuo sospechoso")
                .any { t.contains(it) } -> TipoReporte.PERSONA_SOSPECHOSA
            listOf("visita", "visitante", "evento", "fiesta", "reunión", "reunion")
                .any { t.contains(it) } -> TipoReporte.VISITAS_EVENTOS
            listOf("control de acceso", "ingreso de proveedor", "proveedor", "acceso de", "entrada de vehículo", "salida de vehículo")
                .any { t.contains(it) } -> TipoReporte.CONTROL_ACCESO
            listOf("incidente", "accidente", "daño", "pelea", "riña", "vandalismo", "robó", "robo")
                .any { t.contains(it) } -> TipoReporte.INCIDENTES
            else -> null
        }
    }

    fun generarPlantillaBase(
        tipo: TipoReporte,
        casetaNombre: String,
        modulos: String,
        guardiaNombre: String,
        turno: String,
        fechaHora: String,
        detalleUsuario: String,
        accionesTomadas: String = "",
        ubicacion: String = ""
    ): String {
        val guardia = guardiaNombre.trim().ifEmpty { "No especificado" }
        val turnoFinal = turno.trim().ifEmpty { "No especificado" }
        val detalleNormalizado = normalizarTexto(detalleUsuario)
        val accionesNormalizadas = normalizarTexto(accionesTomadas)
        val ubicacionLimpia = ubicacion.trim()

        return buildString {
            appendLine("Playa del Carmen, Quintana Roo")
            appendLine("COVA — ${tipo.titulo}")
            appendLine("----------------------------------------")
            appendLine("Fecha y hora: $fechaHora")
            appendLine("Caseta: $casetaNombre (Módulos: $modulos)")
            if (ubicacionLimpia.isNotEmpty()) {
                appendLine("Ubicación: $ubicacionLimpia")
            }
            appendLine("Turno: $turnoFinal")
            appendLine("Elemento: $guardia")
            appendLine("----------------------------------------")
            when (tipo) {
                TipoReporte.INICIO_TURNO -> {
                    appendLine("ESTADO DE RECEPCIÓN:")
                    appendLine(detalleNormalizado.ifEmpty { "Se recibe servicio, consignas y equipo asignado sin novedad." })
                }
                TipoReporte.CIERRE_TURNO -> {
                    appendLine("RESUMEN DE CIERRE:")
                    appendLine(detalleNormalizado.ifEmpty { "Se entrega servicio, módulos verificados y bitácora al día sin novedad." })
                }
                TipoReporte.NOVEDADES -> {
                    appendLine("DESCRIPCIÓN DE NOVEDAD:")
                    val base = detalleNormalizado.ifEmpty { "Sin novedades relevantes durante el periodo reportado." }
                    appendLine(base)
                    if (detalleNormalizado.isNotEmpty() && !base.contains("seguimiento")) {
                        appendLine("Se registra la novedad para conocimiento y seguimiento correspondiente.")
                    }
                }
                TipoReporte.CONTROL_ACCESO -> {
                    appendLine("REGISTRO DE ACCESO:")
                    appendLine(detalleNormalizado.ifEmpty { "Se registra movimiento de acceso en caseta." })
                }
                TipoReporte.VISITAS_EVENTOS -> {
                    appendLine("DETALLE DE VISITAS / EVENTO:")
                    appendLine(detalleNormalizado.ifEmpty { "Se registra visita o evento sin novedad." })
                }
                TipoReporte.INCIDENTES -> {
                    appendLine("HECHOS REGISTRADOS:")
                    appendLine(detalleNormalizado.ifEmpty { "Detalle del incidente pendiente de captura." })
                    if (accionesNormalizadas.isNotEmpty()) {
                        appendLine()
                        appendLine("ACCIONES REALIZADAS:")
                        appendLine(accionesNormalizadas)
                    }
                }
                TipoReporte.PERSONA_SOSPECHOSA -> {
                    appendLine("DESCRIPCIÓN DE LA PERSONA Y HECHOS:")
                    appendLine(detalleNormalizado.ifEmpty { "Detalle de la persona y los hechos pendiente de captura." })
                    if (accionesNormalizadas.isNotEmpty()) {
                        appendLine()
                        appendLine("ACCIONES REALIZADAS:")
                        appendLine(accionesNormalizadas)
                    }
                }
                TipoReporte.EMERGENCIA -> {
                    appendLine("DESCRIPCIÓN DE LA EMERGENCIA:")
                    appendLine(detalleNormalizado.ifEmpty { "Detalle de la emergencia pendiente de captura." })
                    if (accionesNormalizadas.isNotEmpty()) {
                        appendLine()
                        appendLine("ACCIONES REALIZADAS:")
                        appendLine(accionesNormalizadas)
                    }
                }
                TipoReporte.MENOR_EXTRAVIADO -> {
                    appendLine("DATOS Y HECHOS REGISTRADOS:")
                    appendLine(detalleNormalizado.ifEmpty { "Datos del menor y hechos pendientes de captura." })
                    if (accionesNormalizadas.isNotEmpty()) {
                        appendLine()
                        appendLine("ACCIONES REALIZADAS:")
                        appendLine(accionesNormalizadas)
                    }
                }
            }
            append("----------------------------------------")
        }
    }

    /**
     * Mensaje compacto y profesional para distribución por WhatsApp.
     * Usa el formato de WhatsApp (*negritas*) y solo datos confirmados.
     */
    fun generarMensajeWhatsApp(
        tipo: TipoReporte,
        casetaNombre: String,
        modulos: String,
        guardiaNombre: String,
        turno: String,
        fechaHora: String,
        detalle: String,
        ubicacion: String = ""
    ): String {
        val guardia = guardiaNombre.trim().ifEmpty { "No especificado" }
        val turnoFinal = turno.trim().ifEmpty { "No especificado" }
        val detalleFinal = normalizarTexto(detalle)
        val ubicacionLimpia = ubicacion.trim()
        return buildString {
            appendLine("*COVA — ${tipo.titulo}*")
            appendLine("Fecha y hora: $fechaHora")
            appendLine("Caseta: $casetaNombre (Módulos: $modulos)")
            if (ubicacionLimpia.isNotEmpty()) {
                appendLine("Ubicación: $ubicacionLimpia")
            }
            appendLine("Turno: $turnoFinal · Elemento: $guardia")
            if (detalleFinal.isNotEmpty()) {
                appendLine()
                append(detalleFinal)
            }
        }.trim()
    }
}
