package hr.foi.tunnelwatch.data

import hr.foi.tunnelwatch.data.local.GatewayDao
import hr.foi.tunnelwatch.data.local.GatewayEntity
import hr.foi.tunnelwatch.domain.Gateway
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Jedino mjesto kroz koje UI dolazi do spremljenih gatewaya.
 * Prevodi Room entitete u domenski model, pa ekrani ne ovise o Roomu.
 */
class GatewayRepository(private val dao: GatewayDao) {

    fun observeAll(): Flow<List<Gateway>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun getById(id: Long): Gateway? = dao.getById(id)?.toDomain()

    /** id = 0 znači novi gateway, inače se postojeći ažurira. */
    suspend fun save(gateway: Gateway) {
        if (gateway.id == 0L) dao.insert(gateway.toEntity()) else dao.update(gateway.toEntity())
    }

    suspend fun delete(gateway: Gateway) = dao.delete(gateway.toEntity())
}

private fun GatewayEntity.toDomain() = Gateway(id = id, name = name, address = address, port = port)

private fun Gateway.toEntity() = GatewayEntity(id = id, name = name, address = address, port = port)
