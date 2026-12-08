package hr.foi.tunnelwatch.notification_local

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

@Composable
fun rememberNotificationPermissionRequest(onDone:  () -> Unit): () -> Unit{
    val context = LocalContext.current
    val currentOnDone by rememberUpdatedState(onDone)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        currentOnDone()
    }

    return remember(context, launcher) {
        {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationPermission.isGranted(context)) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                currentOnDone()
            }
        }
    }
}

@Composable
fun rememberNotificationsEnabled(): Boolean{
    val context = LocalContext.current
    var enabled by remember {
        mutableStateOf(NotificationPermission.areNotificationsEnabled((context)))
    }

    LifecycleResumeEffect(context) {
        enabled = NotificationPermission.areNotificationsEnabled(context)
        onPauseOrDispose {  }
    }

    return enabled
}