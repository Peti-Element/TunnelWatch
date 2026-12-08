package hr.foi.tunnelwatch.alarm_rules.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hr.foi.tunnelwatch.core.alarms.Alarm
import hr.foi.tunnelwatch.core.alarms.IAlarmRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class AlarmDetailsUiState(
    val alarm: Alarm? = null,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val notActive: Boolean = false
)

class AlarmDetailsViewModel(private val repository: IAlarmRepository, private val alarmId: Int): ViewModel() {
    var state by mutableStateOf(AlarmDetailsUiState())
        private set

    fun load(){
        state = state.copy(isLoading = true, loadFailed = false)
        viewModelScope.launch {
            state = try {
                val alarm = repository.getActive().firstOrNull{it.id == alarmId}
                AlarmDetailsUiState(alarm = alarm, isLoading = false, notActive = alarm == null)
            }catch (e: CancellationException){
                throw e
            }catch (e: Exception){
                state.copy(isLoading = false, loadFailed = true)
            }
        }
    }
}