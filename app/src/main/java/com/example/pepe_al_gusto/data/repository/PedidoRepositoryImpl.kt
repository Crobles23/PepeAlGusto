package com.example.pepe_al_gusto.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.example.pepe_al_gusto.data.local.*
import com.example.pepe_al_gusto.domain.model.Pedido
import com.example.pepe_al_gusto.domain.model.ValidacionException
import com.example.pepe_al_gusto.domain.repository.PedidoRepository
import kotlinx.coroutines.flow.map

// Conecta las operaciones de pedidos con el DAO y convierte sus modelos.
class PedidoRepositoryImpl(private val dao: PedidoDao) : PedidoRepository {
    // Entrega pedidos completos del dominio a partir de los datos de Room.
    override fun observar() = dao.observar().map { lista -> lista.map { it.toDomain() } }
    override suspend fun obtener(id: Long) = dao.obtener(id)?.toDomain()

    // Envía la cabecera y las líneas juntas al guardado transaccional.
    override suspend fun guardar(pedido: Pedido): Long {
        try {
            return dao.guardar(pedido.toEntity(), pedido.detalles.map { it.toEntity(pedido.id) })
        } catch (_: SQLiteConstraintException) {
            throw ValidacionException("No se pudo guardar el pedido. Revisa sus productos e intenta nuevamente.")
        }
    }

    // Verifica que cada cambio parta del estado esperado.
    override suspend fun marcarListo(id: Long) {
        if (dao.marcarListo(id) == 0) throw ValidacionException("El pedido ya no está en preparación.")
    }

    override suspend fun entregar(id: Long, fecha: Long) {
        if (dao.entregar(id, fecha) == 0) throw ValidacionException("El pedido debe estar listo para registrar la entrega.")
    }

    override suspend fun eliminar(id: Long) {
        if (dao.eliminar(id) == 0) throw ValidacionException("El pedido ya no está registrado.")
    }

}
