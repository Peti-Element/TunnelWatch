package hr.foi.tunnelwatch.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import hr.foi.tunnelwatch.core.signals.CanConnectionState

@Composable
fun MachineStatusCard(
    machineName: String,
    statusText: String,
    connectionState: CanConnectionState,
) {
    val statusColor = when (connectionState) {
        CanConnectionState.CONNECTED ->
            Color(0xFF2E7D32)

        CanConnectionState.WAITING_FOR_DATA ->
            Color(0xFFF9A825)

        CanConnectionState.CONNECTING ->
            Color(0xFF757575)

        CanConnectionState.ERROR ->
            Color(0xFFC62828)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = machineName,
                style = MaterialTheme.typography.titleSmall
            )

            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                color = statusColor
            )
        }
    }
}
