package com.cova.esencial

import com.cova.esencial.data.templates.LocalReportFormatter
import com.cova.esencial.data.templates.TipoReporte
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CovaEsencialUnitTest {

    /**
     * Busca el seed en varias rutas posibles, porque el directorio de trabajo
     * de las pruebas unitarias locales no es el mismo en Android Studio
     * (módulo app/) que en CI (raíz del repo). La versión 2.0 del test solo
     * probaba "src/main/assets/..." y si el runner arrancaba en la raíz, el
     * archivo no se encontraba y el test fallaba aunque el JSON estuviera bien.
     * Esta es la protección que ya traía la versión que quedó en verde en la
     * corrida #6 (commit e8d05e6, 26/11/2026).
     */
    private fun seedFile(): File {
        val candidatos = listOf(
            "src/main/assets/initial_cova_data.json",
            "app/src/main/assets/initial_cova_data.json",
            "../app/src/main/assets/initial_cova_data.json"
        )
        val encontrado = candidatos.map { File(it) }.firstOrNull { it.exists() }
        assertTrue(
            "Debe existir initial_cova_data.json (dir actual: ${System.getProperty("user.dir")}, probado: $candidatos)",
            encontrado != null
        )
        return encontrado!!
    }

    @Test
    fun cargaInicial_tieneCasetasSinDuplicadosYDistribucionBase() {
        val texto = seedFile().readText()

        // Parseo mínimo sin org.json: en la JVM de las pruebas unitarias las
        // clases org.json de android.jar son stubs que lanzan
        // RuntimeException ("Method ... not mocked"). El proyecto ya trae
        // testImplementation("org.json:json:20240303") como remedio, pero
        // que ese jar tape al stub depende del orden del classpath, así que
        // el test no debe depender de org.json para nada. El JSON de casetas
        // es una estructura fija y conocida, así que se extraen los pares
        // codigo/modulos con una expresión regular.
        // (Verificado 2026-12-09 contra initial_cova_data.json real: extrae
        // exactamente SUR=1 y 5, CENTRAL=4, PARQUE=2, SENDERO=3, sin CENOTE.
        // Mapa real de Victor, según sus textos de trabajo.)
        val pares = Regex(
            """\{\s*"codigo"\s*:\s*"([^"]+)"[^}]*"modulos"\s*:\s*"([^"]+)""""
        ).findAll(texto).map { it.groupValues[1] to it.groupValues[2] }.toList()

        assertEquals("Debe haber 4 casetas en el seed", 4, pares.size)

        val codigos = mutableSetOf<String>()
        val mapaModulos = mutableMapOf<String, String>()
        for ((codigo, modulos) in pares) {
            assertFalse("No debe haber códigos de caseta duplicados", codigos.contains(codigo))
            codigos.add(codigo)
            mapaModulos[codigo] = modulos
        }

        assertEquals("1 y 5", mapaModulos["SUR"])
        assertEquals("4", mapaModulos["CENTRAL"])
        assertEquals("2", mapaModulos["PARQUE"])
        assertEquals("3", mapaModulos["SENDERO"])
        assertFalse("Cenote no es una zona con módulo", mapaModulos.containsKey("CENOTE"))
    }

    @Test
    fun formateadorLocal_estructuraReporteCorrectamenteSinIA() {
        val salida = LocalReportFormatter.generarPlantillaBase(
            tipo = TipoReporte.INICIO_TURNO,
            casetaNombre = "Caseta Sur",
            modulos = "1 y 5",
            guardiaNombre = "Víctor Herrera",
            turno = "Nocturno",
            fechaHora = "26/11/2026 22:00",
            detalleUsuario = "revisión de perímetro completada"
        )

        assertTrue(salida.contains("Playa del Carmen, Quintana Roo"))
        assertTrue(salida.contains("INICIO DE TURNO"))
        assertTrue(salida.contains("Caseta Sur (Módulos: 1 y 5)"))
        assertTrue(salida.contains("Revisión de perímetro completada."))
    }

    @Test
    fun motorRedaccion_corrigeFormaSinCambiarHechos() {
        val corregido = LocalReportFormatter.corregirRedaccion(
            "Se ve una lámpara apagada por estacionamiento torre 2"
        )
        assertTrue(corregido.contains("Se identifica una luminaria fuera de funcionamiento"))
        assertTrue(corregido.endsWith("."))
    }

    @Test
    fun motorRedaccion_eliminaPalabrasRepetidas() {
        val corregido = LocalReportFormatter.corregirRedaccion("la la puerta estaba abierta")
        assertEquals("La puerta estaba abierta.", corregido)
    }

    @Test
    fun motorRedaccion_sugiereTipoPorPalabrasClave() {
        assertEquals(
            TipoReporte.MENOR_EXTRAVIADO,
            LocalReportFormatter.sugerirTipo("se encontró un menor extraviado en el parque")
        )
        assertEquals(
            TipoReporte.PERSONA_SOSPECHOSA,
            LocalReportFormatter.sugerirTipo("hay una persona sospechosa merodeando por la caseta")
        )
        assertNull(LocalReportFormatter.sugerirTipo("sin novedad en el recorrido"))
    }

    @Test
    fun tiposReporte_nueveTiposYNivelesDeDistribucion() {
        assertEquals(9, TipoReporte.entries.size)
        assertEquals("FIN DE TURNO", TipoReporte.fromCode("CIERRE_TURNO").titulo)
        assertTrue(TipoReporte.MENOR_EXTRAVIADO.delicado)
        assertTrue(TipoReporte.EMERGENCIA.delicado)
        assertFalse(TipoReporte.NOVEDADES.delicado)
        assertFalse(TipoReporte.CONTROL_ACCESO.delicado)
    }

    @Test
    fun plantillaBase_incluyeUbicacionCuandoSeProporciona() {
        val salida = LocalReportFormatter.generarPlantillaBase(
            tipo = TipoReporte.CONTROL_ACCESO,
            casetaNombre = "Caseta Sur",
            modulos = "1 y 5",
            guardiaNombre = "Víctor Herrera",
            turno = "Nocturno",
            fechaHora = "28/11/2026 07:00",
            detalleUsuario = "ingreso de proveedor de jardinería",
            ubicacion = "Pluma principal"
        )
        assertTrue(salida.contains("CONTROL DE ACCESO"))
        assertTrue(salida.contains("Ubicación: Pluma principal"))
        assertTrue(salida.contains("REGISTRO DE ACCESO:"))
    }

    @Test
    fun mensajeWhatsApp_formatoCompactoProfesional() {
        val mensaje = LocalReportFormatter.generarMensajeWhatsApp(
            tipo = TipoReporte.NOVEDADES,
            casetaNombre = "Caseta Sur",
            modulos = "1 y 5",
            guardiaNombre = "Víctor Herrera",
            turno = "Nocturno",
            fechaHora = "28/11/2026 07:05",
            detalle = "lámpara apagada en estacionamiento"
        )
        assertTrue(mensaje.contains("*COVA — REPORTE DE NOVEDADES*"))
        assertTrue(mensaje.contains("Caseta Sur (Módulos: 1 y 5)"))
        assertTrue(mensaje.contains("Lámpara apagada en estacionamiento."))
    }
}
