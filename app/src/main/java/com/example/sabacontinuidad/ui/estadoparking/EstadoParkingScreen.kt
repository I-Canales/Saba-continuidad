package com.example.sabacontinuidad.ui.estadoparking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sabacontinuidad.data.Incidente
import com.example.sabacontinuidad.data.Parking
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private val zonaParking = ZoneId.of("America/Santiago")

private val formatoFechaParking = DateTimeFormatter.ofPattern(
    "d MMM yyyy · HH:mm",
    Locale.forLanguageTag("es-CL")
)

@Composable
fun EstadoParkingScreen(
    parking: Parking?,
    parkings: List<Parking>,
    tickets: List<Incidente>,
    cargando: Boolean,
    error: String?,
    aviso: String?,
    alSeleccionarParking: (Parking) -> Unit,
    alVolver: () -> Unit,
    alReintentar: () -> Unit
) {
    val colores = MaterialTheme.colorScheme
    var selectorAbierto by remember { mutableStateOf(false) }

    var ticketAbierto by rememberSaveable(parking?.id) {
        mutableStateOf<String?>(null)
    }

    Scaffold(
        containerColor = colores.surface,
        contentColor = colores.onSurface,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { margen ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(margen)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = alVolver) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver a Inicio"
                    )
                }

                Text(
                    text = "Estado del parking",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(8.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    onClick = { selectorAbierto = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = colores.surface,
                    contentColor = colores.onSurface,
                    border = BorderStroke(1.dp, colores.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(
                                    colores.primary,
                                    RoundedCornerShape(7.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "P",
                                color = colores.onPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = parking?.nombre ?: "Seleccionar estacionamiento",
                            modifier = Modifier.weight(1f),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Cambiar estacionamiento"
                        )
                    }
                }

                DropdownMenu(
                    expanded = selectorAbierto,
                    onDismissRequest = { selectorAbierto = false }
                ) {
                    if (parkings.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("Sin estacionamientos disponibles") },
                            enabled = false,
                            onClick = {}
                        )
                    }

                    parkings.forEach { opcion ->
                        DropdownMenuItem(
                            text = { Text(opcion.nombre) },
                            onClick = {
                                selectorAbierto = false
                                alSeleccionarParking(opcion)
                            }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        text = "Información reportada",
                        fontSize = 12.sp,
                        color = colores.onSurfaceVariant
                    )
                }

                if (cargando) {
                    item {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }

                if (error != null) {
                    item {
                        Column {
                            Text(
                                text = "No se pudieron actualizar los tickets.",
                                color = colores.error
                            )
                            TextButton(onClick = alReintentar) {
                                Text("Reintentar")
                            }
                        }
                    }
                }

                if (!aviso.isNullOrBlank()) {
                    item {
                        Text(
                            text = aviso,
                            fontSize = 13.sp,
                            color = colores.onSurfaceVariant
                        )
                    }
                }

                if (parking == null) {
                    item {
                        Text(
                            text = "Selecciona un estacionamiento para ver sus tickets.",
                            color = colores.onSurfaceVariant
                        )
                    }
                } else if (tickets.isEmpty() && !cargando && error == null) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = colores.surfaceContainer,
                            border = BorderStroke(1.dp, colores.outlineVariant)
                        ) {
                            Text(
                                text = "Todavía no hay tickets para este parking.",
                                modifier = Modifier.padding(16.dp),
                                color = colores.onSurfaceVariant,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                items(items = tickets, key = { it.id }) { ticket ->
                    TarjetaTicketParking(
                        ticket = ticket,
                        abierta = ticketAbierto == ticket.id,
                        alPulsar = {
                            ticketAbierto = if (ticketAbierto == ticket.id) {
                                null
                            } else {
                                ticket.id
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaTicketParking(
    ticket: Incidente,
    abierta: Boolean,
    alPulsar: () -> Unit
) {
    val colores = MaterialTheme.colorScheme
    val oscuro = colores.surface.luminance() < 0.5f

    val fondo = if (oscuro) Color(0xFF412E10) else Color(0xFFFDEBC8)
    val borde = if (oscuro) Color(0xFFBA820B) else Color(0xFFF3B95F)
    val acento = if (oscuro) Color(0xFFFFCA72) else Color(0xFF864200)
    val fecha = remember(ticket.fecha) { formatearFechaParking(ticket.fecha) }

    Surface(
        onClick = alPulsar,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = fondo,
        contentColor = colores.onSurface,
        border = BorderStroke(1.dp, borde)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = acento,
                    modifier = Modifier.size(26.dp)
                )

                Text(
                    text = ticket.equipo,
                    modifier = Modifier.weight(1f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Icon(
                    imageVector = if (abierta) {
                        Icons.Filled.KeyboardArrowUp
                    } else {
                        Icons.Filled.KeyboardArrowDown
                    },
                    contentDescription = if (abierta) "Ocultar detalle" else "Ver detalle"
                )
            }

            Column(
                modifier = Modifier.padding(start = 36.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(text = ticket.problema, fontSize = 14.sp)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccessTime,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(text = fecha, fontSize = 13.sp)
                }

                if (ticket.pendiente) {
                    Text(
                        text = "Pendiente de sincronización",
                        color = acento,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (abierta && ticket.descripcion.isNotBlank()) {
                    Text(text = ticket.descripcion, fontSize = 14.sp)
                }
            }

            if (abierta) {
                HorizontalDivider(color = borde)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Description,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Ticket: ${ticket.id}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

internal fun formatearFechaParking(valor: String): String {
    val fecha = try {
        OffsetDateTime.parse(valor)
            .atZoneSameInstant(zonaParking)
            .toLocalDateTime()
    } catch (_: DateTimeParseException) {
        // Las versiones anteriores guardaban los pendientes con la hora
        // local del dispositivo, sin incluir información de zona horaria.
        try {
            LocalDateTime.parse(valor)
        } catch (_: DateTimeParseException) {
            return valor
        }
    }

    return fecha.format(formatoFechaParking)
}