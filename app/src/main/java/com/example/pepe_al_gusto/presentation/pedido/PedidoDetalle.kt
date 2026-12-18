package com.example.pepe_al_gusto.presentation.pedido

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.pepe_al_gusto.domain.model.EstadoPedido
import com.example.pepe_al_gusto.domain.util.Dinero
import com.example.pepe_al_gusto.domain.util.coincideBusqueda
import com.example.pepe_al_gusto.presentation.components.*

// Consulta los datos y las líneas de un pedido ya guardado.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PedidoDetalle(state: PedidoState, viewModel: PedidoViewModel) {
    val pedido = state.seleccionado
    var busqueda by rememberSaveable(state.seleccionadoId) { mutableStateOf("") }
    var eliminar by remember { mutableStateOf(false) }
    BackHandler { viewModel.volver() }
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text("Pedido #" + (pedido?.id ?: "")) }, windowInsets = WindowInsets(0),
                navigationIcon = { TextButton(onClick = viewModel::volver) { Text("Volver") } },
                actions = {
                    if (pedido?.estado == EstadoPedido.CREADO) TextButton(
                        enabled = !state.procesando, onClick = { viewModel.editar(pedido) },
                        modifier = Modifier.testTag("editar_pedido_detalle")
                    ) { Text("Editar") }
                }
            )
        },
        // Mantiene visible el total mientras se consultan las líneas del pedido.
        bottomBar = {
            if (pedido != null) Surface(shadowElevation = 2.dp) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("Total: " + Dinero.mostrar(pedido.totalCentimos),
                        style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = { eliminar = true }, enabled = !state.procesando,
                        modifier = Modifier.testTag("eliminar_pedido")) {
                        Text("Eliminar pedido", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (pedido == null) Text("El pedido ya no está registrado.") else {
                        Text(pedido.cliente, style = MaterialTheme.typography.titleLarge)
                        Text("Fecha: " + fechaPedido(pedido.fechaCreacion))
                        Text("Atención: " + pedido.tipoAtencion.nombre)
                        if (pedido.mesa.isNotEmpty()) Text("Mesa: " + pedido.mesa)
                        Text("Estado: " + pedido.estado.nombre)
                        if (pedido.observaciones.isNotBlank()) Text("Observaciones: " + pedido.observaciones)
                        Text(pedido.cantidadUnidades.toString() + " unidades")
                        CampoBusqueda(busqueda, { busqueda = it }, "Buscar producto del pedido", "buscar_detalle_guardado")
                    }
                }
            }
            if (pedido != null) {
                // Busca dentro del detalle guardado por código o nombre del producto.
                val resultados = pedido.detalles.filter {
                    coincideBusqueda(busqueda, it.codigoProducto, it.nombreProducto)
                }
                if (resultados.isEmpty()) item { Text("No se encontraron productos en el detalle.") }
                items(resultados, key = { it.id }) { detalle ->
                    OutlinedCard(Modifier.fillMaxWidth().testTag("linea_guardada_" + detalle.id)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(detalle.nombreProducto, style = MaterialTheme.typography.titleMedium)
                            Text("Código: " + detalle.codigoProducto)
                            Text("Cantidad: " + detalle.cantidad)
                            Text("Precio unitario: " + Dinero.mostrar(detalle.precioUnitarioCentimos))
                            Text("Subtotal: " + Dinero.mostrar(detalle.subtotalCentimos))
                        }
                    }
                }
            }
        }
    }
    if (pedido != null && eliminar) ConfirmarEliminacion(
        "¿Eliminar la orden y sus productos?", { eliminar = false },
        { eliminar = false; viewModel.eliminar(pedido.id) }, titulo = "Eliminar pedido"
    )
}
