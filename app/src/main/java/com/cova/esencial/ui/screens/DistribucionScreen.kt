package com.cova.esencial.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cova.esencial.data.local.entities.DistribucionEntity
import com.cova.esencial.data.templates.TipoReporte
import com.cova.esencial.ui.components.ConfirmacionBorradoDialog
import com.cova.esencial.ui.components.CovaSubScreenTopBar
import com.cova.esencial.ui.components.abrirWhatsApp
import com.cova.esencial.ui.components.copiarAlPortapapeles
import com.cova.esencial.ui.theme.*
import com.cova.esencial.viewmodel.CovaUiState

/**
 * COVA 2.0 — Módulo DISTRIBUCIÓN.
 * Directorio de destinatarios con niveles (rutinarios / delicados) e
 * historial de mensajes preparados. Un mensaje solo pasa a ENVIADO cuando
 * el usuario lo confirma aquí; abrir WhatsApp no cuenta como envío.
 */
@Composable
fun DistribucionScreen(
    uiState: CovaUiState,
    onGuardarDestinatario: (String, Boolean, Boolean) -> Unit,
    onEliminarDestinatario: (Long) -> Unit,
    onActualizarEstadoDistribucion: (Long, String) -> Unit,
    onEliminarDistribucion: (Long) -> Unit,
    onMostrarMensaje: (String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var nuevoNombre by remember { mutableStateOf("") }
    var nuevoRutinarios by remember { mutableStateOf(true) }
    var nuevoDelicados by remember { mutableStateOf(false) }
    var distribucionAEliminar by remember { mutableStateOf<DistribucionEntity?>(null) }

    if (distribucionAEliminar != null) {
        ConfirmacionBorradoDialog(
            titulo = "Eliminar registro",
            mensaje = "¿Deseas eliminar este registro del historial de distribución?",
            onConfirmar = {
                onEliminarDistribucion(distribucionAEliminar!!.id)
                distribucionAEliminar = null
            },
            onCancelar = { distribucionAEliminar = null }
        )
    }

    Scaffold(
        containerColor = CovaBgDark,
        topBar = {
            CovaSubScreenTopBar(
                titulo = "DISTRIBUCIÓN",
                subtitulo = "WhatsApp · Niveles 1 y 2 con autorización",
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
            Text("DESTINATARIOS HABITUALES", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CovaTextSecondary)

            if (uiState.destinatarios.isEmpty()) {
                Text(
                    "Aún no hay destinatarios. Agrega el primero abajo (ej. Supervisor, Grupo operativo, Administración).",
                    color = CovaTextSecondary, fontSize = 13.sp
                )
            } else {
                uiState.destinatarios.forEach { dest ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CovaSurfaceDark),
                        border = BorderStroke(1.dp, CovaBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dest.nombre, color = CovaTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                val niveles = buildList {
                                    if (dest.recibeRutinarios) add("Nivel 1 · Rutinarios")
                                    if (dest.recibeDelicados) add("Nivel 2 · Delicados")
                                }.joinToString(" · ")
                                Text(niveles, color = CovaGreenPrimary, fontSize = 12.sp)
                            }
                            IconButton(onClick = { onEliminarDestinatario(dest.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar destinatario", tint = CovaDanger)
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = nuevoNombre,
                onValueChange = { nuevoNombre = it },
                label = { Text("Nombre del destinatario o grupo") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = nuevoRutinarios,
                    onCheckedChange = { nuevoRutinarios = it },
                    colors = CheckboxDefaults.colors(checkedColor = CovaGreenPrimary)
                )
                Text("Recibe rutinarios (Nivel 1)", color = CovaTextPrimary, fontSize = 13.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = nuevoDelicados,
                    onCheckedChange = { nuevoDelicados = it },
                    colors = CheckboxDefaults.colors(checkedColor = CovaNeonCyan)
                )
                Text("Recibe delicados (Nivel 2, con autorización)", color = CovaTextPrimary, fontSize = 13.sp)
            }
            Button(
                onClick = {
                    onGuardarDestinatario(nuevoNombre, nuevoRutinarios, nuevoDelicados)
                    nuevoNombre = ""
                    nuevoRutinarios = true
                    nuevoDelicados = false
                },
                colors = ButtonDefaults.buttonColors(containerColor = CovaGreenPrimary),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = CovaBgDark)
                Spacer(Modifier.width(6.dp))
                Text("Agregar destinatario", color = CovaBgDark, fontWeight = FontWeight.Bold)
            }

            HorizontalDivider(color = CovaBorder)

            Text(
                text = "HISTORIAL DE DISTRIBUCIÓN (${uiState.distribuciones.size})",
                fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CovaTextSecondary
            )
            Text(
                "Un mensaje preparado no es un mensaje enviado. Cuando confirmes el envío en WhatsApp, márcalo aquí como ENVIADO.",
                color = CovaTextSecondary, fontSize = 12.sp
            )

            if (uiState.distribuciones.isEmpty()) {
                Text("Todavía no hay mensajes distribuidos.", color = CovaTextSecondary, fontSize = 13.sp)
            } else {
                uiState.distribuciones.forEach { dist ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CovaSurfaceDark),
                        border = BorderStroke(1.dp, CovaBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val tituloTipo = if (dist.tipoReporte == "RECORRIDO") {
                                    "RECORRIDO"
                                } else {
                                    TipoReporte.fromCode(dist.tipoReporte).titulo
                                }
                                Text(
                                    text = "$tituloTipo · ${dist.destinatarioNombre}",
                                    color = CovaGreenPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                val colorEstado = when (dist.estado) {
                                    "ENVIADO" -> CovaGreenPrimary
                                    "ERROR" -> CovaDanger
                                    else -> CovaNeonCyan
                                }
                                Text(dist.estado, color = colorEstado, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Text(dist.fechaHora, color = CovaTextSecondary, fontSize = 12.sp)
                            Text(dist.mensaje, color = CovaTextPrimary, fontSize = 13.sp)
                            if (dist.estado != "ENVIADO") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onActualizarEstadoDistribucion(dist.id, "ENVIADO") }) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = CovaGreenPrimary)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Confirmar enviado", color = CovaGreenPrimary)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val abierto = abrirWhatsApp(context, dist.mensaje)
                                            if (!abierto) {
                                                onMostrarMensaje("No se pudo abrir WhatsApp en este dispositivo.", true)
                                            }
                                        }
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp), tint = CovaNeonCyan)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reabrir", color = CovaNeonCyan)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        copiarAlPortapapeles(context, "Mensaje COVA", dist.mensaje)
                                        onMostrarMensaje("Mensaje copiado al portapapeles.", false)
                                    }
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copiar")
                                }
                                OutlinedButton(onClick = { distribucionAEliminar = dist }) {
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
