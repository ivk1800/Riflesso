package ru.ivk1800.riflesso

import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment

/**
 * An [IrGenerationExtension] for the Riflesso compiler plugin.
 *
 * This extension serves as the main entry point for the plugin's logic during the IR
 * (Intermediate Representation) generation phase. It is responsible for initiating the
 * process of injecting highlight-related calls into the compiled code.
 */
class RiflessoIrGenerationExtension() : IrGenerationExtension {
    /**
     * Called by the compiler to transform the IR of a module.
     *
     * This method creates a [HighlightInjector] visitor and applies it to all
     * declarations within the [moduleFragment]. The visitor is responsible for
     * finding the appropriate locations and injecting the necessary function calls.
     *
     * @param moduleFragment The IR representation of the entire Kotlin module being compiled.
     * @param pluginContext The context providing access to the compiler's infrastructure, such as the type system and symbol table.
     */
    override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
        val visitor = HighlightInjector(pluginContext)
        moduleFragment.acceptChildren(visitor, HighlightInjector.Data())
    }
}
