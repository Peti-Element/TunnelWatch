
package hr.foi.tunnelwatch.ui.common

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

@Composable
fun rememberLocalNetworkAccess(
    onReady: () -> Unit,
    onDenied: (() -> Unit)? = null
): () -> Unit {
    val context = LocalContext.current

    val currentOnReady by rememberUpdatedState(onReady)
    val currentOnDenied by rememberUpdatedState(onDenied)

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            currentOnReady()
        } else {
            // Ako ekran ima vlastitu obradu odbijene dozvole,
            // koristi je. Inače zadrži staro ponašanje.
            if (currentOnDenied != null) {
                currentOnDenied?.invoke()
            } else {
                currentOnReady()
            }
        }
    }

    return remember(context, launcher) {
        {
            val needsPermission =
                Build.VERSION.SDK_INT >= 37 &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_LOCAL_NETWORK
                        ) != PackageManager.PERMISSION_GRANTED

            if (needsPermission) {
                launcher.launch(
                    Manifest.permission.ACCESS_LOCAL_NETWORK
                )
            } else {
                currentOnReady()
            }
        }
    }
}
