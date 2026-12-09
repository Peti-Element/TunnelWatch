
package hr.foi.tunnelwatch

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import hr.foi.tunnelwatch.ui.navigation.AppNavHost
import hr.foi.tunnelwatch.ui.theme.TunnelWatchTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var alarmToOpen by mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        val container = (application as TunnelWatchApplication).container

        if (savedInstanceState == null) alarmToOpen = intent.alarmId()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                container.alarmNotificationPolling.run()
            }
        }

        setContent {
            TunnelWatchTheme {
                AppNavHost(
                    container = container,
                    alarmToOpen = alarmToOpen,
                    onAlarmOpened = { alarmToOpen = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.alarmId()?.let { alarmToOpen = it }
    }

    companion object {
        private const val EXTRA_ALARM_ID = "hr.foi.tunnelwatch.ALARM_ID"
        private const val NO_ALARM = -1

        fun openAlarmIntent(context: Context, alarmId: Int): Intent =
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_ALARM_ID, alarmId)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)

        private fun Intent.alarmId(): Int? = getIntExtra(EXTRA_ALARM_ID, NO_ALARM).takeIf { it != NO_ALARM }
    }
}
