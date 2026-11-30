package hr.foi.tunnelwatch.ui.gateways

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hr.foi.tunnelwatch.data.GatewayRepository
import hr.foi.tunnelwatch.domain.Gateway
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GatewayListViewModel(private val repository: GatewayRepository) : ViewModel() {

    /** null dok se popis prvi put ne učita, da se prazno stanje ne prikaže prerano. */
    val gateways: StateFlow<List<Gateway>?> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun delete(gateway: Gateway) {
        viewModelScope.launch { repository.delete(gateway) }
    }
}
