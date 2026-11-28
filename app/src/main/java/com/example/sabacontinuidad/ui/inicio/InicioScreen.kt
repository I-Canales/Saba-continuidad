package com.example.sabacontinuidad.ui.inicio

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sabacontinuidad.data.Incidente
import com.example.sabacontinuidad.data.Parking
import com.example.sabacontinuidad.ui.componentes.BarraNavegacion

// Datos de contacto de ejemplo.
private const val TELEFONO_URGENCIA = "999999"
private const val CORREO_URGENCIA = "saba.urgencias@gmail.com"

@Composable
fun InicioScreen(
    usuario: String,
    incidentes: List<Incidente>,
    errorCarga: String?,
    aviso: String?,
    alCerrarAviso: () -> Unit,
    alReportar: () -> Unit,
    alEscanear: () -> Unit = alReportar,
    alVerIncidentes: () -> Unit,
    alVerEstadoParking: () -> Unit,
    alAbrirConfiguraciones: () -> Unit,
    parkingsDisponibles: List<Parking>,
    parkingSeleccionado: Parking?,
    alSeleccionarParking: (Parking) -> Unit,
    cargandoIncidentes: Boolean = false
) {
    val colores = MaterialTheme.colorScheme

    var mostrarSelectorParking by rememberSaveable {
        mutableStateOf(false)
    }

    var mostrarUrgencia by rememberSaveable {
        mutableStateOf(false)
    }

    var busquedaParking by rememberSaveable {
        mutableStateOf("")
    }

    val parkingsFiltrados = parkingsDisponibles.filter { parking ->
        parking.nombre.contains(busquedaParking.trim(), ignoreCase = true)
    }

    Scaffold(
        containerColor = colores.surface,
        contentColor = colores.onSurface,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            BarraInicioSaba(
                seleccionada = 0,
                alSeleccionar = { indice ->
                    when (indice) {
                        1 -> alVerIncidentes()
                        2 -> alVerEstadoParking()
                        3 -> alAbrirConfiguraciones()
                    }
                }
            )
        }
    ) { espacio ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(espacio)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Inicio",
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Hola, $usuario",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Buen turno. Aquí tienes la información de tu parking.",
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    color = colores.onSurfaceVariant
                )
            }

            TarjetaInicio(
                onClick = { mostrarSelectorParking = true }
            ) {
                Row(
                    modifier = Modifier.padding(
                        start = 11.dp,
                        end = 14.dp,
                        top = 9.dp,
                        bottom = 9.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(
                                color = colores.primary,
                                shape = RoundedCornerShape(7.dp)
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
                        text = parkingSeleccionado?.nombre
                            ?: "Seleccionar estacionamiento",
                        modifier = Modifier.weight(1f),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Text("⌄", fontSize = 20.sp)
                }
            }

            TarjetaSeguimientoTicket(
                parkingNombre = parkingSeleccionado?.nombre,
                incidentes = incidentes,
                cargando = cargandoIncidentes,
                errorCarga = errorCarga,
                sinConexion = aviso?.startsWith("Sin conexión") == true
            )

            AccionInicio(
                titulo = "Reportar un problema",
                icono = "⚠️",
                fondo = colores.primary,
                color = colores.onPrimary,
                borde = null,
                onClick = alReportar
            )

            AccionInicio(
                titulo = "Escanear QR",
                icono = "📷",
                color = colores.primary,
                borde = colores.primary,
                centrado = true,
                onClick = alEscanear
            )

            AccionInicio(
                titulo = "Urgencia",
                icono = "📞",
                fondo = colores.errorContainer,
                color = colores.onErrorContainer,
                borde = colores.error,
                centrado = true,
                onClick = { mostrarUrgencia = true }
            )

            errorCarga?.let { mensaje ->
                Text(
                    text = mensaje,
                    fontSize = 13.sp,
                    color = colores.error
                )
            }

            aviso?.let { mensaje ->
                Text(
                    text = mensaje,
                    fontSize = 13.sp,
                    color = colores.onSurfaceVariant
                )

                TextButton(onClick = alCerrarAviso) {
                    Text("Entendido")
                }
            }
        }
    }

    if (mostrarSelectorParking) {
        AlertDialog(
            onDismissRequest = { mostrarSelectorParking = false },
            title = { Text("Seleccionar estacionamiento") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = busquedaParking,
                        onValueChange = { busquedaParking = it },
                        label = { Text("Buscar estacionamiento") },
                        placeholder = { Text("Ej: Plaza de Armas") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "${parkingsFiltrados.size} estacionamientos encontrados"
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 350.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (parkingsFiltrados.isEmpty()) {
                            Text("No se encontraron estacionamientos.")
                        } else {
                            parkingsFiltrados.forEach { parking ->
                                TextButton(
                                    onClick = {
                                        alSeleccionarParking(parking)
                                        busquedaParking = ""
                                        mostrarSelectorParking = false
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = parking.nombre,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarSelectorParking = false }) {
                    Text("Cerrar")
                }
            }
        )
    }

    if (mostrarUrgencia) {
        DialogoUrgenciaInicio(
            onCerrar = { mostrarUrgencia = false }
        )
    }
}

@Composable
private fun DialogoUrgenciaInicio(
    onCerrar: () -> Unit
) {
    val contexto = LocalContext.current
    val colores = MaterialTheme.colorScheme

    fun abrirAplicacion(intent: Intent, mensajeError: String) {
        try {
            contexto.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                contexto,
                mensajeError,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Text(
                text = "Comunícate con nosotros",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Teléfono",
                    style = MaterialTheme.typography.labelLarge,
                    color = colores.onSurfaceVariant
                )

                TextButton(
                    onClick = {
                        abrirAplicacion(
                            intent = Intent(
                                Intent.ACTION_DIAL,
                                Uri.fromParts("tel", TELEFONO_URGENCIA, null)
                            ),
                            mensajeError = "Este dispositivo no tiene una aplicación de teléfono."
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = TELEFONO_URGENCIA,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "Correo electrónico",
                    style = MaterialTheme.typography.labelLarge,
                    color = colores.onSurfaceVariant
                )

                TextButton(
                    onClick = {
                        abrirAplicacion(
                            intent = Intent(
                                Intent.ACTION_SENDTO,
                                Uri.fromParts("mailto", CORREO_URGENCIA, null)
                            ),
                            mensajeError = "Este dispositivo no tiene una aplicación de correo."
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = CORREO_URGENCIA,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCerrar) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
private fun TarjetaSeguimientoTicket(
    parkingNombre: String?,
    incidentes: List<Incidente>,
    cargando: Boolean,
    errorCarga: String?,
    sinConexion: Boolean
) {
    val colores = MaterialTheme.colorScheme

    val ticket = incidentes.firstOrNull {
        !it.pendiente && it.estado == "en_proceso"
    } ?: incidentes.firstOrNull {
        !it.pendiente && it.estado == "abierto"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colores.surfaceContainer,
        contentColor = colores.onSurface,
        border = BorderStroke(1.dp, colores.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Seguimiento del ticket",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            if (parkingNombre != null && ticket != null) {
                val etiquetaEstado = if (ticket.estado == "en_proceso") {
                    "En revisión"
                } else {
                    "Abierto · Pendiente de revisión"
                }

                Text(
                    text = etiquetaEstado,
                    fontWeight = FontWeight.SemiBold,
                    color = colores.primary
                )

                Text(
                    text = ticket.equipo,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = ticket.problema,
                    color = colores.onSurfaceVariant
                )

                Text(
                    text = "Ticket: ${ticket.id}",
                    fontSize = 12.sp,
                    color = colores.onSurfaceVariant
                )
            } else {
                val mensaje = when {
                    parkingNombre == null ->
                        "Selecciona un estacionamiento para ver sus tickets."

                    cargando ->
                        "Cargando el seguimiento del parking…"

                    errorCarga != null ->
                        "No se pudo actualizar el seguimiento de este parking."

                    incidentes.any { it.pendiente } ->
                        "Hay reportes pendientes de sincronización."

                    sinConexion ->
                        "Sin conexión. No hay un ticket en seguimiento guardado para este parking."

                    incidentes.any { it.estado == null } ->
                        "Sincroniza la app para consultar el estado de los tickets."

                    incidentes.isEmpty() ->
                        "Todavía no hay tickets registrados en $parkingNombre."

                    else ->
                        "No hay tickets abiertos o en revisión en $parkingNombre."
                }

                Text(
                    text = mensaje,
                    color = colores.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun BarraInicioSaba(
    seleccionada: Int,
    alSeleccionar: (Int) -> Unit
) {
    BarraNavegacion(
        seleccionada = seleccionada,
        alSeleccionar = alSeleccionar
    )
}

@Composable
private fun TarjetaInicio(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val colores = MaterialTheme.colorScheme

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colores.surface,
        contentColor = colores.onSurface,
        border = BorderStroke(1.dp, colores.outlineVariant),
        content = content
    )
}

@Composable
private fun AccionInicio(
    titulo: String,
    icono: String,
    fondo: Color = MaterialTheme.colorScheme.surface,
    color: Color = MaterialTheme.colorScheme.onSurface,
    borde: Color? = MaterialTheme.colorScheme.outlineVariant,
    centrado: Boolean = false,
    onClick: () -> Unit
) {
    val anchoBorde = if (centrado) 1.5.dp else 1.dp

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = fondo,
        contentColor = color,
        border = borde?.let { BorderStroke(anchoBorde, it) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (centrado) {
                Arrangement.Center
            } else {
                Arrangement.Start
            }
        ) {
            Text(icono, fontSize = 20.sp)
            Spacer(Modifier.width(12.dp))

            Text(
                text = titulo,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )

            if (!centrado) {
                Spacer(Modifier.weight(1f))
                Text(
                    text = "›",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}