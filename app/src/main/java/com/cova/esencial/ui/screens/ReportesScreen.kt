package com.cova.esencial.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cova.esencial.data.local.entities.ReporteEntity
import com.cova.esencial.data.templates.LocalReportFormatter
import com.cova.esencial.data.templates.TipoReporte
import com.cova.esencial.ui.components.ConfirmacionBorradoDialog
import com.cova.esencial.ui.components.CovaSubScreenTopBar
import com.cova.esencial.ui.components.SelectorDestinatarioDialog
import com.cova.esencial.ui.components.abrirWhatsApp
import com.cova.esencial.ui.components.copiarAlPortapapeles
import com.cova.esencial.ui.theme.*
import com.cova.esencial.viewmodel.CovaUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReportesScreen(
    uiState: CovaUiState,
    onGuardarReporte: (String, String, String, String, String, String) -> Unit,
    onEliminarReporte: (Long) -> Unit,
    onRegistrarDistribucion: (String, String, String) -> Unit,
    onMostrarMensaje: (String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val caseta = uiState.casetaActiva

    var tipoSeleccionado by remember { mutableStateOf(TipoReporte.INICIO_TURNO) }
    var guardiaNombre by remember(uiState.configuracion.nombreGuardiaDefault) {
        mutableStateOf(uiState.configuracion.nombreGuardiaDefault)
    }
    var turno by remember(uiState.configuracion.turnoDefault) {
        mutableStateOf(uiState.configuracion.turnoDefault)
    }
    var ubicacion by remember { mutableStateOf("") }
    var detalle by remember { mutableStateOf("") }
    var detalleCorregido by remember { mutableStateOf("") }
    var acciones by remember { mutableStateOf("") }
    var vistaPreviaEditada by remember { mutableStateOf("") }
    var reporteAEliminar by remember { mutableStateOf<ReporteEntity?>(null) }
    var mostrarAutorizacion by remember { mutableStateOf(false) }
    var mostrarSelector by remember { mutableStateOf(false) }
    var mensajeWhatsApp by remember { mutableStateOf("") }

    val detalleEfectivo = detalleCorregido.ifEmpty { detalle }
    val sugerencia = remember(detalle) { LocalReportFormatter.sugerirTipo(detalle) }
    val tiposConAcciones = listOf(
        TipoReporte.INCIDENTES,
        TipoReporte.PERSONA_SOSPECHOSA,
        TipoReporte.EMERGENCIA,
        TipoReporte.MENOR_EXTRAVIADO
    )

    fun fechaActual(): String =
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "MX")).format(Date())

    fun regenerarTexto() {
        vistaPreviaEditada = LocalReportFormatter.generarPlantillaBase(
            tipo = tipoSeleccionado,
            casetaNombre = caseta?.nombre ?: "Sin caseta",
            modulos = caseta?.modulos ?: "-",
            guardiaNombre = guardiaNombre,
            turno = turno,
            fechaHora = fechaActual(),
            detalleUsuario = detalleEfectivo,
            accionesTomadas = acciones,
            ubicacion = ubicacion
        )
    }

    fun prepararWhatsApp() {
        mensajeWhatsApp = LocalReportFormatter.generarMensajeWhatsApp(
            tipo = tipoSeleccionado,
            casetaNombre = caseta?.nombre ?: "Sin caseta",
            modulos = caseta?.modulos ?: "-",
            guardiaNombre = guardiaNombre,
            turno = turno,
            fechaHora = fechaActual(),
            detalle = detalleEfectivo,
            ubicacion = ubicacion
        )
        if (tipoSeleccionado.delicado) {
            mostrarAutorizacion = true
        } else {
            mostrarSelector = true
        }
    }

    val vozLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val textos = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val reconocido = textos?.firstOrNull()
            if (!reconocido.isNullOrBlank()) {
                detalle = if (detalle.isBlank()) reconocido else "$detalle $reconocido"
                detalleCorregido = ""
            }
        }
    }

    fun iniciarDictado() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Dicta el detalle del reporte")
        }
        try {
            vozLauncher.launch(intent)
        } catch (e: Exception) {
            onMostrarMensaje("El dictado por voz no está disponible en este dispositivo.", true)
        }
    }

    LaunchedEffect(tipoSeleccionado, caseta?.codigo) {
        regenerarTexto()
    }

    if (reporteAEliminar != null) {
        ConfirmacionBorradoDialog(
            titulo = "Eliminar reporte",
            mensaje = "¿Deseas eliminar este reporte guardado del historial local?",
            onConfirmar = {
                onEliminarReporte(reporteAEliminar!!.id)
                reporteAEliminar = null
            },
            onCancelar = { reporteAEliminar = null }
        )
    }

    if (mostrarAutorizacion) {
        AlertDialog(
            onDismissRequest = { mostrarAutorizacion = false },
            containerColor = CovaSurfaceDark,
            title = { Text("Autorización requerida (Nivel 2)", color = CovaTextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Este reporte es delicado. Revisa el mensaje antes de distribuirlo:",
                        color = CovaTextSecondary, fontSize = 13.sp
                    )
                    Text(mensajeWhatsApp, color = CovaTextPrimary, fontSize = 13.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarAutorizacion = false
                        mostrarSelector = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CovaGreenPrimary)
                ) {
                    Text("Autorizar y elegir destinatario", color = CovaBgDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { mostrarAutorizacion = false }) {
                    Text("Cancelar", color = CovaTextPrimary)
                }
            }
        )
    }

    if (mostrarSelector) {
        SelectorDestinatarioDialog(
            destinatarios = uiState.destinatarios,
            delicado = tipoSeleccionado.delicado,
            onSeleccionar = { dest ->
                mostrarSelector = false
                onRegistrarDistribucion(tipoSeleccionado.code, dest.nombre, mensajeWhatsApp)
                val abierto = abrirWhatsApp(context, mensajeWhatsApp)
                if (abierto) {
                    onMostrarMensaje("WhatsApp abierto con el mensaje preparado. Elige el chat de ${dest.nombre} y confirma el envío.", false)
                } else {
                    onMostrarMensaje("No se pudo abrir WhatsApp. El mensaje quedó registrado como PREPARADO.", true)
                }
            },
            onCancelar = { mostrarSelector = false }
        )
    }

    Scaffold(
        containerColor = CovaBgDark,
        topBar = {
            CovaSubScreenTopBar(
                titulo = "REPORTES",
                subtitulo = caseta?.let { "${it.nombre} · Módulos ${it.modulos}" },
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("TIPO DE REPORTE", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CovaTextSecondary)

            val tipos = TipoReporte.entries
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tipos.chunked(2).forEach { fila ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        fila.forEach { tipo ->
                            TipoChip(tipo, tipoSeleccionado, Modifier.weight(1f)) { tipoSeleccionado = it }
                        }
                        if (fila.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            if (tipoSeleccionado.delicado) {
                Text(
                    "Reporte delicado (Nivel 2): su distribución por WhatsApp pedirá tu autorización.",
                    color = CovaDanger, fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedTextField(
                value = guardiaNombre,
                onValueChange = { guardiaNombre = it },
                label = { Text("Nombre del elemento") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Text("TURNO", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CovaTextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("Diurno", "Nocturno").forEach { opcion ->
                    FilterChip(
                        selected = turno == opcion,
                        onClick = { turno = opcion },
                        label = { Text(opcion) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CovaGreenPrimary,
                            selectedLabelColor = CovaBgDark,
                            containerColor = CovaSurfaceDark,
                            labelColor = CovaTextPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = ubicacion,
                onValueChange = { ubicacion = it },
                label = { Text("Ubicación (opcional, ej. Estacionamiento torre 2)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = detalle,
                onValueChange = {
                    detalle = it
                    detalleCorregido = ""
                },
                label = { Text("Detalle operativo") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            if (sugerencia != null && sugerencia != tipoSeleccionado) {
                OutlinedButton(
                    onClick = { tipoSeleccionado = sugerencia },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Sugerencia del motor: esto parece ${sugerencia.titulo}. Toca para usar ese tipo.",
                        color = CovaNeonCyan, fontSize = 12.sp
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { iniciarDictado() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = null, tint = CovaNeonCyan)
                    Spacer(Modifier.width(6.dp))
                    Text("Dictar", color = CovaTextPrimary, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        detalleCorregido = LocalReportFormatter.corregirRedaccion(detalle)
                        regenerarTexto()
                        onMostrarMensaje("Redacción corregida por el motor local. Tu texto original se conserva al guardar.", false)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = CovaGreenPrimary)
                    Spacer(Modifier.width(6.dp))
                    Text("Corregir", color = CovaTextPrimary, fontWeight = FontWeight.Bold)
                }
            }

            if (detalleCorregido.isNotEmpty()) {
                OutlinedTextField(
                    value = detalleCorregido,
                    onValueChange = { detalleCorregido = it },
                    label = { Text("Detalle corregido (editable)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            }

            if (tipoSeleccionado in tiposConAcciones) {
                OutlinedTextField(
                    value = acciones,
                    onValueChange = { acciones = it },
                    label = { Text("Acciones tomadas") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            }

            OutlinedButton(
                onClick = {
                    regenerarTexto()
                    onMostrarMensaje("Estructura aplicada y redacción ordenada.", false)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Ordenar y aplicar plantilla", color = CovaGreenPrimary, fontWeight = FontWeight.Bold)
            }

            OutlinedTextField(
                value = vistaPreviaEditada,
                onValueChange = { vistaPreviaEditada = it },
                label = { Text("Texto final del reporte (editable)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 7
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        onGuardarReporte(tipoSeleccionado.code, guardiaNombre, turno, vistaPreviaEditada, detalle, ubicacion)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CovaGreenPrimary),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, tint = CovaBgDark)
                    Spacer(Modifier.width(6.dp))
                    Text("Guardar", color = CovaBgDark, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        copiarAlPortapapeles(context, "Reporte COVA", vistaPreviaEditada)
                        onMostrarMensaje("Reporte copiado al portapapeles.", false)
                    },
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = CovaTextPrimary)
                    Spacer(Modifier.width(6.dp))
                    Text("Copiar", color = CovaTextPrimary, fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = { prepararWhatsApp() },
                colors = ButtonDefaults.buttonColors(containerColor = CovaNeonCyan),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = CovaBgDark)
                Spacer(Modifier.width(6.dp))
                Text("Enviar por WhatsApp", color = CovaBgDark, fontWeight = FontWeight.Bold)
            }

            HorizontalDivider(color = CovaBorder)

            Text(
                text = "HISTORIAL DE REPORTES (${uiState.reportes.size})",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = CovaTextSecondary
            )

            if (uiState.reportes.isEmpty()) {
                Text("Aún no hay reportes guardados en este dispositivo.", color = CovaTextSecondary, fontSize = 13.sp)
            } else {
                uiState.reportes.forEach { rep ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CovaSurfaceDark),
                        border = BorderStroke(1.dp, CovaBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${TipoReporte.fromCode(rep.tipo).titulo} · ${rep.casetaNombre}",
                                    color = CovaGreenPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(text = rep.fechaHora, color = CovaTextSecondary, fontSize = 12.sp)
                            }
                            Text(text = rep.contenidoFormateado, color = CovaTextPrimary, fontSize = 13.sp)
                            if (rep.textoOriginal.isNotBlank()) {
                                Text(
                                    text = "Texto original: ${rep.textoOriginal}",
                                    color = CovaTextSecondary, fontSize = 12.sp
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        copiarAlPortapapeles(context, "Reporte COVA", rep.contenidoFormateado)
                                        onMostrarMensaje("Reporte histórico copiado.", false)
                                    }
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copiar")
                                }
                                OutlinedButton(
                                    onClick = { reporteAEliminar = rep }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = CovaDanger, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Eliminar", color = CovaDanger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TipoChip(
    tipo: TipoReporte,
    actual: TipoReporte,
    modifier: Modifier = Modifier,
    onSelect: (TipoReporte) -> Unit
) {
    val selected = tipo == actual
    FilterChip(
        selected = selected,
        onClick = { onSelect(tipo) },
        label = { Text(tipo.titulo, fontSize = 11.sp, maxLines = 1) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = CovaGreenPrimary,
            selectedLabelColor = CovaBgDark,
            containerColor = CovaSurfaceDark,
            labelColor = CovaTextPrimary
        ),
        modifier = modifier
    )
}
