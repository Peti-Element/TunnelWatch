package hr.foi.tunnelwatch.ui.gateways

import hr.foi.tunnelwatch.data.FakeGatewayDao
import hr.foi.tunnelwatch.data.GatewayRepository
import hr.foi.tunnelwatch.domain.Gateway
import hr.foi.tunnelwatch.domain.GatewayFieldError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GatewayFormViewModelTest {

    // viewModelScope radi na Dispatchers.Main, kojeg u unit testu nema, pa ga mijenjamo testnim
    private val dispatcher = StandardTestDispatcher()
    private val dao = FakeGatewayDao()
    private val repository = GatewayRepository(dao)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun doubleSave_insertsOnlyOnce() = runTest(dispatcher) {
        val viewModel = GatewayFormViewModel(repository, gatewayId = null)
        viewModel.onAddressChange("192.168.0.100")

        viewModel.save()
        viewModel.save()
        advanceUntilIdle()

        assertEquals(1, dao.insertCount)
        assertTrue(viewModel.state.isSaved)
    }

    @Test
    fun invalidInput_showsErrorsAndDoesNotSave() = runTest(dispatcher) {
        val viewModel = GatewayFormViewModel(repository, gatewayId = null)
        viewModel.onPortChange("70000")

        viewModel.save()
        advanceUntilIdle()

        assertEquals(GatewayFieldError.ADDRESS_EMPTY, viewModel.state.addressError)
        assertEquals(GatewayFieldError.PORT_OUT_OF_RANGE, viewModel.state.portError)
        assertEquals(0, dao.insertCount)
        assertFalse(viewModel.state.isSaved)
    }

    @Test
    fun editExisting_loadsDataAndUpdates() = runTest(dispatcher) {
        repository.save(Gateway(name = "Excavator A", address = "192.168.0.100"))
        val id = dao.all.single().id

        val viewModel = GatewayFormViewModel(repository, gatewayId = id)
        advanceUntilIdle()
        assertEquals("Excavator A", viewModel.state.name)
        assertEquals("10000", viewModel.state.port)

        viewModel.onPortChange("8080")
        viewModel.save()
        advanceUntilIdle()

        assertEquals(1, dao.insertCount)
        assertEquals(1, dao.updateCount)
        assertEquals(8080, dao.all.single().port)
    }

    @Test
    fun emptyPort_savesDefault10000() = runTest(dispatcher) {
        val viewModel = GatewayFormViewModel(repository, gatewayId = null)
        viewModel.onAddressChange("192.168.0.100")
        viewModel.onPortChange("")

        viewModel.save()
        advanceUntilIdle()

        assertEquals(10000, dao.all.single().port)
    }
}
