package ru.ivk1800.riflesso

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * Internal manager for dispatching highlight events.
 *
 * This object provides a central mechanism for creating and emitting [Event]s
 * through a shared flow. Components within the module can subscribe to [events]
 * to react to new highlights.
 */
@OptIn(InternalRiflessoApi::class)
internal object HighlightManager {
    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = Int.MAX_VALUE)
    /**
     * A shared flow that emits all dispatched [Event]s.
     */
    val events: Flow<Event> = _events

    /**
     * Dispatches a new [Event] to be emitted by the [events] flow.
     *
     * @param event The event to dispatch.
     */
    fun dispatch(event: Event) {
        _events.tryEmit(event)
    }

    /**
     * Represents a single highlight event to be processed.
     *
     * @param filePath The absolute path to the source file.
     * @param fileId A unique identifier for the file.
     * @param startOffset The starting character offset of the highlighted region.
     * @param endOffset The ending character offset of the highlighted region.
     * @param callableName The name of the callable (e.g., function or composable).
     * @param callableId An identifier for the callable, unique within the current build session.
     * @param parentFunctionName The name of the parent function or composable.
     * @param callablePackageName The package name of the callable.
     * @param parentFunctionPackageName The package name of the parent function.
     * @param params A list of function parameters and captured variables for the callable.
     * @param variables A list of local variables within the callable's scope.
     * @param type The type of highlight event.
     */
    data class Event(
        val filePath: String,
        val fileId: String,
        val startOffset: Int,
        val endOffset: Int,
        val callableName: String?,
        val callableId: String,
        val parentFunctionName: String?,
        val callablePackageName: String?,
        val parentFunctionPackageName: String?,
        val params: List<ValueDeclaration>,
        val variables: List<ValueDeclaration>,
        val type: HighlightType,
    )
}

/**
 * Represents the declaration of a parameter or a variable.
 *
 * @param name The name of the parameter or variable.
 * @param type The type of the parameter or variable, represented as a string.
 * @param value The runtime value of the parameter or variable.
 */
@InternalRiflessoApi
data class ValueDeclaration(
    val name: String,
    val type: String,
    val value: Any?,
)

/**
 * Creates and dispatches a highlight event.
 *
 * This is a convenience function for constructing a [HighlightManager.Event] and
 * dispatching it through the [HighlightManager]. If debug logs are enabled,
 * the event will be logged.
 *
 * @param filePath The absolute path to the source file.
 * @param fileId A unique identifier for the file.
 * @param startOffset The starting character offset of the highlighted region.
 * @param endOffset The ending character offset of the highlighted region.
 * @param callableName The name of the callable (e.g., function or composable).
 * @param callableId An identifier for the callable, unique within the current build session.
 * @param parentFunctionName The name of the parent function or composable.
 * @param callablePackageName The package name of the callable.
 * @param parentFunctionPackageName The package name of the parent function.
 * @param params The list of function parameters for the callable.
 * @param variables The list of local variables within the callable's scope.
 * @param type The type of highlight event.
 */
@InternalRiflessoApi
fun highlight(
    filePath: String,
    fileId: String,
    startOffset: Int,
    endOffset: Int,
    callableName: String?,
    callableId: String,
    parentFunctionName: String?,
    callablePackageName: String?,
    parentFunctionPackageName: String?,
    params: List<ValueDeclaration>,
    variables: List<ValueDeclaration>,
    type: HighlightType,
) {
    val event = HighlightManager.Event(
        filePath = filePath,
        fileId = fileId,
        startOffset = startOffset,
        endOffset = endOffset,
        callableName = callableName,
        callableId = callableId,
        parentFunctionName = parentFunctionName,
        callablePackageName = callablePackageName,
        parentFunctionPackageName = parentFunctionPackageName,
        params = buildList {
            addAll(params)
            addAll(variables)
        },
        variables = variables,
        type = type,
    )
    if (Riflesso.isDebugLogsEnabled) {
        logger.debug(event.toString())
    }
    HighlightManager.dispatch(event)
}
