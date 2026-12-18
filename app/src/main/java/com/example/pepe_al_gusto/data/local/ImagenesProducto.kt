package com.example.pepe_al_gusto.data.local

import android.content.ContentResolver
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.pepe_al_gusto.domain.model.ValidacionException
import java.io.File
import java.io.FileNotFoundException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

// Administra las imágenes incluidas y las copias privadas de fotos elegidas.
class ImagenesProducto(private val context: Context) {
    private val carpeta get() = File(context.filesDir, "productos")

    // Verifica la referencia y prepara una imagen que pueda conservarse al cerrar la app.
    suspend fun preparar(referencia: String): String = withContext(Dispatchers.IO) {
        // Las fotos incluidas ya están dentro del APK y no necesitan copiarse.
        if (referencia.startsWith("file:///android_asset/carta/")) {
            val nombre = referencia.removePrefix("file:///android_asset/carta/")
            if (nombre !in context.assets.list("carta").orEmpty()) {
                throw ValidacionException("No se encontró la imagen incluida.")
            }
            return@withContext referencia
        }
        val uri = Uri.parse(referencia)
        // Los drawable también vienen en el APK. Se guarda su referencia, sin copiar el archivo.
        if (uri.scheme == ContentResolver.SCHEME_ANDROID_RESOURCE) {
            val ruta = uri.pathSegments
            if (uri.authority != context.packageName || ruta.size != 2 || ruta[0] != "drawable") {
                throw ValidacionException("Selecciona una imagen incluida en la aplicación.")
            }
            try {
                val entrada = context.contentResolver.openInputStream(uri)
                    ?: throw ValidacionException("No se encontró la imagen incluida.")
                entrada.close()
            } catch (_: FileNotFoundException) {
                throw ValidacionException("No se encontró la imagen incluida.")
            }
            return@withContext referencia
        }
        // Reutiliza únicamente archivos de la carpeta privada de productos.
        if (uri.scheme == "file") {
            val archivo = File(uri.path.orEmpty())
            if (esPropia(archivo) && archivo.isFile) return@withContext referencia
            throw ValidacionException("Selecciona nuevamente la imagen.")
        }
        if (uri.scheme != "content") throw ValidacionException("Selecciona una imagen del dispositivo.")
        // Copia la foto seleccionada a un archivo temporal, con un límite de 8 MB.
        carpeta.mkdirs()
        val temporal = File(carpeta, UUID.randomUUID().toString() + ".tmp")
        try {
            val entrada = context.contentResolver.openInputStream(uri)
                ?: throw ValidacionException("No se pudo abrir la imagen seleccionada.")
            entrada.use { input ->
                temporal.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val cantidad = input.read(buffer)
                        if (cantidad < 0) break
                        total += cantidad
                        if (total > 8 * 1024 * 1024) throw ValidacionException("Selecciona una imagen de hasta 8 MB.")
                        output.write(buffer, 0, cantidad)
                    }
                }
            }
            // Comprueba el formato y las dimensiones antes de aceptar la foto.
            val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(temporal.absolutePath, opciones)
            if (opciones.outWidth <= 0 || opciones.outHeight <= 0) {
                throw ValidacionException("El archivo seleccionado no es una imagen válida.")
            }
            if (opciones.outWidth.toLong() * opciones.outHeight > 100_000_000L) {
                throw ValidacionException("La imagen es demasiado grande. Usa una foto de menor resolución.")
            }
            val extension = when (opciones.outMimeType) {
                "image/jpeg" -> ".jpg"
                "image/png" -> ".png"
                "image/webp" -> ".webp"
                else -> throw ValidacionException("Usa una imagen JPG, PNG o WEBP.")
            }
            // Usa la extensión detectada y devuelve la referencia del archivo definitivo.
            val destino = File(carpeta, temporal.nameWithoutExtension + extension)
            if (!temporal.renameTo(destino)) throw ValidacionException("No se pudo guardar la imagen.")
            Uri.fromFile(destino).toString()
        } catch (error: Exception) {
            // Borra la copia temporal si la lectura o la validación fallan.
            temporal.delete()
            throw error
        }
    }

    // Elimina solo copias privadas; las fotos incluidas y los archivos externos se conservan.
    suspend fun eliminarSiPropia(referencia: String) = withContext(Dispatchers.IO) {
        val uri = Uri.parse(referencia)
        if (uri.scheme == "file") {
            val archivo = File(uri.path.orEmpty())
            if (esPropia(archivo)) archivo.delete()
        }
        Unit
    }

    // Comprueba la ruta real para limitar las operaciones a la carpeta de productos.
    private fun esPropia(archivo: File): Boolean =
        archivo.canonicalFile.parentFile == carpeta.canonicalFile
}
