package com.example.pepe_al_gusto.data.local

import androidx.room.*
import com.example.pepe_al_gusto.domain.model.EstadoPedido
import com.example.pepe_al_gusto.domain.model.ValidacionException
import kotlinx.coroutines.flow.Flow

// Consulta y guarda pedidos con sus líneas mediante Room.
@Dao
abstract class PedidoDao {
    // Lee la cabecera y el detalle juntos para obtener pedidos completos.
    @Transaction
    @Query("SELECT * FROM pedidos ORDER BY id DESC")
    abstract fun observar(): Flow<List<PedidoConDetalles>>

    @Transaction
    @Query("SELECT * FROM pedidos WHERE id = :id")
    abstract suspend fun obtener(id: Long): PedidoConDetalles?

    // Operaciones de escritura sobre la cabecera del pedido.
    @Insert
    abstract suspend fun insertarPedido(pedido: PedidoEntity): Long

    @Update
    abstract suspend fun actualizarPedido(pedido: PedidoEntity): Int

    // Cambia el estado sin tocar las líneas ni los precios guardados.
    @Query("UPDATE pedidos SET estado = 'LISTO' WHERE id = :id AND estado = 'CREADO'")
    abstract suspend fun marcarListo(id: Long): Int

    @Query("UPDATE pedidos SET estado = 'ENTREGADO', fechaEntrega = :fecha WHERE id = :id AND estado = 'LISTO'")
    abstract suspend fun entregar(id: Long, fecha: Long): Int

    // Room retira las líneas del pedido al eliminar su cabecera.
    @Query("DELETE FROM pedidos WHERE id = :id")
    abstract suspend fun eliminar(id: Long): Int

    // Operaciones para agregar y modificar líneas del detalle.
    @Insert
    abstract suspend fun insertarDetalle(detalle: DetallePedidoEntity): Long

    @Update
    abstract suspend fun actualizarDetalle(detalle: DetallePedidoEntity): Int

    // Identifica las líneas guardadas y permite quitar las descartadas al editar.
    @Query("SELECT id FROM detalle_pedido WHERE pedidoId = :pedidoId")
    abstract suspend fun obtenerIdsDetalle(pedidoId: Long): List<Long>

    @Query("DELETE FROM detalle_pedido WHERE pedidoId = :pedidoId AND id NOT IN (:ids)")
    abstract suspend fun eliminarDetallesNoIncluidos(pedidoId: Long, ids: List<Long>)

    @Query("DELETE FROM detalle_pedido WHERE pedidoId = :pedidoId")
    abstract suspend fun eliminarTodosLosDetalles(pedidoId: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM productos WHERE retirado = 1 AND id IN (:ids))")
    abstract suspend fun hayProductosRetirados(ids: List<Long>): Boolean

    @Transaction
    open suspend fun guardar(pedido: PedidoEntity, detalles: List<DetallePedidoEntity>): Long {
        if (detalles.isEmpty()) throw ValidacionException("Agrega al menos un producto al pedido.")
        // Comprueba que los identificadores del detalle pertenezcan al pedido actual.
        val anterior = if (pedido.id == 0L) null else {
            obtener(pedido.id) ?: throw ValidacionException("El pedido ya no está registrado.")
        }
        if (anterior != null && anterior.pedido.estado != EstadoPedido.CREADO.name) {
            throw ValidacionException("Solo puedes editar pedidos que todavía están en preparación.")
        }
        val existentes = anterior?.detalles.orEmpty().map { it.id }.toSet()
        if (detalles.any { it.id != 0L && it.id !in existentes }) {
            throw ValidacionException("El detalle del pedido no es válido.")
        }
        // Las líneas guardadas siguen siendo válidas, pero un producto retirado no se agrega de nuevo.
        val productosNuevos = detalles.filter { it.id == 0L }.map { it.productoId }
        if (productosNuevos.isNotEmpty() && hayProductosRetirados(productosNuevos)) {
            throw ValidacionException("Quita los productos retirados antes de registrar la orden.")
        }
        // Crea la cabecera o actualiza la existente antes de guardar sus líneas.
        val activo = pedido.copy(estado = EstadoPedido.CREADO.name, fechaEntrega = null)
        val id = if (anterior == null) {
            insertarPedido(activo)
        } else {
            if (actualizarPedido(activo.copy(fechaCreacion = anterior.pedido.fechaCreacion)) == 0) {
                throw ValidacionException("El pedido ya no está registrado.")
            }
            pedido.id
        }
        // Se quitan primero las líneas descartadas para poder volver a agregar el mismo producto.
        val conservados = detalles.map { it.id }.filter { it != 0L }
        if (conservados.isEmpty()) eliminarTodosLosDetalles(id)
        else eliminarDetallesNoIncluidos(id, conservados)
        // Asigna el pedido a cada línea y registra o modifica su contenido.
        detalles.forEach { detalle ->
            val datos = detalle.copy(pedidoId = id)
            if (datos.id == 0L) insertarDetalle(datos) else {
                if (actualizarDetalle(datos) == 0) throw ValidacionException("El detalle ya no está registrado.")
                datos.id
            }
        }
        return id
    }
}
