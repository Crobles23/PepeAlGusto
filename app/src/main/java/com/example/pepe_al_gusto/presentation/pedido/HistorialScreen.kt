package com.example.pepe_al_gusto.presentation.pedido

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pepe_al_gusto.domain.model.Pedido
import com.example.pepe_al_gusto.domain.util.Dinero
import com.example.pepe_al_gusto.presentation.components.Encabezado
import com.example.pepe_al_gusto.presentation.components.fechaPedido

// Los precios del historial vienen de las líneas que se guardaron con cada orden.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorialScreen(viewModel: PedidoViewModel, alVer: (Pedido) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { TopAppBar(title = { Encabezado("Historial de entregas") }, windowInsets = WindowInsets(0)) }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).testTag("lista_historial"),
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when {
                state.cargando -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                state.errorCarga != null -> item {
                    Text(state.errorCarga.orEmpty())
                    TextButton(onClick = viewModel::cargar) { Text("Reintentar") }
                }
                state.historial.isEmpty() -> item { Text("Aún no hay pedidos entregados.") }
            }
            items(state.historial, key = { it.id }) { pedido ->
                OutlinedCard(onClick = { alVer(pedido) }, modifier = Modifier.fillMaxWidth().testTag("historial_" + pedido.id)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Pedido #" + pedido.id, style = MaterialTheme.typography.titleMedium)
                        Text(fechaPedido(pedido.fechaEntrega ?: pedido.fechaCreacion),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        for (detalle in pedido.detalles) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(detalle.cantidad.toString() + " × " + detalle.nombreProducto, Modifier.weight(1f))
                                Text(Dinero.mostrar(detalle.subtotalCentimos))
                            }
                        }
                        HorizontalDivider()
                        Text("Cobrado: " + Dinero.mostrar(pedido.totalCentimos),
                            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
