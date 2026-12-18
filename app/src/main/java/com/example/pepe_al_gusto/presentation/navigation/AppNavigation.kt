package com.example.pepe_al_gusto.presentation.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.example.pepe_al_gusto.R
import com.example.pepe_al_gusto.presentation.carta.CartaScreen
import com.example.pepe_al_gusto.presentation.pedido.*
import com.example.pepe_al_gusto.presentation.producto.ProductoScreen
import com.example.pepe_al_gusto.presentation.producto.ProductoViewModel

private enum class Seccion(val ruta: String, val titulo: String, val icono: Int) {
    CARTA("carta", "Carta", R.drawable.ic_carta),
    PRODUCTOS("productos", "Productos", R.drawable.ic_productos),
    PEDIDOS("pedidos", "Pedidos", R.drawable.ic_pedidos),
    EN_CURSO("en_curso", "En curso", R.drawable.ic_en_curso),
    HISTORIAL("historial", "Historial", R.drawable.ic_historial)
}

// La carta y el formulario comparten el borrador de la orden.
@Composable
fun AppNavigation(productos: ProductoViewModel, pedidos: PedidoViewModel) {
    val nav = rememberNavController()
    val entrada by nav.currentBackStackEntryAsState()
    val foco = LocalFocusManager.current
    fun abrir(seccion: Seccion) {
        foco.clearFocus()
        nav.navigate(seccion.ruta) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val colores = NavigationBarItemDefaults.colors(
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedTextColor = MaterialTheme.colorScheme.primary
    )
    Scaffold(
        modifier = Modifier.imePadding(), containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                for (seccion in Seccion.entries) {
                    NavigationBarItem(
                        selected = entrada?.destination?.route == seccion.ruta, onClick = { abrir(seccion) },
                        icon = { Icon(painterResource(seccion.icono), contentDescription = null) },
                        label = { Text(seccion.titulo) }, colors = colores,
                        modifier = Modifier.testTag("nav_" + seccion.ruta)
                    )
                }
            }
        }
    ) { padding ->
        NavHost(nav, startDestination = Seccion.CARTA.ruta,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding)) {
            composable(Seccion.CARTA.ruta) {
                CartaScreen(pedidos, alRevisar = { pedidos.nuevo(); abrir(Seccion.PEDIDOS) })
            }
            composable(Seccion.PRODUCTOS.ruta) { ProductoScreen(productos) }
            composable(Seccion.PEDIDOS.ruta) { PedidoScreen(pedidos) { abrir(Seccion.CARTA) } }
            composable(Seccion.EN_CURSO.ruta) { PedidosEnCursoScreen(pedidos) }
            composable(Seccion.HISTORIAL.ruta) {
                HistorialScreen(pedidos) { pedido -> pedidos.ver(pedido); abrir(Seccion.PEDIDOS) }
            }
        }
    }
}
