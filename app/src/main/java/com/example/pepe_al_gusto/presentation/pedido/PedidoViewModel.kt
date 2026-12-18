package com.example.pepe_al_gusto.presentation.pedido

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pepe_al_gusto.domain.model.*
import com.example.pepe_al_gusto.domain.usecase.pedido.*
import com.example.pepe_al_gusto.domain.usecase.producto.ObtenerProductosUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// Coordina las acciones de pedidos y publica los cambios para Compose.
class PedidoViewModel(
    private val obtenerPedidos: ObtenerPedidosUseCase,
    private val obtenerProductos: ObtenerProductosUseCase,
    private val guardarPedido: GuardarPedidoUseCase,
    private val marcarPedidoListo: MarcarPedidoListoUseCase,
    private val entregarPedido: EntregarPedidoUseCase,
    private val eliminarPedido: EliminarPedidoUseCase
) : ViewModel() {
    // Mantiene el estado modificable privado y expone su lectura a la pantalla.
    private val _state = MutableStateFlow(PedidoState())
    val state = _state.asStateFlow()
    private var carga: Job? = null

    init { cargar() }

    // Observa los datos y actualiza el listado; permite reintentar si falla la carga.
    fun cargar() {
        carga?.cancel()
        _state.update { it.copy(cargando = true, errorCarga = null) }
        carga = viewModelScope.launch {
            combine(obtenerPedidos(), obtenerProductos(incluirRetirados = true)) { pedidos, productos ->
                pedidos to productos
            }
                .catch { error ->
                    if (error is CancellationException) throw error
                    _state.update { it.copy(cargando = false, errorCarga = "No se pudieron cargar los pedidos.") }
                }.collect { (pedidos, productos) ->
                    _state.update { it.copy(pedidos = pedidos, productos = productos, cargando = false) }
                }
        }
    }

    // Actualiza el filtro de la lista sin modificar los registros guardados.
    fun buscar(texto: String) { _state.update { it.copy(busqueda = texto) } }

    // Abre la orden con los artículos que ya se eligieron en la carta.
    fun nuevo() {
        if (state.value.procesando) return
        _state.update { it.copy(vista = VistaPedido.FORMULARIO, formulario = it.borradorCarta,
            error = null, mensaje = null) }
    }

    // Carga los datos del registro elegido para poder modificarlos.
    fun editar(pedido: Pedido) {
        if (state.value.procesando || pedido.estado != EstadoPedido.CREADO) return
        _state.update { it.copy(
            vista = VistaPedido.FORMULARIO,
            formulario = PedidoFormState(pedido.id, pedido.cliente, pedido.tipoAtencion,
                pedido.mesa, pedido.observaciones, pedido.detalles),
            error = null, mensaje = null
        ) }
    }

    // Abre la consulta del pedido seleccionado y su detalle guardado.
    fun ver(pedido: Pedido) {
        _state.update { it.copy(vista = VistaPedido.DETALLE, seleccionadoId = pedido.id, error = null, mensaje = null) }
    }

    // Regresa al listado cuando no hay una operación en curso.
    fun volver() {
        if (!state.value.procesando) _state.update { it.copy(vista = VistaPedido.LISTA, error = null) }
    }

    // Actualiza el borrador cuando el usuario cambia un campo.
    fun cambiarFormulario(formulario: PedidoFormState) {
        if (!state.value.procesando) _state.update {
            it.copy(formulario = formulario, error = null,
                borradorCarta = if (formulario.id == 0L) formulario else it.borradorCarta)
        }
    }

    // Ajusta la cantidad sin salir de la categoría que se está consultando.
    fun ajustarProducto(productoId: Long, cambio: Int) {
        val estado = state.value
        if (estado.procesando) return
        val form = estado.borradorCarta
        val actual = estado.productos.find { it.id == productoId }
        if (cambio > 0 && actual?.disponible != true) return
        val linea = form.detalles.find { it.productoId == productoId }
        val cantidad = (linea?.cantidad ?: 0) + cambio
        if (cantidad !in 0..99 || (linea == null && cantidad == 0)) return
        if (linea == null && form.detalles.size >= 50) {
            _state.update { it.copy(error = "El pedido admite hasta 50 productos diferentes.") }
            return
        }
        val detalles = when {
            cantidad == 0 -> form.detalles.filterNot { it.productoId == productoId }
            linea != null -> form.detalles.map { if (it.productoId == productoId) it.copy(cantidad = cantidad) else it }
            actual != null -> form.detalles + DetallePedido(
                productoId = actual.id, codigoProducto = actual.codigo, nombreProducto = actual.nombre,
                cantidad = cantidad, precioUnitarioCentimos = actual.precioCentimos
            )
            else -> return
        }
        val actualizado = form.copy(detalles = detalles)
        _state.update {
            it.copy(borradorCarta = actualizado, error = null,
                formulario = if (it.formulario.id == 0L) actualizado else it.formulario)
        }
    }

    // Valida la cantidad y actualiza la línea del borrador.
    fun cambiarCantidad(productoId: Long, cantidad: Int) {
        if (state.value.procesando || cantidad !in 1..99) return
        val form = state.value.formulario
        cambiarFormulario(form.copy(detalles = form.detalles.map {
            if (it.productoId == productoId) it.copy(cantidad = cantidad) else it
        }))
    }

    // Retira una línea del borrador; el cambio se confirma al guardar el pedido.
    fun quitarProducto(productoId: Long) {
        val form = state.value.formulario
        cambiarFormulario(form.copy(detalles = form.detalles.filterNot { it.productoId == productoId }))
    }

    // Ejecuta el caso de uso y muestra el resultado del guardado.
    fun guardar() {
        if (state.value.procesando) return
        val form = state.value.formulario
        _state.update { it.copy(procesando = true, error = null) }
        viewModelScope.launch {
            try {
                val id = guardarPedido(Pedido(
                    id = form.id, cliente = form.cliente, tipoAtencion = form.tipoAtencion,
                    mesa = form.mesa, observaciones = form.observaciones, detalles = form.detalles
                ))
                _state.update { it.copy(
                    vista = VistaPedido.LISTA, busqueda = "",
                    formulario = PedidoFormState(),
                    borradorCarta = if (form.id == 0L) PedidoFormState() else it.borradorCarta,
                    mensaje = if (form.id == 0L) "Pedido #" + id + " registrado." else "Pedido actualizado."
                ) }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _state.update { it.copy(error = if (error is ValidacionException) error.message
                    else "No se pudo guardar el pedido. Intenta nuevamente.") }
            } finally {
                _state.update { it.copy(procesando = false) }
            }
        }
    }

    // Actualiza la preparación y la entrega de los pedidos en Room.
    fun marcarListo(id: Long) = actualizarDespacho(
        "No se pudo marcar el pedido como listo."
    ) { marcarPedidoListo(id) }

    fun entregar(id: Long) = actualizarDespacho(
        "No se pudo marcar el pedido como entregado."
    ) { entregarPedido(id) }

    private fun actualizarDespacho(errorGeneral: String, operacion: suspend () -> Unit) {
        if (state.value.procesando) return
        _state.update { it.copy(procesando = true, errorDespacho = null) }
        viewModelScope.launch {
            try {
                operacion()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _state.update { it.copy(errorDespacho = if (error is ValidacionException) error.message
                    else errorGeneral) }
            } finally {
                _state.update { it.copy(procesando = false) }
            }
        }
    }

    // Regresa al listado una vez eliminado el pedido confirmado.
    fun eliminar(id: Long) {
        if (state.value.procesando) return
        _state.update { it.copy(procesando = true, error = null) }
        viewModelScope.launch {
            try {
                eliminarPedido(id)
                _state.update { it.copy(vista = VistaPedido.LISTA, seleccionadoId = null,
                    mensaje = "Pedido #$id eliminado.") }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _state.update { it.copy(error = error.message ?: "No se pudo eliminar el pedido.") }
            } finally {
                _state.update { it.copy(procesando = false) }
            }
        }
    }
}
