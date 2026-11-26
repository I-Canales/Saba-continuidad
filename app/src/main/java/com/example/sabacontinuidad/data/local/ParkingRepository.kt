
package com.example.sabacontinuidad.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Parking(
    val id: String,
    val codigo: String,
    val nombre: String,
    val activo: Boolean = true
)

@Serializable
data class PreferenciaParking(
    @SerialName("usuario_id")
    val usuarioId: String,

    @SerialName("parking_id")
    val parkingId: String
)

class ParkingRepository {

    private val supabase = SupabaseClientProvider.client

    suspend fun obtenerParkings(): List<Parking> {
        return supabase
            .from("parkings")
            .select()
            .decodeList<Parking>()
            .filter { it.activo }
            .sortedBy { it.nombre }
    }

    suspend fun obtenerParkingSeleccionado(): String? {
        val usuarioId = supabase.auth.currentUserOrNull()?.id
            ?: return null

        return supabase
            .from("usuario_parking_preferencias")
            .select()
            .decodeList<PreferenciaParking>()
            .firstOrNull { it.usuarioId == usuarioId }
            ?.parkingId
    }

    suspend fun guardarParking(parkingId: String) {
        val usuarioId = supabase.auth.currentUserOrNull()?.id
            ?: error("Debes iniciar sesión con Microsoft.")

        supabase
            .from("usuario_parking_preferencias")
            .upsert(
                PreferenciaParking(
                    usuarioId = usuarioId,
                    parkingId = parkingId
                )
            ) {
                onConflict = "usuario_id"
            }
    }
}


