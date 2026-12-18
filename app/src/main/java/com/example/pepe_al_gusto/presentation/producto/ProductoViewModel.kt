package com.example.pepe_al_gusto.presentation.producto

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pepe_al_gusto.domain.model.*
import com.example.pepe_al_gusto.domain.usecase.producto.*
import com.example.pepe_al_gusto.domain.util.Dinero
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// Coordina las acciones de productos y publica los cambios para Compose.
class ProductoViewModel(
    private val obtenerProductos: ObtenerProductosUseCase,
    private val guardarProducto: GuardarProductoUseCase,
    private val eliminarProducto: EliminarProductoUseCase
) : ViewModel() {
    // Mantiene el estado modificable privado y expone su lectura a la pantalla.
    private val _state = MutableStateFlow(ProductoState())
    val state = _state.asStateFlow()
    private var carga: Job? = null

    init { cargar() }

    // Observa los datos y actualiza el listado; permite reintentar si falla la carga.
    fun cargar() {
        carga?.cancel()
        _state.update { it.copy(cargando = true, errorCarga = null) }
        carga = viewModelScope.launch {
            obtenerProductos().catch { error ->
                if (error is CancellationException) throw error
                _state.update { it.copy(cargando = false, errorCarga = "No se pudieron cargar los productos.") }
            }.collect { productos ->
                _state.update { it.copy(productos = productos, cargando = false) }
            }
        }
    }

    // Actualiza los filtros de la lista sin modificar los registros guardados.
    fun buscar(texto: String) { _state.update { it.copy(busqueda = texto) } }
    fun filtrar(categoria: Categoria?) { _state.update { it.copy(categoria = categoria) } }

    // Abre un formulario vacío para registrar un nuevo producto.
    fun nuevo() {
        if (state.value.procesando) return
        _state.update { it.copy(mostrarFormulario = true, formulario = ProductoFormState(), error = null, mensaje = null) }
    }

    // Carga los datos del registro elegido para poder modificarlos.
    fun editar(producto: Producto) {
        if (state.value.procesando) return
        _state.update { it.copy(
            mostrarFormulario = true,
            formulario = ProductoFormState(
                producto.id, producto.codigo, producto.nombre, producto.descripcion,
                producto.categoria, Dinero.editar(producto.precioCentimos),
                producto.imagen, producto.disponible,
                producto.precioRegularCentimos?.let(Dinero::editar).orEmpty()
            ), error = null, mensaje = null
        ) }
    }

    // Actualiza el borrador cuando el usuario cambia un campo.
    fun cambiarFormulario(formulario: ProductoFormState) {
        if (!state.value.procesando) _state.update { it.copy(formulario = formulario, error = null) }
    }

    // Actualiza la referencia de la foto; el archivo se prepara al guardar.
    fun cambiarImagen(referencia: String) =
        cambiarFormulario(state.value.formulario.copy(imagen = referencia))

    // Cierra el formulario y vuelve al listado sin guardar el borrador.
    fun cancelar() {
        if (!state.value.procesando) _state.update { it.copy(mostrarFormulario = false, error = null) }
    }

    // Ejecuta el caso de uso y muestra el resultado del guardado.
    fun guardar() {
        if (state.value.procesando) return
        val form = state.value.formulario
        _state.update { it.copy(procesando = true, error = null) }
        viewModelScope.launch {
            try {
                val precio = Dinero.leer(form.precio)
                    ?: throw ValidacionException("Ingresa un precio válido con hasta dos decimales.")
                val precioRegular = form.precioRegular.takeIf { it.isNotBlank() }?.let {
                    Dinero.leer(it) ?: throw ValidacionException("Ingresa un precio regular válido.")
                }
                guardarProducto(Producto(
                    form.id, form.codigo, form.nombre, form.descripcion,
                    form.categoria, precio, form.imagen, form.disponible,
                    precioRegularCentimos = precioRegular
                ))
                _state.update { it.copy(
                    mostrarFormulario = false, busqueda = "", categoria = null,
                    mensaje = if (form.id == 0L) "Producto registrado." else "Producto actualizado."
                ) }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _state.update { it.copy(error = if (error is ValidacionException) error.message
                    else "No se pudo guardar el producto. Revisa la imagen e intenta nuevamente.") }
            } finally {
                _state.update { it.copy(procesando = false) }
            }
        }
    }

    // Ejecuta la eliminación y comunica si se completó o fue rechazada.
    fun eliminar(producto: Producto) {
        if (state.value.procesando) return
        _state.update { it.copy(procesando = true, error = null, mensaje = null) }
        viewModelScope.launch {
            try {
                eliminarProducto(producto)
                _state.update { it.copy(mensaje = "Producto eliminado de la carta.") }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _state.update { it.copy(error = if (error is ValidacionException) error.message
                    else "No se pudo eliminar el producto.") }
            } finally {
                _state.update { it.copy(procesando = false) }
            }
        }
    }
}
