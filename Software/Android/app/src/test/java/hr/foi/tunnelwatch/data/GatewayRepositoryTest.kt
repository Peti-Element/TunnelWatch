package hr.foi.tunnelwatch.data

import hr.foi.tunnelwatch.domain.Gateway
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GatewayRepositoryTest {

    private val dao = FakeGatewayDao()
    private val repository = GatewayRepository(dao)

    @Test
    fun saveNewGateway_inserts() = runTest {
        repository.save(Gateway(name = "Excavator A", address = "192.168.0.100"))

        assertEquals(1, dao.insertCount)
        assertEquals(0, dao.updateCount)
        assertEquals("192.168.0.100", dao.all.single().address)
    }

    @Test
    fun saveExistingGateway_updates() = runTest {
        repository.save(Gateway(name = "Excavator A", address = "192.168.0.100"))
        val saved = repository.observeAll().first().single()

        repository.save(saved.copy(port = 8080))

        assertEquals(1, dao.insertCount)
        assertEquals(1, dao.updateCount)
        assertEquals(8080, dao.all.single().port)
    }

    @Test
    fun delete_removesGateway() = runTest {
        repository.save(Gateway(name = "Excavator A", address = "192.168.0.100"))
        val saved = repository.observeAll().first().single()

        repository.delete(saved)

        assertTrue(repository.observeAll().first().isEmpty())
    }
}
