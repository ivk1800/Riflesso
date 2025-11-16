package ru.ivk1800.riflesso

internal actual val logger by lazy {
    object : Logger {
        override fun debug(message: String) {
            println(message)
        }

        override fun error(error: Throwable) {
            error.printStackTrace()
        }
    }
}

/**
 * Provides the actual hostname for the server connection on the desktop JVM platform.
 *
 * The value `127.0.0.1` is the standard IPv4 loopback address, which refers to the
 * local machine. This configuration is used when the client and server are intended
 * to run on the same computer.
 */
internal actual val hostName: String = "127.0.0.1"
