package ru.ivk1800.riflesso

import org.jetbrains.kotlin.config.CompilerConfigurationKey

/**
 * Defines configuration keys for the Riflesso compiler plugin.
 *
 * These keys are used to access plugin-specific settings from the [org.jetbrains.kotlin.config.CompilerConfiguration]
 * during the compilation process.
 */
object PluginKeys {
    /**
     * A configuration key to determine if the plugin is enabled.
     *
     * Use this key with the compiler configuration to retrieve a [Boolean] value
     * indicating whether the plugin's transformations should be applied.
     */
    val IS_ENABLED = CompilerConfigurationKey<Boolean>("isEnabled")
}
