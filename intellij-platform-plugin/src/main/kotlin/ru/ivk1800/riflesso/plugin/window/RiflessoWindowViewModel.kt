package ru.ivk1800.riflesso.plugin.window

import com.intellij.icons.AllIcons
import com.intellij.openapi.Disposable
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import ru.ivk1800.riflesso.HighlightEvent
import ru.ivk1800.riflesso.HighlightEvent.ValueDeclaration
import ru.ivk1800.riflesso.HighlightType
import ru.ivk1800.riflesso.InternalRiflessoApi
import ru.ivk1800.riflesso.ParamState
import ru.ivk1800.riflesso.plugin.ClientConnectionManager
import ru.ivk1800.riflesso.plugin.RiflessoBundle
import ru.ivk1800.riflesso.plugin.RiflessoService
import ru.ivk1800.riflesso.plugin.RiflessoSettings
import java.io.File

/**
 * ViewModel for the Riflesso tool window.
 *
 * This class is responsible for managing the UI state, handling user interactions,
 * and processing events from the [ClientConnectionManager]. It transforms raw
 * highlight events into a structured [RiflessoWindowState] that the UI can render.
 */
@OptIn(InternalRiflessoApi::class)
class RiflessoWindowViewModel(
    private val clientConnectionManager: ClientConnectionManager,
    private val service: RiflessoService,
    private val localFileSystem: LocalFileSystem,
    private val fileDocumentManager: FileDocumentManager,
    private val fileEditorManager: FileEditorManager,
    private val project: Project,
    private val settings: RiflessoSettings,
) : Disposable {
    private val scope = CoroutineScope(Dispatchers.Main + CoroutineName("RiflessoWindowViewModel") + SupervisorJob())

    /**
     * An internal cache storing detailed information for each callable.
     * The key is the callable's unique ID.
     */
    private val calls = mutableMapOf<String, CallableInfo>()

    /**
     * A flow that holds the currently selected callable item in the UI.
     */
    private val selectedCallableFlow = MutableStateFlow<CallableItem?>(null)

    private val _stateFlow = MutableStateFlow<RiflessoWindowState>(
        RiflessoWindowState(
            connectionStatusText = "",
            connectionButtonIcon = AllIcons.Actions.RunAll,
            callablesList = emptyList(),
            parametersList = emptyList(),
        ),
    )

    /**
     * A read-only StateFlow that emits the current UI state.
     * The UI should observe this flow to update itself.
     */
    val stateFlow: StateFlow<RiflessoWindowState> = _stateFlow

    /**
     * Initializes the ViewModel by setting up listeners for connection state,
     * highlight events, and settings changes.
     */
    init {
        listenClientConnectionManagerState()
        listenClientConnectionManagerEvents()

        settings.stateFlow
            .map { it.isShowPackageName }
            .distinctUntilChanged()
            .onEach {
                // When the package name setting changes, clear the cache and rebuild the state.
                calls.clear()
                emitState()
            }
            .launchIn(scope)
    }

    /**
     * Handles a click event on a callable item in the list.
     *
     * @param callable The [CallableItem] that was clicked.
     */
    fun onCallableClick(callable: CallableItem) {
        selectedCallableFlow.value = callable
        emitState()
    }

    /**
     * Handles a double-click event on a callable item.
     *
     * Navigates the user to the source code location of the selected callable.
     *
     * @param callable The [CallableItem] that was double-clicked.
     */
    fun onCallableDoubleClick(callable: CallableItem) {
        val filePath = callable.filePath
        val virtualFile = localFileSystem.findFileByIoFile(File(filePath))
        if (virtualFile != null) {
            val document = fileDocumentManager.getDocument(virtualFile)

            if (document != null) {
                val line = document.getLineNumber(callable.startOffset)
                val column = callable.startOffset - document.getLineStartOffset(line)

                val descriptor = OpenFileDescriptor(
                    /* project = */ project,
                    /* file = */ virtualFile,
                    /* logicalLine = */ line,
                    /* logicalColumn = */ column,
                )

                fileEditorManager.openTextEditor(descriptor, true)
            }
        }
    }

    /**
     * Handles the click event for the main start/stop button.
     *
     * Toggles the connection state by starting or stopping the [RiflessoService].
     */
    fun onStartStopClick() {
        when (clientConnectionManager.stateFlow.value) {
            is ClientConnectionManager.State.Error,
            is ClientConnectionManager.State.Stopped,
                -> {
                service.start()
            }

            is ClientConnectionManager.State.Connected,
            is ClientConnectionManager.State.WaitConnection,
                -> {
                service.stop()
            }
        }
    }

    /**
     * Handles the click event for the "Clear List" button.
     *
     * Clears all tracked callables from the internal cache and updates the UI state.
     */
    fun onClearCallablesListClick() {
        calls.clear()
        emitState()
    }

    /**
     * Cleans up resources by cancelling the coroutine scope when the ViewModel is no longer needed.
     */
    override fun dispose() {
        scope.cancel()
    }

    /**
     * Listens for [HighlightEvent]s from the [clientConnectionManager].
     *
     * For each event, it updates the corresponding entry in the [calls] cache,
     * incrementing recomposition or skip counts, and then triggers a state emission.
     */
    private fun listenClientConnectionManagerEvents() {
        clientConnectionManager
            .eventsFlow
            .onEach { event ->
                val callableId = event.callableId
                val callable = calls.getOrPut(callableId) {
                    createCallableInfo(
                        event = event,
                        initialSkipsCount = when (event.type) {
                            HighlightType.Recomposition -> 0
                            HighlightType.Skip -> 1
                        },
                        initialRecompositionsCount = when (event.type) {
                            HighlightType.Recomposition -> 1
                            HighlightType.Skip -> 0
                        },
                    )
                }

                calls[callableId] = callable.copy(
                    recompositionsCount = when (event.type) {
                        HighlightType.Recomposition -> {
                            callable.recompositionsCount + 1
                        }

                        HighlightType.Skip -> {
                            callable.recompositionsCount
                        }
                    },
                    skipsCount = when (event.type) {
                        HighlightType.Recomposition -> {
                            callable.skipsCount
                        }

                        HighlightType.Skip -> {
                            callable.skipsCount + 1
                        }
                    },
                    lastParams = event.params,
                )

                emitState()
            }
            .launchIn(scope)
    }

    /**
     * Listens for state changes in the [clientConnectionManager].
     *
     * Updates the UI state with the appropriate connection status text and button icon.
     */
    private fun listenClientConnectionManagerState() {
        clientConnectionManager.stateFlow
            .onEach { state ->
                _stateFlow.update { currentState ->
                    val connectionStateText = when (state) {
                        is ClientConnectionManager.State.Error -> RiflessoBundle.message("connectionStateError")
                        is ClientConnectionManager.State.Stopped -> RiflessoBundle.message("connectionStateStopped")
                        is ClientConnectionManager.State.Connected -> RiflessoBundle.message("connectionStateConnected")
                        is ClientConnectionManager.State.WaitConnection -> RiflessoBundle.message("connectionStateWaitConnection")
                    }

                    val connectionButtonIcon = when (state) {
                        is ClientConnectionManager.State.Error,
                        is ClientConnectionManager.State.Stopped,
                            -> AllIcons.Actions.RunAll

                        is ClientConnectionManager.State.Connected,
                        is ClientConnectionManager.State.WaitConnection,
                            -> AllIcons.Actions.Pause
                    }

                    currentState.copy(
                        connectionStatusText = connectionStateText,
                        connectionButtonIcon = connectionButtonIcon,
                    )
                }
            }
            .launchIn(scope)
    }

    /**
     * Creates an initial [CallableInfo] object from the first received [HighlightEvent] for a given callable.
     */
    private fun createCallableInfo(
        event: HighlightEvent,
        initialRecompositionsCount: Int,
        initialSkipsCount: Int,
    ): CallableInfo =
        CallableInfo(
            functionName = createFunctionName(event),
            recompositionsCount = initialRecompositionsCount,
            skipsCount = initialSkipsCount,
            startOffset = event.startOffset,
            filePath = event.filePath,
            lastParams = event.params,
            id = event.callableId,
        )

    /**
     * Creates a formatted display name for a callable.
     *
     * The name includes package names if the corresponding setting is enabled.
     */
    private fun createFunctionName(item: HighlightEvent): String = buildList<String> {
        val parentFunctionName = item.parentFunctionName
        if (parentFunctionName != null) {
            val parentFunctionPackageName = item.parentFunctionPackageName
            if (settings.isShowPackageName && parentFunctionPackageName != null) {
                add(parentFunctionPackageName)
            }
            add(parentFunctionName)
        }

        val callableName = item.callableName
        if (callableName != null) {
            val callablePackageName = item.callablePackageName
            if (settings.isShowPackageName && callablePackageName != null) {
                add(callablePackageName)
            }
            add(callableName)
        } else {
            add("<${RiflessoBundle.message("anonymous")}>")
        }
    }
        .joinToString(separator = ".")

    /**
     * Builds and emits the new UI state based on the current data.
     *
     * This function transforms the internal [calls] cache and the [selectedCallableFlow]
     * into the public [RiflessoWindowState] that the UI observes.
     */
    private fun emitState() {
        val selectedCallable = selectedCallableFlow.value
        _stateFlow.update {
            it.copy(
                parametersList = if (selectedCallable != null) {
                    calls[selectedCallable.id]?.lastParams?.map {
                        ParameterItem(
                            name = it.name,
                            value = it.value,
                            state = it.state,
                        )
                    }
                        .orEmpty()
                } else {
                    emptyList()
                },
                callablesList = calls
                    .values
                    .sortedByDescending { it.recompositionsCount }
                    .map {
                        CallableItem(
                            startOffset = it.startOffset,
                            title = it.functionName,
                            filePath = it.filePath,
                            recompositionsCount = it.recompositionsCount,
                            skipsCount = it.skipsCount,
                            id = it.id,
                        )
                    },
            )
        }
    }
}

/**
 * Represents a callable item displayed in the UI list.
 *
 * @param startOffset The starting character offset of the callable in its source file.
 * @param title The display title of the callable, typically its formatted name.
 * @param recompositionsCount The total number of times this callable has recomposed.
 * @param skipsCount The total number of times this callable was skipped during recomposition.
 * @param filePath The absolute path to the file containing the callable.
 * @param id The unique identifier for the callable.
 */
data class CallableItem(
    val startOffset: Int,
    val title: String,
    val recompositionsCount: Int,
    val skipsCount: Int,
    val filePath: String,
    val id: String,
)

/**
 * Represents a parameter of a selected callable, displayed in the UI.
 *
 * @param name The name of the parameter.
 * @param value The value of the parameter, or null if it's not available.
 * @param state The state of the parameter (e.g., stable, unstable).
 */
@OptIn(InternalRiflessoApi::class)
data class ParameterItem(
    val name: String,
    val value: Any?,
    val state: ParamState,
)

/**
 * An internal data class for caching detailed information about a single callable.
 * This is not exposed to the UI directly.
 *
 * @param filePath The absolute path to the file containing the callable.
 * @param startOffset The starting character offset of the callable in its source file.
 * @param recompositionsCount The total number of times this callable has recomposed.
 * @param skipsCount The total number of times this callable was skipped during recomposition.
 * @param functionName The full, formatted name of the callable, including package names if applicable.
 * @param id The unique identifier for the callable.
 * @param lastParams A list of parameters from the most recent highlight event for this callable.
 */
@OptIn(InternalRiflessoApi::class)
private data class CallableInfo(
    val filePath: String,
    val startOffset: Int,
    val recompositionsCount: Int,
    val skipsCount: Int,
    val functionName: String,
    val id: String,
    val lastParams: List<ValueDeclaration>,
)
