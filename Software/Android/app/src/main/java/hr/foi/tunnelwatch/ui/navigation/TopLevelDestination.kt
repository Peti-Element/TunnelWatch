package hr.foi.tunnelwatch.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import hr.foi.tunnelwatch.R

/** Kartice u donjoj navigaciji. route je odredište na koje kartica vodi. */
enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
) {
    GATEWAYS("gateways", R.string.nav_gateways, R.drawable.ic_gateways),
    DASHBOARD("dashboard", R.string.nav_dashboard, R.drawable.ic_dashboard),
    ALARMS("alarm-rules", R.string.nav_alarms, R.drawable.ic_alarms),
    MORE("more", R.string.nav_more, R.drawable.ic_more),
}
