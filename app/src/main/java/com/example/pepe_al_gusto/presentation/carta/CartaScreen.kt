package com.example.pepe_al_gusto.presentation.carta

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pepe_al_gusto.domain.model.Categoria
import com.example.pepe_al_gusto.domain.model.Producto
import com.example.pepe_al_gusto.domain.util.Dinero
import com.example.pepe_al_gusto.domain.util.coincideBusqueda
import com.example.pepe_al_gusto.presentation.components.Encabezado
import com.example.pepe_al_gusto.presentation.components.ImagenProducto
import com.example.pepe_al_gusto.presentation.pedido.PedidoViewModel

// Permite elegir platos de la carta antes de revisar y registrar la orden.
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CartaScreen(viewModel: PedidoViewModel, alRevisar: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val orden = state.borradorCarta
    val foco = LocalFocusManager.current
    val focoInicial = remember { FocusRequester() }
    val lista = rememberLazyListState()
    var categoria by rememberSaveable { mutableStateOf<Categoria?>(null) }
    var busqueda by rememberSaveable { mutableStateOf("") }
    var elegidoId by rememberSaveable { mutableStateOf<Long?>(null) }
    val disponibles = state.productos.filter { it.disponible }.sortedBy { it.id }
    val cantidades = orden.detalles.associate { it.productoId to it.cantidad }
    val resultados = disponibles.filter {
        (categoria == null || it.categoria == categoria) &&
            coincideBusqueda(busqueda, it.nombre, it.descripcion, it.codigo, it.categoria.nombre)
    }
    val combos = disponibles.filter { it.categoria == Categoria.COMBOS }
    val portada = combos.firstOrNull { it.nombre == "Combo Italiano" } ?: combos.firstOrNull()
    val categorias = if (categoria == null) Categoria.entries else listOfNotNull(categoria)
    LaunchedEffect(categoria, busqueda) { lista.scrollToItem(0) }
    LaunchedEffect(Unit) { focoInicial.requestFocus() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background, contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Encabezado("Carta italiana") },
                windowInsets = WindowInsets(0),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            if (orden.unidades > 0) Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                Button(
                    onClick = { foco.clearFocus(); alRevisar() }, enabled = !state.procesando,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                        .heightIn(min = 52.dp).testTag("ver_orden")
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Ver orden", fontWeight = FontWeight.Bold)
                            Text(if (orden.unidades == 1) "1 unidad" else orden.unidades.toString() + " unidades",
                                style = MaterialTheme.typography.bodySmall)
                        }
                        Text(Dinero.mostrar(orden.totalCentimos), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            state = lista, modifier = Modifier.fillMaxSize().padding(padding)
                .focusRequester(focoInicial).focusable().testTag("carta_lista"),
            contentPadding = PaddingValues(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (portada != null && categoria == null && busqueda.isBlank()) item(key = "portada") {
                PortadaCombos(portada, combos.minOf { it.precioCentimos }) {
                    foco.clearFocus()
                    categoria = Categoria.COMBOS
                }
            }
            stickyHeader(key = "categorias") {
                Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)
                    .padding(top = 2.dp, bottom = 2.dp)) {
                    OutlinedTextField(
                        value = busqueda, onValueChange = { busqueda = it },
                        label = { Text("Buscar en la carta") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { foco.clearFocus() }),
                        trailingIcon = {
                            if (busqueda.isNotEmpty()) TextButton(onClick = { busqueda = "" }) { Text("Limpiar") }
                        },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("buscar_carta")
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().testTag("categorias_carta")
                    ) {
                        items(listOf<Categoria?>(null) + Categoria.entries, key = { it?.name ?: "TODAS" }) { item ->
                            FilterChip(
                                selected = categoria == item, onClick = { foco.clearFocus(); categoria = item },
                                label = { Text(item?.nombre ?: "Todas") }, shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.testTag("categoria_" + (item?.name ?: "TODAS"))
                            )
                        }
                    }
                }
            }
            when {
                state.cargando -> item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) }
                state.errorCarga != null -> item {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        Text(state.errorCarga.orEmpty())
                        TextButton(onClick = viewModel::cargar) { Text("Reintentar") }
                    }
                }
                resultados.isEmpty() -> item { Text("No se encontraron productos.", Modifier.padding(16.dp)) }
            }
            for (grupo in categorias) {
                val productos = resultados.filter { it.categoria == grupo }
                if (productos.isEmpty()) continue
                item(key = "titulo_" + grupo.name) {
                    Text(grupo.nombre, Modifier.padding(horizontal = 16.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.titleLarge)
                }
                items(productos, key = { it.id }) { producto ->
                    TarjetaCarta(producto, cantidades[producto.id] ?: 0, !state.procesando,
                        alVer = { foco.clearFocus(); elegidoId = producto.id },
                        alCambiar = { viewModel.ajustarProducto(producto.id, it) })
                }
            }
        }
    }

    disponibles.firstOrNull { it.id == elegidoId }?.let { producto ->
        ModalBottomSheet(onDismissRequest = { elegidoId = null }) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ImagenProducto(producto.imagen, producto.nombre, Modifier.fillMaxWidth().height(185.dp)
                    .clip(RoundedCornerShape(16.dp)), ContentScale.Crop)
                Text(producto.nombre, style = MaterialTheme.typography.titleLarge)
                if (producto.descripcion.isNotBlank()) Text(producto.descripcion)
                PrecioCarta(producto)
                ControlesCantidad(producto, cantidades[producto.id] ?: 0, !state.procesando,
                    alCambiar = { viewModel.ajustarProducto(producto.id, it) })
            }
        }
    }
}

@Composable
private fun PortadaCombos(producto: Producto, desde: Long, alPulsar: () -> Unit) {
    Box(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(116.dp)
            .clip(RoundedCornerShape(20.dp)).background(Color(0xFF412651)).clickable(onClick = alPulsar)
            .testTag("ver_combos")
    ) {
        ImagenProducto(producto.imagen, null, Modifier.fillMaxSize(), ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
            listOf(Color(0xF02C1836), Color(0xC74D315B), Color(0x162C1836)))))
        Column(Modifier.align(Alignment.CenterStart).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("Combos de la casa", color = Color.White, style = MaterialTheme.typography.titleLarge)
            Text("Desde " + Dinero.mostrar(desde), color = Color.White, style = MaterialTheme.typography.bodyMedium)
            Text("Ver combos  ›", color = Color(0xFFF2D9FF), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TarjetaCarta(producto: Producto, cantidad: Int, habilitado: Boolean,
                         alVer: () -> Unit, alCambiar: (Int) -> Unit) {
    OutlinedCard(
        onClick = alVer, shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("carta_producto_" + producto.id)
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(producto.nombre, style = MaterialTheme.typography.titleMedium)
                if (producto.descripcion.isNotBlank()) {
                    Text(producto.descripcion.replace('\n', ' '), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                PrecioCarta(producto)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ImagenProducto(producto.imagen, null, Modifier.size(88.dp).clip(RoundedCornerShape(14.dp)),
                    ContentScale.Crop)
                ControlesCantidad(producto, cantidad, habilitado, alCambiar)
            }
        }
    }
}

@Composable
private fun PrecioCarta(producto: Producto) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(Dinero.mostrar(producto.precioCentimos), style = MaterialTheme.typography.titleMedium,
            color = if (producto.precioRegularCentimos == null) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.secondary)
        producto.precioRegularCentimos?.let {
            Text(Dinero.mostrar(it), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textDecoration = TextDecoration.LineThrough)
        }
    }
}

// Los números de la carta indican unidades de la orden.
@Composable
private fun ControlesCantidad(producto: Producto, cantidad: Int, habilitado: Boolean, alCambiar: (Int) -> Unit) {
    if (cantidad == 0) {
        TextButton(
            onClick = { alCambiar(1) }, enabled = habilitado, modifier = Modifier.testTag("carta_sumar_" + producto.id)
                .semantics { contentDescription = "Agregar " + producto.nombre }
        ) { Text("+ Agregar") }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag("cantidad_carta_" + producto.id)) {
            IconButton(onClick = { alCambiar(-1) }, enabled = habilitado, modifier = Modifier.size(40.dp)
                .semantics { contentDescription = "Quitar una unidad de " + producto.nombre }) {
                Text("−", style = MaterialTheme.typography.titleLarge)
            }
            Text(cantidad.toString(), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { alCambiar(1) }, enabled = habilitado && cantidad < 99,
                modifier = Modifier.size(40.dp).testTag("carta_sumar_" + producto.id)
                    .semantics { contentDescription = "Agregar una unidad de " + producto.nombre }) {
                Text("+", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
