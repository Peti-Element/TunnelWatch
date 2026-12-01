
package hr.foi.tunnelwatch.data

import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

class CanAppWebSocketClient(
    private val onConnectionState: (CanConnectionState) -> Unit = {},
    private val onSignals: (List<DecodedSignal>) -> Unit
) {

    private val client = OkHttpClient()
    private var webSocket: WebSocket? = null

    @Volatile
    private var manuallyDisconnected = false

    // Promjena stanja veze
    private fun updateState(state: CanConnectionState) {
        Log.d("TunnelWatchWS", "Stanje veze: $state")
        onConnectionState(state)
    }

    fun connect(port: String) {

        manuallyDisconnected = false
        updateState(CanConnectionState.CONNECTING)

        val request = Request.Builder()
            .url("ws://127.0.0.1:8765/api/v1/can/$port/ws")
            .build()

        webSocket = client.newWebSocket(
            request,
            object : WebSocketListener() {

                override fun onOpen(
                    webSocket: WebSocket,
                    response: Response
                ) {
                    Log.d(
                        "TunnelWatchWS",
                        "WebSocket povezan!"
                    )

                    updateState(
                        CanConnectionState.WAITING_FOR_DATA
                    )
                }

                override fun onMessage(
                    webSocket: WebSocket,
                    text: String
                ) {
                    val signals = CanAppMessageParser.parse(text)

                    if (signals.isEmpty()) {
                        Log.w(
                            "TunnelWatchWS",
                            "Poruka nema valjanih signala."
                        )
                        return
                    }

                    updateState(
                        CanConnectionState.CONNECTED
                    )

                    onSignals(signals)

                    signals.forEach { signal ->
                        Log.d(
                            "TunnelWatchWS",
                            "Signal: ${signal.name}, " +
                                    "Value: ${signal.value}, " +
                                    "Unit: ${signal.unit}"
                        )
                    }
                }

                override fun onFailure(
                    webSocket: WebSocket,
                    t: Throwable,
                    response: Response?
                ) {
                    Log.e(
                        "TunnelWatchWS",
                        "WebSocket greška",
                        t
                    )

                    if (!manuallyDisconnected) {
                        updateState(CanConnectionState.ERROR)
                    }
                }

                override fun onClosed(
                    webSocket: WebSocket,
                    code: Int,
                    reason: String
                ) {
                    Log.d(
                        "TunnelWatchWS",
                        "WebSocket zatvoren: $reason"
                    )

                    if (!manuallyDisconnected) {
                        updateState(CanConnectionState.ERROR)
                    }
                }
            }
        )
    }

    fun disconnect() {
        manuallyDisconnected = true
        webSocket?.close(1000, "Aplikacija zatvorena")
        webSocket = null
    }
}
