package hr.foi.tunnelwatch.data

import hr.foi.tunnelwatch.data.local.GatewayDao
import hr.foi.tunnelwatch.data.local.GatewayEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** DAO u memoriji za unit testove, broji pozive da se može provjeriti npr. dvostruki insert. */
class FakeGatewayDao : GatewayDao {

    private val rows = MutableStateFlow<List<GatewayEntity>>(emptyList())
    private var nextId = 1L

    var insertCount = 0
        private set
    var updateCount = 0
        private set

    val all: List<GatewayEntity> get() = rows.value

    override fun observeAll(): Flow<List<GatewayEntity>> = rows.map { list -> list.sortedBy { it.name.lowercase() } }

    override suspend fun getById(id: Long): GatewayEntity? = rows.value.find { it.id == id }

    override suspend fun insert(gateway: GatewayEntity): Long {
        insertCount++
        val id = nextId++
        rows.value = rows.value + gateway.copy(id = id)
        return id
    }

    override suspend fun update(gateway: GatewayEntity) {
        updateCount++
        rows.value = rows.value.map { if (it.id == gateway.id) gateway else it }
    }

    override suspend fun delete(gateway: GatewayEntity) {
        rows.value = rows.value.filterNot { it.id == gateway.id }
    }
}
