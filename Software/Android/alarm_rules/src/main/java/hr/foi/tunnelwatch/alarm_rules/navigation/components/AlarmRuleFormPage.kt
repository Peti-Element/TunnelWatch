package hr.foi.tunnelwatch.alarm_rules.navigation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hr.foi.tunnelwatch.alarm_rules.R
import hr.foi.tunnelwatch.alarm_rules.ui.components.ChoiceChips
import hr.foi.tunnelwatch.alarm_rules.ui.components.StyledTextField
import hr.foi.tunnelwatch.alarm_rules.ui.components.severityText
import hr.foi.tunnelwatch.alarm_rules.viewmodels.AlarmRuleFormUiState
import hr.foi.tunnelwatch.core.alarmrules.AlarmRuleField
import hr.foi.tunnelwatch.core.alarmrules.AlarmRuleFieldError
import hr.foi.tunnelwatch.core.alarmrules.AlarmRuleForm
import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import hr.foi.tunnelwatch.core.alarmrules.ComparisonOperator

@Composable
fun AlarmRuleFormPage(
    state: AlarmRuleFormUiState,
    onFormChange: (AlarmRuleForm) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onSaved: () -> Unit,
    onRetryLoad: () -> Unit,
    onSaveFailedShown: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val saveFailedMessage = stringResource(R.string.alarm_rule_form_save_error)

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onSaved()
    }
    LaunchedEffect(state.saveFailed) {
        if (state.saveFailed) {
            snackbarHostState.showSnackbar(saveFailedMessage)
            onSaveFailedShown()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) {
        padding -> Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.loadFailed -> LoadFailed(onRetry = onRetryLoad, onCancel = onCancel)
                else -> FormContent(state, onFormChange, onSave, onCancel)
            }
        }
    }
}

@Composable
private fun FormContent(
    state: AlarmRuleFormUiState,
    onFormChange: (AlarmRuleForm) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val form = state.form
    fun errorOf(field: AlarmRuleField) = state.errors[field]

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            stringResource(if (state.isEditing) R.string.alarm_rule_form_edit_title else R.string.alarm_rule_form_new_title),
            style = MaterialTheme.typography.headlineSmall
        )

        StyledTextField(
            value = form.gatewayId,
            onValueChange = { onFormChange(form.copy(gatewayId = it)) },
            label = stringResource(R.string.alarm_rule_form_gateway),
            placeholder = "tdce-01",
            error = errorOf(AlarmRuleField.GATEWAY_ID)?.let { errorText(it) }
        )
        StyledTextField(
            value = form.signalName,
            onValueChange = { onFormChange(form.copy(signalName = it)) },
            label = stringResource(R.string.alarm_rule_form_signal),
            placeholder = "engine_speed",
            error = errorOf(AlarmRuleField.SIGNAL_NAME)?.let { errorText(it) }
        )
        ChoiceChips(
            label = stringResource(R.string.alarm_rule_form_operator),
            options = ComparisonOperator.entries,
            selected = form.operator,
            optionText = { it.symbol },
            onSelected = { onFormChange(form.copy(operator = it)) }
        )
        StyledTextField(
            value = form.threshold,
            onValueChange = { onFormChange(form.copy(threshold = it)) },
            label = stringResource(R.string.alarm_rule_form_threshold),
            error = errorOf(AlarmRuleField.THRESHOLD)?.let { errorText(it) },
            keyboardType = KeyboardType.Decimal
        )
        StyledTextField(
            value = form.durationSeconds,
            onValueChange = { onFormChange(form.copy(durationSeconds = it)) },
            label = stringResource(R.string.alarm_rule_form_duration),
            error = errorOf(AlarmRuleField.DURATION_SECONDS)?.let { errorText(it) },
            keyboardType = KeyboardType.Number
        )
        StyledTextField(
            value = form.hysteresis,
            onValueChange = { onFormChange(form.copy(hysteresis = it)) },
            label = stringResource(R.string.alarm_rule_form_hysteresis),
            error = errorOf(AlarmRuleField.HYSTERESIS)?.let { errorText(it) },
            keyboardType = KeyboardType.Decimal
        )
        ChoiceChips(
            label = stringResource(R.string.alarm_rule_form_severity),
            options = AlarmSeverity.entries,
            selected = form.severity,
            optionText = { severityText(it) },
            onSelected = { onFormChange(form.copy(severity = it)) }
        )
        StyledTextField(
            value = form.repeatSuppressionSeconds,
            onValueChange = { onFormChange(form.copy(repeatSuppressionSeconds = it)) },
            label = stringResource(R.string.alarm_rule_form_repeat_suppression),
            error = errorOf(AlarmRuleField.REPEAT_SUPPRESSION_SECONDS)?.let { errorText(it) },
            keyboardType = KeyboardType.Number
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.alarm_rules_enabled), Modifier.weight(1f))
            Switch(checked = form.enabled, onCheckedChange = { onFormChange(form.copy(enabled = it)) })
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.alarm_rules_cancel)) }
            Button(onClick = onSave, enabled = !state.isSaving) {
                Text(stringResource(R.string.alarm_rule_form_save))
            }
        }
    }
}

@Composable
private fun LoadFailed(onRetry: () -> Unit, onCancel: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.alarm_rule_form_load_error), textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.alarm_rules_cancel)) }
            Button(onClick = onRetry) { Text(stringResource(R.string.alarm_rules_retry)) }
        }
    }
}

@Composable
private fun errorText(error: AlarmRuleFieldError): String = stringResource(
    when (error) {
        AlarmRuleFieldError.REQUIRED -> R.string.alarm_rule_form_error_required
        AlarmRuleFieldError.TOO_LONG -> R.string.alarm_rule_form_error_too_long
        AlarmRuleFieldError.NOT_A_NUMBER -> R.string.alarm_rule_form_error_not_a_number
        AlarmRuleFieldError.NOT_A_WHOLE_NUMBER -> R.string.alarm_rule_form_error_not_a_whole_number
        AlarmRuleFieldError.NEGATIVE -> R.string.alarm_rule_form_error_negative
    }
)

@Composable
private fun PreviewPage(state: AlarmRuleFormUiState) {
    MaterialTheme {
        AlarmRuleFormPage(
            state = state,
            onFormChange = {},
            onSave = {},
            onCancel = {},
            onSaved = {},
            onRetryLoad = {},
            onSaveFailedShown = {}
        )
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun AlarmRuleFormPageNewPreview() = PreviewPage(AlarmRuleFormUiState())

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun AlarmRuleFormPageErrorsPreview() = PreviewPage(
    AlarmRuleFormUiState(
        form = AlarmRuleForm(gatewayId = "tdce-01", threshold = "abc", durationSeconds = "-5"),
        errors = mapOf(
            AlarmRuleField.SIGNAL_NAME to AlarmRuleFieldError.REQUIRED,
            AlarmRuleField.THRESHOLD to AlarmRuleFieldError.NOT_A_NUMBER,
            AlarmRuleField.DURATION_SECONDS to AlarmRuleFieldError.NEGATIVE,
        ),
        isEditing = true
    )
)