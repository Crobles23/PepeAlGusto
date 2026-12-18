package com.example.pepe_al_gusto.presentation.producto

import androidx.compose.foundation.clickable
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

// Muestra la carta y las acciones de registro, búsqueda, edición y eliminación.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductoScreen(viewModel: ProductoViewModel) {
    // Observa el estado del ViewModel y abre el formulario cuando corresponde.
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.mostrarFormulario) {
        ProductoForm(state, viewModel)
        return
    }
    val foco = LocalFocusManager.current
    val focoInicial = remember { FocusRequester() }
    LaunchedEffect(Unit) { focoInicial.requestFocus() }
    var porEliminar by remember { mutableStateOf<Producto?>(null) }
    var foto by remember { mutableStateOf<Producto?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Encabezado("Productos") }, windowInsets = WindowInsets(0),
                actions = {
                    TextButton(
                        enabled = !state.procesando, modifier = Modifier.testTag("nuevo_producto"),
                        onClick = { foco.clearFocus(); viewModel.nuevo() }
                    ) { Text("Registrar") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).focusRequester(focoInicial)
                .focusable().testTag("lista_productos"),
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Agrupa la búsqueda, el filtro por categoría y los mensajes del listado.
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoBusqueda(state.busqueda, viewModel::buscar, "Buscar producto", "buscar_productos")
                    CampoSeleccion(
                        state.categoria?.nombre ?: "Todas las categorías", "Categoría",
                        listOf("" to "Todas las categorías") + Categoria.entries.map { it.name to it.nombre },
                        { viewModel.filtrar(it.takeIf { valor -> valor.isNotEmpty() }?.let(Categoria::valueOf)) },
                        "filtro_categoria"
                    )
                    Text(state.resultados.size.toString() + " de " + state.productos.size + " productos",
                        style = MaterialTheme.typography.bodySmall)
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    state.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                    when {
                        state.cargando -> LinearProgressIndicator(Modifier.fillMaxWidth())
                        state.errorCarga != null -> {
                            Text(state.errorCarga!!, color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = viewModel::cargar) { Text("Reintentar") }
                        }
                        state.productos.isEmpty() -> Text("Registra los productos de tu carta con sus precios e imágenes.")
                        state.resultados.isEmpty() -> Text("No se encontraron productos.")
                    }
                }
            }
            // Dibuja cada producto con su foto, precio y acciones.
            items(state.resultados, key = { it.id }) { producto ->
                OutlinedCard(Modifier.fillMaxWidth().testTag("producto_" + producto.id)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ImagenProducto(producto.imagen, producto.nombre,
                                Modifier.size(94.dp, 118.dp).clickable { foco.clearFocus(); foto = producto })
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(producto.nombre, style = MaterialTheme.typography.titleMedium)
                                Text(producto.codigo + " - " + producto.categoria.nombre, style = MaterialTheme.typography.bodySmall)
                                Text(Dinero.mostrar(producto.precioCentimos), style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        if (producto.descripcion.isNotBlank()) Text(producto.descripcion)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(
                                enabled = !state.procesando, modifier = Modifier.testTag("editar_producto_" + producto.id),
                                onClick = { foco.clearFocus(); viewModel.editar(producto) }
                            ) { Text("Editar") }
                            TextButton(
                                enabled = !state.procesando, modifier = Modifier.testTag("eliminar_producto_" + producto.id),
                                onClick = { foco.clearFocus(); porEliminar = producto }
                            ) { Text("Eliminar") }
                        }
                    }
                }
            }
        }
    }
    // Abre la confirmación de borrado o la foto ampliada según la acción elegida.
    porEliminar?.let { producto ->
        ConfirmarEliminacion(
            "¿Eliminar " + producto.nombre + " de la carta? Sus pedidos guardados se conservan.",
            { porEliminar = null },
            { porEliminar = null; viewModel.eliminar(producto) }
        )
    }
    foto?.let { producto -> VerFoto(producto.imagen, producto.nombre) { foto = null } }
}
