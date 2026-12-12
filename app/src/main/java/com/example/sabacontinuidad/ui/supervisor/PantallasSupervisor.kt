package com.example.sabacontinuidad.ui.supervisor

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.sabacontinuidad.data.SupabaseClientProvider
import com.example.sabacontinuidad.ui.estadoparking.formatearFechaParking
import io.github.jan.supabase.postgrest.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.time.Duration.Companion.seconds

@Serializable
private data class SedePanel(
    val id: String,
    val nombre: String,
    val activos: Int,
    val arreglados: Int = 0,
    @SerialName("confirmado_hoy")
    val confirmadoHoy: Boolean,
    @SerialName("mantenimientos_hoy")
    val mantenimientosHoy: Int,
    val estado: String? = null,
    val impacto: String? = null,
    @SerialName("confirmado_en")
    val confirmadoEn: String? = null,
    val casos: List<CasoPanel> = emptyList(),
    val contactos: List<ContactoPanel> = emptyList()
)

@Serializable
private data class CasoPanel(
    val id: String,
    val equipo: String,
    val problema: String,
    val descripcion: String? = null,
    val estado: String,
    val prioridad: String? = null,
    val accion: String? = null,
    val fecha: String
)

@Serializable
private data class ContactoPanel(
    val nombre: String,
    val cargo: String? = null,
    val telefono: String? = null,
    val correo: String? = null
)

private data class ColoresPanel(
    val fondo: Color,
    val tarjeta: Color,
    val texto: Color,
    val secundario: Color,
    val marca: Color,
    val sobreMarca: Color,
    val borde: Color,
    val neutro: Color,
    val rojo: Color,
    val fondoRojo: Color,
    val ambar: Color,
    val fondoAmbar: Color
)

private val panelClaro = ColoresPanel(
    fondo = Color.White,
    tarjeta = Color.White,
    texto = Color(0xFF14231E),
    secundario = Color(0xFF5E6B65),
    marca = Color(0xFF0E5A47),
    sobreMarca = Color.White,
    borde = Color(0xFFD9E1DD),
    neutro = Color(0xFFEEF2F0),
    rojo = Color(0xFFD32F2F),
    fondoRojo = Color(0xFFFDECEC),
    ambar = Color(0xFFB94A0A),
    fondoAmbar = Color(0xFFFDEBC8)
)

private val panelOscuro = ColoresPanel(
    fondo = Color(0xFF0E1814),
    tarjeta = Color(0xFF15241F),
    texto = Color(0xFFF1F5F3),
    secundario = Color(0xFFB3C0BA),
    marca = Color(0xFF6EE2B5),
    sobreMarca = Color(0xFF0E1814),
    borde = Color(0xFF2B3C36),
    neutro = Color(0xFF1D2E27),
    rojo = Color(0xFFFF8A80),
    fondoRojo = Color(0xFF3D2424),
    ambar = Color(0xFFFFB454),
    fondoAmbar = Color(0xFF3E2E10)
)

@Composable
internal fun AccesosPantallasSupervisor(
    parkingId: String,
    nombreParking: String
) {
    val colores = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
        panelOscuro
    } else {
        panelClaro
    }

    var verIndicadores by rememberSaveable(parkingId) {
        mutableStateOf(false)
    }
    var detalleId by rememberSaveable(parkingId) {
        mutableStateOf<String?>(null)
    }
    var detalleNombre by rememberSaveable(parkingId) {
        mutableStateOf<String?>(null)
    }

    val volver: () -> Unit = {
        if (detalleId != null) {
            detalleId = null
            detalleNombre = null
        } else {
            verIndicadores = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Button(
            onClick = {
                detalleId = parkingId
                detalleNombre = nombreParking
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = colores.marca,
                contentColor = colores.sobreMarca
            )
        ) {
            Text("Ver detalle del parking")
        }

        OutlinedButton(
            onClick = { verIndicadores = true },
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, colores.marca)
        ) {
            Text("Ver indicadores", color = colores.marca)
        }
    }

    if (verIndicadores || detalleId != null) {
        Dialog(
            onDismissRequest = volver,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = false
            )
        ) {
            key(detalleId) {
                PantallaDatosSupervisor(
                    parkingId = detalleId,
                    nombreParking = detalleNombre,
                    colores = colores,
                    alVolver = volver,
                    alAbrirSede = { sede ->
                        detalleId = sede.id
                        detalleNombre = sede.nombre
                    }
                )
            }
        }
    }
}

@Composable
private fun PantallaDatosSupervisor(
    parkingId: String?,
    nombreParking: String?,
    colores: ColoresPanel,
    alVolver: () -> Unit,
    alAbrirSede: (SedePanel) -> Unit
) {
    var intento by remember { mutableIntStateOf(0) }
    var cargando by remember { mutableStateOf(true) }
    var fallo by remember { mutableStateOf(false) }
    var resultado by remember { mutableStateOf<List<SedePanel>?>(null) }

    LaunchedEffect(parkingId, intento) {
        val api = SupabaseClientProvider.client.postgrest

        while (true) {
            cargando = true
            fallo = false

            try {
                val respuesta = if (parkingId == null) {
                    api.rpc("indicadores_tickets_supervisor")
                } else {
                    api.rpc(
                        "datos_vistas_supervisor",
                        buildJsonObject { put("p_sede", parkingId) }
                    )
                }

                resultado = respuesta.decodeList<SedePanel>()
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                fallo = true
            } finally {
                cargando = false
            }

            // S17 se actualiza al abrir o al pulsar Actualizar.
            if (parkingId != null) break

            // S18 vuelve a consultar mientras siga en pantalla.
            delay(15.seconds)
        }
    }

    val filas = resultado
    val sede = filas?.firstOrNull()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colores.fondo,
        contentColor = colores.texto
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = alVolver) {
                    Text("‹  Volver", color = colores.marca)
                }

                TextButton(
                    onClick = { intento++ },
                    enabled = !cargando
                ) {
                    Text(
                        text = "Actualizar",
                        color = if (cargando) colores.secundario else colores.marca
                    )
                }
            }

            Text(
                text = "Saba Continuidad",
                color = colores.marca,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = if (parkingId == null) {
                    "Indicadores"
                } else {
                    sede?.nombre ?: nombreParking ?: "Detalle del parking"
                },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            if (cargando && filas == null) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = colores.marca
                )
            }

            if (fallo) {
                Text(
                    text = if (filas == null) {
                        "No se pudieron cargar los datos. Pulsa Actualizar para reintentar."
                    } else {
                        "No se pudo actualizar. Se muestran los últimos datos recibidos."
                    },
                    color = colores.rojo
                )
            }

            if (filas != null) {
                when {
                    filas.isEmpty() -> Text(
                        text = "No hay parkings disponibles para esta consulta.",
                        color = colores.secundario
                    )

                    parkingId == null -> IndicadoresSupervisorS18(
                        sedes = filas,
                        colores = colores,
                        alAbrirSede = alAbrirSede
                    )

                    sede != null -> DetalleSupervisorS17(
                        sede = sede,
                        colores = colores
                    )
                }
            }
        }
    }
}

@Composable
private fun IndicadoresSupervisorS18(
    sedes: List<SedePanel>,
    colores: ColoresPanel,
    alAbrirSede: (SedePanel) -> Unit
) {
    val totalActivos = sedes.sumOf { it.activos }
    val totalArreglados = sedes.sumOf { it.arreglados }
    val mantenimientosHoy = sedes.sumOf { it.mantenimientosHoy }
    val pendientesConfirmacion = sedes.filterNot { it.confirmadoHoy }
    val confirmadas = sedes.size - pendientesConfirmacion.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Parkings asignados · ${sedes.size}",
                color = colores.secundario,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CifraSupervisor(
                    titulo = "Casos abiertos",
                    valor = totalActivos,
                    fondo = colores.fondoRojo,
                    texto = colores.rojo,
                    modifier = Modifier.weight(1f)
                )

                CifraSupervisor(
                    titulo = "Arreglados",
                    valor = totalArreglados,
                    fondo = colores.neutro,
                    texto = colores.marca,
                    modifier = Modifier.weight(1f)
                )

                CifraSupervisor(
                    titulo = "Mantenimientos hoy",
                    valor = mantenimientosHoy,
                    fondo = colores.fondoAmbar,
                    texto = colores.ambar,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            TarjetaSeccion(colores) {
                Text(
                    text = "Casos por parking",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    color = colores.neutro,
                    contentColor = colores.texto,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Parking",
                            modifier = Modifier.weight(1.5f),
                            style = MaterialTheme.typography.labelMedium
                        )

                        Text(
                            text = "Abiertos",
                            modifier = Modifier.weight(0.8f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium
                        )

                        Text(
                            text = "Arreglados",
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.End,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                sedes.forEach { sede ->
                    Surface(
                        onClick = { alAbrirSede(sede) },
                        modifier = Modifier.fillMaxWidth(),
                        color = colores.tarjeta,
                        contentColor = colores.texto
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1.5f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = colores.marca,
                                    contentColor = colores.sobreMarca,
                                    shape = RoundedCornerShape(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("P", fontWeight = FontWeight.Bold)
                                    }
                                }

                                Text(
                                    text = sede.nombre,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Text(
                                text = sede.activos.toString(),
                                modifier = Modifier.weight(0.8f),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = sede.arreglados.toString(),
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.End,
                                color = colores.marca,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item {
            TarjetaSeccion(colores, fondo = colores.neutro) {
                Text(
                    text = "Calidad de la información",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "$confirmadas de ${sedes.size} parkings " +
                            "tienen una confirmación general de hoy."
                )

                if (pendientesConfirmacion.isNotEmpty()) {
                    Text(
                        text = "Pendientes: " +
                                pendientesConfirmacion.joinToString { it.nombre },
                        color = colores.secundario
                    )
                }

                Text(
                    text = "Sin reportes no equivale a operativo.",
                    color = colores.secundario,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun DetalleSupervisorS17(
    sede: SedePanel,
    colores: ColoresPanel
) {
    var casoSeleccionadoId by rememberSaveable(sede.id) {
        mutableStateOf<String?>(null)
    }
    var verContactos by rememberSaveable(sede.id) {
        mutableStateOf(false)
    }

    val prioritario = sede.casos.firstOrNull()
    val seleccionado = sede.casos.firstOrNull { it.id == casoSeleccionadoId }

    val estado = when (sede.estado) {
        "operativo" -> "Operativo"
        "degradado" -> "Degradado"
        "critico" -> "Crítico"
        else -> "Sin confirmar"
    }

    val colorEstado = when (sede.estado) {
        "critico" -> colores.rojo
        "degradado" -> colores.ambar
        "operativo" -> colores.marca
        else -> colores.secundario
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            TarjetaSeccion(colores) {
                Text("Estado del parking", color = colores.secundario)

                Text(
                    text = estado,
                    color = colorEstado,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                sede.impacto?.takeIf { it.isNotBlank() }?.let {
                    Text(it)
                }

                Text(
                    text = sede.confirmadoEn?.let {
                        "Última confirmación: ${formatearFechaParking(it)}"
                    } ?: "Aún no hay una confirmación general registrada.",
                    color = colores.secundario,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        item {
            TarjetaSeccion(colores) {
                Text("Contactos del parking", fontWeight = FontWeight.Bold)

                val contacto = sede.contactos.firstOrNull()
                Text(
                    text = contacto?.let {
                        listOfNotNull(it.nombre, it.cargo)
                            .filter { parte -> parte.isNotBlank() }
                            .joinToString(" · ")
                    } ?: "Sin contacto registrado.",
                    color = colores.secundario
                )
            }
        }

        item {
            TarjetaSeccion(colores, fondo = colores.fondoAmbar) {
                Text(
                    text = "Próxima acción",
                    fontWeight = FontWeight.Bold,
                    color = colores.ambar
                )

                Text(
                    text = prioritario?.accion?.takeIf { it.isNotBlank() }
                        ?: if (prioritario == null) {
                            "No hay casos activos."
                        } else {
                            "El caso prioritario aún no tiene una próxima acción registrada."
                        }
                )
            }
        }

        item {
            Text(
                text = "Casos abiertos · ${sede.activos}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (sede.casos.isEmpty()) {
            item {
                Text(
                    text = "Esta sede no tiene tickets abiertos ni en revisión.",
                    color = colores.secundario
                )
            }
        }

        items(sede.casos, key = { it.id }) { caso ->
            Surface(
                onClick = { casoSeleccionadoId = caso.id },
                modifier = Modifier.fillMaxWidth(),
                color = colores.tarjeta,
                contentColor = colores.texto,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, colores.borde)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(caso.equipo, fontWeight = FontWeight.Bold)
                    Text(caso.problema)

                    Text(
                        text = textoEstadoCaso(caso),
                        color = colores.secundario,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = formatearFechaParking(caso.fecha),
                        color = colores.secundario,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Button(
                onClick = { casoSeleccionadoId = prioritario?.id },
                enabled = prioritario != null,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colores.marca,
                    contentColor = colores.sobreMarca
                )
            ) {
                Text("Ver caso prioritario")
            }

            OutlinedButton(
                onClick = { verContactos = true },
                enabled = sede.contactos.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Contactar")
            }
        }
    }

    if (seleccionado != null) {
        AlertDialog(
            onDismissRequest = { casoSeleccionadoId = null },
            containerColor = colores.tarjeta,
            titleContentColor = colores.texto,
            textContentColor = colores.texto,
            title = { Text(seleccionado.equipo) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Text(seleccionado.problema, fontWeight = FontWeight.Bold)
                    }
                    item { Text(textoEstadoCaso(seleccionado)) }
                    item { Text(formatearFechaParking(seleccionado.fecha)) }

                    seleccionado.descripcion?.takeIf { it.isNotBlank() }?.let {
                        item { Text(it) }
                    }

                    seleccionado.accion?.takeIf { it.isNotBlank() }?.let {
                        item { Text("Próxima acción: $it") }
                    }

                    item {
                        Text(
                            text = "Ticket: ${seleccionado.id}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { casoSeleccionadoId = null }) {
                    Text("Cerrar", color = colores.marca)
                }
            }
        )
    }

    if (verContactos) {
        DialogoContactosSupervisor(
            contactos = sede.contactos,
            colores = colores,
            cerrar = { verContactos = false }
        )
    }
}

private fun textoEstadoCaso(caso: CasoPanel): String {
    val estado = when (caso.estado) {
        "abierto" -> "Abierto"
        "en_proceso" -> "En revisión"
        else -> "Estado sin confirmar"
    }

    val prioridad = when (caso.prioridad) {
        "critica" -> "Prioridad crítica"
        "alta" -> "Prioridad alta"
        "media" -> "Prioridad media"
        "baja" -> "Prioridad baja"
        else -> "Sin prioridad registrada"
    }

    return "$estado · $prioridad"
}

@Composable
private fun DialogoContactosSupervisor(
    contactos: List<ContactoPanel>,
    colores: ColoresPanel,
    cerrar: () -> Unit
) {
    val contexto = LocalContext.current

    fun abrir(intent: Intent) {
        try {
            contexto.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                contexto,
                "No hay una aplicación disponible para esta acción.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    AlertDialog(
        onDismissRequest = cerrar,
        containerColor = colores.tarjeta,
        titleContentColor = colores.texto,
        textContentColor = colores.texto,
        title = { Text("Contactos del parking") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(contactos) { contacto ->
                    Column {
                        Text(contacto.nombre, fontWeight = FontWeight.Bold)

                        contacto.cargo?.takeIf { it.isNotBlank() }?.let {
                            Text(it, color = colores.secundario)
                        }

                        val telefono = contacto.telefono?.trim().orEmpty()
                        val correo = contacto.correo?.trim().orEmpty()

                        if (telefono.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    abrir(
                                        Intent(
                                            Intent.ACTION_DIAL,
                                            Uri.fromParts("tel", telefono, null)
                                        )
                                    )
                                }
                            ) {
                                Text("Llamar · $telefono", color = colores.marca)
                            }
                        }

                        if (correo.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    abrir(
                                        Intent(
                                            Intent.ACTION_SENDTO,
                                            Uri.fromParts("mailto", correo, null)
                                        )
                                    )
                                }
                            ) {
                                Text("Enviar correo · $correo", color = colores.marca)
                            }
                        }

                        if (telefono.isEmpty() && correo.isEmpty()) {
                            Text(
                                text = "Sin teléfono ni correo registrados.",
                                color = colores.secundario
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = cerrar) {
                Text("Cerrar", color = colores.marca)
            }
        }
    )
}

@Composable
private fun CifraSupervisor(
    titulo: String,
    valor: Int,
    fondo: Color,
    texto: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = fondo,
        contentColor = texto,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = valor.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = titulo,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TarjetaSeccion(
    colores: ColoresPanel,
    fondo: Color = colores.tarjeta,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = fondo,
        contentColor = colores.texto,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, colores.borde)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = contenido
        )
    }
}