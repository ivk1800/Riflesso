package ru.ivk1800.riflesso

import org.jetbrains.kotlin.compiler.plugin.AbstractCliOption
import org.jetbrains.kotlin.compiler.plugin.CliOption
import org.jetbrains.kotlin.compiler.plugin.CommandLineProcessor
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.config.CompilerConfiguration

/**
 * A [CommandLineProcessor] for the Riflesso compiler plugin.
 *
 * This class defines the command-line options that the plugin accepts, parses their values,
 * and stores them in the `CompilerConfiguration` for use by other components of the plugin.
 */
@OptIn(ExperimentalCompilerApi::class)
@Suppress("unused") // Used via reflection.
class RiflessoCommandLineProcessor : CommandLineProcessor {
    /**
     * The unique identifier for this plugin, sourced from the build configuration.
     * It's used by the compiler to associate command-line options with this specific processor.
     */
    override val pluginId: String = BuildConfig.KOTLIN_PLUGIN_ID

    /**
     * A collection of all `CliOption` objects that this processor recognizes and can parse.
     */
    override val pluginOptions: Collection<CliOption> = listOf(IS_ENABLED)

    /**
     * Parses a single command-line option and stores its value in the [configuration].
     *
     * This method is called by the compiler for each option it finds that belongs to this plugin.
     * It handles the logic for mapping each recognized option to its corresponding key in the configuration.
     *
     * @param option The option that was parsed from the command line.
     * @param value The string value provided for the option.
     * @param configuration The compiler configuration where the parsed value should be stored.
     */
    override fun processOption(option: AbstractCliOption, value: String, configuration: CompilerConfiguration) {
        when(option) {
            IS_ENABLED -> configuration.put(PluginKeys.IS_ENABLED, value.toBoolean())
            else -> throw IllegalArgumentException("Unknown option $option")
        }
    }

    companion object {
        /**
         * Defines the command-line option to enable or disable the plugin.
         * The user can pass a boolean value to control whether the plugin's transformations are applied.
         */
        val IS_ENABLED = CliOption(
            optionName = "isEnabled",
            valueDescription = "<bool>",
            description = "Control whether the Riflesso plugin is active.",
            required = false,
        )
    }
}
