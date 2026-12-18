package com.example.pepe_al_gusto.presentation.pedido

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pepe_al_gusto.domain.model.*
import com.example.pepe_al_gusto.domain.util.Dinero
import com.example.pepe_al_gusto.presentation.components.*

// Lista los pedidos guardados y permite consultar o corregir sus datos.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PedidoScreen(viewModel: PedidoViewModel, alIrALaCarta: () -> Unit) {
    // Selecciona la lista, el formulario o el detalle según el estado del ViewModel.
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.vista == VistaPedido.FORMULARIO) {
        PedidoForm(state, viewModel) {
            viewModel.volver()
            if (state.formulario.id == 0L) alIrALaCarta()
        }
        return
    }
    if (state.vista == VistaPedido.DETALLE) {
        PedidoDetalle(state, viewModel)
        return
    }
    val foco = LocalFocusManager.current
    val focoInicial = remember { FocusRequester() }
    LaunchedEffect(Unit) { focoInicial.requestFocus() }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Encabezado("Pedidos") }, windowInsets = WindowInsets(0)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).focusRequester(focoInicial)
                .focusable().testTag("lista_pedidos"),
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Agrupa la búsqueda y los mensajes de la lista.
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoBusqueda(state.busqueda, viewModel::buscar, "Buscar pedido o cliente", "buscar_pedidos")
                    Text(state.resultados.size.toString() + " de " + state.pedidos.size + " pedidos",
                        style = MaterialTheme.typography.bodySmall)
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    state.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                    when {
                        state.cargando -> LinearProgressIndicator(Modifier.fillMaxWidth())
                        state.errorCarga != null -> {
                            Text(state.errorCarga!!, color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = viewModel::cargar) { Text("Reintentar") }
                        }
                        state.pedidos.isEmpty() -> Text("Aún no hay pedidos registrados.")
                        state.resultados.isEmpty() -> Text("No se encontraron pedidos.")
                    }
                }
            }
            // Presenta el resumen y el total de cada pedido con sus acciones.
            items(state.resultados, key = { it.id }) { pedido ->
                OutlinedCard(Modifier.fillMaxWidth().testTag("pedido_" + pedido.id)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Pedido #" + pedido.id, style = MaterialTheme.typography.titleMedium)
                        Text(pedido.cliente)
                        Text(fechaPedido(pedido.fechaCreacion), style = MaterialTheme.typography.bodySmall)
                        Text(pedido.tipoAtencion.nombre + if (pedido.mesa.isNotEmpty()) " - Mesa " + pedido.mesa else "")
                        Text("Estado: " + pedido.estado.nombre)
                        Text(pedido.cantidadUnidades.toString() + " unidades")
                        Text("Total: " + Dinero.mostrar(pedido.totalCentimos), style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.secondary)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(
                                enabled = !state.procesando, modifier = Modifier.testTag("ver_pedido_" + pedido.id),
                                onClick = { foco.clearFocus(); viewModel.ver(pedido) }
                            ) { Text("Detalle") }
                            if (pedido.estado == EstadoPedido.CREADO) TextButton(
                                enabled = !state.procesando, modifier = Modifier.testTag("editar_pedido_" + pedido.id),
                                onClick = { foco.clearFocus(); viewModel.editar(pedido) }
                            ) { Text("Editar") }
                        }
                    }
                }
            }
        }
    }
}
