package com.example.pepe_al_gusto.presentation.pedido

import com.example.pepe_al_gusto.domain.model.*
import com.example.pepe_al_gusto.domain.util.coincideBusqueda

// Identifica qué vista de pedidos debe mostrarse.
enum class VistaPedido { LISTA, FORMULARIO, DETALLE }

// Mantiene la cabecera y las líneas mientras se prepara o edita un pedido.
data class PedidoFormState(
    val id: Long = 0,
    val cliente: String = "",
    val tipoAtencion: TipoAtencion = TipoAtencion.LOCAL,
    val mesa: String = "",
    val observaciones: String = "",
    val detalles: List<DetallePedido> = emptyList()
) {
    val totalCentimos get() = detalles.sumOf { it.subtotalCentimos }
    val unidades get() = detalles.sumOf { it.cantidad }
}

// Reúne los pedidos, la carta, los filtros y el estado de la pantalla.
data class PedidoState(
    val pedidos: List<Pedido> = emptyList(),
    val productos: List<Producto> = emptyList(),
    val busqueda: String = "",
    val vista: VistaPedido = VistaPedido.LISTA,
    val formulario: PedidoFormState = PedidoFormState(),
    val borradorCarta: PedidoFormState = PedidoFormState(),
    val seleccionadoId: Long? = null,
    val cargando: Boolean = true,
    val procesando: Boolean = false,
    val error: String? = null,
    val errorCarga: String? = null,
    val mensaje: String? = null,
    val errorDespacho: String? = null
) {
    // La búsqueda de Pedidos incluye los datos de todos los registros.
    val resultados get() = pedidos.filter {
        coincideBusqueda(busqueda, it.id.toString(), it.cliente, it.mesa, it.estado.nombre,
            it.tipoAtencion.nombre, it.detalles.joinToString(" ") { linea -> linea.nombreProducto })
    }
    // Cada pantalla toma su lista del mismo flujo de Room.
    val enCurso get() = pedidos.filter { it.estado != EstadoPedido.ENTREGADO }
    val historial get() = pedidos.filter { it.estado == EstadoPedido.ENTREGADO }
        .sortedByDescending { it.fechaEntrega ?: it.fechaCreacion }

    // Obtiene el pedido elegido para consultar el detalle guardado.
    val seleccionado get() = pedidos.find { it.id == seleccionadoId }
}
