package ru.ivk1800.riflesso

import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.config.CompilerConfiguration

/**
 * A [CompilerPluginRegistrar] for the Riflesso compiler plugin.
 *
 * This class is responsible for conditionally registering the plugin's IR generation extension
 * with the Kotlin compiler based on the provided configuration. It serves as the main
 * entry point for the plugin during the compilation process.
 */
@OptIn(ExperimentalCompilerApi::class)
class RiflessoComponentRegistrar : CompilerPluginRegistrar() {
    /**
     * Indicates that this plugin is compatible with the new K2 compiler frontend.
     */
    override val supportsK2 = true

    /**
     * Registers the plugin's extensions with the compiler.
     *
     * It checks the [CompilerConfiguration] for the [PluginKeys.IS_ENABLED] flag.
     * If the flag is true or not set (defaulting to true), it registers the
     * [RiflessoIrGenerationExtension] to modify the IR during compilation.
     *
     * @param configuration The compiler configuration provided to the plugin.
     */
    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        val isEnabled = configuration.get(PluginKeys.IS_ENABLED) ?: true

        if (isEnabled) {
            IrGenerationExtension.registerExtension(RiflessoIrGenerationExtension())
        }
    }
}
