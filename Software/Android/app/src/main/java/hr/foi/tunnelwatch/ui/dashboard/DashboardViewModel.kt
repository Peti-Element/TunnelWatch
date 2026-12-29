package hr.foi.tunnelwatch.ui.dashboard

import android.os.SystemClock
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
import kotlinx.coroutines.delay
import hr.foi.tunnelwatch.ws.CanAppPortsClient
import android.util.Log
import hr.foi.tunnelwatch.core.signals.DecodedSignal
import hr.foi.tunnelwatch.core.signals.CanConnectionState
import hr.foi.tunnelwatch.core.signals.SignalFreshness
import hr.foi.tunnelwatch.core.signals.displayedConnectionState
import hr.foi.tunnelwatch.ws.CanAppWebSocketClient
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive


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
    private val canAppPortsClient: CanAppPortsClient,
    private val favouritesRepository: FavouritesRepository,
    now: () -> Long = SystemClock::elapsedRealtime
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

    private val _canSignals =
        MutableStateFlow<List<DecodedSignal>>(emptyList())

    val canSignals: StateFlow<List<DecodedSignal>> =
        _canSignals

    private val freshness = SignalFreshness(now)

    private val ticker = flow {
        while (true) { emit(Unit); delay(1_000L) }
    }

    val canConnectionState: StateFlow<CanConnectionState> =
        combine(_canConnectionState, _canSignals, ticker) { socketState, signals, _ ->
            val hasFreshData = signals.any {!freshness.isStale("${it.port}:${it.tag}")}
            displayedConnectionState(socketState, hasFreshData)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CanConnectionState.CONNECTING)

    val staleSignalIds: StateFlow<Set<String>> =
        combine(_canSignals, ticker) { signals, _ ->
            signals
                .map { "${it.port}:${it.tag}" }
                .filter { freshness.isStale(it) }
                .toSet()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _reconnectAttempt = MutableStateFlow(0)
    val reconnectAttempt = _reconnectAttempt.asStateFlow()

    private val canWebSocketClient = CanAppWebSocketClient(
        onConnectionState = { state ->
            _canConnectionState.value = state
        },
        onSignals = { incomingSignals ->
            incomingSignals.forEach {
                freshness.onReceived("${it.port}:${it.tag}")
            }

            val existingSignals = _canSignals.value.associateBy {
                "${it.port}:${it.tag}"
            }

            val updatedSignals = incomingSignals.associateBy {
                "${it.port}:${it.tag}"
            }

            _canSignals.value =
                (existingSignals + updatedSignals).values.toList()
        },
        onReconnectAttempt = { attempt ->
            _reconnectAttempt.value = attempt
        },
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
        // Prekini WebSocket vezu i automatski reconnect
        canWebSocketClient.disconnect()

        // Ukloni signale prethodnog gatewaya
        _canSignals.value = emptyList()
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

    // PELEMENT-53: Dohvat CAN portova

    private val _selectedCanPort =
        MutableStateFlow<SelectedCanPort?>(null)

    val selectedCanPort = _selectedCanPort.asStateFlow()

    private var canPortsJob: Job? = null



    fun loadCanPorts(gateway: Gateway) {
        canPortsJob?.cancel()

        _selectedCanPort.value = null
        _canConnectionState.value = CanConnectionState.CONNECTING

        canPortsJob = viewModelScope.launch {
            while (isActive) {
                try {
                    val response = canAppPortsClient.getPorts(
                        address = gateway.address,
                        networkPort = gateway.port
                    )

                    val port = response.ports
                        .firstOrNull { it.enabled }
                        ?.name

                    if (!port.isNullOrBlank()) {
                        _selectedCanPort.value = SelectedCanPort(
                            gatewayId = gateway.id,
                            address = gateway.address,
                            networkPort = gateway.port,
                            canPort = port
                        )

                        Log.d(
                            "TunnelWatchWS",
                            "Odabrani CAN port: $port"
                        )

                        return@launch
                    }

                    // CAN App radi, ali nema dostupnog porta
                    _canConnectionState.value =
                        CanConnectionState.ERROR

                    Log.w(
                        "TunnelWatchWS",
                        "Nema dostupnih CAN portova. Ponovni pokušaj..."
                    )

                } catch (e: CancellationException) {
                    throw e

                } catch (e: Exception) {
                    // CAN App nije dostupan
                    _canConnectionState.value =
                        CanConnectionState.ERROR

                    Log.w(
                        "TunnelWatchWS",
                        "CAN App nije dostupan. Ponovni pokušaj za 3 sekunde.",
                        e
                    )
                }

                delay(3_000L)
            }
        }
    }

    fun onNetworkAvailable() {
        if(_canConnectionState.value == CanConnectionState.ERROR ){
            retryConnection()
        }
    }

    fun retryConnection() {
        val ready = _gatewayState.value as? DashboardGatewayState.Ready ?: return
        if (_selectedCanPort.value != null)
            canWebSocketClient.retryNow()
        else{
            loadCanPorts(ready.gateway)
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