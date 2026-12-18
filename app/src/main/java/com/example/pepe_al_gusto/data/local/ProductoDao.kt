package com.example.pepe_al_gusto.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// Consultas y operaciones de Room sobre la tabla productos.
@Dao
interface ProductoDao {
    // Observa los productos, incluidos los que conservan los pedidos guardados.
    @Query("SELECT * FROM productos ORDER BY nombre COLLATE NOCASE")
    fun observar(): Flow<List<ProductoEntity>>

    // Busca un producto por su identificador o por su código.
    @Query("SELECT * FROM productos WHERE id = :id")
    suspend fun obtener(id: Long): ProductoEntity?

    @Query("SELECT * FROM productos WHERE codigo = :codigo COLLATE NOCASE LIMIT 1")
    suspend fun buscarPorCodigo(codigo: String): ProductoEntity?

    // Consulta relaciones y usos de una foto antes de eliminar datos o archivos.
    @Query("SELECT EXISTS(SELECT 1 FROM detalle_pedido WHERE productoId = :id)")
    suspend fun tienePedidos(id: Long): Boolean

    @Query("SELECT COUNT(*) FROM productos WHERE imagen = :imagen")
    suspend fun usosImagen(imagen: String): Int

    // Inserta, actualiza o elimina un registro de producto.
    @Insert
    suspend fun insertar(producto: ProductoEntity): Long

    @Update
    suspend fun actualizar(producto: ProductoEntity): Int

    @Delete
    suspend fun eliminar(producto: ProductoEntity): Int

    @Query("UPDATE productos SET retirado = 1, disponible = 0 WHERE id = :id")
    suspend fun retirar(id: Long): Int

    // Borra los productos sin pedidos y retira de la carta los que tienen historial.
    @Transaction
    suspend fun eliminarDeCarta(id: Long): ProductoEntity? {
        val original = obtener(id) ?: return null
        if (original.retirado) return null
        val cambios = if (tienePedidos(id)) retirar(id) else eliminar(original)
        return if (cambios == 1) original else null
    }

    // Evita que un formulario abierto vuelva a activar un producto retirado.
    @Transaction
    suspend fun actualizarEnCarta(producto: ProductoEntity): ProductoEntity? {
        val original = obtener(producto.id) ?: return null
        if (original.retirado) return null
        val cambios = actualizar(producto.copy(codigo = original.codigo, retirado = false))
        return if (cambios == 1) original else null
    }

    // Room asigna el ID y guarda el código en la misma transacción.
    @Transaction
    suspend fun insertarConCodigo(producto: ProductoEntity): Long {
        val id = insertar(producto.copy(id = 0L, codigo = ""))
        val base = "P" + id.toString().padStart(3, '0')
        var codigo = base
        var sufijo = 1
        // Si un código anterior coincide, busca una variante libre.
        while (buscarPorCodigo(codigo) != null) {
            codigo = "$base-$sufijo"
            sufijo++
        }
        actualizar(producto.copy(id = id, codigo = codigo))
        return id
    }
}
