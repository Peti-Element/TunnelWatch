
package hr.foi.tunnelwatch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import hr.foi.tunnelwatch.ui.navigation.AppNavHost
import hr.foi.tunnelwatch.ui.theme.TunnelWatchTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val container =
            (application as TunnelWatchApplication).container

        setContent {
            TunnelWatchTheme {
                AppNavHost(container)
            }
        }
    }
}
