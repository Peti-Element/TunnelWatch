package hr.foi.tunnelwatch.alarm_rules.ui.components

import androidx.compose.foundation.layout.Column
import hr.foi.tunnelwatch.alarm_rules.R
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hr.foi.tunnelwatch.core.alarmrules.AlarmRule
import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import hr.foi.tunnelwatch.core.alarmrules.ComparisonOperator

@Composable
fun AlarmRuleCard(
    rule: AlarmRule,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                Text(rule.signalName, style = MaterialTheme.typography.titleMedium)
                Text(rule.conditionText, style = MaterialTheme.typography.bodyLarge)
                Text(
                    "${rule.gatewayId} - ${severityText(rule.severity)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row {
                    TextButton(onClick = onEdit) { Text(stringResource(R.string.alarm_rules_edit)) }
                    TextButton(onClick = onDelete) { Text(stringResource(R.string.alarm_rules_delete)) }
                }
            }
            val switchDescription = stringResource(R.string.alarm_rules_enabled)
            Switch(
                checked = rule.enabled,
                onCheckedChange = onEnabledChange,
                modifier = Modifier.semantics { contentDescription = switchDescription },
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AlarmRuleCardPreview() {
    MaterialTheme {
        AlarmRuleCard(
            rule = AlarmRule(
                id = 1,
                gatewayId = "tdce-01",
                signalName = "engine_speed",
                operator = ComparisonOperator.GREATER_THAN,
                threshold = 1600.0,
                durationSeconds = 10,
                hysteresis = 50.0,
                severity = AlarmSeverity.WARNING,
                repeatSuppressionSeconds = 300,
            ),
            onEdit = {},
            onDelete = {},
            onEnabledChange = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}