package hr.foi.tunnelwatch.ws

import android.os.Handler
import android.os.Looper
import android.util.Log
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import hr.foi.tunnelwatch.ws.parsers.CanAppMessageParser
import hr.foi.tunnelwatch.core.signals.DecodedSignal
import hr.foi.tunnelwatch.core.signals.CanConnectionState
import hr.foi.tunnelwatch.core.signals.reconnectDelayMillis


class CanAppWebSocketClient(
    private val onConnectionState: (CanConnectionState) -> Unit = {},
    private val onReconnectAttempt: (Int) -> Unit = {},
    private val onSignals: (List<DecodedSignal>) -> Unit
) {

    private val client = CanAppHttpClient.client
    private val handler = Handler(Looper.getMainLooper())

    private var webSocket: WebSocket? = null
    private var reconnectRunnable: Runnable? = null
    private var currentEndpoint: String? = null

    private var attempt = 0
    private var lastState: CanConnectionState? = null

    @Volatile
    private var manuallyDisconnected = true

    private fun updateState(state: CanConnectionState) {
        if (lastState == state) return

        lastState = state

        Log.d("TunnelWatchWS", "Stanje veze: $state")
        onConnectionState(state)
    }

    // Povezivanje s odabranim gatewayem
    fun connect(
        address: String,
        networkPort: Int,
        canPort: String
    ) {
        // Zatvori prethodnu vezu ako postoji
        disconnect()

        manuallyDisconnected = false

        val endpoint =
            "ws://$address:$networkPort/api/v1/can/$canPort/ws"

        currentEndpoint = endpoint

        Log.d(
            "TunnelWatchWS",
            "Povezivanje na: $endpoint"
        )

        openConnection(endpoint)
    }

    private fun openConnection(endpoint: String) {
        if (manuallyDisconnected ||
            currentEndpoint != endpoint
        ) return

        if(attempt == 0) {
            updateState(CanConnectionState.CONNECTING)
        }

        val request = Request.Builder()
            .url(endpoint)
            .build()

        webSocket = client.newWebSocket(
            request,
            object : WebSocketListener() {

                override fun onOpen(
                    socket: WebSocket,
                    response: Response
                ) {
                    handler.post {
                        if (manuallyDisconnected ||
                            webSocket !== socket
                        ) return@post

                        Log.d(
                            "TunnelWatchWS",
                            "WebSocket povezan!"
                        )

                        attempt = 0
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

                    if (signals.isEmpty()) return

                    handler.post {
                        if (manuallyDisconnected ||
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
                                        "Tag: ${signal.tag}, " +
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
                        if (manuallyDisconnected ||
                            webSocket !== socket
                        ) return@post

                        Log.e(
                            "TunnelWatchWS",
                            "WebSocket greška",
                            t
                        )

                        updateState(CanConnectionState.ERROR)

                        scheduleReconnect(endpoint)
                    }
                }

                override fun onClosed(
                    socket: WebSocket,
                    code: Int,
                    reason: String
                ) {
                    handler.post {
                        if (manuallyDisconnected ||
                            webSocket !== socket
                        ) return@post

                        Log.d(
                            "TunnelWatchWS",
                            "WebSocket zatvoren: $reason"
                        )

                        updateState(CanConnectionState.ERROR)

                        scheduleReconnect(endpoint)
                    }
                }
            }
        )
    }

    private fun scheduleReconnect(endpoint: String) {
        if (manuallyDisconnected ||
            currentEndpoint != endpoint
        ) return

        reconnectRunnable?.let {
            handler.removeCallbacks(it)
        }

        val runnable = Runnable {
            reconnectRunnable = null

            if (!manuallyDisconnected &&
                currentEndpoint == endpoint
            ) {
                openConnection(endpoint)
            }
        }

        reconnectRunnable = runnable

        onReconnectAttempt(++attempt)
        val delayMillis = reconnectDelayMillis(attempt)
        Log.d("TunnelWatchWS", "Pokušaj $attempt za $delayMillis ms.")
        handler.postDelayed(runnable, delayMillis)
    }

    fun retryNow() {
        val endpoint = currentEndpoint ?: return

        reconnectRunnable?.let {
            handler.removeCallbacks(it)
        }
        reconnectRunnable = null

        attempt = 0

        webSocket?.cancel()
        webSocket = null

        openConnection(endpoint)
    }

    fun disconnect() {
        manuallyDisconnected = true
        currentEndpoint = null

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
        attempt = 0
    }
}