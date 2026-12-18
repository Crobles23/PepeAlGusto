package com.example.pepe_al_gusto.data.repository

import com.example.pepe_al_gusto.data.local.*
import com.example.pepe_al_gusto.domain.model.Producto
import com.example.pepe_al_gusto.domain.model.ValidacionException
import com.example.pepe_al_gusto.domain.repository.ProductoRepository
import kotlinx.coroutines.flow.map

// Conecta los casos de uso con Room y el almacenamiento de fotos.
class ProductoRepositoryImpl(
    private val dao: ProductoDao,
    private val imagenes: ImagenesProducto
) : ProductoRepository {
    // Convierte los registros de Room a los modelos usados por la aplicación.
    override fun observar() = dao.observar().map { lista -> lista.map { it.toDomain() } }
    override suspend fun obtener(id: Long) = dao.obtener(id)?.toDomain()
    override suspend fun buscarPorCodigo(codigo: String) = dao.buscarPorCodigo(codigo)?.toDomain()

    // Prepara la foto y guarda el producto nuevo o sus cambios.
    override suspend fun guardar(producto: Producto): Long {
        val imagen = imagenes.preparar(producto.imagen)
        val nueva = imagen != producto.imagen
        var anterior: ProductoEntity? = null
        val id = try {
            val datos = producto.copy(imagen = imagen, retirado = false).toEntity()
            if (datos.id == 0L) dao.insertarConCodigo(datos) else {
                anterior = dao.actualizarEnCarta(datos)
                    ?: throw ValidacionException("El producto ya no está en la carta.")
                datos.id
            }
        } catch (error: Exception) {
            // Si el guardado falla, elimina la foto recién copiada y comunica el error.
            if (nueva) imagenes.eliminarSiPropia(imagen)
            throw error
        }
        // Limpia la foto anterior cuando ya no la utiliza ningún producto.
        if (anterior != null && anterior.imagen != imagen && dao.usosImagen(anterior.imagen) == 0) {
            imagenes.eliminarSiPropia(anterior.imagen)
        }
        return id
    }

    // Retira el producto de la carta y limpia la foto si ningún registro la usa.
    override suspend fun eliminar(producto: Producto) {
        val original = dao.eliminarDeCarta(producto.id)
            ?: throw ValidacionException("El producto ya no está en la carta.")
        if (dao.usosImagen(original.imagen) == 0) imagenes.eliminarSiPropia(original.imagen)
    }
}
