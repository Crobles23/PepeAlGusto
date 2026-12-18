package com.example.pepe_al_gusto.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.pepe_al_gusto.R

// Carga una foto de la carta o una copia guardada en el dispositivo.
@Composable
fun ImagenProducto(referencia: String, descripcion: String?, modifier: Modifier = Modifier,
                   escala: ContentScale = ContentScale.Fit) {
    AsyncImage(
        model = referencia.ifBlank { null }, contentDescription = descripcion, contentScale = escala,
        error = painterResource(R.drawable.ic_foto), fallback = painterResource(R.drawable.ic_foto),
        modifier = modifier
    )
}

// Ofrece las fotos instaladas junto con la carta inicial.
@Composable
fun ElegirFotoIncluida(alElegir: (String) -> Unit, alCerrar: () -> Unit) {
    val contexto = LocalContext.current
    val archivos = remember(contexto) { contexto.assets.list("carta").orEmpty().sorted() }
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Fotos de la carta") },
        text = {
            LazyColumn(Modifier.heightIn(max = 390.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(archivos, key = { it }) { archivo ->
                    val ruta = "file:///android_asset/carta/$archivo"
                    val nombre = archivo.substringBeforeLast('.').replace('_', ' ').replaceFirstChar { it.uppercase() }
                    Row(
                        Modifier.fillMaxWidth().clickable { alElegir(ruta) }.padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ImagenProducto(ruta, null, Modifier.size(56.dp), ContentScale.Crop)
                        Text(nombre, modifier = Modifier.padding(top = 9.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = alCerrar) { Text("Cerrar") } }
    )
}

@Composable
fun VerFoto(referencia: String, nombre: String, alCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = alCerrar, title = { Text(nombre) },
        text = { ImagenProducto(referencia, nombre, Modifier.fillMaxWidth().height(350.dp)) },
        confirmButton = { TextButton(onClick = alCerrar) { Text("Cerrar") } }
    )
}
