package com.example.pepe_al_gusto.presentation.pedido

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.pepe_al_gusto.domain.model.*
import com.example.pepe_al_gusto.domain.util.Dinero
import com.example.pepe_al_gusto.presentation.components.*

// Formulario que edita la cabecera y las líneas de un pedido antes de guardarlo.
@Composable
fun PedidoForm(state: PedidoState, viewModel: PedidoViewModel, alVolver: () -> Unit) {
    val form = state.formulario
    val habilitado = !state.procesando
    val foco = LocalFocusManager.current
    // Pide confirmación antes de quitar una línea del pedido.
    var quitarDetalle by remember { mutableStateOf<DetallePedido?>(null) }

    // Conecta los datos de atención con el borrador y muestra el total del pedido.
    FormularioBase(
        titulo = if (form.id == 0L) "Registrar pedido" else "Editar pedido #" + form.id,
        procesando = state.procesando, error = state.error,
        alVolver = alVolver, alGuardar = viewModel::guardar, tagGuardar = "guardar_pedido",
        total = Dinero.mostrar(form.totalCentimos),
        textoGuardar = if (form.id == 0L) "Registrar orden" else "Guardar cambios"
    ) {
        CampoTexto(form.cliente, { viewModel.cambiarFormulario(form.copy(cliente = it)) },
            "Cliente o referencia", "pedido_cliente", habilitado)
        CampoSeleccion(
            form.tipoAtencion.nombre, "Tipo de atención", TipoAtencion.entries.map { it.name to it.nombre },
            { viewModel.cambiarFormulario(form.copy(tipoAtencion = TipoAtencion.valueOf(it))) },
            "pedido_atencion", habilitado
        )
        if (form.tipoAtencion == TipoAtencion.LOCAL) {
            CampoTexto(form.mesa, { viewModel.cambiarFormulario(form.copy(mesa = it)) },
                "Mesa", "pedido_mesa", habilitado)
        }
        CampoTexto(form.observaciones, { viewModel.cambiarFormulario(form.copy(observaciones = it)) },
            "Observaciones (opcional)", "pedido_observaciones", habilitado, variasLineas = true)
        // Separa los datos del cliente de los productos que forman el pedido.
        HorizontalDivider()
        Text("Detalle del pedido", style = MaterialTheme.typography.titleMedium)
        if (form.detalles.isEmpty()) Text("El pedido está vacío. Vuelve a la carta para agregar productos.")
        // Muestra las cantidades y el subtotal de los platos elegidos en la carta.
        form.detalles.forEach { detalle ->
            Card(
                Modifier.fillMaxWidth().testTag("detalle_" + detalle.productoId),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        val foto = state.productos.find { it.id == detalle.productoId }?.imagen.orEmpty()
                        ImagenProducto(
                            foto, "Foto de " + detalle.nombreProducto,
                            Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
                                .testTag("foto_detalle_" + detalle.productoId),
                            ContentScale.Crop
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(detalle.nombreProducto, style = MaterialTheme.typography.titleMedium)
                            Text(Dinero.mostrar(detalle.precioUnitarioCentimos) + " por unidad",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Dinero.mostrar(detalle.subtotalCentimos), color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                enabled = habilitado && detalle.cantidad > 1,
                                onClick = { viewModel.cambiarCantidad(detalle.productoId, detalle.cantidad - 1) },
                                modifier = Modifier.testTag("menos_" + detalle.productoId)
                            ) { Text("-") }
                            Text(detalle.cantidad.toString(), Modifier.testTag("cantidad_" + detalle.productoId))
                            TextButton(
                                enabled = habilitado && detalle.cantidad < 99,
                                onClick = { viewModel.cambiarCantidad(detalle.productoId, detalle.cantidad + 1) },
                                modifier = Modifier.testTag("mas_" + detalle.productoId)
                            ) { Text("+") }
                        }
                        TextButton(
                            enabled = habilitado,
                            onClick = { foco.clearFocus(); quitarDetalle = detalle },
                            modifier = Modifier.testTag("eliminar_detalle_" + detalle.productoId)
                        ) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
    quitarDetalle?.let { detalle ->
        ConfirmarEliminacion(
            "¿Eliminar " + detalle.nombreProducto + " del pedido?",
            { quitarDetalle = null },
            { quitarDetalle = null; viewModel.quitarProducto(detalle.productoId) },
            titulo = "Eliminar producto del pedido"
        )
    }
}
