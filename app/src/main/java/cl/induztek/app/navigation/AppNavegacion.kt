package cl.induztek.app.navigation

import cl.induztek.app.util.Notificaciones
import androidx.compose.ui.platform.LocalContext
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.os.Build
import android.Manifest
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.induztek.app.ui.components.AlReanudar
import cl.induztek.app.ui.components.AvisoSinSenal
import cl.induztek.app.ui.components.BarraSincronizacion
import androidx.compose.foundation.layout.Column
import cl.induztek.app.ui.components.rememberHayRed
import cl.induztek.app.R
import cl.induztek.app.model.Usuario
import androidx.compose.ui.res.stringResource
import cl.induztek.app.ui.components.AccionMenu
import cl.induztek.app.ui.components.OpcionesMenu
import cl.induztek.app.ui.screens.PerfilScreen
import cl.induztek.app.ui.screens.RecuperarClaveScreen
import cl.induztek.app.ui.screens.ActasScreen
import cl.induztek.app.ui.screens.AltaEquipoScreen
import cl.induztek.app.ui.screens.CambiarClaveScreen
import cl.induztek.app.ui.screens.CierreVisitaScreen
import cl.induztek.app.ui.screens.CrearUsuarioScreen
import cl.induztek.app.model.CodigoRol
import cl.induztek.app.viewmodel.ActasViewModel
import cl.induztek.app.viewmodel.CierreVisitaViewModel
import cl.induztek.app.viewmodel.ClientesViewModel
import cl.induztek.app.viewmodel.TrabajadoresViewModel
import cl.induztek.app.viewmodel.CrearUsuarioViewModel
import cl.induztek.app.viewmodel.InstalacionFormViewModel
import cl.induztek.app.ui.screens.ClientesScreen
import cl.induztek.app.ui.screens.TrabajadoresScreen
import cl.induztek.app.ui.screens.InstalacionFormScreen
import cl.induztek.app.ui.screens.EquiposScreen
import cl.induztek.app.ui.screens.HistorialEquipoScreen
import cl.induztek.app.ui.screens.InstalacionesScreen
import cl.induztek.app.ui.screens.LoginScreen
import cl.induztek.app.ui.screens.MedicionesScreen
import cl.induztek.app.ui.screens.NuevoProtocoloScreen
import cl.induztek.app.viewmodel.MedicionesViewModel
import cl.induztek.app.viewmodel.EquiposViewModel
import cl.induztek.app.viewmodel.HistorialEquipoViewModel
import cl.induztek.app.viewmodel.InstalacionesViewModel
import cl.induztek.app.viewmodel.SesionViewModel

// =====================================================================
//  AppNavegacion.kt — el mapa de pantallas (como AppNavegacion de MiRegistro)
//  ---------------------------------------------------------------------
//  NavHost = el "contenedor" que muestra UNA pantalla a la vez según la ruta actual.
//  navController.navigate("ruta") cambia de pantalla.
//
//  - Las pantallas NO reciben el navController: reciben funciones (onVolver, onVerEquipos...).
//    Así no dependen de la navegación y se pueden previsualizar solas (@Preview).
//  - SesionViewModel se crea UNA vez aquí y guarda quién inició sesión.
//  - Todas las pantallas, salvo el login, exigen un usuario con sesión: si no hay, vuelven al login.
//  - Los ViewModels de lista se crean AQUÍ (viewModel()) para poder pedirles que recarguen los
//    datos cada vez que la pantalla vuelve a mostrarse (AlReanudar).
//
//  Flujo del personal:  instalaciones -> equipos -> nuevo protocolo -> mediciones -> cierre de visita.
// =====================================================================
@Composable
fun AppNavegacion() {
    val navController = rememberNavController()
    val sesionViewModel: SesionViewModel = viewModel()
    val usuarioActual by sesionViewModel.usuarioActual.collectAsStateWithLifecycle()

    // Si hay sesión guardada se entra directo; si no, al login.
    // remember { }: se calcula UNA sola vez al abrir la app. Si cambiara en cada recomposición
    // (al iniciar o cerrar sesión), el NavHost reiniciaría todo el recorrido de pantallas.
    val destinoInicial = remember {
        val usuarioGuardado = sesionViewModel.usuarioActual.value
        when {
            usuarioGuardado == null -> Rutas.LOGIN
            // Si cerró la app sin cambiar la clave temporal, al volver sigue obligado a cambiarla
            usuarioGuardado.debeCambiarContrasena -> Rutas.CAMBIAR_CLAVE
            else -> Rutas.INSTALACIONES
        }
    }

    // Al cerrar sesión (usuarioActual pasa a null) se vuelve al login y se borra el historial de pantallas
    val entradaActual by navController.currentBackStackEntryAsState()
    LaunchedEffect(usuarioActual, entradaActual?.destination?.route) {
        val ruta = entradaActual?.destination?.route
        if (usuarioActual == null && ruta != null && ruta != Rutas.LOGIN && ruta != Rutas.RECUPERAR_CLAVE) irAlLogin(navController)
    }

    // Opciones del menú de usuario (las mismas del menú lateral) para el desplegable de las demás pantallas
    // Se quita la opción de la pantalla actual (si estoy en "Mi perfil", no la ofrece de nuevo)
    val rutaActual = entradaActual?.destination?.route
    val opcionesMenu = usuarioActual?.let { usuario ->
        OpcionesMenu(
            usuario = usuario,
            acciones = accionesDelMenu(usuario, navController).filter { it.ruta != rutaActual },
            onCerrarSesion = { sesionViewModel.cerrarSesion() }
        )
    }

    // Recurso nativo: notificaciones. Desde Android 13 se pide el permiso al personal al iniciar sesión
    // (el cliente solo consulta y no tiene nada que sincronizar). Si lo rechaza, la app sigue funcionando.
    val contexto = LocalContext.current
    val pedirPermisoNotificaciones = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(usuarioActual?.idUsuario) {
        val usuario = usuarioActual
        if (usuario != null && !usuario.esCliente && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !Notificaciones.tienePermiso(contexto)
        ) {
            pedirPermisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Recurso nativo: estado de la red. El aviso se dibuja encima de TODAS las pantallas (abajo).
    val hayRed by rememberHayRed()

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(if (!hayRed) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier)
        ) {
        NavHost(
            navController = navController,
            startDestination = destinoInicial,
            enterTransition = {
                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(350)) + fadeIn(tween(350))
            },
            exitTransition = {
                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(350)) + fadeOut(tween(350))
            },
            popEnterTransition = {
                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(350)) + fadeIn(tween(350))
            },
            popExitTransition = {
                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(350)) + fadeOut(tween(350))
            }
        ) {

            composable(Rutas.LOGIN) {
                LoginScreen(
                    onOlvideClave = { navController.navigate(Rutas.RECUPERAR_CLAVE) },
                    onIngresoExitoso = { usuario ->
                        sesionViewModel.iniciarSesion(usuario)
                        // Con clave temporal -> primero debe cambiarla; si no, entra directo.
                        // popUpTo: el login sale del historial, así "atrás" no vuelve a él
                        val destino = if (usuario.debeCambiarContrasena) Rutas.CAMBIAR_CLAVE else Rutas.INSTALACIONES
                        navController.navigate(destino) {
                            popUpTo(Rutas.LOGIN) { inclusive = true }
                        }
                    }
                )
            }

            // Primer ingreso: cambio obligatorio de la contraseña temporal
            composable(Rutas.CAMBIAR_CLAVE) {
                val usuario = usuarioActual ?: return@composable
                CambiarClaveScreen(
                    usuario = usuario,
                    onClaveCambiada = { actualizado ->
                        sesionViewModel.actualizarUsuario(actualizado)
                        navController.navigate(Rutas.INSTALACIONES) {
                            popUpTo(Rutas.CAMBIAR_CLAVE) { inclusive = true }
                        }
                    },
                    onCerrarSesion = { sesionViewModel.cerrarSesion() }
                )
            }

            // Pública (sin sesión): se abre desde el enlace "¿Olvidaste tu contraseña?" del login
            composable(Rutas.RECUPERAR_CLAVE) {
                RecuperarClaveScreen(
                    onVolver = { navController.popBackStack() },
                    onClaveCambiada = { navController.popBackStack() }
                )
            }

            // Mi perfil: editar nombre/teléfono y llegar al cambio de contraseña voluntario
            composable(Rutas.PERFIL) {
                val usuario = usuarioActual ?: return@composable
                PerfilScreen(
                    usuario = usuario,
                    onVolver = { navController.popBackStack() },
                    menu = opcionesMenu,
                    onUsuarioActualizado = { actualizado -> sesionViewModel.actualizarUsuario(actualizado) },
                    onCambiarClave = { navController.navigate(Rutas.CAMBIAR_CLAVE_VOLUNTARIO) }
                )
            }

            composable(Rutas.CAMBIAR_CLAVE_VOLUNTARIO) {
                val usuario = usuarioActual ?: return@composable
                CambiarClaveScreen(
                    usuario = usuario,
                    obligatorio = false,
                    onClaveCambiada = { navController.popBackStack() },
                    onCerrarSesion = { sesionViewModel.cerrarSesion() },
                    onVolver = { navController.popBackStack() },
                    menu = opcionesMenu
                )
            }

            // Solo el Jefe técnico: si otro rol llegara aquí, vuelve atrás sin mostrar nada
            composable(Rutas.CREAR_USUARIO) {
                val usuario = usuarioActual ?: return@composable
                // El cliente no crea cuentas; Técnico e Ingeniero solo pueden crear clientes; el Jefe crea cualquier rol
                if (usuario.esCliente) {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                    return@composable
                }
                val viewModel: CrearUsuarioViewModel = viewModel()
                LaunchedEffect(usuario.codigoRol) {
                    if (usuario.codigoRol != CodigoRol.JEFE_TECNICO) viewModel.soloClientes()
                }
                CrearUsuarioScreen(jefe = usuario, onVolver = { navController.popBackStack() }, menu = opcionesMenu, viewModel = viewModel)
            }

            composable(Rutas.TRABAJADORES) { entrada ->
                val usuario = usuarioActual ?: return@composable
                if (usuario.codigoRol != CodigoRol.JEFE_TECNICO) {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                    return@composable
                }
                val viewModel: TrabajadoresViewModel = viewModel()
                AlReanudar(entrada) { viewModel.cargar(usuario) }
                TrabajadoresScreen(
                    onVolver = { navController.popBackStack() },
                    menu = opcionesMenu,
                    viewModel = viewModel
                )
            }

            composable(Rutas.CLIENTES) { entrada ->
                val usuario = usuarioActual ?: return@composable
                if (usuario.esCliente) {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                    return@composable
                }
                val viewModel: ClientesViewModel = viewModel()
                AlReanudar(entrada) { viewModel.cargar(usuario) }
                ClientesScreen(
                    onVolver = { navController.popBackStack() },
                    menu = opcionesMenu,
                    onNuevoCliente = { navController.navigate(Rutas.CREAR_USUARIO) },
                    viewModel = viewModel
                )
            }

            composable(
                route = Rutas.INSTALACION_FORM,
                arguments = listOf(navArgument(Rutas.ARG_ID_INSTALACION) { type = NavType.LongType })
            ) { entrada ->
                val usuario = usuarioActual ?: return@composable
                if (usuario.esCliente) {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                    return@composable
                }
                val idInstalacion = entrada.arguments?.getLong(Rutas.ARG_ID_INSTALACION) ?: 0L
                val viewModel: InstalacionFormViewModel = viewModel()
                LaunchedEffect(idInstalacion) { viewModel.cargar(idInstalacion, usuario) }
                InstalacionFormScreen(onVolver = { navController.popBackStack() }, menu = opcionesMenu, viewModel = viewModel)
            }

            composable(Rutas.INSTALACIONES) { entrada ->
                val usuario = usuarioActual ?: return@composable
                val viewModel: InstalacionesViewModel = viewModel()
                AlReanudar(entrada) { viewModel.cargar(usuario) }
                InstalacionesScreen(
                    usuario = usuario,
                    onVerEquipos = { idInstalacion -> navController.navigate(Rutas.equipos(idInstalacion)) },
                    onCerrarSesion = { sesionViewModel.cerrarSesion() },
                    acciones = accionesDelMenu(usuario, navController),
                    onNuevaInstalacion = { navController.navigate(Rutas.instalacionForm()) },
                    onEditarInstalacion = { id -> navController.navigate(Rutas.instalacionForm(id)) },
                    viewModel = viewModel
                )
            }

            // Pantallas con ARGUMENTO: se declara su nombre y tipo, y se lee desde la entrada.
            composable(
                route = Rutas.EQUIPOS,
                arguments = listOf(navArgument(Rutas.ARG_ID_INSTALACION) { type = NavType.LongType })
            ) { entrada ->
                val usuario = usuarioActual ?: return@composable
                val idInstalacion = entrada.arguments?.getLong(Rutas.ARG_ID_INSTALACION) ?: 0L
                val viewModel: EquiposViewModel = viewModel()
                AlReanudar(entrada) { viewModel.cargar(idInstalacion, usuario) }
                EquiposScreen(
                    usuario = usuario,
                    onVolver = { navController.popBackStack() },
                    menu = opcionesMenu,
                    onAltaEquipo = { navController.navigate(Rutas.altaEquipo(idInstalacion)) },
                    onVerHistorial = { idEquipo -> navController.navigate(Rutas.historialEquipo(idEquipo)) },
                    onNuevoProtocolo = { idEquipo -> navController.navigate(Rutas.nuevoProtocolo(idEquipo)) },
                    onEditarEquipo = { idEquipo -> navController.navigate(Rutas.editarEquipo(idEquipo)) },
                    onVerActas = { navController.navigate(Rutas.actas(idInstalacion)) },
                    viewModel = viewModel
                )
            }

            composable(
                route = Rutas.ALTA_EQUIPO,
                arguments = listOf(navArgument(Rutas.ARG_ID_INSTALACION) { type = NavType.LongType })
            ) { entrada ->
                usuarioActual ?: return@composable
                val idInstalacion = entrada.arguments?.getLong(Rutas.ARG_ID_INSTALACION) ?: 0L
                AltaEquipoScreen(
                    idInstalacion = idInstalacion,
                    usuario = usuarioActual,
                    onVolver = { navController.popBackStack() },
                    menu = opcionesMenu,
                    onGuardado = { navController.popBackStack() },
                    // HU-01: el TAG ya existía -> se abre el historial del equipo ya registrado
                    onVerExistente = { idEquipo ->
                        navController.navigate(Rutas.historialEquipo(idEquipo)) {
                            popUpTo(Rutas.ALTA_EQUIPO) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = Rutas.EDITAR_EQUIPO,
                arguments = listOf(navArgument(Rutas.ARG_ID_EQUIPO) { type = NavType.LongType })
            ) { entrada ->
                val usuario = usuarioActual ?: return@composable
                // Solo el Jefe técnico edita equipos (el servidor también lo exige)
                if (usuario.codigoRol != CodigoRol.JEFE_TECNICO) {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                    return@composable
                }
                val idEquipo = entrada.arguments?.getLong(Rutas.ARG_ID_EQUIPO) ?: 0L
                AltaEquipoScreen(
                    idInstalacion = 0L,
                    idEquipo = idEquipo,
                    usuario = usuario,
                    onVolver = { navController.popBackStack() },
                    menu = opcionesMenu,
                    onGuardado = { navController.popBackStack() },
                    onVerExistente = {}
                )
            }

            composable(
                route = Rutas.HISTORIAL_EQUIPO,
                arguments = listOf(navArgument(Rutas.ARG_ID_EQUIPO) { type = NavType.LongType })
            ) { entrada ->
                val usuario = usuarioActual ?: return@composable
                val idEquipo = entrada.arguments?.getLong(Rutas.ARG_ID_EQUIPO) ?: 0L
                val viewModel: HistorialEquipoViewModel = viewModel()
                AlReanudar(entrada) { viewModel.cargar(idEquipo, usuario) }
                HistorialEquipoScreen(
                    usuario = usuario,
                    onVolver = { navController.popBackStack() },
                    menu = opcionesMenu,
                    // El personal puede abrir un protocolo para continuarlo o revisarlo
                    onAbrirProtocolo = { idProtocolo -> navController.navigate(Rutas.mediciones(idProtocolo)) },
                    viewModel = viewModel
                )
            }

            composable(
                route = Rutas.NUEVO_PROTOCOLO,
                arguments = listOf(navArgument(Rutas.ARG_ID_EQUIPO) { type = NavType.LongType })
            ) { entrada ->
                val usuario = usuarioActual ?: return@composable
                val idEquipo = entrada.arguments?.getLong(Rutas.ARG_ID_EQUIPO) ?: 0L
                NuevoProtocoloScreen(
                    idEquipo = idEquipo,
                    usuario = usuario,
                    onVolver = { navController.popBackStack() },
                    menu = opcionesMenu,
                    // Al crear el protocolo se pasa a las mediciones; "atrás" ya no vuelve a este formulario
                    onProtocoloListo = { idProtocolo ->
                        navController.navigate(Rutas.mediciones(idProtocolo)) {
                            popUpTo(Rutas.NUEVO_PROTOCOLO) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = Rutas.MEDICIONES,
                arguments = listOf(navArgument(Rutas.ARG_ID_PROTOCOLO) { type = NavType.LongType })
            ) { entrada ->
                val usuario = usuarioActual ?: return@composable
                val idProtocolo = entrada.arguments?.getLong(Rutas.ARG_ID_PROTOCOLO) ?: 0L
                val viewModel: MedicionesViewModel = viewModel()
                AlReanudar(entrada) { viewModel.cargar(idProtocolo, usuario) }
                MedicionesScreen(
                    onVolver = { navController.popBackStack() },
                    menu = opcionesMenu,
                    onCerrarVisita = { idVisita -> navController.navigate(Rutas.cierreVisita(idVisita)) },
                    viewModel = viewModel
                )
            }

            composable(
                route = Rutas.ACTAS,
                arguments = listOf(navArgument(Rutas.ARG_ID_INSTALACION) { type = NavType.LongType })
            ) { entrada ->
                val usuario = usuarioActual ?: return@composable
                val idInstalacion = entrada.arguments?.getLong(Rutas.ARG_ID_INSTALACION) ?: 0L
                val viewModel: ActasViewModel = viewModel()
                AlReanudar(entrada) { viewModel.cargar(idInstalacion, usuario) }
                ActasScreen(
                    onVolver = { navController.popBackStack() },
                    menu = opcionesMenu,
                    onAbrirVisita = { idVisita -> navController.navigate(Rutas.cierreVisita(idVisita)) },
                    viewModel = viewModel
                )
            }

            composable(
                route = Rutas.CIERRE_VISITA,
                arguments = listOf(navArgument(Rutas.ARG_ID_VISITA) { type = NavType.LongType })
            ) { entrada ->
                val usuario = usuarioActual ?: return@composable
                val idVisita = entrada.arguments?.getLong(Rutas.ARG_ID_VISITA) ?: 0L
                val viewModel: CierreVisitaViewModel = viewModel()
                AlReanudar(entrada) { viewModel.cargar(idVisita, usuario) }
                CierreVisitaScreen(
                    onVolver = { navController.popBackStack() },
                    menu = opcionesMenu,
                    onAbrirProtocolo = { idProtocolo -> navController.navigate(Rutas.mediciones(idProtocolo)) },
                    viewModel = viewModel
                )
            }
        }
        }
        if (usuarioActual != null) BarraSincronizacion(hayRed = hayRed)
        AvisoSinSenal(visible = !hayRed)
    }
}

// Los ítems del menú lateral según el rol (cada rol ve solo lo que le corresponde)
@Composable
private fun accionesDelMenu(usuario: Usuario, navController: NavHostController): List<AccionMenu> = buildList {
    add(AccionMenu(stringResource(R.string.menu_perfil), R.drawable.ic_persona, Rutas.PERFIL) { irDesdeMenu(navController, Rutas.PERFIL) })
    // Clientes: el personal los crea y edita (el Jefe además los desactiva)
    if (!usuario.esCliente) {
        add(AccionMenu(stringResource(R.string.menu_clientes), R.drawable.ic_lista, Rutas.CLIENTES) { irDesdeMenu(navController, Rutas.CLIENTES) })
    }
    if (usuario.codigoRol == CodigoRol.JEFE_TECNICO) {
        add(AccionMenu(stringResource(R.string.menu_trabajadores), R.drawable.ic_persona, Rutas.TRABAJADORES) { irDesdeMenu(navController, Rutas.TRABAJADORES) })
        add(AccionMenu(stringResource(R.string.menu_crear_usuario), R.drawable.ic_agregar, Rutas.CREAR_USUARIO) {
            irDesdeMenu(navController, Rutas.CREAR_USUARIO)
        })
    }
}

// Abre una pantalla del menú. launchSingleTop: si ya está abierta no se apila otra copia encima
private fun irDesdeMenu(navController: NavHostController, ruta: String) {
    navController.navigate(ruta) { launchSingleTop = true }
}

// Vuelve al login y vacía el historial de pantallas (popUpTo(0) = hasta el principio)
private fun irAlLogin(navController: NavHostController) {
    navController.navigate(Rutas.LOGIN) {
        popUpTo(0) { inclusive = true }
    }
}
