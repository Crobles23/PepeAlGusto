package com.example.pepe_al_gusto

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pepe_al_gusto.data.local.*
import com.example.pepe_al_gusto.domain.model.EstadoPedido
import com.example.pepe_al_gusto.domain.model.ValidacionException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Prueba las relaciones y operaciones reales de Room en Android.
@RunWith(AndroidJUnit4::class)
class RoomPedidoTest {
    private lateinit var database: PepeDatabase
    private val producto = ProductoEntity(0, "H01", "Pasta", "", "PASTAS", 1250,
        "file:///android_asset/carta/spaghetti_bolonesa.jpg", true)
    private val pedido = PedidoEntity(0, "Luis", "LOCAL", "2", "CREADO", "", 1000)
    private fun linea(id: Long) = DetallePedidoEntity(0, 0, id, "H01", "Pasta", 2, 1250)

    // Abre una base de prueba en memoria, independiente de los datos del usuario.
    @Before fun preparar() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), PepeDatabase::class.java
        ).build()
    }
    // Libera la base al terminar cada prueba.
    @After fun cerrar() { database.close() }

    // Comprueba el CRUD del producto y el código único sin distinguir mayúsculas.
    @Test fun productoTieneCrudYCodigoUnico() = runBlocking<Unit> {
        val dao = database.productoDao()
        val id = dao.insertar(producto)
        assertEquals(id, dao.buscarPorCodigo("h01")?.id)
        restriccion { dao.insertar(producto.copy(codigo = "h01")) }
        dao.actualizar(producto.copy(id = id, nombre = "Clásica", precioCentimos = 1400))
        assertEquals("Clásica", dao.obtener(id)?.nombre)
        assertEquals(1, dao.observar().first().size)
        dao.eliminar(producto.copy(id = id))
        assertTrue(dao.observar().first().isEmpty())
    }

    // Un código anterior que coincide con el siguiente automático queda intacto.
    @Test fun codigoAutomaticoEvitaColisionConCodigoAnterior() = runBlocking<Unit> {
        val dao = database.productoDao()
        val anterior = dao.insertar(producto.copy(codigo = "p002"))
        val nuevo = dao.insertarConCodigo(producto)
        assertEquals("p002", dao.obtener(anterior)?.codigo)
        assertEquals("P002-1", dao.obtener(nuevo)?.codigo)
        val siguiente = dao.insertarConCodigo(producto)
        assertEquals("P003", dao.obtener(siguiente)?.codigo)
    }

    // Comprueba que la edición mantenga el identificador de la línea y recalcule su importe.
    @Test fun edicionDelDetalleConservaSusIdsYSubtotal() = runBlocking<Unit> {
        val productoId = database.productoDao().insertar(producto)
        val dao = database.pedidoDao()
        val pedidoId = dao.guardar(pedido, listOf(linea(productoId)))
        val original = dao.obtener(pedidoId)!!
        val detalle = original.detalles.single()
        dao.guardar(original.pedido.copy(cliente = "Rosa"),
            listOf(detalle.copy(cantidad = 3)))
        val editado = dao.obtener(pedidoId)!!
        assertEquals("Rosa", editado.pedido.cliente)
        assertEquals(detalle.id, editado.detalles.single().id)
        assertEquals(3750L, editado.toDomain().totalCentimos)
        assertEquals(1, dao.observar().first().size)
    }

    // Verifica el registro, la consulta y la eliminación de líneas del pedido.
    @Test fun detallePermiteAgregarBuscarYEliminarLineas() = runBlocking<Unit> {
        val primero = database.productoDao().insertar(producto)
        val segundo = database.productoDao().insertar(producto.copy(codigo = "P01", nombre = "Pizza"))
        val dao = database.pedidoDao()
        val pedidoId = dao.guardar(pedido, listOf(linea(primero), linea(segundo).copy(codigoProducto = "P01", nombreProducto = "Pizza")))
        val guardado = dao.obtener(pedidoId)!!
        assertEquals(2, guardado.detalles.size)
        assertEquals(1, guardado.detalles.filter { it.nombreProducto.contains("Pizza") }.size)
        val conservado = guardado.detalles.first { it.productoId == segundo }
        dao.guardar(guardado.pedido, listOf(conservado.copy(cantidad = 1)))
        val editado = dao.obtener(pedidoId)!!
        assertEquals(conservado.id, editado.detalles.single().id)
        assertEquals(segundo, editado.detalles.single().productoId)
        assertFalse(database.productoDao().tienePedidos(primero))
    }

    // Comprueba que quitar y volver a agregar un producto deje una sola línea.
    @Test fun quitarYVolverAAgregarMismoProductoNoDuplicaLaLinea() = runBlocking<Unit> {
        val productoId = database.productoDao().insertar(producto)
        val dao = database.pedidoDao()
        val id = dao.guardar(pedido, listOf(linea(productoId)))
        val anterior = dao.obtener(id)!!
        dao.guardar(anterior.pedido, listOf(linea(productoId).copy(cantidad = 1)))
        val nuevo = dao.obtener(id)!!
        assertEquals(1, nuevo.detalles.size)
        assertNotEquals(anterior.detalles.single().id, nuevo.detalles.single().id)
    }

    // Provoca un error para comprobar que la transacción no guarde cambios parciales.
    @Test fun unErrorRevierteCabeceraYDetalleCompletos() = runBlocking<Unit> {
        val productoId = database.productoDao().insertar(producto)
        val dao = database.pedidoDao()
        val id = dao.guardar(pedido, listOf(linea(productoId)))
        val anterior = dao.obtener(id)!!
        restriccion { dao.guardar(anterior.pedido.copy(cliente = "No debe guardarse"), listOf(linea(999))) }
        val despues = dao.obtener(id)!!
        assertEquals(anterior, despues)
    }

    // Retirar un producto protege sus pedidos y evita agregarlo de nuevo.
    @Test fun retirarProductoConservaElPedidoGuardado() = runBlocking<Unit> {
        val productos = database.productoDao()
        val productoId = productos.insertar(producto)
        val dao = database.pedidoDao()
        val id = dao.guardar(pedido, listOf(linea(productoId)))
        val registrado = dao.obtener(id)!!
        assertNotNull(productos.eliminarDeCarta(productoId))
        val retirado = productos.obtener(productoId)!!
        assertTrue(retirado.retirado)
        assertFalse(retirado.disponible)
        assertNull(productos.actualizarEnCarta(producto.copy(id = productoId)))
        assertEquals(registrado, dao.obtener(id))
        try {
            dao.guardar(pedido, listOf(linea(productoId)))
            fail("Un producto retirado no debe agregarse a un pedido nuevo.")
        } catch (_: ValidacionException) { }
        dao.guardar(registrado.pedido, registrado.detalles)
        assertEquals(1, dao.observar().first().size)
    }

    // Una entrega guarda su hora y mantiene el cobro y los detalles originales.
    @Test fun despachoConservaCobroYNoPermiteEditarNiRepetirEntrega() = runBlocking<Unit> {
        val productoId = database.productoDao().insertar(producto)
        val dao = database.pedidoDao()
        val id = dao.guardar(pedido.copy(estado = "ENTREGADO"), listOf(linea(productoId)))
        val creado = dao.obtener(id)!!
        assertEquals(EstadoPedido.CREADO, creado.toDomain().estado)
        assertEquals(0, dao.entregar(id, 1000))
        assertEquals(1, dao.marcarListo(id))
        assertEquals(0, dao.marcarListo(id))
        val listo = dao.obtener(id)!!.toDomain()
        assertEquals(EstadoPedido.LISTO, listo.estado)
        assertEquals(null, listo.fechaEntrega)
        assertEquals(creado.toDomain().detalles, listo.detalles)
        try {
            dao.guardar(creado.pedido.copy(cliente = "Otro cliente"), creado.detalles)
            fail("El pedido listo debía conservar sus datos.")
        } catch (_: ValidacionException) { }
        assertEquals(1, dao.entregar(id, 2000))
        assertEquals(0, dao.entregar(id, 3000))
        assertEquals(0, dao.marcarListo(id))

        val despacho = dao.obtener(id)!!.toDomain()
        assertEquals(EstadoPedido.ENTREGADO, despacho.estado)
        assertEquals(2000L, despacho.fechaEntrega)
        assertEquals(2500L, despacho.totalCentimos)
        assertEquals(creado.toDomain().detalles, despacho.detalles)
    }

    // El borrado confirmado de la orden retira sus líneas de Room.
    @Test fun eliminarOrdenRetiraSusLineas() = runBlocking<Unit> {
        val productoId = database.productoDao().insertar(producto)
        val dao = database.pedidoDao()
        val id = dao.guardar(pedido, listOf(linea(productoId)))
        assertTrue(dao.obtenerIdsDetalle(id).isNotEmpty())
        assertEquals(1, dao.eliminar(id))
        assertNull(dao.obtener(id))
        assertTrue(dao.obtenerIdsDetalle(id).isEmpty())
        assertNotNull(database.productoDao().obtener(productoId))
    }

    // Comprueba que cambiar la carta no altere pedidos guardados.
    @Test fun modificarPrecioDelProductoNoAlteraPedidosGuardados() = runBlocking<Unit> {
        val productoId = database.productoDao().insertar(producto)
        val id = database.pedidoDao().guardar(pedido, listOf(linea(productoId)))
        database.productoDao().actualizar(producto.copy(id = productoId, precioCentimos = 9900, nombre = "Otro nombre"))
        val guardado = database.pedidoDao().obtener(id)!!.toDomain()
        assertEquals(2500L, guardado.totalCentimos)
        assertEquals("Pasta", guardado.detalles.single().nombreProducto)
    }

    // Cierra y vuelve a abrir una base de prueba en archivo para comprobar la persistencia.
    @Test fun lasTresTablasPersistenAlCerrarYReabrir() = runBlocking<Unit> {
        val contexto = ApplicationProvider.getApplicationContext<Context>()
        val nombre = "pepe-persistencia-prueba.db"
        contexto.deleteDatabase(nombre)
        fun abrir() = Room.databaseBuilder(contexto, PepeDatabase::class.java, nombre).build()
        var archivo = abrir()
        try {
            val productoId = archivo.productoDao().insertar(producto)
            val pedidoId = archivo.pedidoDao().guardar(pedido, listOf(linea(productoId)))
            archivo.close()
            archivo = abrir()
            val guardado = archivo.pedidoDao().obtener(pedidoId)!!
            assertEquals(1, archivo.productoDao().observar().first().size)
            assertEquals(1, archivo.pedidoDao().observar().first().size)
            assertEquals(1, guardado.detalles.size)
            assertEquals(2500L, guardado.toDomain().totalCentimos)
        } finally {
            archivo.close()
            contexto.deleteDatabase(nombre)
        }
    }

    // Comprueba que Room rechace una operación que infringe una restricción.
    private suspend fun restriccion(accion: suspend () -> Unit) {
        try { accion(); fail("La operación debía infringir una restricción.") }
        catch (_: SQLiteConstraintException) { }
    }
}
