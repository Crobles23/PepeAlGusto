package com.example.pepe_al_gusto.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.pepe_al_gusto.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Muestra el logo circular, el nombre del restaurante y la sección actual.
@Composable
fun Encabezado(seccion: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(
            painterResource(R.drawable.logo_pepe), contentDescription = "Logo de Pepe al gusto",
            modifier = Modifier.size(44.dp).clip(CircleShape)
        )
        Column {
            Text("Pepe al gusto", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(seccion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// Convierte la fecha guardada en un texto con día, mes, año y hora.
fun fechaPedido(fecha: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("es-PE")).format(Date(fecha))
