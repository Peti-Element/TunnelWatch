package hr.foi.tunnelwatch.notification_local.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hr.foi.tunnelwatch.notification_local.R

@Composable
fun NotificationDisabledBanner(onOpenSettings: () -> Unit, modifier: Modifier = Modifier){
    Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically){
            Text(text = stringResource(R.string.notifications_disabled), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
            TextButton(onClick = onOpenSettings) {
                Text(stringResource(R.string.notifications_enable))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun NotificationsDisabledBannerPreview() {
    MaterialTheme{
        NotificationDisabledBanner(onOpenSettings = {})
    }
}