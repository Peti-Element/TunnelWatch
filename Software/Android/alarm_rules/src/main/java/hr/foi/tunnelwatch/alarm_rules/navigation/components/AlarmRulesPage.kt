package hr.foi.tunnelwatch.alarm_rules.navigation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hr.foi.tunnelwatch.alarm_rules.R
import hr.foi.tunnelwatch.alarm_rules.ui.components.AlarmRuleCard
import hr.foi.tunnelwatch.alarm_rules.viewmodels.AlarmRulesUiState
import hr.foi.tunnelwatch.core.alarmrules.AlarmRule
import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import hr.foi.tunnelwatch.core.alarmrules.ComparisonOperator
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource


@Composable
fun AlarmRulesPage(
    state: AlarmRulesUiState,
    onAddRule: () -> Unit,
    onEditRule: (Int) -> Unit,
    onEnabledChange: (AlarmRule, Boolean) -> Unit,
    onDeleteRule: (AlarmRule) -> Unit,
    onRetry: () -> Unit,
    onActionFailedShown: () -> Unit
) {
    var ruleToDelete by remember { mutableStateOf<AlarmRule?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val actionFailedMessage = stringResource(R.string.alarm_rules_action_error)

    LaunchedEffect(state.actionFailed) {
        if (state.actionFailed) {
            snackbarHostState.showSnackbar(actionFailedMessage)
            onActionFailedShown()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddRule,
                icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                text = { Text(stringResource(R.string.alarm_rules_new)) }
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(padding)
        ) {
            item { Header() }
            when {
                state.isLoading && state.rules.isEmpty() -> item { Loading() }
                state.loadFailed -> item { LoadFailed(onRetry = onRetry) }
                state.rules.isEmpty() -> item { EmptyState() }
                else -> items(state.rules, key = { it.id }) { rule ->
                    AlarmRuleCard(
                        rule = rule,
                        onEdit = { onEditRule(rule.id) },
                        onDelete = { ruleToDelete = rule },
                        onEnabledChange = { enabled -> onEnabledChange(rule, enabled) }
                    )
                }
            }
        }
    }

    ruleToDelete?.let { rule ->
        AlertDialog(
            onDismissRequest = { ruleToDelete = null },
            title = { Text(stringResource(R.string.alarm_rules_delete_title)) },
            text = { Text(stringResource(R.string.alarm_rules_delete_message, rule.conditionText)) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteRule(rule)
                    ruleToDelete = null
                }) { Text(stringResource(R.string.alarm_rules_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { ruleToDelete = null }) { Text(stringResource(R.string.alarm_rules_cancel)) }
            }
        )
    }
}

@Composable
private fun Header() {
    Column {
        Text(stringResource(R.string.alarm_rules_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(R.string.alarm_rules_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Loading() {
    Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun LoadFailed(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.alarm_rules_load_error), textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onRetry) { Text(stringResource(R.string.alarm_rules_retry)) }
    }
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.alarm_rules_empty_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.alarm_rules_empty_message), textAlign = TextAlign.Center)
    }
}

private val previewRules = listOf(
    AlarmRule(
        id = 1,
        gatewayId = "tdce-01",
        signalName = "engine_speed",
        operator = ComparisonOperator.GREATER_THAN,
        threshold = 1600.0,
        durationSeconds = 10,
        hysteresis = 50.0,
        severity = AlarmSeverity.WARNING,
        repeatSuppressionSeconds = 300
    ),
    AlarmRule(
        id = 2,
        gatewayId = "tdce-01",
        signalName = "engine_coolant_temperature",
        operator = ComparisonOperator.GREATER_OR_EQUAL,
        threshold = 95.5,
        durationSeconds = 30,
        hysteresis = 3.0,
        severity = AlarmSeverity.CRITICAL,
        repeatSuppressionSeconds = 600,
        enabled = false
    ),
)

@Composable
private fun PreviewPage(state: AlarmRulesUiState) {
    MaterialTheme {
        AlarmRulesPage(
            state = state,
            onAddRule = {},
            onEditRule = {},
            onEnabledChange = { _, _ -> },
            onDeleteRule = {},
            onRetry = {},
            onActionFailedShown = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AlarmRulesPagePreview() = PreviewPage(AlarmRulesUiState(rules = previewRules))

@Preview(showBackground = true)
@Composable
private fun AlarmRulesPageEmptyPreview() = PreviewPage(AlarmRulesUiState())

@Preview(showBackground = true)
@Composable
private fun AlarmRulesPageLoadFailedPreview() = PreviewPage(AlarmRulesUiState(loadFailed = true))