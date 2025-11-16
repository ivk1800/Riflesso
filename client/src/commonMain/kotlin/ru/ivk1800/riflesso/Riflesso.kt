package ru.ivk1800.riflesso

import io.ktor.network.selector.SelectorManager
import io.ktor.network.sockets.aSocket
import io.ktor.network.sockets.openWriteChannel
import io.ktor.utils.io.writeStringUtf8
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.isActive
import kotlinx.serialization.json.Json
import ru.ivk1800.riflesso.HighlightManager.Event
import ru.ivk1800.riflesso.internal.HighlightEventMapper
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.time.Duration.Companion.seconds

/**
 * The hostname of the server to connect to.
 * This property expects a platform-specific implementation.
 */
internal expect val hostName: String

/**
 * The logger instance used for debug output.
 * This property expects a platform-specific implementation that conforms to the [Logger] interface.
 */
internal expect val logger: Logger

/**
 * The main entry point for the Riflesso client library.
 *
 * This object manages a persistent TCP connection to a server to send highlight events.
 * It handles the connection lifecycle, including automatic reconnections and periodic pings.
 * Use the [initialize] method to start the client.
 */
@OptIn(ExperimentalAtomicApi::class, ExperimentalCoroutinesApi::class, InternalRiflessoApi::class)
object Riflesso {
    private val scope = CoroutineScope(Dispatchers.Default + CoroutineName("Riflesso") + SupervisorJob())

    private const val PORT = 10080
    private val RECONNECTION_INTERVAL = 3.seconds
    private val PING_INTERVAL = 3.seconds

    private val _stateFlow = MutableStateFlow(State.Idle)
    private val isStartedFlow = MutableStateFlow(false)

    @Volatile
    internal var isDebugLogsEnabled = false
        private set

    /**
     * Initializes and starts the Riflesso client.
     *
     * This method is idempotent; subsequent calls after the first successful initialization
     * will have no effect. It accepts an optional [initializer] block to configure the client
     * before startup.
     *
     * @param initializer An optional configuration block to customize the client's behavior.
     */
    @Synchronized
    fun initialize(initializer: (Config.() -> Unit)? = null) {
        if (isStartedFlow.value) {
            return
        }

        if (initializer != null) {
            Config().apply { initializer() }
        } else {
            Config()
        }
            .also { config ->
                isDebugLogsEnabled = config.isDebugLogsEnabled
            }

        initInternal()
        isStartedFlow.value = true
    }

    private fun initInternal() {
        flow { emit(SelectorManager(Dispatchers.Default)) }
            .flatMapLatest { selectorManager ->
                isStartedFlow
                    .flatMapLatest { isStarted ->
                        if (isStarted) {
                            callbackFlow {
                                while (isActive) {
                                    connect(selectorManager)
                                    delay(RECONNECTION_INTERVAL)
                                }
                            }
                        } else {
                            emptyFlow<Unit>()
                        }
                    }
            }
            .launchIn(scope)

        if (isDebugLogsEnabled) {
            _stateFlow
                .onEach { logger.debug("New state: $it") }
                .launchIn(scope)
        }
    }

    private suspend fun connect(selectorManager: SelectorManager) {
        _stateFlow.value = State.Connecting

        try {
            val socket = aSocket(selectorManager).tcp().connect(hostName, PORT)

            val sendChannel = socket.openWriteChannel(autoFlush = true)

            _stateFlow.value = State.Connected
            try {
                val helloEvent = Json.encodeToString<ConnectionEvent>(ConnectionEvent.Hello("Hello"))
                sendChannel.writeStringUtf8(helloEvent + "\n")

                merge(
                    flow<Event> {
                        while (true) {
                            val raw = Json.encodeToString<ConnectionEvent>(ConnectionEvent.Ping())
                            sendChannel.writeStringUtf8(raw + "\n")
                            delay(PING_INTERVAL)
                        }
                    },
                    HighlightManager.events,
                )
                    .map(HighlightEventMapper::mapToHighlightEvent)
                    .catch {
                        _stateFlow.value = State.Error
                        if (isDebugLogsEnabled) {
                            logger.error(it)
                        }
                    }
                    .onEach { event ->
                        val raw = Json.encodeToString<ConnectionEvent>(ConnectionEvent.Highlight(event))
                        sendChannel.writeStringUtf8(raw + "\n")
                    }
                    .collect()
            } catch (e: Throwable) {
                _stateFlow.value = State.Error
                if (isDebugLogsEnabled) {
                    logger.error(e)
                }
            } finally {
                socket.close()
            }
        } catch (e: Throwable) {
            _stateFlow.value = State.Error
            if (isDebugLogsEnabled) {
                logger.error(e)
            }
        }
    }

    /**
     * Configuration object for the Riflesso client.
     *
     * Provide an instance of this class via the block in [initialize]
     * to customize client behavior.
     */
    class Config internal constructor() {
        /**
         * Flag to enable or disable debug logging.
         */
        var isDebugLogsEnabled: Boolean = false
    }

    private enum class State {
        Idle,
        Connecting,
        Connected,
        Error,
    }
}
