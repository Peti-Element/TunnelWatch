package hr.foi.tunnelwatch.alarm_rules.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hr.foi.tunnelwatch.core.alarmrules.AlarmRuleField
import hr.foi.tunnelwatch.core.alarmrules.AlarmRuleFieldError
import hr.foi.tunnelwatch.core.alarmrules.AlarmRuleForm
import hr.foi.tunnelwatch.core.alarmrules.AlarmRuleRepository
import hr.foi.tunnelwatch.core.alarmrules.AlarmRuleValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class AlarmRuleFormUiState(
    val form: AlarmRuleForm = AlarmRuleForm(),
    val errors: Map<AlarmRuleField, AlarmRuleFieldError> = emptyMap(),
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
    val isSaved: Boolean = false
)

class AlarmRuleFormViewModel(private val repository: AlarmRuleRepository, private val ruleId: Int?) : ViewModel() {

    var state by mutableStateOf(AlarmRuleFormUiState(isEditing = ruleId != null))
        private set

    init {
        if (ruleId != null) load()
    }

    fun load() {
        val id = ruleId ?: return
        state = state.copy(isLoading = true, loadFailed = false)
        viewModelScope.launch {
            state = try {
                val rule = repository.getById(id)
                if (rule == null) {
                    state.copy(isLoading = false, loadFailed = true)
                } else {
                    state.copy(isLoading = false, form = AlarmRuleForm.from(rule))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.copy(isLoading = false, loadFailed = true)
            }
        }
    }

    fun onFormChange(form: AlarmRuleForm) {
        val changedFields = AlarmRuleField.entries.filter { valueOf(state.form, it) != valueOf(form, it) }
        state = state.copy(form = form, errors = state.errors - changedFields.toSet())
    }

    fun save() {
        if (state.isSaving || state.isSaved) return

        val result = AlarmRuleValidator.validate(state.form)
        val rule = result.rule
        if (rule == null) {
            state = state.copy(errors = result.errors)
            return
        }

        state = state.copy(errors = emptyMap(), isSaving = true, saveFailed = false)
        viewModelScope.launch {
            state = try {
                if (rule.id == 0) repository.create(rule) else repository.update(rule)
                state.copy(isSaving = false, isSaved = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.copy(isSaving = false, saveFailed = true)
            }
        }
    }

    fun saveFailedShown() {
        state = state.copy(saveFailed = false)
    }

    private fun valueOf(form: AlarmRuleForm, field: AlarmRuleField): String = when (field) {
        AlarmRuleField.GATEWAY_ID -> form.gatewayId
        AlarmRuleField.SIGNAL_NAME -> form.signalName
        AlarmRuleField.THRESHOLD -> form.threshold
        AlarmRuleField.DURATION_SECONDS -> form.durationSeconds
        AlarmRuleField.HYSTERESIS -> form.hysteresis
        AlarmRuleField.REPEAT_SUPPRESSION_SECONDS -> form.repeatSuppressionSeconds
    }
}