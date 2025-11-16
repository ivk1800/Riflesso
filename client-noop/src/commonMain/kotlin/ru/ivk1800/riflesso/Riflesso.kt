package ru.ivk1800.riflesso

/**
 * The main entry point for the Riflesso client library.
 *
 * This specific implementation is a no-op stub, providing a common API
 * across different platforms without performing any actual operations.
 */
object Riflesso {
    /**
     * Initializes the Riflesso client.
     *
     * In this no-op implementation, this method does nothing.
     *
     * @param initializer An optional configuration block. In this implementation, the block is not executed.
     */
    fun initialize(initializer: (Config.() -> Unit)? = null) = Unit

    class Config internal constructor() {
        var isDebugLogsEnabled: Boolean = false
    }
}
