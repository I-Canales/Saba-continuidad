package com.example.sabacontinuidad.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.sabacontinuidad.data.AuthRepository
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

data class AuthUiState(
    val cargando: Boolean = true,
    val usuario: String? = null,
    val mensaje: String? = null,
    val nombreCuenta: String? = null,
    val usuarioId: String? = null
)

class AuthViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repositorio = AuthRepository()

    private val _estado = MutableStateFlow(AuthUiState())
    val estado: StateFlow<AuthUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            repositorio.estadoSesion.collect { sesion ->
                when (sesion) {
                    SessionStatus.Initializing -> {
                        _estado.update { it.copy(cargando = true) }
                    }

                    is SessionStatus.Authenticated -> {
                        val cuenta = sesion.session.user

                        _estado.value = AuthUiState(
                            cargando = false,
                            usuario = cuenta?.email
                                ?: cuenta?.id
                                ?: "Usuario Microsoft",
                            usuarioId = cuenta?.id,
                            nombreCuenta = cuenta?.let { obtenerNombreCuenta(it) }
                        )
                    }

                    is SessionStatus.NotAuthenticated -> {
                        _estado.update {
                            it.copy(
                                cargando = false,
                                usuario = null,
                                nombreCuenta = null,
                                usuarioId = null
                            )
                        }
                    }

                    is SessionStatus.RefreshFailure -> {
                        _estado.value = AuthUiState(
                            cargando = false,
                            mensaje = "No se pudo renovar la sesión. " +
                                    "Revisa tu conexión e inicia sesión nuevamente."
                        )
                    }
                }
            }
        }
    }

    private fun obtenerNombreCuenta(cuenta: UserInfo): String? {
        val identidadMicrosoft = cuenta.identities
            .orEmpty()
            .firstOrNull { it.provider.equals("azure", ignoreCase = true) }
            ?.identityData

        val perfiles = listOfNotNull(identidadMicrosoft, cuenta.userMetadata)

        // Primero buscamos el nombre completo que entrega la cuenta.
        for (perfil in perfiles) {
            for (campo in listOf("full_name", "name", "displayName", "display_name")) {
                perfil.texto(campo)?.let { return it }
            }
        }

        // Algunas cuentas entregan el nombre y el apellido por separado.
        for (perfil in perfiles) {
            val nombre = perfil.texto("given_name") ?: perfil.texto("givenName")
            val apellido = perfil.texto("family_name") ?: perfil.texto("surname")

            if (nombre != null) {
                return listOfNotNull(nombre, apellido).joinToString(" ")
            }
        }

        return null
    }

    private fun JsonObject.texto(campo: String): String? {
        val valor = this[campo] as? JsonPrimitive ?: return null
        if (!valor.isString) return null
        return valor.content.trim().takeIf { it.isNotEmpty() }
    }

    fun iniciarSesion() {
        if (_estado.value.cargando) return

        _estado.update {
            it.copy(cargando = true, mensaje = null)
        }

        viewModelScope.launch {
            try {
                repositorio.iniciarSesionMicrosoft()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                reportarErrorLogin(
                    error.message ?: "No se pudo iniciar sesión con Microsoft."
                )
            } finally {
                _estado.update { it.copy(cargando = false) }
            }
        }
    }

    fun cerrarSesion() {
        if (_estado.value.cargando) return

        _estado.update {
            it.copy(cargando = true, mensaje = null)
        }

        viewModelScope.launch {
            try {
                repositorio.cerrarSesion()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _estado.update {
                    it.copy(
                        mensaje = error.message ?: "No se pudo cerrar la sesión."
                    )
                }
            } finally {
                _estado.update { it.copy(cargando = false) }
            }
        }
    }

    fun cerrarMensaje() {
        _estado.update { it.copy(mensaje = null) }
    }

    fun reportarErrorLogin(mensaje: String?) {
        _estado.update {
            it.copy(
                cargando = false,
                mensaje = mensaje ?: "Microsoft no pudo completar el inicio de sesión."
            )
        }
    }
}