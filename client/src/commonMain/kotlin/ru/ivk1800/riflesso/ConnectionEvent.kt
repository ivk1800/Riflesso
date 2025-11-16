package ru.ivk1800.riflesso

import kotlinx.serialization.Serializable

/**
 * Defines a sealed interface for all events that can be sent or received over the connection.
 *
 * This interface uses `kotlinx.serialization` to allow its implementations to be easily
 * converted to and from a structured format like JSON. The sealed nature ensures that
 * only the defined subclasses (`Hello`, `Highlight`, `Ping`) can be represented,
 * providing type safety when handling incoming events.
 */
@Serializable
@InternalRiflessoApi
sealed interface ConnectionEvent {
    /**
     * Represents a greeting or handshake event.
     *
     * @param message A string message, typically used to confirm a successful connection or to provide initial information.
     */
    @Serializable
    data class Hello(val message: String) : ConnectionEvent

    /**
     * Represents an event that contains information for a code highlight.
     *
     * @param value The [HighlightEvent] object containing all the necessary details to perform the highlight in the IDE.
     */
    @Serializable
    data class Highlight(val value: HighlightEvent) : ConnectionEvent

    /**
     * Represents a simple ping event, typically used to keep the connection alive or check for responsiveness.
     */
    @Serializable
    class Ping : ConnectionEvent
}
