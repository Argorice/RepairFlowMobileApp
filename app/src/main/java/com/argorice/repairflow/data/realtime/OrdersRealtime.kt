package com.argorice.repairflow.data.realtime

import com.argorice.repairflow.data.auth.AuthRepository
import com.argorice.repairflow.data.model.OrderEvent
import com.argorice.repairflow.data.model.OrderEventKind
import com.argorice.repairflow.data.model.OrderStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.net.URLEncoder
import java.util.Collections
import kotlin.math.min

/**
 * A minimal SignalR client: JSON hub protocol over a WebSocket, nothing else.
 * The official Java client drags in RxJava and Gson for what fits in one class.
 *
 * Protocol in short: every message ends with the 0x1E record separator, the first one is
 * a handshake, type 1 is an invocation, type 6 a ping, type 7 a close.
 */
class OrdersRealtime(
    private val http: OkHttpClient,
    private val baseUrl: String,
    private val auth: AuthRepository,
    private val scope: CoroutineScope,
) {
    private val _events = MutableSharedFlow<OrderEvent>(extraBufferCapacity = 32, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val events: SharedFlow<OrderEvent> = _events.asSharedFlow()

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    private val watched: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    @Volatile
    private var socket: WebSocket? = null
    private var job: Job? = null

    fun start() {
        if (job?.isActive == true) return
        job = scope.launch { connectLoop() }
    }

    fun stop() {
        job?.cancel()
        job = null
        socket?.close(1000, null)
        socket = null
        _connected.value = false
    }

    fun watch(orderId: String) {
        if (watched.add(orderId)) hubInvoke("SubscribeToOrder", orderId)
    }

    fun unwatch(orderId: String) {
        if (watched.remove(orderId)) hubInvoke("UnsubscribeFromOrder", orderId)
    }

    private suspend fun CoroutineScope.connectLoop() {
        var attempt = 0
        while (isActive) {
            val token = auth.validAccessToken()
            if (token != null) {
                val closed = CompletableDeferred<Unit>()
                val url = "$baseUrl/hubs/orders?access_token=" + URLEncoder.encode(token, "UTF-8")
                val ws = http.newWebSocket(Request.Builder().url(url).build(), Listener(closed) { attempt = 0 })
                socket = ws

                val pinger = launch {
                    while (isActive) {
                        delay(PING_INTERVAL_MS)
                        ws.send(PING)
                    }
                }

                try {
                    closed.await()
                } finally {
                    pinger.cancel()
                    ws.cancel()
                    socket = null
                    _connected.value = false
                }
            }

            attempt++
            delay(min(30_000L, 1_000L shl min(attempt, 5)))
        }
    }

    private fun hubInvoke(target: String, vararg args: String) {
        val message = buildJsonObject {
            put("type", 1)
            put("target", target)
            put("arguments", buildJsonArray { args.forEach { add(JsonPrimitive(it)) } })
        }
        socket?.send(message.toString() + SEPARATOR)
    }

    private inner class Listener(
        private val closed: CompletableDeferred<Unit>,
        private val onReady: () -> Unit,
    ) : WebSocketListener() {

        private var handshakeDone = false

        override fun onOpen(webSocket: WebSocket, response: Response) {
            webSocket.send("""{"protocol":"json","version":1}""" + SEPARATOR)
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            text.split(SEPARATOR).filter { it.isNotBlank() }.forEach { frame -> handle(webSocket, frame) }
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(1000, null)
            closed.complete(Unit)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            closed.complete(Unit)
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            closed.complete(Unit)
        }

        private fun handle(webSocket: WebSocket, frame: String) {
            val message = runCatching { kotlinx.serialization.json.Json.parseToJsonElement(frame).jsonObject }.getOrNull() ?: return

            if (!handshakeDone) {
                handshakeDone = true
                if (message["error"] != null) {
                    webSocket.close(1000, null)
                    return
                }
                _connected.value = true
                onReady()
                // A fresh connection has no group memberships: subscribe again.
                synchronized(watched) { watched.toList() }.forEach { hubInvoke("SubscribeToOrder", it) }
                return
            }

            when (message["type"]?.jsonPrimitive?.intOrNull) {
                1 -> {
                    val target = message["target"]?.jsonPrimitive?.contentOrNull
                    if (target.equals(EVENT_METHOD, ignoreCase = true)) {
                        val argument = (message["arguments"] as? JsonArray)?.firstOrNull() ?: return
                        parseEvent(argument)?.let { _events.tryEmit(it) }
                    }
                }

                7 -> webSocket.close(1000, null)
            }
        }
    }

    private fun parseEvent(element: JsonElement): OrderEvent? = runCatching {
        val o = element as JsonObject
        OrderEvent(
            orderId = o.field("orderId")!!.jsonPrimitive.content,
            number = o.field("number")?.jsonPrimitive?.contentOrNull.orEmpty(),
            kind = enumOf(o.field("kind"), OrderEventKind.entries),
            status = enumOf(o.field("status"), OrderStatus.entries),
            message = o.field("message")?.takeIf { it !is JsonNull }?.jsonPrimitive?.contentOrNull,
        )
    }.getOrNull()

    /** The JSON protocol uses camelCase, but accept PascalCase as well. */
    private fun JsonObject.field(name: String): JsonElement? =
        this[name] ?: this[name.replaceFirstChar { it.uppercaseChar() }]

    /**
     * The hub sends enum names ("InProgress"). Numbers are still accepted as a fallback for an
     * older server, but names come first: an ordinal breaks as soon as a value is inserted in C#.
     */
    private fun <E : Enum<E>> enumOf(element: JsonElement?, values: List<E>): E {
        val primitive = element!!.jsonPrimitive
        values.firstOrNull { it.name.equals(primitive.content, ignoreCase = true) }?.let { return it }
        return values[primitive.intOrNull ?: error("Unknown enum value ${primitive.content}")]
    }

    private companion object {
        const val SEPARATOR = "\u001e"
        const val EVENT_METHOD = "orderEvent"
        const val PING = "{\"type\":6}\u001e"
        const val PING_INTERVAL_MS = 15_000L
    }
}
