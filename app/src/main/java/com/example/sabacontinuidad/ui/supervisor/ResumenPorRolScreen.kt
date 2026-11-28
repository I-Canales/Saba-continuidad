package com.example.sabacontinuidad.ui.supervisor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.sabacontinuidad.data.Incidente
import com.example.sabacontinuidad.data.SupabaseClientProvider
import com.example.sabacontinuidad.ui.estadoparking.formatearFechaParking
import io.github.jan.supabase.postgrest.*
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class SedeSupervisor(
    @SerialName("parking_id")
    val id: String,
    val nombre: String
)

private sealed interface AccesoResumen {
    data object Cargando : AccesoResumen
    data object Trabajador : AccesoResumen
    data object Error : AccesoResumen

    data class Supervisor(
        val sedes: List<SedeSupervisor>
    ) : AccesoResumen
}

private data class TonoResumen(
    val fondo: Color,
    val borde: Color,
    val texto: Color
)

private data class PaletaResumen(
    val fondo: Color,
    val tarjeta: Color,
    val texto: Color,
    val secundario: Color,
    val marca: Color,
    val sobreMarca: Color,
    val abierto: TonoResumen,
    val revision: TonoResumen,
    val neutro: TonoResumen
)

private val resumenClaro = PaletaResumen(
    fondo = Color.White,
    tarjeta = Color.White,
    texto = Color(0xFF14231E),
    secundario = Color(0xFF5E6B65),
    marca = Color(0xFF0E5A47),
    sobreMarca = Color.White,
    abierto = TonoResumen(
        fondo = Color(0xFFFDECEC),
        borde = Color(0xFFF5C2C0),
        texto = Color(0xFFD32F2F)
    ),
    revision = TonoResumen(
        fondo = Color(0xFFFDEBC8),
        borde = Color(0xFFF3B95F),
        texto = Color(0xFFB94A0A)
    ),
    neutro = TonoResumen(
        fondo = Color(0xFFEEF2F0),
        borde = Color(0xFFD9E1DD),
        texto = Color(0xFF5E6B65)
    )
)

private val resumenOscuro = PaletaResumen(
    fondo = Color(0xFF0E1814),
    tarjeta = Color(0xFF15241F),
    texto = Color(0xFFF1F5F3),
    secundario = Color(0xFFB3C0BA),
    marca = Color(0xFF6EE2B5),
    sobreMarca = Color(0xFF0E1814),
    abierto = TonoResumen(
        fondo = Color(0xFF1E1212),
        borde = Color(0xFF71332F),
        texto = Color(0xFFFF8A80)
    ),
    revision = TonoResumen(
        fondo = Color(0xFF3E2E10),
        borde = Color(0xFFC58A1B),
        texto = Color(0xFFFFB454)
    ),
    neutro = TonoResumen(
        fondo = Color(0xFF1D2E27),
        borde = Color(0xFF2B3C36),
        texto = Color(0xFFB3C0BA)
    )
)

@Composable
fun ResumenPorRolScreen(
    usuarioId: String?,
    nombreUsuario: String,
    parkingInicialId: String?,
    incidentes: List<Incidente>,
    cargandoTickets: Boolean,
    errorTickets: String?,
    avisoTickets: String?,
    alVolver: () -> Unit,
    alRecargarTickets: () -> Unit,
    vistaTrabajador: @Composable () -> Unit
) {
    key(usuarioId) {
        var intento by remember { mutableIntStateOf(0) }
        var abrirResumenNormal by remember { mutableStateOf(false) }
        var acceso by remember {
            mutableStateOf<AccesoResumen>(AccesoResumen.Cargando)
        }

        LaunchedEffect(usuarioId, intento) {
            if (usuarioId == null) {
                acceso = AccesoResumen.Error
                return@LaunchedEffect
            }

            acceso = AccesoResumen.Cargando

            try {
                val sedes = SupabaseClientProvider.client.postgrest
                    .rpc("parkings_panel_supervisor")
                    .decodeList<SedeSupervisor>()

                acceso = if (sedes.isEmpty()) {
                    AccesoResumen.Trabajador
                } else {
                    AccesoResumen.Supervisor(sedes)
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                acceso = AccesoResumen.Error
            }
        }

        if (abrirResumenNormal) {
            vistaTrabajador()
        } else {
            when (val resultado = acceso) {
                AccesoResumen.Cargando -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                AccesoResumen.Trabajador -> vistaTrabajador()

                AccesoResumen.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No se pudo consultar tu acceso al resumen.",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(Modifier.height(16.dp))

                        Button(onClick = { intento++ }) {
                            Text("Reintentar")
                        }

                        TextButton(onClick = { abrirResumenNormal = true }) {
                            Text("Ver estado del parking")
                        }

                        TextButton(onClick = alVolver) {
                            Text("Volver")
                        }
                    }
                }

                is AccesoResumen.Supervisor -> {
                    VistaSupervisorScreen(
                        nombreUsuario = nombreUsuario,
                        sedes = resultado.sedes,
                        parkingInicialId = parkingInicialId,
                        incidentes = incidentes,
                        cargando = cargandoTickets,
                        error = errorTickets,
                        aviso = avisoTickets,
                        alVolver = alVolver,
                        alRecargar = alRecargarTickets
                    )
                }
            }
        }
    }
}

@Composable
private fun VistaSupervisorScreen(
    nombreUsuario: String,
    sedes: List<SedeSupervisor>,
    parkingInicialId: String?,
    incidentes: List<Incidente>,
    cargando: Boolean,
    error: String?,
    aviso: String?,
    alVolver: () -> Unit,
    alRecargar: () -> Unit
) {
    val colores = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
        resumenOscuro
    } else {
        resumenClaro
    }

    var parkingElegidoId by rememberSaveable(parkingInicialId) {
        mutableStateOf(parkingInicialId)
    }
    var mostrarListaParkings by rememberSaveable { mutableStateOf(false) }
    var verEnRevision by rememberSaveable { mutableStateOf(false) }

    // Esta pantalla recibe al menos una sede desde la rama Supervisor.
    val sedeActual = sedes.firstOrNull { it.id == parkingElegidoId }
        ?: sedes.first()

    val ticketsDeLaSede = remember(incidentes, sedeActual.id) {
        incidentes.filter { ticket ->
            ticket.parkingId == sedeActual.id && !ticket.pendiente
        }
    }

    val abiertos = ticketsDeLaSede.count { it.estado == "abierto" }
    val enRevision = ticketsDeLaSede.count { it.estado == "en_proceso" }
    val estadoVisible = if (verEnRevision) "en_proceso" else "abierto"

    val ticketsVisibles = remember(ticketsDeLaSede, estadoVisible) {
        ticketsDeLaSede.filter { it.estado == estadoVisible }
    }

    val datosActualizados = !cargando && error == null && aviso.isNullOrBlank()
    val mostrarCifras = datosActualizados || ticketsDeLaSede.isNotEmpty()

    if (mostrarListaParkings) {
        SelectorParkingsResumen(
            sedes = sedes,
            sedeActualId = sedeActual.id,
            colores = colores,
            alSeleccionar = { sede ->
                parkingElegidoId = sede.id
                mostrarListaParkings = false
            },
            alCerrar = { mostrarListaParkings = false }
        )
    }

    Scaffold(
        containerColor = colores.fondo,
        contentColor = colores.texto,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { espacio ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(espacio),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Saba Continuidad",
                        color = colores.marca,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    TextButton(onClick = alVolver) {
                        Text("Volver", color = colores.marca)
                    }
                }

                Text(
                    text = "Vista del supervisor",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                val textoSedes = if (sedes.size == 1) {
                    "1 parking asignado"
                } else {
                    "${sedes.size} parkings asignados"
                }

                Text(
                    text = listOf(nombreUsuario, textoSedes)
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    color = colores.secundario,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = colores.tarjeta,
                    contentColor = colores.texto,
                    border = BorderStroke(1.dp, colores.neutro.borde)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = colores.marca,
                                contentColor = colores.sobreMarca
                            ) {
                                Box(
                                    modifier = Modifier.size(36.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("P", fontWeight = FontWeight.Bold)
                                }
                            }

                            Column {
                                Text(
                                    text = "Parking seleccionado",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colores.secundario
                                )

                                Text(
                                    text = sedeActual.nombre,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { mostrarListaParkings = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colores.marca)
                        ) {
                            Text(
                                text = "Todos los parkings",
                                color = colores.marca,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // S17 y S18 se implementan en PantallasSupervisor.kt.
                        AccesosPantallasSupervisor(
                            parkingId = sedeActual.id,
                            nombreParking = sedeActual.nombre
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IndicadorResumen(
                        titulo = "Abiertos",
                        cantidad = abiertos,
                        mostrarCifra = mostrarCifras,
                        tono = colores.abierto,
                        modifier = Modifier.weight(1f)
                    )

                    IndicadorResumen(
                        titulo = "En revisión",
                        cantidad = enRevision,
                        mostrarCifra = mostrarCifras,
                        tono = colores.revision,
                        modifier = Modifier.weight(1f)
                    )

                    IndicadorResumen(
                        titulo = "Tickets",
                        cantidad = ticketsDeLaSede.size,
                        mostrarCifra = mostrarCifras,
                        tono = colores.neutro,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FiltroResumen(
                        titulo = "Todos",
                        seleccionado = !verEnRevision,
                        colores = colores,
                        alSeleccionar = { verEnRevision = false },
                        modifier = Modifier.weight(1f)
                    )

                    FiltroResumen(
                        titulo = "En revisión",
                        seleccionado = verEnRevision,
                        colores = colores,
                        alSeleccionar = { verEnRevision = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (verEnRevision) {
                            "Tickets en revisión"
                        } else {
                            "Tickets abiertos"
                        },
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    TextButton(
                        onClick = alRecargar,
                        enabled = !cargando
                    ) {
                        Text(
                            text = "Actualizar",
                            color = if (cargando) colores.secundario else colores.marca
                        )
                    }
                }
            }

            if (cargando) {
                item {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = colores.marca
                    )
                }
            }

            if (error != null) {
                item {
                    Text(
                        text = "No se pudieron actualizar los tickets. $error",
                        color = colores.abierto.texto
                    )
                }
            }

            if (!aviso.isNullOrBlank()) {
                item {
                    Text(text = aviso, color = colores.secundario)
                }
            }

            if (ticketsVisibles.isEmpty() && datosActualizados) {
                item {
                    val mensaje = if (verEnRevision) {
                        "No hay tickets en revisión en ${sedeActual.nombre}."
                    } else {
                        "No hay tickets abiertos en ${sedeActual.nombre}."
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = colores.neutro.fondo,
                        contentColor = colores.secundario
                    ) {
                        Text(
                            text = mensaje,
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            items(
                items = ticketsVisibles,
                key = { ticket -> ticket.id }
            ) { ticket ->
                TarjetaTicketResumen(ticket, colores)
            }
        }
    }
}

@Composable
private fun SelectorParkingsResumen(
    sedes: List<SedeSupervisor>,
    sedeActualId: String,
    colores: PaletaResumen,
    alSeleccionar: (SedeSupervisor) -> Unit,
    alCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = alCerrar,
        containerColor = colores.tarjeta,
        titleContentColor = colores.texto,
        textContentColor = colores.texto,
        title = {
            Text("Todos los parkings", fontWeight = FontWeight.Bold)
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(sedes, key = { it.id }) { sede ->
                    val seleccionada = sede.id == sedeActualId

                    Surface(
                        selected = seleccionada,
                        onClick = { alSeleccionar(sede) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = if (seleccionada) colores.marca else colores.neutro.fondo,
                        contentColor = if (seleccionada) colores.sobreMarca else colores.texto
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sede.nombre,
                                modifier = Modifier.weight(1f),
                                fontWeight = if (seleccionada) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                }
                            )

                            if (seleccionada) {
                                Text("✓", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = alCerrar) {
                Text("Cerrar", color = colores.marca)
            }
        }
    )
}

@Composable
private fun IndicadorResumen(
    titulo: String,
    cantidad: Int,
    mostrarCifra: Boolean,
    tono: TonoResumen,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = tono.fondo,
        contentColor = tono.texto,
        border = BorderStroke(1.dp, tono.borde)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = if (mostrarCifra) cantidad.toString() else "—",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = titulo,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun FiltroResumen(
    titulo: String,
    seleccionado: Boolean,
    colores: PaletaResumen,
    alSeleccionar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        selected = seleccionado,
        onClick = alSeleccionar,
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = if (seleccionado) colores.marca else colores.neutro.fondo,
        contentColor = if (seleccionado) colores.sobreMarca else colores.texto
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TarjetaTicketResumen(
    ticket: Incidente,
    colores: PaletaResumen
) {
    var expandida by rememberSaveable(ticket.id) {
        mutableStateOf(false)
    }

    val estado = when (ticket.estado) {
        "abierto" -> "Abierto"
        "en_proceso" -> "En revisión"
        "resuelto" -> "Resuelto"
        "cerrado" -> "Cerrado"
        else -> "Estado sin confirmar"
    }

    val tono = when (ticket.estado) {
        "abierto" -> colores.abierto
        "en_proceso" -> colores.revision
        else -> colores.neutro
    }

    Surface(
        onClick = { expandida = !expandida },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = colores.tarjeta,
        contentColor = colores.texto,
        border = BorderStroke(1.dp, tono.borde)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ticket.equipo,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = tono.fondo,
                    contentColor = tono.texto
                ) {
                    Text(
                        text = estado,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(text = ticket.problema)

            Text(
                text = formatearFechaParking(ticket.fecha),
                color = colores.secundario,
                style = MaterialTheme.typography.bodySmall
            )

            if (expandida) {
                if (ticket.descripcion.isNotBlank()) {
                    Text(text = ticket.descripcion)
                }

                Text(
                    text = "Ticket: ${ticket.id}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.secundario
                )
            }
        }
    }
}