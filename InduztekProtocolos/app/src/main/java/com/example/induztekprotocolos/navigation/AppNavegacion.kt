package com.example.induztekprotocolos.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.induztekprotocolos.domain.Permiso
import com.example.induztekprotocolos.domain.Rol
import com.example.induztekprotocolos.ui.screens.ClienteScreen
import com.example.induztekprotocolos.ui.screens.HistorialScreen
import com.example.induztekprotocolos.ui.screens.InicioScreen
import com.example.induztekprotocolos.ui.screens.InstrumentosScreen
import com.example.induztekprotocolos.ui.screens.LoginScreen
import com.example.induztekprotocolos.ui.components.BarraInferior
import com.example.induztekprotocolos.ui.screens.NuevaVisitaScreen
import com.example.induztekprotocolos.ui.screens.PerfilScreen
import com.example.induztekprotocolos.ui.screens.PersonalScreen
import com.example.induztekprotocolos.ui.screens.RecuperarClaveScreen
import com.example.induztekprotocolos.ui.screens.ProtocoloScreen
import com.example.induztekprotocolos.ui.screens.RevisionScreen
import com.example.induztekprotocolos.ui.screens.VisitaDetalleScreen
import com.example.induztekprotocolos.ui.screens.VisitasScreen
import com.example.induztekprotocolos.viewmodel.InduztekViewModel
import com.example.induztekprotocolos.viewmodel.InduztekViewModelFactory

private const val DURACION = 320

@Composable
fun AppNavegacion() {
    val contexto = LocalContext.current.applicationContext as Application
    val vm: InduztekViewModel = viewModel(factory = InduztekViewModelFactory(contexto))
    val sesionLista by vm.sesionLista.collectAsStateWithLifecycle()
    val cargando by vm.cargando.collectAsStateWithLifecycle()
    val aviso by vm.aviso.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(aviso) {
        aviso?.let {
            snackbar.showSnackbar(it)
            vm.avisoMostrado()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (sesionLista) {
            Navegador(vm)
        } else {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
        if (cargando) LinearProgressIndicator(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter))
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun Navegador(vm: InduztekViewModel) {
    val navController = rememberNavController()

    val usuario by vm.usuarioActual.collectAsStateWithLifecycle()
    val visitas by vm.visitas.collectAsStateWithLifecycle()
    val instrumentos by vm.instrumentos.collectAsStateWithLifecycle()
    val porRevisar by vm.porRevisar.collectAsStateWithLifecycle()
    val detalle by vm.detalle.collectAsStateWithLifecycle()
    val instalaciones by vm.instalaciones.collectAsStateWithLifecycle()
    val tecnicos by vm.tecnicos.collectAsStateWithLifecycle()
    val equiposPorInstalacion by vm.equiposPorInstalacion.collectAsStateWithLifecycle()
    val historial by vm.historial.collectAsStateWithLifecycle()
    val nombreEquipo by vm.nombreEquipo.collectAsStateWithLifecycle()
    val personal by vm.personal.collectAsStateWithLifecycle()
    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route

    val destinoInicial = remember { if (vm.usuarioActual.value != null) Ruta.Inicio.ruta else Ruta.Login.ruta }

    fun irASeccion(seccion: Seccion) {
        if (seccion == Seccion.INICIO) {
            navController.popBackStack(Ruta.Inicio.ruta, inclusive = false)
        } else {
            navController.navigate(seccion.ruta) {
                popUpTo(Ruta.Inicio.ruta)
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            val actual = usuario
            if (actual != null && Secciones.mostrarBarra(rutaActual, true)) {
                BarraInferior(
                    secciones = Secciones.paraRol(actual.rol),
                    seleccionada = Secciones.deRuta(rutaActual, actual.rol),
                    pendientesRevision = porRevisar.size,
                    onSeleccionar = ::irASeccion
                )
            }
        }
    ) { relleno ->
        NavHost(
            modifier = Modifier.padding(relleno).consumeWindowInsets(relleno),
            navController = navController,
            startDestination = destinoInicial,
            enterTransition = { slideInHorizontally(tween(DURACION)) { it } + fadeIn(tween(DURACION)) },
            exitTransition = { slideOutHorizontally(tween(DURACION)) { -it / 3 } + fadeOut(tween(DURACION)) },
            popEnterTransition = { slideInHorizontally(tween(DURACION)) { -it / 3 } + fadeIn(tween(DURACION)) },
            popExitTransition = { slideOutHorizontally(tween(DURACION)) { it } + fadeOut(tween(DURACION)) }
        ) {
            composable(Ruta.Login.ruta) {
                LoginScreen(
                    onRecuperar = { navController.navigate(Ruta.Recuperar.ruta) },
                    onEntrar = { correo, clave, alTerminar ->
                        vm.iniciarSesion(correo, clave) { resultado ->
                            alTerminar(resultado.error)
                            if (resultado.ok) {
                                navController.navigate(Ruta.Inicio.ruta) { popUpTo(Ruta.Login.ruta) { inclusive = true } }
                            }
                        }
                    }
                )
            }

            composable(Ruta.Recuperar.ruta) {
                RecuperarClaveScreen(
                    onVolver = { navController.navigateUp() },
                    onSolicitar = vm::solicitarRecuperacion,
                    onConfirmar = vm::confirmarRecuperacion,
                    onTerminado = {
                        vm.avisar("Contraseña actualizada. Ya puedes iniciar sesión")
                        navController.popBackStack(Ruta.Login.ruta, inclusive = false)
                    }
                )
            }

            composable(Ruta.Perfil.ruta) {
                val u = usuario ?: return@composable
                PerfilScreen(
                    usuario = u,
                    onGuardar = vm::actualizarPerfil,
                    onCambiarClave = vm::cambiarClave,
                    onCerrarSesion = {
                        vm.cerrarSesion()
                        navController.navigate(Ruta.Login.ruta) { popUpTo(Ruta.Inicio.ruta) { inclusive = true } }
                    }
                )
            }

            composable(Ruta.Personal.ruta) {
                LaunchedEffect(Unit) { vm.cargarPersonal() }
                PersonalScreen(personal = personal, onRegistrar = vm::registrarPersonal)
            }

            composable(Ruta.Inicio.ruta) {
                val u = usuario ?: return@composable
                LaunchedEffect(Unit) { vm.recargar() }
                InicioScreen(
                    usuario = u,
                    pendientesRevision = porRevisar.size,
                    onVisitas = { navController.navigate(Ruta.Visitas.ruta) },
                    onRevision = { navController.navigate(Ruta.Revision.ruta) },
                    onInstrumentos = { navController.navigate(Ruta.Instrumentos.ruta) },
                    onMisEquipos = { navController.navigate(Ruta.MisEquipos.ruta) },
                    onPersonal = { navController.navigate(Ruta.Personal.ruta) },
                    onPerfil = { navController.navigate(Ruta.Perfil.ruta) },
                    onCerrarSesion = {
                        vm.cerrarSesion()
                        navController.navigate(Ruta.Login.ruta) { popUpTo(Ruta.Inicio.ruta) { inclusive = true } }
                    }
                )
            }

            composable(Ruta.Visitas.ruta) {
                LaunchedEffect(Unit) { vm.recargar() }
                VisitasScreen(
                    visitas = visitas,
                    puedeCrear = vm.puede(Permiso.CREAR_VISITA),
                    onVolver = { navController.navigateUp() },
                    onNueva = { navController.navigate(Ruta.NuevaVisita.ruta) },
                    onAbrir = { id -> navController.navigate(Ruta.Visita.crear(id)) }
                )
            }

            composable(Ruta.NuevaVisita.ruta) {
                val u = usuario ?: return@composable
                LaunchedEffect(Unit) { vm.cargarCatalogosDeVisita() }
                NuevaVisitaScreen(
                    usuario = u,
                    instalaciones = instalaciones,
                    tecnicos = tecnicos,
                    onVolver = { navController.navigateUp() },
                    onCrear = vm::crearVisita,
                    onCreada = { id ->
                        navController.navigate(Ruta.Visita.crear(id)) { popUpTo(Ruta.NuevaVisita.ruta) { inclusive = true } }
                    }
                )
            }

            composable(
                route = Ruta.Visita.ruta,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entrada ->
                val id = entrada.arguments?.getLong("id") ?: 0L
                LaunchedEffect(id) { vm.cargarDetalle(id) }
                VisitaDetalleScreen(
                    detalle = detalle?.takeIf { it.visita.id == id },
                    puedeGestionarEquipos = vm.puede(Permiso.GESTIONAR_CLIENTES_EQUIPOS),
                    puedeCerrar = vm.puede(Permiso.CERRAR_VISITA),
                    onVolver = { navController.navigateUp() },
                    onProtocolo = { idEquipo, alError ->
                        vm.abrirProtocolo(id, idEquipo) { r ->
                            val idProtocolo = r.valor
                            if (r.ok && idProtocolo != null) navController.navigate(Ruta.Protocolo.crear(idProtocolo))
                            else r.error?.let(alError)
                        }
                    },
                    onHistorial = { idEquipo -> navController.navigate(Ruta.Historial.crear(idEquipo)) },
                    onRegistrarEquipo = vm::registrarEquipo,
                    onCerrarVisita = { nombre, rut, cargo, alTerminar -> vm.cerrarVisita(id, nombre, rut, cargo, alTerminar) }
                )
            }

            composable(
                route = Ruta.Protocolo.ruta,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entrada ->
                val u = usuario ?: return@composable
                val id = entrada.arguments?.getLong("id") ?: 0L
                ProtocoloScreen(
                    idProtocolo = id,
                    usuario = u,
                    onVolver = { navController.navigateUp() },
                    onHistorial = { idEquipo -> navController.navigate(Ruta.Historial.crear(idEquipo)) }
                )
            }

            composable(
                route = Ruta.Historial.ruta,
                arguments = listOf(navArgument("idEquipo") { type = NavType.LongType })
            ) { entrada ->
                val idEquipo = entrada.arguments?.getLong("idEquipo") ?: 0L
                val esCliente = usuario?.rol == Rol.CLIENTE
                LaunchedEffect(idEquipo) { vm.cargarHistorial(idEquipo) }
                HistorialScreen(
                    nombreEquipo = nombreEquipo,
                    protocolos = historial,
                    onVolver = { navController.navigateUp() },
                    onAbrirProtocolo = if (esCliente) null else ({ id: Long -> navController.navigate(Ruta.Protocolo.crear(id)) })
                )
            }

            composable(Ruta.Revision.ruta) {
                LaunchedEffect(Unit) { vm.recargar() }
                RevisionScreen(
                    pendientes = porRevisar,
                    onVolver = { navController.navigateUp() },
                    onAbrir = { id -> navController.navigate(Ruta.Protocolo.crear(id)) }
                )
            }

            composable(Ruta.Instrumentos.ruta) {
                InstrumentosScreen(
                    instrumentos = instrumentos,
                    puedeGestionar = vm.puede(Permiso.GESTIONAR_INSTRUMENTOS),
                    onVolver = { navController.navigateUp() },
                    onRegistrar = vm::registrarInstrumento
                )
            }

            composable(Ruta.MisEquipos.ruta) {
                val u = usuario ?: return@composable
                LaunchedEffect(u.id) { vm.cargarEquiposDelCliente() }
                ClienteScreen(
                    nombreEmpresa = u.nombre,
                    instalaciones = instalaciones,
                    equiposPorInstalacion = equiposPorInstalacion,
                    onVolver = { navController.navigateUp() },
                    onHistorial = { idEquipo -> navController.navigate(Ruta.Historial.crear(idEquipo)) }
                )
            }
        }
    }
}
