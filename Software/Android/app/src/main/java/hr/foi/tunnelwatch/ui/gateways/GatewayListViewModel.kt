package hr.foi.tunnelwatch.ui.gateways

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hr.foi.tunnelwatch.data.GatewayRepository
import hr.foi.tunnelwatch.data.remote.GatewayHealthChecker
import hr.foi.tunnelwatch.domain.Gateway
import hr.foi.tunnelwatch.domain.GatewayStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GatewayListViewModel(
    private val repository: GatewayRepository,
    private val healthChecker: GatewayHealthChecker,
) : ViewModel() {

    /**
     * Status po gatewayu. Ključ je cijeli Gateway, pa promjena adrese ili porta
     * daje novi ključ i gateway se ponovno provjerava.
     */
    private val _statuses = MutableStateFlow<Map<Gateway, GatewayStatus>>(emptyMap())
    val statuses: StateFlow<Map<Gateway, GatewayStatus>> = _statuses.asStateFlow()

    /** Provjere kreću tek kad ekran riješi dozvolu za lokalnu mrežu (Android 17+). */
    private var checksStarted = false
    private var latestGateways: List<Gateway> = emptyList()

    /** null dok se popis prvi put ne učita, da se prazno stanje ne prikaže prerano. */
    val gateways: StateFlow<List<Gateway>?> = repository.observeAll()
        .onEach { gateways ->
            latestGateways = gateways
            if (checksStarted) checkNewGateways(gateways)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Povećava se kod svake nove runde provjera, da zakašnjeli rezultat stare runde ne prepiše novi. */
    private var checkRound = 0

    /**
     * Poziva ekran pri otvaranju, nakon traženja dozvole. Ponovno provjerava sve gatewaye,
     * jer je korisnik u međuvremenu mogao dati dozvolu ili spojiti gateway.
     */
    fun startStatusChecks() {
        checksStarted = true
        checkRound++
        _statuses.value = emptyMap()
        checkNewGateways(latestGateways)
    }

    fun delete(gateway: Gateway) {
        viewModelScope.launch { repository.delete(gateway) }
    }

    /** Provjerava samo gatewaye koji još nemaju status; svaki u svojoj korutini, pa paralelno. */
    private fun checkNewGateways(gateways: List<Gateway>) {
        val unchecked = gateways.filter { it !in _statuses.value }
        _statuses.update { current ->
            current.filterKeys { it in gateways } + unchecked.associateWith { GatewayStatus.CHECKING }
        }
        val round = checkRound
        unchecked.forEach { gateway ->
            viewModelScope.launch {
                val reachable = healthChecker.isReachable(gateway.address, gateway.port)
                val status = if (reachable) GatewayStatus.ONLINE else GatewayStatus.OFFLINE
                // Gateway je mogao biti obrisan ili izmijenjen, ili je u međuvremenu krenula nova runda
                if (round != checkRound) return@launch
                _statuses.update { current -> if (gateway in current) current + (gateway to status) else current }
            }
        }
    }
}
