package ru.ivk1800.riflesso

import kotlinx.serialization.Serializable
import ru.ivk1800.riflesso.internal.AnyAsStringOrPrimitiveSerializer

/**
 * Represents a single event signaling that a specific part of the code should be highlighted.
 *
 * This data class is designed to be serialized and deserialized, typically for communication
 * between an external client and the IDE plugin. It encapsulates all necessary information
 * about a code segment, its context, and the reason for the highlight.
 */
@Serializable
@InternalRiflessoApi
data class HighlightEvent(
    /**
     * The absolute path to the source file containing the highlighted code.
     */
    val filePath: String,

    /**
     * A unique identifier for the file, used for efficient lookups.
     */
    val fileId: String,

    /**
     * The starting character offset of the highlighted region within the file.
     */
    val startOffset: Int,

    /**
     * The ending character offset of the highlighted region within the file.
     */
    val endOffset: Int,

    /**
     * The name of the callable (e.g., function or composable) being highlighted.
     * This can be null for anonymous or lambda expressions.
     */
    val callableName: String?,

    /**
     * An identifier for the callable, unique within the current build session.
     * This value is not stable and will be different each time the code is compiled.
     * It is used to correlate multiple events (e.g., recompositions) for the same
     * callable during a single run.
     */
    val callableId: String,

    /**
     * The name of the parent function or composable that contains the highlighted callable.
     */
    val parentFunctionName: String?,

    /**
     * The package name of the highlighted callable.
     */
    val callablePackageName: String?,

    /**
     * The package name of the parent function.
     */
    val parentFunctionPackageName: String?,

    /**
     * A list of parameters and their values at the moment the event was triggered.
     */
    val params: List<ValueDeclaration>,

    /**
     * The type of highlight event, which determines how it should be visualized.
     */
    val type: HighlightType,
) {
    /**
     * Represents a single function parameter and its state at the time of a [HighlightEvent].
     */
    @Serializable
    data class ValueDeclaration(
        /**
         * The name of the parameter.
         */
        val name: String,

        /**
         * The type of the parameter, represented as a string (e.g., "String", "MyClass").
         */
        val type: String,

        /**
         * The runtime value of the parameter. Can be null.
         */
        @Serializable(with = AnyAsStringOrPrimitiveSerializer::class)
        val value: Any?,

        /**
         * The stability state of the parameter, which influences recomposition behavior.
         */
        val state: ParamState,
    )
}
