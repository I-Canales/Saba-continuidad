package com.example.sabacontinuidad.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.sabacontinuidad.ui.ayuda.AyudaAccesoScreen
import com.example.sabacontinuidad.ui.configuraciones.AparienciaScreen
import com.example.sabacontinuidad.ui.configuraciones.ModoTema
import com.example.sabacontinuidad.ui.configuraciones.PerfilScreen
import com.example.sabacontinuidad.ui.escaner.EscanerQrScreen
import com.example.sabacontinuidad.ui.estadoparking.EstadoParkingScreen
import com.example.sabacontinuidad.ui.incidentes.IncBottomBar
import com.example.sabacontinuidad.ui.incidentes.IncidentesScreen
import com.example.sabacontinuidad.ui.incidentes.RegisterManagementScreen
import com.example.sabacontinuidad.ui.incidentes.SupportRequestScreen
import com.example.sabacontinuidad.ui.inicio.InicioScreen
import com.example.sabacontinuidad.ui.login.LoginScreen
import com.example.sabacontinuidad.ui.reporte.ProblemaScreen
import com.example.sabacontinuidad.ui.reporte.ReporteEnviadoScreen
import com.example.sabacontinuidad.ui.reporte.RevisionReporteScreen
import com.example.sabacontinuidad.ui.reporte.SeleccionEquipoScreen
import com.example.sabacontinuidad.ui.supervisor.ResumenPorRolScreen
import com.example.sabacontinuidad.viewmodel.AuthViewModel
import com.example.sabacontinuidad.viewmodel.IncidenteViewModel
import com.example.sabacontinuidad.viewmodel.ParkingViewModel

object Rutas {
    const val LOGIN = "login"
    const val INICIO = "inicio"
    const val AYUDA = "ayuda"
    const val ESTADO_PARKING = "estado_parking"

    const val EQUIPO = "equipo"
    const val PROBLEMA = "problema"
    const val REVISION = "revision"
    const val ESCANER = "escaner"
    const val REPORTE_ENVIADO = "reporte_enviado"

    const val DETALLE_INCIDENTE = "detalle_incidente"
    const val SOLICITAR_SOPORTE = "solicitar_soporte"
    const val REGISTRAR_GESTION = "registrar_gestion"

    const val PERFIL = "perfil"
    const val APARIENCIA = "apariencia"
}

@Composable
fun AppNavigation(
    modo: ModoTema,
    alElegirModo: (ModoTema) -> Unit,
    authVm: AuthViewModel = viewModel(),
    incidenteVm: IncidenteViewModel = viewModel(),
    parkingVm: ParkingViewModel = viewModel()
) {
    val autenticacion by authVm.estado.collectAsState()
    val formulario by incidenteVm.form.collectAsState()
    val parkingSeleccionado by parkingVm.parkingSeleccionado.collectAsState()
    val parkingsDisponibles by parkingVm.parkings.collectAsState()
    val incidentes by incidenteVm.incidentes.collectAsState()
    val cargandoIncidentes by incidenteVm.cargando.collectAsState()
    val errorIncidentes by incidenteVm.errorCarga.collectAsState()
    val avisoIncidentes by incidenteVm.aviso.collectAsState()
    val modoActual by rememberUpdatedState(modo)

    val usuario = autenticacion.usuario
    val usuarioId = autenticacion.usuarioId

    val ticketsDelParking = incidentes.filter {
        it.parkingId == parkingSeleccionado?.id &&
                (!it.pendiente || (usuarioId != null && it.reportadoPor == usuarioId))
    }

    LaunchedEffect(usuario, usuarioId) {
        incidenteVm.limpiar()

        if (usuario != null) {
            parkingVm.cargarParkings()
            incidenteVm.cargarIncidentes()
        } else {
            parkingVm.limpiarSeleccion()
        }
    }

    LaunchedEffect(parkingSeleccionado?.id) {
        incidenteVm.actualizarParkingSeleccionado(parkingSeleccionado?.id)
    }

    autenticacion.mensaje?.let { mensaje ->
        AlertDialog(
            onDismissRequest = { authVm.cerrarMensaje() },
            title = { Text("Acceso a Saba") },
            text = { Text(mensaje) },
            confirmButton = {
                TextButton(onClick = { authVm.cerrarMensaje() }) {
                    Text("Aceptar")
                }
            }
        )
    }

    key(usuario) {
        val nav = rememberNavController()
        var ticketEnviado by rememberSaveable { mutableStateOf("") }
        var reportePendiente by rememberSaveable { mutableStateOf(false) }

        fun abrir(ruta: String) {
            nav.navigate(ruta) {
                launchSingleTop = true
            }
        }

        fun abrirPestana(ruta: String) {
            nav.navigate(ruta) {
                popUpTo(Rutas.INICIO) { inclusive = false }
                launchSingleTop = true
            }
        }

        val volver: () -> Unit = { nav.popBackStack() }

        val navegarBarra: (Int) -> Unit = { indice ->
            when (indice) {
                0 -> abrirPestana(Rutas.INICIO)
                1 -> abrirPestana(Rutas.DETALLE_INCIDENTE)
                2 -> abrirPestana(Rutas.ESTADO_PARKING)
                3 -> abrirPestana(Rutas.PERFIL)
            }
        }

        NavHost(
            navController = nav,
            startDestination = if (usuario == null) Rutas.LOGIN else Rutas.INICIO,
            enterTransition = {
                slideInHorizontally(initialOffsetX = { it / 4 }) + fadeIn()
            },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = {
                slideOutHorizontally(targetOffsetX = { it / 4 }) + fadeOut()
            }
        ) {
            composable(Rutas.AYUDA) {
                AyudaAccesoScreen(alVolver = volver)
            }

            if (usuario == null) {
                composable(Rutas.LOGIN) {
                    LoginScreen(
                        cargando = autenticacion.cargando,
                        alPresionarMicrosoft = { authVm.iniciarSesion() },
                        alPresionarAyuda = { abrir(Rutas.AYUDA) }
                    )
                }
            } else {
                composable(Rutas.INICIO) {
                    InicioScreen(
                        usuario = autenticacion.nombreCuenta ?: "Usuario Microsoft",
                        incidentes = ticketsDelParking,
                        errorCarga = errorIncidentes,
                        aviso = avisoIncidentes,
                        alCerrarAviso = { incidenteVm.cerrarAviso() },
                        alReportar = { abrir(Rutas.EQUIPO) },
                        alEscanear = { abrir(Rutas.ESCANER) },
                        alVerIncidentes = { abrirPestana(Rutas.DETALLE_INCIDENTE) },
                        alVerEstadoParking = { abrir(Rutas.ESTADO_PARKING) },
                        alAbrirConfiguraciones = { abrirPestana(Rutas.PERFIL) },
                        parkingsDisponibles = parkingsDisponibles,
                        parkingSeleccionado = parkingSeleccionado,
                        alSeleccionarParking = { parking ->
                            parkingVm.seleccionarParking(parking)
                        },
                        cargandoIncidentes = cargandoIncidentes
                    )
                }

                composable(Rutas.ESTADO_PARKING) {
                    LaunchedEffect(usuarioId) {
                        incidenteVm.cargarIncidentes()
                    }

                    ResumenPorRolScreen(
                        usuarioId = usuarioId,
                        nombreUsuario = autenticacion.nombreCuenta ?: "Usuario Microsoft",
                        parkingInicialId = parkingSeleccionado?.id,
                        incidentes = incidentes,
                        cargandoTickets = cargandoIncidentes,
                        errorTickets = errorIncidentes,
                        avisoTickets = avisoIncidentes,
                        alVolver = volver,
                        alRecargarTickets = {
                            incidenteVm.cargarIncidentes()
                        },
                        vistaTrabajador = {
                            EstadoParkingScreen(
                                parking = parkingSeleccionado,
                                parkings = parkingsDisponibles,
                                tickets = ticketsDelParking,
                                cargando = cargandoIncidentes,
                                error = errorIncidentes,
                                aviso = avisoIncidentes,
                                alSeleccionarParking = { parking ->
                                    parkingVm.seleccionarParking(parking)
                                },
                                alVolver = volver,
                                alReintentar = {
                                    incidenteVm.cargarIncidentes()
                                }
                            )
                        }
                    )
                }

                composable(Rutas.PERFIL) {
                    PerfilScreen(
                        usuario = usuario,
                        modo = modoActual,
                        alAbrirApariencia = { abrir(Rutas.APARIENCIA) },
                        alAbrirAyuda = { abrir(Rutas.AYUDA) },
                        alCerrarSesion = { authVm.cerrarSesion() },
                        barraInferior = {
                            IncBottomBar(selected = 3, onSelect = navegarBarra)
                        }
                    )
                }

                composable(Rutas.APARIENCIA) {
                    AparienciaScreen(
                        usuario = usuario,
                        modo = modoActual,
                        alElegirModo = alElegirModo,
                        alVolver = volver,
                        barraInferior = {
                            IncBottomBar(selected = 3, onSelect = navegarBarra)
                        }
                    )
                }

                composable(Rutas.EQUIPO) {
                    SeleccionEquipoScreen(
                        codigoActual = formulario.equipo,
                        parkingSeleccionado = parkingSeleccionado?.nombre
                            ?: "Sin estacionamiento seleccionado",
                        parkingId = parkingSeleccionado?.id,
                        alElegirEquipo = { codigo -> incidenteVm.onEquipo(codigo) },
                        alContinuar = { abrir(Rutas.PROBLEMA) },
                        alVolver = volver
                    )
                }

                composable(Rutas.PROBLEMA) {
                    ProblemaScreen(
                        vm = incidenteVm,
                        alCambiarEquipo = volver,
                        alContinuar = { abrir(Rutas.REVISION) },
                        alVolver = volver
                    )
                }

                composable(Rutas.REVISION) {
                    RevisionReporteScreen(
                        parking = parkingSeleccionado?.nombre
                            ?: "Sin estacionamiento seleccionado",
                        nombreReportante = usuario,
                        vm = incidenteVm,
                        alVolver = volver,
                        alEditar = volver,
                        alEnviado = { resultado ->
                            ticketEnviado = resultado.ticket
                            reportePendiente = resultado.pendiente

                            nav.navigate(Rutas.REPORTE_ENVIADO) {
                                popUpTo(Rutas.INICIO) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(Rutas.REPORTE_ENVIADO) {
                    ReporteEnviadoScreen(
                        ticket = ticketEnviado,
                        pendiente = reportePendiente,
                        alVolverInicio = {
                            ticketEnviado = ""
                            reportePendiente = false

                            nav.navigate(Rutas.INICIO) {
                                popUpTo(Rutas.INICIO) { inclusive = true }
                                launchSingleTop = true
                            }

                            incidenteVm.cargarIncidentes()
                        }
                    )
                }

                composable(Rutas.DETALLE_INCIDENTE) {
                    LaunchedEffect(Unit) {
                        incidenteVm.cargarIncidentes()
                    }

                    IncidentesScreen(
                        incidentes = incidentes.filter {
                            usuarioId != null && it.reportadoPor == usuarioId
                        },
                        nombreDelParking = { id ->
                            parkingsDisponibles.firstOrNull { it.id == id }?.nombre ?: id
                        },
                        cargando = cargandoIncidentes,
                        errorCarga = errorIncidentes,
                        aviso = avisoIncidentes,
                        onRegistrarIncidente = { abrir(Rutas.EQUIPO) },
                        onReintentar = { incidenteVm.cargarIncidentes() },
                        onRequestSupport = { abrir(Rutas.SOLICITAR_SOPORTE) },
                        onRegisterAction = { abrir(Rutas.REGISTRAR_GESTION) },
                        onScanQr = { abrir(Rutas.ESCANER) },
                        onNavSelect = navegarBarra
                    )
                }

                composable(Rutas.SOLICITAR_SOPORTE) {
                    SupportRequestScreen(
                        onBack = volver,
                        onOpenIncident = volver,
                        onRegisterManagement = { abrir(Rutas.REGISTRAR_GESTION) }
                    )
                }

                composable(Rutas.REGISTRAR_GESTION) {
                    RegisterManagementScreen(onBack = volver)
                }

                composable(Rutas.ESCANER) {
                    EscanerQrScreen(
                        alLeerCodigo = { codigo ->
                            incidenteVm.onEquipo(codigo)
                            volver()
                        },
                        alVolver = volver
                    )
                }
            }
        }
    }
}