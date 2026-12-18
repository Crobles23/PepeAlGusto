package com.example.pepe_al_gusto

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pepe_al_gusto.data.local.CartaInicial
import com.example.pepe_al_gusto.data.local.ImagenesProducto
import com.example.pepe_al_gusto.data.local.PepeDatabase
import com.example.pepe_al_gusto.data.repository.PedidoRepositoryImpl
import com.example.pepe_al_gusto.data.repository.ProductoRepositoryImpl
import com.example.pepe_al_gusto.domain.model.EstadoPedido
import com.example.pepe_al_gusto.domain.usecase.pedido.*
import com.example.pepe_al_gusto.domain.usecase.producto.*
import com.example.pepe_al_gusto.presentation.navigation.AppNavigation
import com.example.pepe_al_gusto.presentation.pedido.PedidoViewModel
import com.example.pepe_al_gusto.presentation.producto.ProductoViewModel
import com.example.pepe_al_gusto.ui.theme.PepeTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import java.io.File

// Comprueba el recorrido desde la carta hasta el historial con una base en memoria.
class CartaYPedidosTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private val modelos = ViewModelStore()
    private lateinit var db: PepeDatabase
    private lateinit var pedidos: PedidoViewModel

    @Before
    fun preparar() {
        val contexto = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(contexto, PepeDatabase::class.java)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) = CartaInicial.cargar(db)
            }).build()
        val productosRepo = ProductoRepositoryImpl(db.productoDao(), ImagenesProducto(contexto))
        val pedidosRepo = PedidoRepositoryImpl(db.pedidoDao())
        val factory = viewModelFactory {
            initializer { ProductoViewModel(ObtenerProductosUseCase(productosRepo),
                GuardarProductoUseCase(productosRepo), EliminarProductoUseCase(productosRepo)) }
            initializer { PedidoViewModel(ObtenerPedidosUseCase(pedidosRepo), ObtenerProductosUseCase(productosRepo),
                GuardarPedidoUseCase(pedidosRepo, productosRepo), MarcarPedidoListoUseCase(pedidosRepo),
                EntregarPedidoUseCase(pedidosRepo),
                EliminarPedidoUseCase(pedidosRepo)) }
        }
        val proveedor = ViewModelProvider(modelos, factory)
        ui.runOnUiThread { ui.activity.enableEdgeToEdge() }
        val productos = proveedor[ProductoViewModel::class.java]
        pedidos = proveedor[PedidoViewModel::class.java]
        ui.setContent { PepeTheme { AppNavigation(productos, pedidos) } }
        ui.waitUntil(10_000) { !pedidos.state.value.cargando && !productos.state.value.cargando }
    }

    @After
    fun cerrar() {
        ui.runOnUiThread { modelos.clear() }
        db.close()
    }

    @Test
    fun categoriasCarritoYDespacho() {
        assertEquals(listOf(5, 5, 5, 5, 5, 5),
            pedidos.state.value.productos.groupingBy { it.categoria }.eachCount().values.toList())
        capturar("01_carta")
        ui.onNodeWithTag("categoria_PIZZAS").performClick()
        pulsarEnCarta("carta_sumar_6")
        pulsarEnCarta("carta_sumar_6")
        assertEquals(5980L, pedidos.state.value.borradorCarta.totalCentimos)
        capturar("02_pizzas")

        ui.onNodeWithTag("categoria_PASTAS").performClick()
        pulsarEnCarta("carta_sumar_1")
        pulsarEnCarta("carta_sumar_2")
        ui.onNodeWithTag("ver_orden").performClick()
        campo("pedido_cliente", "Mesa del salón")
        campo("pedido_mesa", "4")
        ui.onNodeWithTag("agregar_producto").assertDoesNotExist()
        ui.onNodeWithTag("buscar_detalle").assertDoesNotExist()
        ui.onNodeWithTag("editar_detalle_6").assertDoesNotExist()
        ui.onNodeWithTag("menos_6").performScrollTo().performClick()
        ui.onNodeWithTag("mas_6").performScrollTo().performClick()
        ui.onNodeWithTag("cantidad_6").assertTextEquals("2")
        ui.onNodeWithTag("menos_6").performScrollTo().performClick()
        ui.onNodeWithTag("eliminar_detalle_2").performScrollTo().performClick()
        ui.onNodeWithTag("confirmar_eliminar").performClick()
        assertEquals(5880L, pedidos.state.value.formulario.totalCentimos)
        ui.onNodeWithTag("detalle_2").assertDoesNotExist()
        ui.onNodeWithTag("detalle_6").performScrollTo()
        capturar("06_orden")
        ui.onNodeWithTag("guardar_pedido").performClick()
        ui.waitUntil(10_000) { pedidos.state.value.pedidos.size == 1 }
        assertEquals(0, pedidos.state.value.borradorCarta.unidades)
        ui.onNodeWithTag("lista_pedidos").performScrollToNode(hasTestTag("ver_pedido_1"))
        ui.onNodeWithTag("nuevo_pedido").assertDoesNotExist()
        capturar("03_pedidos")
        ui.onNodeWithTag("nav_en_curso").performClick()
        ui.onNodeWithTag("marcar_listo_1").performClick()
        ui.waitUntil(10_000) { pedidos.state.value.enCurso.singleOrNull()?.estado == EstadoPedido.LISTO }
        assertEquals(0, pedidos.state.value.historial.size)
        ui.onNodeWithText("Listo").assertIsDisplayed()
        capturar("07_en_curso")
        ui.onNodeWithTag("entregar_1").performClick()
        ui.onNodeWithTag("confirmar_entregar").performClick()
        ui.waitUntil(10_000) { pedidos.state.value.historial.size == 1 }
        ui.onNodeWithTag("en_curso_1").assertDoesNotExist()
        ui.onNodeWithTag("nav_historial").performClick()
        ui.onNodeWithText("Cobrado: S/ 58.80").assertIsDisplayed()
        capturar("04_historial")
        ui.onNodeWithTag("historial_1").performClick()
        ui.onNodeWithTag("eliminar_pedido").performClick()
        ui.onNodeWithTag("confirmar_eliminar").performClick()
        ui.waitUntil(10_000) { pedidos.state.value.pedidos.isEmpty() }
        ui.onNodeWithTag("nav_productos").performClick()
        ui.onNodeWithTag("lista_productos").assertIsDisplayed()
        capturar("05_productos")
    }

    private fun pulsarEnCarta(tag: String) {
        ui.onNodeWithTag("carta_lista").performScrollToNode(hasTestTag(tag))
        ui.onNodeWithTag(tag, useUnmergedTree = true).performClick()
    }

    private fun campo(tag: String, texto: String) {
        ui.onNodeWithTag(tag).performScrollTo().performClick().performTextReplacement(texto)
    }

    // Guarda capturas del flujo para revisar la interfaz.
    private fun capturar(nombre: String) {
        val instrumento = InstrumentationRegistry.getInstrumentation()
        SystemClock.sleep(500)
        ui.waitForIdle()
        val carpeta = File(instrumento.targetContext.getExternalFilesDir(null), "capturas")
        carpeta.mkdirs()
        val imagen = instrumento.uiAutomation.takeScreenshot()
        File(carpeta, nombre + ".png").outputStream().use { imagen.compress(Bitmap.CompressFormat.PNG, 100, it) }
        imagen.recycle()
    }
}
