package com.example.pepe_al_gusto

import com.example.pepe_al_gusto.domain.model.*
import com.example.pepe_al_gusto.domain.repository.*
import com.example.pepe_al_gusto.domain.usecase.pedido.*
import com.example.pepe_al_gusto.domain.usecase.producto.*
import com.example.pepe_al_gusto.domain.util.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

// Prueba las reglas del dominio con repositorios en memoria, sin abrir Room.
class ReglasPedidoTest {
    // Datos compartidos por los casos de prueba.
    private val pasta = Producto(1, "H01", "Pasta clásica", "Carne y queso", Categoria.PASTAS, 1250, "foto")
    private val pizza = Producto(2, "P01", "Pizza", "", Categoria.PIZZAS, 2590, "foto")
    private fun linea(producto: Producto, cantidad: Int = 1) = DetallePedido(
        productoId = producto.id, codigoProducto = producto.codigo, nombreProducto = producto.nombre,
        cantidad = cantidad, precioUnitarioCentimos = producto.precioCentimos
    )
    private fun pedido(detalles: List<DetallePedido>) = Pedido(
        cliente = "Luis", tipoAtencion = TipoAtencion.LOCAL, mesa = "2",
        observaciones = "", detalles = detalles
    )

    // Comprueba la conversión de precios, el formato y el cálculo exacto del total.
    @Test
    fun dineroNoPierdeCentimosYRechazaFormatosInvalidos() {
        assertEquals(1250L, Dinero.leer("12,50"))
        assertEquals(101L, Dinero.leer("1.01"))
        assertEquals(50L, Dinero.leer("0.50"))
        assertEquals("S/ 38.40", Dinero.mostrar(3840))
        listOf("1.234", "-1", "1e3", "NaN", "Infinity", "", "999999999999999999999").forEach {
            assertNull(Dinero.leer(it))
        }
        assertEquals(5090L, pedido(listOf(linea(pasta, 2), linea(pizza))).totalCentimos)
    }

    // El formulario puede registrar un producto sin ingresar un código.
    @Test
    fun productoSeRegistraSinCodigoIngresado() = runBlocking<Unit> {
        val productos = ProductosMemoria()
        val guardar = GuardarProductoUseCase(productos)
        val id = guardar(pasta.copy(id = 0, codigo = "", nombre = " Pasta "))
        assertEquals("Pasta", productos.obtener(id)?.nombre)
    }

    // Rechaza productos con campos vacíos, precios fuera del límite o sin imagen.
    @Test
    fun productoValidaCamposPrecioEImagen() = runBlocking<Unit> {
        val guardar = GuardarProductoUseCase(ProductosMemoria())
        listOf(
            pasta.copy(nombre = ""),
            pasta.copy(precioCentimos = 0), pasta.copy(precioCentimos = -1),
            pasta.copy(precioCentimos = Dinero.PRECIO_MAXIMO_CENTIMOS + 1),
            pasta.copy(imagen = ""), pasta.copy(nombre = "x".repeat(101))
        ).forEach { producto -> falla { guardar(producto.copy(id = 0)) } }
    }

    // Valida los datos mínimos del pedido y la mesa según el tipo de atención.
    @Test
    fun pedidoRequiereClienteMesaYProductos() = runBlocking<Unit> {
        val productos = ProductosMemoria().apply { datos.value = listOf(pasta) }
        val guardar = GuardarPedidoUseCase(PedidosMemoria(), productos)
        val valido = pedido(listOf(linea(pasta)))
        falla { guardar(valido.copy(cliente = " ")) }
        falla { guardar(valido.copy(mesa = "")) }
        falla { guardar(valido.copy(detalles = emptyList())) }
        val repositorio = PedidosMemoria()
        GuardarPedidoUseCase(repositorio, productos)(valido.copy(tipoAtencion = TipoAtencion.LLEVAR))
        assertEquals("", repositorio.datos.value.single().mesa)
    }

    // Rechaza cantidades fuera de rango y líneas repetidas o de productos inexistentes.
    @Test
    fun cantidadesYProductosRepetidosSeRechazan() = runBlocking<Unit> {
        val productos = ProductosMemoria().apply { datos.value = listOf(pasta) }
        val guardar = GuardarPedidoUseCase(PedidosMemoria(), productos)
        falla { guardar(pedido(listOf(linea(pasta, 0)))) }
        falla { guardar(pedido(listOf(linea(pasta, 100)))) }
        falla { guardar(pedido(listOf(linea(pasta), linea(pasta)))) }
        falla { guardar(pedido(listOf(linea(pizza)))) }
    }

    // Evita agregar productos no disponibles o con un precio que cambió.
    @Test
    fun noSeAgreganProductosNoDisponiblesONuevosPreciosSinRevisar() = runBlocking<Unit> {
        val productos = ProductosMemoria().apply { datos.value = listOf(pasta.copy(disponible = false)) }
        val guardar = GuardarPedidoUseCase(PedidosMemoria(), productos)
        falla { guardar(pedido(listOf(linea(pasta)))) }
        productos.datos.value = listOf(pasta.copy(precioCentimos = 1500))
        falla { guardar(pedido(listOf(linea(pasta)))) }
    }

    // Comprueba que editar cantidades conserve los datos históricos del pedido.
    @Test
    fun edicionConservaPrecioNombreFechaEIdDelDetalleOriginal() = runBlocking<Unit> {
        val productos = ProductosMemoria().apply { datos.value = listOf(pasta) }
        val pedidos = PedidosMemoria()
        val guardar = GuardarPedidoUseCase(pedidos, productos)
        val id = guardar(pedido(listOf(linea(pasta))))
        val original = pedidos.obtener(id)!!
        productos.datos.value = listOf(pasta.copy(precioCentimos = 9900, nombre = "Nombre nuevo", disponible = false))
        guardar(original.copy(detalles = listOf(original.detalles.single().copy(cantidad = 3, precioUnitarioCentimos = 1))))
        val editado = pedidos.obtener(id)!!
        assertEquals(3750L, editado.totalCentimos)
        assertEquals(pasta.nombre, editado.detalles.single().nombreProducto)
        assertEquals(original.detalles.single().id, editado.detalles.single().id)
        assertEquals(original.fechaCreacion, editado.fechaCreacion)
    }

    // Rechaza líneas ajenas al pedido y pedidos que ya no existen.
    @Test
    fun noSeAceptaDetalleDeOtroPedido() = runBlocking<Unit> {
        val productos = ProductosMemoria().apply { datos.value = listOf(pasta) }
        val pedidos = PedidosMemoria()
        val guardar = GuardarPedidoUseCase(pedidos, productos)
        val id = guardar(pedido(listOf(linea(pasta))))
        val original = pedidos.obtener(id)!!
        falla { guardar(original.copy(detalles = listOf(original.detalles.single().copy(id = 999)))) }
        falla { guardar(original.copy(id = 999)) }
    }

    // La carta y los pedidos guardados pueden consultar listas distintas.
    @Test
    fun cartaOcultaRetiradosYDejaConsultarLosPedidos() = runBlocking<Unit> {
        val retirado = pasta.copy(disponible = false, retirado = true)
        val productos = ProductosMemoria().apply { datos.value = listOf(retirado, pizza) }
        val obtener = ObtenerProductosUseCase(productos)
        assertEquals(listOf(pizza), obtener().first())
        assertEquals(listOf(retirado, pizza), obtener(incluirRetirados = true).first())
    }

    // Verifica búsquedas con distintas mayúsculas, tildes y varias palabras.
    @Test
    fun busquedaAceptaTildesYMasDeUnaPalabra() {
        assertTrue(coincideBusqueda("PASTA clasica", pasta.nombre))
        assertTrue(coincideBusqueda("h01 queso", pasta.codigo, pasta.descripcion))
        assertFalse(coincideBusqueda("pollo", pasta.nombre))
    }

    // Ayuda a comprobar que la operación produzca un error de validación.
    private suspend fun falla(accion: suspend () -> Unit) {
        try { accion(); fail("La operación debía ser rechazada.") } catch (_: ValidacionException) { }
    }

    // Simula productos en memoria para probar los casos de uso sin Android.
    private class ProductosMemoria : ProductoRepository {
        val datos = MutableStateFlow<List<Producto>>(emptyList())
        override fun observar() = datos
        override suspend fun obtener(id: Long) = datos.value.find { it.id == id }
        override suspend fun buscarPorCodigo(codigo: String) = datos.value.find { it.codigo.equals(codigo, true) }
        override suspend fun guardar(producto: Producto): Long {
            val id = if (producto.id == 0L) (datos.value.maxOfOrNull { it.id } ?: 0) + 1 else producto.id
            datos.value = datos.value.filterNot { it.id == id } + producto.copy(id = id)
            return id
        }
        override suspend fun eliminar(producto: Producto) {
            datos.value = datos.value.filterNot { it.id == producto.id }
        }
    }

    // Simula pedidos y asigna identificadores a sus líneas durante las pruebas.
    private class PedidosMemoria : PedidoRepository {
        val datos = MutableStateFlow<List<Pedido>>(emptyList())
        override fun observar() = datos
        override suspend fun obtener(id: Long) = datos.value.find { it.id == id }
        override suspend fun guardar(pedido: Pedido): Long {
            val id = if (pedido.id == 0L) (datos.value.maxOfOrNull { it.id } ?: 0) + 1 else pedido.id
            val detalles = pedido.detalles.mapIndexed { indice, detalle ->
                if (detalle.id == 0L) detalle.copy(id = (id * 100) + indice + 1) else detalle
            }
            datos.value = datos.value.filterNot { it.id == id } + pedido.copy(id = id, detalles = detalles)
            return id
        }
        override suspend fun marcarListo(id: Long) {
            datos.value = datos.value.map {
                if (it.id == id) it.copy(estado = EstadoPedido.LISTO) else it
            }
        }
        override suspend fun entregar(id: Long, fecha: Long) {
            datos.value = datos.value.map {
                if (it.id == id) it.copy(estado = EstadoPedido.ENTREGADO, fechaEntrega = fecha) else it
            }
        }
        override suspend fun eliminar(id: Long) {
            datos.value = datos.value.filterNot { it.id == id }
        }
    }
}
