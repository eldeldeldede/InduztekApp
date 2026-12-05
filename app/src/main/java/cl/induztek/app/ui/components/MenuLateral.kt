package cl.induztek.app.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import cl.induztek.app.R
import cl.induztek.app.model.Usuario
import cl.induztek.app.ui.theme.Dimens
import kotlinx.coroutines.launch

// =====================================================================
//  MenuLateral.kt — el menú que se abre con el ícono de las tres rayas (el drawer de FormularioScreen
//  en MiRegistro): saludo con el nombre y el rol, y "Cerrar sesión" con confirmación.
//  `contenido` recibe la función para ABRIR el menú (la usa el ícono de la barra superior).
// =====================================================================
// Un ítem del menú: lo que dice, su ícono, a qué ruta lleva y qué hace.
// Cada rol recibe SU lista (la arma AppNavegacion). La ruta sirve para ocultar la opción de la
// pantalla en la que ya se está.
data class AccionMenu(val etiqueta: String, val icono: Int, val ruta: String, val onClick: () -> Unit)

// Lo que necesita el menú de usuario de las demás pantallas (el desplegable de BarraSuperior):
// quién inició sesión, sus acciones según el rol y cómo cerrar sesión.
data class OpcionesMenu(
    val usuario: Usuario,
    val acciones: List<AccionMenu>,
    val onCerrarSesion: () -> Unit
)

@Composable
fun MenuLateral(
    usuario: Usuario,
    estadoMenu: DrawerState,
    onCerrarSesion: () -> Unit,
    acciones: List<AccionMenu> = emptyList(),   // ítems según el rol (perfil, clientes...)
    contenido: @Composable (abrirMenu: () -> Unit) -> Unit
) {
    val scope = rememberCoroutineScope()
    var mostrarDialogo by remember { mutableStateOf(false) }

    // Confirmación antes de cerrar sesión (AlertDialog, como en MiRegistro)
    if (mostrarDialogo) {
        DialogoCerrarSesion(
            onConfirmar = {
                mostrarDialogo = false
                onCerrarSesion()
            },
            onCancelar = { mostrarDialogo = false }
        )
    }

    ModalNavigationDrawer(
        drawerState = estadoMenu,
        drawerContent = {
            ModalDrawerSheet {
                Text(
                    text = stringResource(R.string.saludo, usuario.nombre),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(Dimens.espacioMedio)
                )
                Text(
                    text = usuario.codigoRol.etiqueta,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = Dimens.espacioMedio, bottom = Dimens.espacioMedio)
                )
                HorizontalDivider()
                // Los ítems dependen del rol: para el que no corresponde, el ítem simplemente no existe
                acciones.forEach { accion ->
                    NavigationDrawerItem(
                        label = { Text(accion.etiqueta) },
                        icon = { Icon(painterResource(accion.icono), contentDescription = null) },
                        selected = false,
                        onClick = {
                            scope.launch { estadoMenu.close() }
                            accion.onClick()
                        }
                    )
                }
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.menu_cerrar_sesion)) },
                    icon = { Icon(painterResource(R.drawable.ic_salir), contentDescription = null) },
                    selected = false,
                    onClick = {
                        scope.launch { estadoMenu.close() }
                        mostrarDialogo = true
                    }
                )
            }
        }
    ) {
        contenido { scope.launch { estadoMenu.open() } }
    }
}

// El mismo diálogo de confirmación lo usan el menú lateral y el menú desplegable
@Composable
fun DialogoCerrarSesion(onConfirmar: () -> Unit, onCancelar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.dialogo_titulo)) },
        text = { Text(stringResource(R.string.dialogo_mensaje)) },
        confirmButton = {
            TextButton(onClick = onConfirmar) { Text(stringResource(R.string.menu_cerrar_sesion)) }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text(stringResource(R.string.dialogo_cancelar)) }
        }
    )
}
