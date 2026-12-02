package hr.foi.tunnelwatch.ui.gateways

import hr.foi.tunnelwatch.data.FakeGatewayDao
import hr.foi.tunnelwatch.data.GatewayRepository
import hr.foi.tunnelwatch.data.remote.GatewayHealthChecker
import hr.foi.tunnelwatch.domain.Gateway
import hr.foi.tunnelwatch.domain.GatewayStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Lažna provjera: dostupne su samo adrese iz onlineAddresses, a svaka provjera traje delayMs. */
private class FakeHealthChecker(
    var onlineAddresses: Set<String>,
    private val delayMs: Long = 0,
) : GatewayHealthChecker {
    val checkedAddresses = mutableListOf<String>()

    override suspend fun isReachable(address: String, port: Int): Boolean {
        checkedAddresses += address
        // Rezultat se odredi na početku, kao da je odgovor već "na putu"
        val reachable = address in onlineAddresses
        delay(delayMs)
        return reachable
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GatewayListViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val dao = FakeGatewayDao()
    private val repository = GatewayRepository(dao)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /**
     * gateways se puni tek kad ga netko prati (kao ekran), pa ga test prati u pozadini.
     * startChecks glumi ekran koji je riješio dozvolu i pokrenuo provjere.
     */
    private fun TestScope.createViewModel(
        checker: GatewayHealthChecker,
        startChecks: Boolean = true,
    ): GatewayListViewModel {
        val viewModel = GatewayListViewModel(repository, checker)
        backgroundScope.launch { viewModel.gateways.collect {} }
        if (startChecks) viewModel.startStatusChecks()
        return viewModel
    }

    @Test
    fun nothingIsCheckedBeforeChecksAreStarted() = runTest(dispatcher) {
        repository.save(Gateway(name = "A", address = "192.168.0.100"))
        val checker = FakeHealthChecker(setOf("192.168.0.100"))

        val viewModel = createViewModel(checker, startChecks = false)
        advanceUntilIdle()
        assertTrue(checker.checkedAddresses.isEmpty())
        assertTrue(viewModel.statuses.value.isEmpty())

        viewModel.startStatusChecks()
        advanceUntilIdle()
        assertEquals(GatewayStatus.ONLINE, viewModel.statusOf("192.168.0.100"))
    }

    private fun GatewayListViewModel.statusOf(address: String): GatewayStatus? =
        statuses.value.entries.find { it.key.address == address }?.value

    @Test
    fun startingChecksAgain_rechecksGatewaysThatAlreadyHaveStatus() = runTest(dispatcher) {
        repository.save(Gateway(name = "A", address = "192.168.0.100"))
        // Prvo bez dozvole: gateway je nedostupan
        val checker = FakeHealthChecker(onlineAddresses = emptySet())
        val viewModel = createViewModel(checker)
        advanceUntilIdle()
        assertEquals(GatewayStatus.OFFLINE, viewModel.statusOf("192.168.0.100"))

        // Korisnik je dao dozvolu, ekran ponovno pokreće provjere
        checker.onlineAddresses = setOf("192.168.0.100")
        viewModel.startStatusChecks()
        advanceUntilIdle()

        assertEquals(GatewayStatus.ONLINE, viewModel.statusOf("192.168.0.100"))
    }

    @Test
    fun lateResultFromPreviousRound_isIgnored() = runTest(dispatcher) {
        repository.save(Gateway(name = "A", address = "192.168.0.100"))
        val checker = FakeHealthChecker(onlineAddresses = emptySet(), delayMs = 3_000)
        val viewModel = createViewModel(checker)
        runCurrent()

        // Nova runda krene dok stara još traje; stara bi vratila Offline
        checker.onlineAddresses = setOf("192.168.0.100")
        viewModel.startStatusChecks()
        advanceUntilIdle()

        assertEquals(GatewayStatus.ONLINE, viewModel.statusOf("192.168.0.100"))
    }

    @Test
    fun reachableGatewayIsOnline_unreachableIsOffline() = runTest(dispatcher) {
        repository.save(Gateway(name = "A", address = "192.168.0.100"))
        repository.save(Gateway(name = "B", address = "192.168.0.101"))

        val viewModel = createViewModel(FakeHealthChecker(onlineAddresses = setOf("192.168.0.100")))
        advanceUntilIdle()

        assertEquals(GatewayStatus.ONLINE, viewModel.statusOf("192.168.0.100"))
        assertEquals(GatewayStatus.OFFLINE, viewModel.statusOf("192.168.0.101"))
    }

    @Test
    fun statusIsCheckingWhileRequestRuns() = runTest(dispatcher) {
        repository.save(Gateway(name = "A", address = "192.168.0.100"))

        val viewModel = createViewModel(FakeHealthChecker(setOf("192.168.0.100"), delayMs = 3_000))
        runCurrent()
        assertEquals(GatewayStatus.CHECKING, viewModel.statusOf("192.168.0.100"))

        advanceUntilIdle()
        assertEquals(GatewayStatus.ONLINE, viewModel.statusOf("192.168.0.100"))
    }

    @Test
    fun gatewaysAreCheckedInParallel() = runTest(dispatcher) {
        repository.save(Gateway(name = "A", address = "192.168.0.100"))
        repository.save(Gateway(name = "B", address = "192.168.0.101"))

        val viewModel = createViewModel(FakeHealthChecker(emptySet(), delayMs = 3_000))
        runCurrent()
        // Da se provjeravaju jedna za drugom, nakon 3 s druga bi još bila CHECKING
        advanceTimeBy(3_001)

        assertEquals(GatewayStatus.OFFLINE, viewModel.statusOf("192.168.0.100"))
        assertEquals(GatewayStatus.OFFLINE, viewModel.statusOf("192.168.0.101"))
    }

    @Test
    fun newGatewayIsChecked_existingIsNotCheckedAgain() = runTest(dispatcher) {
        repository.save(Gateway(name = "A", address = "192.168.0.100"))
        val checker = FakeHealthChecker(setOf("192.168.0.100", "192.168.0.101"))
        val viewModel = createViewModel(checker)
        advanceUntilIdle()

        repository.save(Gateway(name = "B", address = "192.168.0.101"))
        advanceUntilIdle()

        assertEquals(GatewayStatus.ONLINE, viewModel.statusOf("192.168.0.101"))
        assertEquals(listOf("192.168.0.100", "192.168.0.101"), checker.checkedAddresses)
    }

    @Test
    fun editedAddressIsCheckedAgain() = runTest(dispatcher) {
        repository.save(Gateway(name = "A", address = "192.168.0.100"))
        val checker = FakeHealthChecker(setOf("192.168.0.100"))
        val viewModel = createViewModel(checker)
        advanceUntilIdle()

        val saved = repository.observeAllOnce().single()
        repository.save(saved.copy(address = "192.168.0.200"))
        advanceUntilIdle()

        assertEquals(GatewayStatus.OFFLINE, viewModel.statusOf("192.168.0.200"))
        assertEquals(null, viewModel.statusOf("192.168.0.100"))
    }

    @Test
    fun deletedGatewayIsRemovedFromStatuses() = runTest(dispatcher) {
        repository.save(Gateway(name = "A", address = "192.168.0.100"))
        val viewModel = createViewModel(FakeHealthChecker(setOf("192.168.0.100")))
        advanceUntilIdle()

        viewModel.delete(repository.observeAllOnce().single())
        advanceUntilIdle()

        assertFalse(viewModel.statuses.value.keys.any { it.address == "192.168.0.100" })
    }

    private suspend fun GatewayRepository.observeAllOnce(): List<Gateway> = observeAll().first()
}
