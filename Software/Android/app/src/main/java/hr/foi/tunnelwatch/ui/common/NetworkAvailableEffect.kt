package hr.foi.tunnelwatch.ui.common

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkRequest
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect

// Javlja kad mreža postane dostupna, samo dok je ekran vidljiv
@Composable
fun NetworkAvailableEffect(key: Any, onAvailable: () -> Unit) {
    val context = LocalContext.current

    LifecycleStartEffect(key) {
        val connectivityManager =
            context.getSystemService(ConnectivityManager::class.java)

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                onAvailable()
            }
        }

        connectivityManager.registerNetworkCallback(
            NetworkRequest.Builder().build(),
            callback,
            Handler(Looper.getMainLooper())
        )

        onStopOrDispose {
            connectivityManager.unregisterNetworkCallback(callback)
        }
    }
}