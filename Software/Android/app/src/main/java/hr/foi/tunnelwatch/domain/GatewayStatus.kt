package hr.foi.tunnelwatch.domain

/** Dostupnost gatewaya prema odgovoru na GET /api/v1/health. */
enum class GatewayStatus {
    CHECKING,
    ONLINE,
    OFFLINE,
}
