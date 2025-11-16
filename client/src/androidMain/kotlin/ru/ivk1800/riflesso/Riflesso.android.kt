package ru.ivk1800.riflesso

import android.util.Log

internal actual val logger by lazy {
    object : Logger {
        override fun debug(message: String) {
            Log.d("Riflesso", message)
        }
        override fun error(error: Throwable) {
            Log.e("Riflesso", null, error)
        }
    }
}

/**
 * Provides the actual hostname for the server connection on the Android platform.
 *
 * The value `10.0.2.2` is a special IP address that an Android emulator can use
 * to connect to the `localhost` (127.0.0.1) of the host machine it is running on.
 */
internal actual val hostName: String = "10.0.2.2"
