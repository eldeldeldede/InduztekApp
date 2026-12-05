package cl.induztek.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import cl.induztek.app.R

// =====================================================================
//  BarraSuperior.kt — la barra de arriba que comparten todas las pantallas.
//  - onVolver: flecha a la izquierda para volver a la pantalla anterior.
//  - onAbrirMenu: ícono de tres rayas a la izquierda que abre el menú lateral (solo en el inicio).
//  - menu: ícono de usuario a la derecha que despliega las mismas opciones del menú lateral
//    (perfil, clientes, cerrar sesión...) en las demás pantallas.
// =====================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(
    titulo: String,
    onVolver: (() -> Unit)? = null,
    onAbrirMenu: (() -> Unit)? = null,
    menu: OpcionesMenu? = null
) {
    TopAppBar(
        title = { Text(titulo) },
        navigationIcon = {
            if (onVolver != null) {
                IconButton(onClick = onVolver) {
                    Icon(
                        painter = painterResource(R.drawable.ic_volver),
                        contentDescription = stringResource(R.string.cd_volver)
                    )
                }
            } else if (onAbrirMenu != null) {
                IconButton(onClick = onAbrirMenu) {
                    Icon(
                        painter = painterResource(R.drawable.ic_menu),
                        contentDescription = stringResource(R.string.cd_menu)
                    )
                }
            }
        },
        actions = {
            if (menu != null) MenuDesplegable(menu)
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

// El menú que cae bajo el ícono de usuario. Box: el DropdownMenu se ancla al botón que lo contiene.
@Composable
private fun MenuDesplegable(menu: OpcionesMenu) {
    var abierto by remember { mutableStateOf(false) }
    var confirmarSalida by remember { mutableStateOf(false) }
    var accionesVisibles by remember { mutableStateOf(menu.acciones) }

    Box {
        IconButton(onClick = {
            accionesVisibles = menu.acciones
            abierto = true
        }) {
            Icon(
                painter = painterResource(R.drawable.ic_persona),
                contentDescription = stringResource(R.string.cd_menu_usuario)
            )
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            // Encabezado: quién inició sesión y su rol (no se puede pulsar)
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.saludo, menu.usuario.nombre) + "\n" + menu.usuario.codigoRol.etiqueta,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                onClick = {},
                enabled = false
            )
            HorizontalDivider()
            // Las mismas acciones del menú lateral, según el rol
            accionesVisibles.forEach { accion ->
                DropdownMenuItem(
                    text = { Text(accion.etiqueta) },
                    leadingIcon = { Icon(painterResource(accion.icono), contentDescription = null) },
                    onClick = {
                        abierto = false
                        accion.onClick()
                    }
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_cerrar_sesion)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_salir), contentDescription = null) },
                onClick = {
                    abierto = false
                    confirmarSalida = true
                }
            )
        }
    }

    if (confirmarSalida) {
        DialogoCerrarSesion(
            onConfirmar = {
                confirmarSalida = false
                menu.onCerrarSesion()
            },
            onCancelar = { confirmarSalida = false }
        )
    }
}
