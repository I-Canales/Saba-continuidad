
package com.example.sabacontinuidad.ui.reporte

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val VerdeExito: Color @Composable get() = MaterialTheme.colorScheme.primary

@Composable
fun ReporteEnviadoScreen(
    ticket: String,
    pendiente: Boolean,
    alVolverInicio: () -> Unit
) {
    // Si se usa el botón Atrás del sistema,
    // se vuelve a Inicio, nunca a S06.
    BackHandler {
        alVolverInicio()
    }

    val fondo = MaterialTheme.colorScheme.background
    val texto = MaterialTheme.colorScheme.onBackground
    val superficie = MaterialTheme.colorScheme.surface
    val borde = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(fondo)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Spacer(Modifier.weight(1f))

        Box(
            modifier = Modifier
                .size(100.dp)
                .background(
                    VerdeExito.copy(alpha = 0.12f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(
                        VerdeExito,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(45.dp)
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        Text(
            text = if (pendiente) {
                "¡Reporte guardado!"
            } else {
                "¡Reporte enviado con éxito!"
            },
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = texto,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = if (pendiente) {
                "Tu reporte quedó guardado en este dispositivo. " +
                        "Se enviará cuando vuelva la conexión."
            } else {
                "Tu incidente fue registrado correctamente. " +
                        "Puedes consultar su estado en Incidentes."
            },
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(35.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = superficie,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                borde
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (pendiente) {
                        "TICKET PENDIENTE"
                    } else {
                        "NÚMERO DE TICKET"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = ticket,
                    fontSize = 17.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = VerdeExito
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = if (pendiente) {
                        "Pendiente de sincronización"
                    } else {
                        "Guarda este número para consultar tu caso."
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.weight(1f))

        Button(
            onClick = alVolverInicio,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = VerdeExito
            )
        ) {
            Text(
                text = "Volver al inicio",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }

        Spacer(Modifier.height(28.dp))
    }
}

