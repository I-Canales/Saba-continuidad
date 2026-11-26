
package com.example.sabacontinuidad.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sabacontinuidad.data.Parking
import com.example.sabacontinuidad.data.ParkingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ParkingViewModel : ViewModel() {

    private val repositorio = ParkingRepository()

    private val _parkings = MutableStateFlow<List<Parking>>(emptyList())
    val parkings: StateFlow<List<Parking>> = _parkings.asStateFlow()

    private val _parkingSeleccionado = MutableStateFlow<Parking?>(null)
    val parkingSeleccionado: StateFlow<Parking?> =
        _parkingSeleccionado.asStateFlow()

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun cargarParkings() {
        viewModelScope.launch {
            _cargando.value = true
            _error.value = null

            try {
                val lista = repositorio.obtenerParkings()
                val parkingId =
                    repositorio.obtenerParkingSeleccionado()

                _parkings.value = lista
                _parkingSeleccionado.value =
                    lista.find { it.id == parkingId }

            } catch (e: Exception) {
                _error.value = e.message
                    ?: "No se pudieron cargar los estacionamientos."
            } finally {
                _cargando.value = false
            }
        }
    }

    fun seleccionarParking(parking: Parking) {
        viewModelScope.launch {
            _cargando.value = true
            _error.value = null

            try {
                repositorio.guardarParking(parking.id)
                _parkingSeleccionado.value = parking
            } catch (e: Exception) {
                _error.value = e.message
                    ?: "No se pudo guardar el estacionamiento."
            } finally {
                _cargando.value = false
            }
        }
    }

    fun limpiarSeleccion() {
        _parkingSeleccionado.value = null
        _parkings.value = emptyList()
        _error.value = null
    }
}


