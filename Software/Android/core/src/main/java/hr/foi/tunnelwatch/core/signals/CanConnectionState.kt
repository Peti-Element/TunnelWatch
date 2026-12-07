package hr.foi.tunnelwatch.core.signals

enum class CanConnectionState {
    CONNECTING,
    CONNECTED,
    WAITING_FOR_DATA,
    ERROR
}