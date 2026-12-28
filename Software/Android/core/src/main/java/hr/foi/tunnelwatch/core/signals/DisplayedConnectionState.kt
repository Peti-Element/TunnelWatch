package hr.foi.tunnelwatch.core.signals

fun displayedConnectionState(
    socketState: CanConnectionState,
    hasFreshData: Boolean,
): CanConnectionState {
    if(socketState == CanConnectionState.CONNECTED && !hasFreshData)
        return CanConnectionState.WAITING_FOR_DATA
    return socketState
}