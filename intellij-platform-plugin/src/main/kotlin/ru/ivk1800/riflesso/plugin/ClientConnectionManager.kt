package ru.ivk1800.riflesso.plugin

import io.ktor.network.selector.SelectorManager
import io.ktor.network.sockets.ServerSocket
import io.ktor.network.sockets.Socket
import io.ktor.network.sockets.aSocket
import io.ktor.network.sockets.openReadChannel
import io.ktor.utils.io.readUTF8Line
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import ru.ivk1800.riflesso.ConnectionEvent
import ru.ivk1800.riflesso.HighlightEvent
import ru.ivk1800.riflesso.InternalRiflessoApi

/**
 * Manages a TCP server socket to receive and process highlight events from a client.
 *
 * This class handles the server lifecycle, including starting, stopping, and automatic retries on errors.
 * It exposes the current connection state through a [StateFlow] and emits received [HighlightEvent]s
 * through a shared [Flow].
 *
 * The manager implements [AutoCloseable] to ensure proper resource cleanup.
 */
@OptIn(ExperimentalCoroutinesApi::class, InternalRiflessoApi::class)
class ClientConnectionManager : AutoCloseable {
    val scope = CoroutineScope(Dispatchers.Main + CoroutineName("ClientConnectionManager") + SupervisorJob())

    private val isActiveFlow = MutableStateFlow<Boolean>(false)

    private val _stateFlow = MutableStateFlow<State>(State.Stopped)
    /**
     * A [StateFlow] representing the current state of the connection manager.
     *
     * Possible states are defined in the [State] sealed interface.
     * This flow can be observed to react to connection status changes.
     */
    val stateFlow: StateFlow<State> = _stateFlow

    private val _eventsFlow = MutableSharedFlow<HighlightEvent>(extraBufferCapacity = Int.MAX_VALUE)
    /**
     * A shared [Flow] that emits [HighlightEvent] objects received from a connected client.
     *
     * This flow is active only when a client is connected and sending valid highlight events.
     */
    val eventsFlow: Flow<HighlightEvent> = _eventsFlow

    private val _retryEventFlow = MutableSharedFlow<Unit>()

    init {
        isActiveFlow.flatMapLatest { isActive ->
            if (isActive) {
                _retryEventFlow.onStart { emit(Unit) }
                    .flatMapLatest {
                        createSocketFlow()
                    }
            } else {
                _stateFlow.value = State.Stopped
                emptyFlow<Unit>()
            }
        }
            .launchIn(scope)
    }

    /**
     * Starts the connection manager.
     *
     * If the manager is in an error state, this will trigger a retry.
     * If it is already stopped, it will begin listening for connections.
     */
    fun start() {
        if (scope.isActive) {
            if (_stateFlow.value is State.Error) {
                scope.launch { _retryEventFlow.emit(Unit) }
            } else {
                isActiveFlow.value = true
            }
        }
    }

    /**
     * Stops the connection manager gracefully.
     *
     * This will close the server socket and prevent new connections.
     */
    fun stop() {
        if (scope.isActive) {
            isActiveFlow.value = false
        }
    }

    /**
     * Closes the connection manager and releases all resources.
     *
     * This method should be called when the manager is no longer needed.
     * It cancels the internal coroutine scope.
     */
    override fun close() {
        stop()
        scope.coroutineContext.cancel()
    }

    private fun createSocketFlow(): Flow<Unit> =
        callbackFlow<Unit> {
            val selectorManager = SelectorManager(Dispatchers.Default)
            val serverSocket = aSocket(selectorManager).tcp().bind(hostname = HOSTNAME, port = PORT)

            launch {
                while (isActive) {
                    try {
                        acceptConnection(serverSocket)
                    } catch (_: Exception) {
                        // TODO add logs
                    }
                }
            }

            awaitClose {
                selectorManager.close()
                serverSocket.close()
            }
        }
            .catch { error ->
                error.printStackTrace()
                _stateFlow.value = State.Error(error)
            }

    private suspend fun CoroutineScope.acceptConnection(serverSocket: ServerSocket) {
        while (this.isActive) {
            _stateFlow.value = State.WaitConnection
            val socket = serverSocket.accept()
            _stateFlow.value = State.Connected
            receiveMessages(socket)
        }
    }

    private suspend fun CoroutineScope.receiveMessages(socket: Socket) {
        val receiveChannel = socket.openReadChannel()
        try {
            while (this.isActive) {
                val eventRaw = receiveChannel.readUTF8Line()
                if (eventRaw == null) {
                    break
                }

                val event = Json.decodeFromString<ConnectionEvent>(eventRaw)

                when (event) {
                    is ConnectionEvent.Highlight -> {
                        _eventsFlow.tryEmit(event.value)
                    }

                    is ConnectionEvent.Hello -> {
                        _stateFlow.value = State.Connected
                    }

                    is ConnectionEvent.Ping -> Unit
                }
            }
        } finally {
            receiveChannel.cancel(null)
        }
    }

    /**
     * Represents the possible states of the [ClientConnectionManager].
     */
    sealed interface State {
        /**
         * The manager is not running and not listening for connections.
         */
        data object Stopped : State

        /**
         * The manager is running and waiting for a client to connect.
         */
        data object WaitConnection : State

        /**
         * A client is successfully connected, and the manager is receiving messages.
         */
        object Connected : State

        /**
         * An error has occurred, for example, the server socket failed to bind.
         *
         * @param error The throwable that caused the error.
         */
        data class Error(val error: Throwable) : State
    }

    private companion object {
        private const val HOSTNAME = "127.0.0.1"
        private const val PORT = 10080
    }
}
