package ru.ivk1800.riflesso

/**
 * Defines a simple logging contract for use within the module.
 *
 * This interface provides an abstraction for logging operations, allowing the
 * underlying logging implementation to be swapped without changing the calling code.
 */
internal interface Logger {
    /**
     * Logs a message at the debug level.
     *
     * @param message The debug message to be logged.
     */
    fun debug(message: String)

    /**
     * Logs an error, typically an exception or failure.
     *
     * @param error The [Throwable] instance representing the error to be logged.
     */
    fun error(error: Throwable)
}
