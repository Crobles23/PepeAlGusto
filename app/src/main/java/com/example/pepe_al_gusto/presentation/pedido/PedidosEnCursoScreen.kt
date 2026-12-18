package com.example.pepe_al_gusto.presentation.pedido

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pepe_al_gusto.domain.model.EstadoPedido
import com.example.pepe_al_gusto.presentation.components.Encabezado
import com.example.pepe_al_gusto.presentation.components.fechaPedido

// Muestra a cocina los pedidos pendientes y a qué mesa o cliente corresponde cada uno.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PedidosEnCursoScreen(viewModel: PedidoViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var entregaId by rememberSaveable { mutableStateOf<Long?>(null) }
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { TopAppBar(title = { Encabezado("Pedidos en curso") }, windowInsets = WindowInsets(0)) }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).testTag("lista_en_curso"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when {
                state.cargando -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                state.errorCarga != null -> item {
                    Text(state.errorCarga.orEmpty(), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = viewModel::cargar) { Text("Reintentar") }
                }
                state.enCurso.isEmpty() -> item { Text("Aún no hay pedidos en curso.") }
            }
            state.errorDespacho?.let {
                item { Text(it, color = MaterialTheme.colorScheme.error) }
            }
            items(state.enCurso.asReversed(), key = { it.id }) { pedido ->
                val listo = pedido.estado == EstadoPedido.LISTO
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("en_curso_" + pedido.id),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Pedido #" + pedido.id, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                            Surface(
                                shape = MaterialTheme.shapes.extraLarge,
                                color = if (listo) MaterialTheme.colorScheme.tertiaryContainer
                                    else MaterialTheme.colorScheme.primaryContainer,
                                contentColor = if (listo) MaterialTheme.colorScheme.onTertiaryContainer
                                    else MaterialTheme.colorScheme.onPrimaryContainer
                            ) {
                                Text(
                                    if (listo) "Listo" else "En preparación",
                                    Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        Text(pedido.cliente, style = MaterialTheme.typography.titleMedium)
                        Text(
                            pedido.tipoAtencion.nombre + if (pedido.mesa.isNotEmpty()) " · Mesa " + pedido.mesa else "",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(fechaPedido(pedido.fechaCreacion), style = MaterialTheme.typography.bodySmall)
                        if (pedido.observaciones.isNotBlank()) Text("Observaciones: " + pedido.observaciones)
                        HorizontalDivider()
                        for (detalle in pedido.detalles) {
                            Text(detalle.cantidad.toString() + " × " + detalle.nombreProducto)
                        }
                        Button(
                            onClick = { if (listo) entregaId = pedido.id else viewModel.marcarListo(pedido.id) },
                            enabled = !state.procesando,
                            modifier = Modifier.fillMaxWidth()
                                .testTag((if (listo) "entregar_" else "marcar_listo_") + pedido.id)
                        ) { Text(if (listo) "Marcar como entregado" else "Marcar como listo") }
                    }
                }
            }
        }
    }
    // Solo las órdenes entregadas salen de la cola y aparecen en el historial.
    entregaId?.let { id ->
        AlertDialog(
            onDismissRequest = { entregaId = null },
            title = { Text("¿Registrar la entrega?") },
            text = { Text("El pedido #$id aparecerá en el historial.") },
            dismissButton = { TextButton(onClick = { entregaId = null }) { Text("Cancelar") } },
            confirmButton = {
                TextButton(
                    onClick = { entregaId = null; viewModel.entregar(id) },
                    enabled = !state.procesando,
                    modifier = Modifier.testTag("confirmar_entregar")
                ) { Text("Confirmar") }
            }
        )
    }
}
