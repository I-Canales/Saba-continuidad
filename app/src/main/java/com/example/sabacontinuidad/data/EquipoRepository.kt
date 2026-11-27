
package com.example.sabacontinuidad.data

import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class EquipoParking(
    val id: String,

    @SerialName("parking_id")
    val parkingId: String,

    val codigo: String,
    val nombre: String,
    val area: String,
    val activo: Boolean = true
)

class EquipoRepository {

    private val supabase = SupabaseClientProvider.client

    suspend fun obtenerEquipos(
        parkingId: String
    ): List<EquipoParking> {

        require(parkingId.isNotBlank()) {
            "Debes seleccionar un estacionamiento."
        }

        return supabase
            .from("equipos")
            .select()
            .decodeList<EquipoParking>()
            .filter {
                it.parkingId == parkingId && it.activo
            }
            .sortedBy { it.nombre }
    }
}


