
package hr.foi.tunnelwatch.data

import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

class CanAppStatusWebSocketClient(
    private val onStatusMessage: (String) -> Unit
) {
    private val client = OkHttpClient()
    private var webSocket: WebSocket? = null

    fun connect() {
        val request = Request.Builder()
            .url("ws://127.0.0.1:8765/api/v1/ws/status")
            .build()

        webSocket = client.newWebSocket(
            request,
            object : WebSocketListener() {

                override fun onOpen(
                    webSocket: WebSocket,
                    response: Response
                ) {
                    Log.d(
                        "TunnelWatchStatus",
                        "Status WebSocket povezan!"
                    )
                }

                override fun onMessage(
                    webSocket: WebSocket,
                    text: String
                ) {
                    Log.d(
                        "TunnelWatchStatus",
                        "Status poruka: $text"
                    )

                    onStatusMessage(text)
                }

                override fun onFailure(
                    webSocket: WebSocket,
                    t: Throwable,
                    response: Response?
                ) {
                    Log.e(
                        "TunnelWatchStatus",
                        "Greška status WebSocketa",
                        t
                    )
                }

                override fun onClosed(
                    webSocket: WebSocket,
                    code: Int,
                    reason: String
                ) {
                    Log.d(
                        "TunnelWatchStatus",
                        "Status WebSocket zatvoren"
                    )
                }
            }
        )
    }

    fun disconnect() {
        webSocket?.close(1000, "Aplikacija zatvorena")
        webSocket = null
    }
}
