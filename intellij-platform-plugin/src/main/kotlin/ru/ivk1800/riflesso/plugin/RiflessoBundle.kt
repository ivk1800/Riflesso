package ru.ivk1800.riflesso.plugin

import com.intellij.DynamicBundle
import org.jetbrains.annotations.NonNls
import org.jetbrains.annotations.PropertyKey

/**
 * Provides access to localized messages for the Riflesso plugin.
 *
 * This object loads strings from the `messages.RiflessoBundle` properties file.
 * It offers convenient methods to retrieve messages by their keys, ensuring that
 * all user-facing text is centralized and can be easily internationalized.
 */
@NonNls
private const val BUNDLE = "messages.RiflessoBundle"

object RiflessoBundle : DynamicBundle(BUNDLE) {

    /**
     * Retrieves a localized message by its key.
     *
     * @param key The key corresponding to the message in the properties file.
     * @param params Optional parameters to format into the message string.
     * @return The formatted, localized message.
     */
    @JvmStatic
    fun message(@PropertyKey(resourceBundle = BUNDLE) key: String, vararg params: Any) =
        getMessage(key, *params)
}
