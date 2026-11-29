package hr.foi.tunnelwatch.ui.gateways

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hr.foi.tunnelwatch.data.GatewayRepository
import hr.foi.tunnelwatch.domain.Gateway
import hr.foi.tunnelwatch.domain.GatewayFieldError
import hr.foi.tunnelwatch.domain.GatewayValidator
import kotlinx.coroutines.launch

data class GatewayFormState(
    val name: String = "",
    val address: String = "",
    // Port je tekst jer ga korisnik tipka; u broj se pretvara tek u validatoru
    val port: String = GatewayValidator.DEFAULT_PORT.toString(),
    val addressError: GatewayFieldError? = null,
    val portError: GatewayFieldError? = null,
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)

/** gatewayId = null za dodavanje, inače id gatewaya koji se uređuje. */
class GatewayFormViewModel(
    private val repository: GatewayRepository,
    private val gatewayId: Long?,
) : ViewModel() {

    var state by mutableStateOf(GatewayFormState(isEditing = gatewayId != null))
        private set

    init {
        if (gatewayId != null) {
            viewModelScope.launch {
                repository.getById(gatewayId)?.let { gateway ->
                    state = state.copy(
                        name = gateway.name,
                        address = gateway.address,
                        port = gateway.port.toString(),
                    )
                }
            }
        }
    }

    fun onNameChange(value: String) {
        state = state.copy(name = value)
    }

    // Greška nestaje čim korisnik počne ispravljati polje
    fun onAddressChange(value: String) {
        state = state.copy(address = value, addressError = null)
    }

    fun onPortChange(value: String) {
        state = state.copy(port = value, portError = null)
    }

    fun save() {
        // Spriječava dvostruki insert ako se Save klikne više puta dok spremanje traje
        if (state.isSaving || state.isSaved) return

        val result = GatewayValidator.validate(state.address, state.port)
        if (!result.isValid) {
            state = state.copy(addressError = result.addressError, portError = result.portError)
            return
        }
        state = state.copy(isSaving = true)
        viewModelScope.launch {
            repository.save(
                Gateway(
                    id = gatewayId ?: 0,
                    name = state.name.trim(),
                    address = result.address,
                    port = requireNotNull(result.port),
                )
            )
            state = state.copy(isSaving = false, isSaved = true)
        }
    }
}
