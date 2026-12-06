package hr.foi.tunnelwatch.alarm_rules.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hr.foi.tunnelwatch.core.alarmrules.AlarmRule
import hr.foi.tunnelwatch.core.alarmrules.AlarmRuleRepository
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

data class AlarmRulesUiState(
    val isLoading: Boolean = false,
    val rules: List<AlarmRule> = emptyList(),
    val loadFailed: Boolean = false,
    val actionFailed: Boolean = false,
)

class AlarmRulesViewModel(private val repository: AlarmRuleRepository) : ViewModel() {
    var state by mutableStateOf(AlarmRulesUiState())
        private set

    fun load() {
        state = state.copy(isLoading = true, loadFailed = false)
        viewModelScope.launch {
            state = try {
                state.copy(isLoading = false, rules = repository.getAll())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.copy(isLoading = false, loadFailed = true)
            }
        }
    }

    fun setEnabled(rule: AlarmRule, enabled: Boolean) {
        replaceRule(rule.copy(enabled = enabled))
        viewModelScope.launch {
            try {
                replaceRule(repository.update(rule.copy(enabled = enabled)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                replaceRule(rule)
                state = state.copy(actionFailed = true)
            }
        }
    }

    fun delete(rule: AlarmRule) {
        viewModelScope.launch {
            try {
                repository.delete(rule.id)
                state = state.copy(rules = state.rules.filterNot { it.id == rule.id })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state = state.copy(actionFailed = true)
            }
        }
    }

    fun actionFailedShown() {
        state = state.copy(actionFailed = false)
    }

    private fun replaceRule(rule: AlarmRule) {
        state = state.copy(rules = state.rules.map { if (it.id == rule.id) rule else it })
    }
}