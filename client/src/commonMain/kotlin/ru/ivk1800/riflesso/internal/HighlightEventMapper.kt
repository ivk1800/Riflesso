package ru.ivk1800.riflesso.internal

import ru.ivk1800.riflesso.HighlightEvent
import ru.ivk1800.riflesso.HighlightManager.Event
import ru.ivk1800.riflesso.InternalRiflessoApi
import ru.ivk1800.riflesso.ParamState
import ru.ivk1800.riflesso.ValueDeclaration

/**
 * Internal mapper for converting an internal [Event] into a serializable [HighlightEvent].
 *
 * This object handles the transformation logic, including decoding the stability states of parameters
 * from a list of special variables.
 */
@OptIn(InternalRiflessoApi::class)
internal object HighlightEventMapper {
    /**
     * Maps an internal [Event] to a public [HighlightEvent].
     *
     * This function decodes the parameter stability states from special variables within the event
     * and constructs the final, serializable event object.
     *
     * @param event The internal event to be mapped.
     * @return The corresponding public [HighlightEvent].
     */
    fun mapToHighlightEvent(event: Event): HighlightEvent {
        val paramsState = getParamStates(event.variables)
        return HighlightEvent(
            fileId = event.fileId,
            filePath = event.filePath,
            startOffset = event.startOffset,
            endOffset = event.endOffset,
            callableId = event.callableId,
            callableName = event.callableName,
            parentFunctionName = event.parentFunctionName,
            callablePackageName = event.callablePackageName,
            parentFunctionPackageName = event.parentFunctionPackageName,
            params = event.params.mapIndexedNotNull { index, item ->
                val state = paramsState.getOrNull(index) ?: return@mapIndexedNotNull null
                HighlightEvent.ValueDeclaration(
                    name = item.name,
                    type = item.type,
                    value = item.value,
                    state = state,
                )
            },
            type = event.type,
        )
    }

    /**
     * Decodes the [ParamState] for each parameter from a list of [ValueDeclaration]s.
     *
     * It prioritizes finding variables with the [DIRTY_VAR] prefix. If none are found,
     * it falls back to variables with the [CHANGED_VAR] prefix. The integer values of these
     * variables are then decoded into a list of [ParamState]s.
     *
     * @param variables The list of variables containing the encoded state information.
     * @return A list of decoded [ParamState]s.
     */
    private fun getParamStates(variables: List<ValueDeclaration>): List<ParamState> {
        val vars =
            (variables.filterByPrefix(DIRTY_VAR).takeIf { it.isNotEmpty() }
                ?: variables.filterByPrefix(CHANGED_VAR))
        return ParamState.decode(vars.map { it.value as Int })
    }

    /**
     * A private extension function to filter a list of [ValueDeclaration]s by a given name prefix and sorts the result.
     */
    private fun List<ValueDeclaration>.filterByPrefix(prefix: String) =
        filter { it.name.startsWith(prefix) }.sortedBy { it.name }

    /**
     * Prefix for the variable that holds the encoded 'dirty' state of parameters.
     */
    private const val CHANGED_VAR = "\$changed"

    /**
     * Prefix for the variable that holds the encoded 'changed' state of parameters.
     */
    private const val DIRTY_VAR = "\$dirty"
}
