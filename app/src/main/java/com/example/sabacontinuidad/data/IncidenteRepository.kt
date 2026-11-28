package com.example.sabacontinuidad.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.sabacontinuidad.data.local.AppDatabase
import com.example.sabacontinuidad.data.local.IncidenteEntity
import com.example.sabacontinuidad.data.local.aEntidad
import com.example.sabacontinuidad.data.local.aModelo
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

data class ResultadoGuardado(
    val ticket: String,
    val pendiente: Boolean
)

class IncidenteRepository(context: Context) {

    private val contexto = context.applicationContext
    private val supabase = SupabaseClientProvider.client
    private val dao = AppDatabase.obtener(contexto).incidenteDao()

    // La app observa los incidentes guardados en Room.
    val incidentes: Flow<List<Incidente>> =
        dao.observarTodos().map { lista ->
            lista.map { it.aModelo() }
        }

    suspend fun sincronizar(): Boolean {
        if (!hayInternet()) return false

        reenviarPendientes()
        descargarYGuardar()

        return true
    }

    suspend fun guardar(
        borrador: IncidenteBorrador
    ): ResultadoGuardado {

        require(borrador.parkingId.isNotBlank()) {
            "Selecciona un estacionamiento antes de registrar."
        }

        val autor = supabase.auth.currentUserOrNull()?.id
            ?: error("Vuelve a iniciar sesión para registrar el ticket.")

        // Este será el ID real del reporte en Supabase.
        val ticket = UUID.randomUUID().toString()

        if (!hayInternet()) {
            dao.upsert(
                IncidenteEntity(
                    id = ticket,
                    equipo = borrador.codigoEquipo.trim(),
                    area = borrador.area,
                    problema = borrador.problema,
                    descripcion = borrador.descripcion.trim(),
                    fecha = Instant.now().toString(),
                    pendiente = true,
                    codigoEquipo = borrador.codigoEquipo.trim(),
                    parkingId = borrador.parkingId,
                    reportadoPor = autor
                )
            )

            return ResultadoGuardado(
                ticket = ticket,
                pendiente = true
            )
        }

        // El incidente se envía usando exactamente este UUID.
        enviarARemoto(
            incidente = borrador,
            ticket = ticket,
            usuarioId = autor
        )

        // La sincronización no debe invalidar un envío exitoso.
        runCatching {
            descargarYGuardar()
        }

        return ResultadoGuardado(
            ticket = ticket,
            pendiente = false
        )
    }

    suspend fun limpiarCache() {
        dao.borrarEnviados()
    }

    private suspend fun reenviarPendientes() {
        val autor = supabase.auth.currentUserOrNull()?.id ?: return

        dao.pendientes().filter { it.reportadoPor == autor }.forEach { pendiente ->
            runCatching {
                val ticket = runCatching {
                    UUID.fromString(pendiente.id).toString()
                }.getOrElse {
                    // Compatibilidad con pendientes antiguos
                    // identificados como "local-...".
                    pendiente.id.removePrefix("local-")
                        .let { valor ->
                            runCatching {
                                UUID.fromString(valor).toString()
                            }.getOrElse {
                                UUID.randomUUID().toString()
                            }
                        }
                }

                enviarARemoto(
                    incidente = IncidenteBorrador(
                        codigoEquipo = pendiente.codigoEquipo,
                        area = pendiente.area,
                        problema = pendiente.problema,
                        descripcion = pendiente.descripcion,
                        parkingId = pendiente.parkingId
                    ),
                    ticket = ticket,
                    usuarioId = autor
                )
            }.onSuccess {
                dao.borrar(pendiente.id)
            }
        }
    }

    private suspend fun descargarYGuardar() {
        val remotos = descargar()

        dao.reemplazarEnviados(
            remotos.map { it.aEntidad() }
        )
    }

    private suspend fun descargar(): List<Incidente> {
        val filas = supabase
            .from("incidentes")
            .select()
            .decodeList<IncidenteFila>()

        if (filas.isEmpty()) return emptyList()

        val equipos = supabase
            .from("equipos")
            .select()
            .decodeList<EquipoFila>()
            .associateBy { it.id }

        return filas.map { fila ->
            val equipo = equipos[fila.equipoId]

            Incidente(
                id = fila.id,
                equipo = equipo?.let {
                    "${it.codigo} · ${it.nombre}"
                } ?: fila.equipoId,
                area = fila.area,
                problema = fila.problema,
                descripcion = fila.descripcion,
                fecha = fila.creadoEn,
                pendiente = false,
                parkingId = fila.parkingId,
                reportadoPor = fila.reportadoPor,
                estado = fila.estado
            )
        }
    }

    private suspend fun enviarARemoto(
        incidente: IncidenteBorrador,
        ticket: String,
        usuarioId: String
    ) {
        val usuarioActual = supabase.auth.currentUserOrNull()?.id
            ?: error(
                "Tu sesión no está activa. " +
                        "Vuelve a iniciar sesión con Microsoft."
            )

        check(usuarioActual == usuarioId) {
            "La cuenta activa ha cambiado."
        }

        // Obtener los equipos registrados en Supabase.
        val equipos = supabase
            .from("equipos")
            .select()
            .decodeList<EquipoFila>()

        // Buscar el equipo que pertenece al parking elegido.
        val equipo = equipos.firstOrNull {
            it.parkingId == incidente.parkingId &&
                    it.codigo.equals(
                        incidente.codigoEquipo.trim(),
                        ignoreCase = true
                    ) &&
                    it.activo
        } ?: error(
            "No se encontró un equipo activo en " +
                    "el estacionamiento seleccionado."
        )

        val areaEquipo = equipo.area

        require(
            areaEquipo in listOf(
                "Norte",
                "Sur",
                "Acceso",
                "Pagos"
            )
        ) {
            "El equipo seleccionado tiene un área no válida."
        }

        // Supabase asigna la fecha de envío y el estado inicial.
        supabase.from("incidentes").insert(
            IncidenteNuevo(
                id = ticket,
                parkingId = incidente.parkingId,
                equipoId = equipo.id,
                reportadoPor = usuarioId,
                area = areaEquipo,
                problema = incidente.problema,
                descripcion = incidente.descripcion.trim()
            )
        )
    }

    private fun hayInternet(): Boolean {
        val cm = contexto.getSystemService(
            Context.CONNECTIVITY_SERVICE
        ) as ConnectivityManager

        val capacidades = cm.getNetworkCapabilities(
            cm.activeNetwork
        ) ?: return false

        return capacidades.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_INTERNET
        ) && capacidades.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_VALIDATED
        )
    }
}

data class IncidenteBorrador(
    val codigoEquipo: String,
    val area: String,
    val problema: String,
    val descripcion: String,
    val parkingId: String
)

@Serializable
private data class IncidenteFila(
    val id: String,

    @SerialName("reportado_por")
    val reportadoPor: String? = null,

    @SerialName("parking_id")
    val parkingId: String,

    @SerialName("equipo_id")
    val equipoId: String,

    val area: String,
    val problema: String,
    val descripcion: String,
    val estado: String? = null,

    @SerialName("creado_en")
    val creadoEn: String
)

@Serializable
private data class EquipoFila(
    val id: String,

    @SerialName("parking_id")
    val parkingId: String,

    val codigo: String,
    val nombre: String,
    val area: String,
    val activo: Boolean = true
)

@Serializable
private data class IncidenteNuevo(
    val id: String,

    @SerialName("parking_id")
    val parkingId: String,

    @SerialName("equipo_id")
    val equipoId: String,

    @SerialName("reportado_por")
    val reportadoPor: String,

    val area: String,
    val problema: String,
    val descripcion: String
)