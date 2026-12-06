
package hr.foi.tunnelwatch.data

import android.os.Handler
import android.os.Looper
import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

class CanAppWebSocketClient(
    private val onConnectionState: (CanConnectionState) -> Unit = {},
    private val onSignals: (List<DecodedSignal>) -> Unit
) {

    private val client = OkHttpClient.Builder()
        .pingInterval(15, TimeUnit.SECONDS)
        .build()

    private val handler = Handler(Looper.getMainLooper())

    private var webSocket: WebSocket? = null
    private var currentPort: String? = null
    private var reconnectRunnable: Runnable? = null

    private var lastState: CanConnectionState? = null

    @Volatile
    private var manuallyDisconnected = true

    private fun updateState(state: CanConnectionState) {
        if (lastState == state) return

        lastState = state

        Log.d(
            "TunnelWatchWS",
            "Stanje veze: $state"
        )

        onConnectionState(state)
    }

    // Poziva se pri prvom povezivanju
    fun connect(port: String) {
        manuallyDisconnected = false
        currentPort = port

        // Ukloni eventualni prethodni reconnect
        reconnectRunnable?.let {
            handler.removeCallbacks(it)
        }
        reconnectRunnable = null

        openConnection(port)
    }

    // Otvara novu WebSocket vezu
    private fun openConnection(port: String) {
        if (manuallyDisconnected) return

        updateState(CanConnectionState.CONNECTING)

        val request = Request.Builder()
            .url("ws://127.0.0.1:8765/api/v1/can/$port/ws")
            .build()

        webSocket = client.newWebSocket(
            request,
            object : WebSocketListener() {

                override fun onOpen(
                    socket: WebSocket,
                    response: Response
                ) {
                    handler.post {
                        if (
                            manuallyDisconnected ||
                            webSocket !== socket
                        ) return@post

                        Log.d(
                            "TunnelWatchWS",
                            "WebSocket povezan!"
                        )

                        updateState(
                            CanConnectionState.WAITING_FOR_DATA
                        )
                    }
                }

                override fun onMessage(
                    socket: WebSocket,
                    text: String
                ) {
                    val signals =
                        CanAppMessageParser.parse(text)

                    if (signals.isEmpty()) {
                        Log.w(
                            "TunnelWatchWS",
                            "Poruka nema valjanih signala."
                        )
                        return
                    }

                    handler.post {
                        if (
                            manuallyDisconnected ||
                            webSocket !== socket
                        ) return@post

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
                }

                override fun onFailure(
                    socket: WebSocket,
                    t: Throwable,
                    response: Response?
                ) {
                    handler.post {
                        if (
                            manuallyDisconnected ||
                            webSocket !== socket
                        ) return@post

                        Log.e(
                            "TunnelWatchWS",
                            "WebSocket greška",
                            t
                        )

                        updateState(
                            CanConnectionState.ERROR
                        )

                        scheduleReconnect(port)
                    }
                }

                override fun onClosed(
                    socket: WebSocket,
                    code: Int,
                    reason: String
                ) {
                    handler.post {
                        if (
                            manuallyDisconnected ||
                            webSocket !== socket
                        ) return@post

                        Log.d(
                            "TunnelWatchWS",
                            "WebSocket zatvoren: $reason"
                        )

                        updateState(
                            CanConnectionState.ERROR
                        )

                        scheduleReconnect(port)
                    }
                }
            }
        )
    }

    // Automatski novi pokušaj za 3 sekunde
    private fun scheduleReconnect(port: String) {
        if (manuallyDisconnected) return

        reconnectRunnable?.let {
            handler.removeCallbacks(it)
        }

        val runnable = Runnable {
            reconnectRunnable = null

            if (
                !manuallyDisconnected &&
                currentPort == port
            ) {
                Log.d(
                    "TunnelWatchWS",
                    "Pokušavam ponovno povezivanje..."
                )

                openConnection(port)
            }
        }

        reconnectRunnable = runnable

        Log.d(
            "TunnelWatchWS",
            "Novi pokušaj povezivanja za 3 sekunde."
        )

        handler.postDelayed(runnable, 3000L)
    }

    // Ručno zatvaranje veze
    fun disconnect() {
        manuallyDisconnected = true
        currentPort = null

        reconnectRunnable?.let {
            handler.removeCallbacks(it)
        }
        reconnectRunnable = null

        webSocket?.close(
            1000,
            "Aplikacija zatvorena"
        )

        webSocket = null
        lastState = null
    }
}
