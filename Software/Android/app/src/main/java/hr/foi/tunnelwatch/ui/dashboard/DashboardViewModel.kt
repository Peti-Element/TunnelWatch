package hr.foi.tunnelwatch.ui.dashboard

import hr.foi.tunnelwatch.data.FavouritesRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hr.foi.tunnelwatch.data.GatewayRepository
import hr.foi.tunnelwatch.domain.Gateway
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import hr.foi.tunnelwatch.ws.services.LatestSignalDto
import hr.foi.tunnelwatch.ws.services.LatestSignalsService
import kotlinx.coroutines.delay
import hr.foi.tunnelwatch.ws.CanAppPortsClient
import android.util.Log
import hr.foi.tunnelwatch.core.signals.DecodedSignal
import hr.foi.tunnelwatch.core.signals.CanConnectionState
import hr.foi.tunnelwatch.ws.CanAppWebSocketClient
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect


sealed interface DashboardGatewayState {

    data object NotSelected : DashboardGatewayState

    data object Loading : DashboardGatewayState

    data class Ready(
        val gateway: Gateway
    ) : DashboardGatewayState

    data object NotFound : DashboardGatewayState

    data class Error(
        val message: String
    ) : DashboardGatewayState
}

data class SelectedCanPort(
    val gatewayId: Long,
    val address: String,
    val networkPort: Int,
    val canPort: String
)

class DashboardViewModel(
    private val gatewayRepository: GatewayRepository,
    private val latestSignalsService: LatestSignalsService,
    private val canAppPortsClient: CanAppPortsClient,
    private val favouritesRepository: FavouritesRepository
) : ViewModel() {


    private val _favourites = MutableStateFlow<Set<String>>(emptySet())

    val favourites: StateFlow<Set<String>> = _favourites

    private var favouritesJob: Job? = null
    private var currentFavouritesGatewayId: String? = null

    fun startObservingFavourites(gatewayId: Long) {
        val id = gatewayId.toString()

        // Ne pokreći ponovno praćenje istog gatewaya
        if (
            currentFavouritesGatewayId == id &&
            favouritesJob?.isActive == true
        ) {
            return
        }

        // Zaustavi prethodno praćenje
        favouritesJob?.cancel()

        currentFavouritesGatewayId = id
        _favourites.value = emptySet()

        // Prati favorite spremljene u DataStore
        favouritesJob = viewModelScope.launch {
            favouritesRepository.favouritesFor(id).collect { savedIds ->
                _favourites.value = savedIds
            }
        }
    }

    fun toggleFavourite(signalId: String) {
        val gatewayId = currentFavouritesGatewayId ?: return

        viewModelScope.launch {
            favouritesRepository.toggleFavourite(
                gatewayId = gatewayId,
                signalId = signalId
            )
        }
    }

    fun stopObservingFavourites() {
        favouritesJob?.cancel()
        favouritesJob = null
        currentFavouritesGatewayId = null
        _favourites.value = emptySet()
    }


    private val _canConnectionState = MutableStateFlow(
        CanConnectionState.CONNECTING
    )

    val canConnectionState: StateFlow<CanConnectionState> =
        _canConnectionState

    private val _canSignals =
        MutableStateFlow<List<DecodedSignal>>(emptyList())

    val canSignals: StateFlow<List<DecodedSignal>> =
        _canSignals

    private val canWebSocketClient = CanAppWebSocketClient(
        onConnectionState = { state ->
            _canConnectionState.value = state
        },
        onSignals = { incomingSignals ->
            val existingSignals = _canSignals.value.associateBy {
                "${it.port}:${it.tag}"
            }

            val updatedSignals = incomingSignals.associateBy {
                "${it.port}:${it.tag}"
            }

            _canSignals.value =
                (existingSignals + updatedSignals).values.toList()
        }
    )

    fun startCanWebSocket(gateway: Gateway, canPort: String) {
        // Očisti prethodne signale prije nove veze
        _canSignals.value = emptyList()

        // Postavi početno stanje
        _canConnectionState.value = CanConnectionState.CONNECTING

        // Pokreni WebSocket za odabrani gateway i CAN port
        canWebSocketClient.connect(
            address = gateway.address,
            networkPort = gateway.port,
            canPort = canPort
        )
    }

    fun stopCanWebSocket() {
        canWebSocketClient.disconnect()
    }


    private val _gatewayState =
        MutableStateFlow<DashboardGatewayState>(
            DashboardGatewayState.NotSelected
        )

    val gatewayState = _gatewayState.asStateFlow()


    // Popis svih spremljenih gatewaya
    val availableGateways = gatewayRepository
        .observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )


    private var loadJob: Job? = null

    fun loadGateway(gatewayId: Long?) {

        // Prekini prethodni dohvat ako se gateway promijeni
        loadJob?.cancel()

        if (gatewayId == null || gatewayId <= 0L) {
            _gatewayState.value =
                DashboardGatewayState.NotSelected
            return
        }

        _gatewayState.value =
            DashboardGatewayState.Loading

        loadJob = viewModelScope.launch {

            try {
                val gateway =
                    gatewayRepository.getById(gatewayId)

                _gatewayState.value =
                    if (gateway != null) {
                        DashboardGatewayState.Ready(gateway)
                    } else {
                        DashboardGatewayState.NotFound
                    }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                _gatewayState.value =
                    DashboardGatewayState.Error(
                        e.message ?: "Greška pri dohvaćanju gatewaya"
                    )
            }
        }
    }

    // PELEMENT-53: Zadnje vrijednosti signala s backenda

    private val _backendSignals =
        MutableStateFlow<List<LatestSignalDto>>(emptyList())

    val backendSignals = _backendSignals.asStateFlow()

    private val _backendLoading = MutableStateFlow(false)
    val backendLoading = _backendLoading.asStateFlow()

    private val _backendError = MutableStateFlow(false)
    val backendError = _backendError.asStateFlow()

    private var backendPollingJob: Job? = null

    fun startBackendPolling(backendGatewayId: String) {

        backendPollingJob?.cancel()

        _backendSignals.value = emptyList()
        _backendLoading.value = true
        _backendError.value = false

        backendPollingJob = viewModelScope.launch {

            while (true) {
                try {
                    val response =
                        latestSignalsService.getLatestSignals(
                            backendGatewayId
                        )

                    _backendSignals.value = response
                    _backendError.value = false

                } catch (e: CancellationException) {
                    throw e

                } catch (e: Exception) {
                    _backendError.value = true

                } finally {
                    _backendLoading.value = false
                }

                delay(3000)
            }
        }
    }

    fun stopBackendPolling() {
        backendPollingJob?.cancel()
        backendPollingJob = null
    }


    // PELEMENT-53: Dohvat CAN portova

    private val _selectedCanPort =
        MutableStateFlow<SelectedCanPort?>(null)

    val selectedCanPort = _selectedCanPort.asStateFlow()

    private var canPortsJob: Job? = null

    fun loadCanPorts(gateway: Gateway) {

        canPortsJob?.cancel()
        _selectedCanPort.value = null

        canPortsJob = viewModelScope.launch {
            try {
                val response = canAppPortsClient.getPorts(
                    address = gateway.address,
                    networkPort = gateway.port
                )

                val port = response.ports
                    .firstOrNull { it.enabled }
                    ?.name

                _selectedCanPort.value = port?.let {
                    SelectedCanPort(
                        gatewayId = gateway.id,
                        address = gateway.address,
                        networkPort = gateway.port,
                        canPort = it
                    )
                }

                Log.d(
                    "TunnelWatchWS",
                    "Odabrani CAN port: $port"
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e(
                    "TunnelWatchWS",
                    "Greška pri dohvaćanju CAN portova",
                    e
                )
                _selectedCanPort.value = null
            }
        }
    }

    fun stopCanPortDiscovery() {
        canPortsJob?.cancel()
        canPortsJob = null
        _selectedCanPort.value = null
    }

    override fun onCleared() {
        stopCanWebSocket()
        super.onCleared()
    }


}
