package com.cova.esencial.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cova.esencial.ui.theme.*

fun copiarAlPortapapeles(context: Context, etiqueta: String, texto: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(etiqueta, texto)
    clipboard.setPrimaryClip(clip)
}

/**
 * COVA 2.0: abre WhatsApp con el mensaje ya preparado para que el usuario
 * elija el chat o grupo y confirme el envío. Es la vía oficial compatible
 * (Intent de Android); COVA nunca envía solo ni marca el mensaje como
 * enviado: eso lo confirma el usuario en el historial de distribución.
 * Devuelve true si WhatsApp (o un selector de apps) se abrió.
 */
fun abrirWhatsApp(context: Context, texto: String): Boolean {
    val base = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(android.content.Intent.EXTRA_TEXT, texto)
    }
    val paquetes = listOf("com.whatsapp", "com.whatsapp.w4b")
    for (paquete in paquetes) {
        val intent = android.content.Intent(base).setPackage(paquete)
        try {
            context.startActivity(intent)
            return true
        } catch (e: Exception) {
            // Paquete no instalado: se intenta el siguiente o el selector general
        }
    }
    return try {
        val chooser = android.content.Intent.createChooser(base, "Enviar por WhatsApp")
        context.startActivity(chooser)
        true
    } catch (e: Exception) {
        false
    }
}

/**
 * Diálogo reutilizable para elegir el destinatario de una distribución.
 * Solo muestra destinatarios activos que aceptan el nivel indicado
 * (rutinario = Nivel 1, delicado = Nivel 2).
 */
@Composable
fun SelectorDestinatarioDialog(
    destinatarios: List<com.cova.esencial.data.local.entities.DestinatarioEntity>,
    delicado: Boolean,
    onSeleccionar: (com.cova.esencial.data.local.entities.DestinatarioEntity) -> Unit,
    onCancelar: () -> Unit
) {
    val disponibles = destinatarios.filter {
        it.activo && (if (delicado) it.recibeDelicados else it.recibeRutinarios)
    }
    AlertDialog(
        onDismissRequest = onCancelar,
        containerColor = CovaSurfaceDark,
        title = { Text("Enviar a destinatario", color = CovaTextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (disponibles.isEmpty()) {
                    Text(
                        text = if (delicado) {
                            "No hay destinatarios que acepten reportes delicados. Agrega uno en el módulo Distribución."
                        } else {
                            "No hay destinatarios registrados. Agrega uno en el módulo Distribución."
                        },
                        color = CovaTextSecondary
                    )
                } else {
                    disponibles.forEach { dest ->
                        OutlinedButton(
                            onClick = { onSeleccionar(dest) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(dest.nombre, color = CovaGreenPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            OutlinedButton(onClick = onCancelar) {
                Text("Cancelar", color = CovaTextPrimary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CovaSubScreenTopBar(
    titulo: String,
    subtitulo: String? = null,
    onBack: () -> Unit
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = titulo,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = CovaTextPrimary
                )
                if (!subtitulo.isNullOrBlank()) {
                    Text(
                        text = subtitulo,
                        fontSize = 12.sp,
                        color = CovaGreenPrimary
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver a inicio",
                    tint = CovaTextPrimary
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = CovaSurfaceDark
        )
    )
}

@Composable
fun OfflineStatusBadge() {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CovaSurfaceElevated,
        border = BorderStroke(1.dp, CovaGreenPrimary.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(CovaGreenPrimary, CircleShape)
            )
            Text(
                text = "MODO OFFLINE ACTIVO · DATOS LOCALES",
                color = CovaGreenPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun ConfirmacionBorradoDialog(
    titulo: String,
    mensaje: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        containerColor = CovaSurfaceDark,
        title = { Text(titulo, color = CovaTextPrimary, fontWeight = FontWeight.Bold) },
        text = { Text(mensaje, color = CovaTextSecondary) },
        confirmButton = {
            Button(
                onClick = onConfirmar,
                colors = ButtonDefaults.buttonColors(containerColor = CovaDanger)
            ) {
                Text("Eliminar", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onCancelar) {
                Text("Cancelar", color = CovaTextPrimary)
            }
        }
    )
}
