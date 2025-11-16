package ru.ivk1800.riflesso

import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.SourceRangeInfo
import org.jetbrains.kotlin.ir.UNDEFINED_OFFSET
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrEnumEntry
import org.jetbrains.kotlin.ir.declarations.IrValueDeclaration
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.declarations.IrVariable
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.impl.IrCallImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrConstImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrConstructorCallImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrGetEnumValueImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrGetValueImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrVarargImpl
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol
import org.jetbrains.kotlin.ir.types.classFqName
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.constructors
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import java.util.UUID

/**
 * Builds a list of IR (Intermediate Representation) expressions to be used as arguments for a highlight function call.
 *
 * This class is used within a Kotlin compiler plugin to construct calls that report code events
 * (like recomposition or skipping) to an external tool. It takes various metadata about a code element
 * and converts it into a structured list of IR arguments that can be inserted into the compiled code.
 *
 * @param context The [IrPluginContext] providing access to the compilation environment, such as type system and symbol lookups.
 */
class HighlightCallArgumentsBuilder(
    private val context: IrPluginContext,
) {
    /**
     * A cached reference to the `kotlin.collections.listOf` function.
     * It is lazy-loaded to avoid repeated lookups during compilation.
     */
    private val listOfSymbol by lazy {
        context.referenceFunctions(CallableId(FqName("kotlin.collections"), Name.identifier("listOf")))
            .toList()[1]
    }

    /**
     * The [ClassId] for the `ru.ivk1800.riflesso.ParamState` class.
     * Used to reference the class symbol.
     */
    private val paramStateClassId = ClassId.topLevel(FqName("ru.ivk1800.riflesso.ParamState"))

    /**
     * A cached reference to the [IrClassSymbol] for `ParamState`.
     * Used for creating instances and accessing type information.
     */
    private val paramStateSymbol: IrClassSymbol by lazy {
        context.referenceClass(paramStateClassId)
            ?: error("ParamState not found on compilation classpath: $paramStateClassId")
    }

    /**
     * A cached reference to the [IrClassSymbol] for `ru.ivk1800.riflesso.ValueDeclaration`.
     */
    private val valueDeclarationClassSymbol: IrClassSymbol by lazy {
        context.referenceClass(ClassId.topLevel(FqName("ru.ivk1800.riflesso.ValueDeclaration")))
            ?: error("ValueDeclaration class not found")
    }

    /**
     * A cached reference to the primary constructor of the `ValueDeclaration` class.
     * Used to create new instances of `ValueDeclaration` in the IR.
     */
    private val valueDeclarationClassCtor: IrConstructor by lazy {
        val paramClass = valueDeclarationClassSymbol.owner
        paramClass.primaryConstructor ?: paramClass.constructors.firstOrNull()
        ?: error("Param constructor not found")
    }

    /**
     * A cached reference to the [IrClassSymbol] for `ru.ivk1800.riflesso.HighlightType`.
     */
    private val highlightTypeClassSymbol: IrClassSymbol by lazy {
        context.referenceClass(ClassId.topLevel(FqName("ru.ivk1800.riflesso.HighlightType")))
            ?: error("HighlightType not found")
    }

    /**
     * A cached reference to the `Recomposition` enum entry within `HighlightType`.
     * Used to represent a recomposition event.
     */
    private val recompositionEnumEntry: IrEnumEntry by lazy {
        val name = Name.identifier("Recomposition")
        val stateClass = highlightTypeClassSymbol.owner
        stateClass.declarations.filterIsInstance<IrEnumEntry>()
            .firstOrNull { it.name == name }
            ?: error("HighlightType $name not found")
    }

    /**
     * A cached reference to the `Skip` enum entry within `HighlightType`.
     * Used to represent a skipped recomposition event.
     */
    private val skipEnumEntry: IrEnumEntry by lazy {
        val name = Name.identifier("Skip")
        val stateClass = highlightTypeClassSymbol.owner
        stateClass.declarations.filterIsInstance<IrEnumEntry>()
            .firstOrNull { it.name == name }
            ?: error("HighlightType $name not found")
    }

    /**
     * Builds the list of [IrExpression] arguments for a highlight event.
     *
     * @param callableId The unique identifier for the callable.
     * @param fileName The name of the source file containing the callable.
     * @param callablePackageName The package name of the callable.
     * @param callableName The name of the callable.
     * @param parentFunctionName The name of the parent function, if any.
     * @param parentFunctionPackageName The package name of the parent function, if any.
     * @param bodySourceRangeInfo The source range information for the callable's body.
     * @param parameters A list of the callable's parameters.
     * @param variables A list of local variables within the callable.
     * @param type The type of highlight event (e.g., Recomposition or Skip).
     * @return A list of [IrExpression]s representing the arguments for the highlight call.
     */
    fun build(
        callableId: String,
        fileName: String,
        callablePackageName: String?,
        callableName: String?,
        parentFunctionName: String?,
        parentFunctionPackageName: String?,
        bodySourceRangeInfo: SourceRangeInfo,
        parameters: List<IrValueParameter>,
        variables: List<IrVariable>,
        type: HighlightType,
    ): List<IrExpression> =
        listOf(
            // filePath
            IrConstImpl.string(
                startOffset = UNDEFINED_OFFSET,
                endOffset = UNDEFINED_OFFSET,
                type = context.irBuiltIns.stringType,
                value = fileName,
            ),
            // fileId
            IrConstImpl.string(
                startOffset = UNDEFINED_OFFSET,
                endOffset = UNDEFINED_OFFSET,
                type = context.irBuiltIns.stringType,
                value = UUID.nameUUIDFromBytes(fileName.toByteArray()).toString(),
            ),
            // startOffset
            IrConstImpl.int(
                startOffset = UNDEFINED_OFFSET,
                endOffset = UNDEFINED_OFFSET,
                type = context.irBuiltIns.intType,
                value = bodySourceRangeInfo.startOffset,
            ),
            // endOffset
            IrConstImpl.int(
                startOffset = UNDEFINED_OFFSET,
                endOffset = UNDEFINED_OFFSET,
                type = context.irBuiltIns.intType,
                value = bodySourceRangeInfo.endOffset,
            ),
            // callableName
            if (callableName == null) {
                IrConstImpl.constNull(
                    startOffset = UNDEFINED_OFFSET,
                    endOffset = UNDEFINED_OFFSET,
                    type = context.irBuiltIns.stringType,
                )
            } else {
                IrConstImpl.string(
                    startOffset = UNDEFINED_OFFSET,
                    endOffset = UNDEFINED_OFFSET,
                    type = context.irBuiltIns.stringType,
                    value = callableName,
                )
            },
            // callableId
            IrConstImpl.string(
                startOffset = UNDEFINED_OFFSET,
                endOffset = UNDEFINED_OFFSET,
                type = context.irBuiltIns.stringType,
                value = callableId,
            ),
            // parentFunctionName
            if (parentFunctionName == null) {
                IrConstImpl.constNull(
                    startOffset = UNDEFINED_OFFSET,
                    endOffset = UNDEFINED_OFFSET,
                    type = context.irBuiltIns.stringType,
                )
            } else {
                IrConstImpl.string(
                    startOffset = UNDEFINED_OFFSET,
                    endOffset = UNDEFINED_OFFSET,
                    type = context.irBuiltIns.stringType,
                    value = parentFunctionName,
                )
            },
            // callablePackageName
            if (callablePackageName == null) {
                IrConstImpl.constNull(
                    startOffset = UNDEFINED_OFFSET,
                    endOffset = UNDEFINED_OFFSET,
                    type = context.irBuiltIns.stringType,
                )
            } else {
                IrConstImpl.string(
                    startOffset = UNDEFINED_OFFSET,
                    endOffset = UNDEFINED_OFFSET,
                    type = context.irBuiltIns.stringType,
                    value = callablePackageName,
                )
            },
            // parentFunctionPackageName
            if (parentFunctionPackageName == null) {
                IrConstImpl.constNull(
                    startOffset = UNDEFINED_OFFSET,
                    endOffset = UNDEFINED_OFFSET,
                    type = context.irBuiltIns.stringType,
                )
            } else {
                IrConstImpl.string(
                    startOffset = UNDEFINED_OFFSET,
                    endOffset = UNDEFINED_OFFSET,
                    type = context.irBuiltIns.stringType,
                    value = parentFunctionPackageName,
                )
            },
            // params
            createValueDeclarationsList(parameters),
            // variables
            createValueDeclarationsList(variables),
            // type
            createType(type),
        )

    /**
     * Creates an [IrGetEnumValueImpl] expression that represents a specific [HighlightType] enum entry.
     *
     * @param type The [HighlightType] enum value to be represented in the IR.
     * @return An [IrGetEnumValueImpl] corresponding to the given [HighlightType].
     */
    private fun createType(
        type: HighlightType,
    ): IrGetEnumValueImpl {
        val stateClass = highlightTypeClassSymbol.owner

        val symbol = when (type) {
            HighlightType.Recomposition -> recompositionEnumEntry
            HighlightType.Skip -> skipEnumEntry
        }.symbol

        return IrGetEnumValueImpl(
            startOffset = UNDEFINED_OFFSET,
            endOffset = UNDEFINED_OFFSET,
            type = stateClass.defaultType,
            symbol = symbol,
        )
    }

    /**
     * Creates an IR expression representing a `listOf(...)` call containing [IrValueDeclaration] objects.
     *
     * This function transforms a list of [IrValueDeclaration] (like parameters or variables)
     * into a list of `ValueDeclaration` constructor calls, and wraps them all in a single `listOf` call.
     *
     * @param values The list of [IrValueDeclaration] to be converted.
     * @return An [IrCallImpl] representing the `listOf(...)` call.
     */
    private fun createValueDeclarationsList(values: List<IrValueDeclaration>): IrCallImpl {
        val vararg: IrVarargImpl = IrVarargImpl(
            startOffset = UNDEFINED_OFFSET,
            endOffset = UNDEFINED_OFFSET,
            type = context.irBuiltIns.arrayClass.typeWith(valueDeclarationClassSymbol.owner.defaultType),
            varargElementType = valueDeclarationClassSymbol.owner.defaultType,
            elements = values.map { variable ->
                val ctor = valueDeclarationClassCtor
                val ctorCall = IrConstructorCallImpl(
                    startOffset = 0,
                    endOffset = 0,
                    type = valueDeclarationClassSymbol.owner.defaultType,
                    symbol = ctor.symbol,
                    typeArgumentsCount = ctor.typeParameters.size,
                    constructorTypeArgumentsCount = ctor.typeParameters.size,
                    valueArgumentsCount = 3,
                )

                // name
                val name = IrConstImpl.string(
                    startOffset = UNDEFINED_OFFSET,
                    endOffset = UNDEFINED_OFFSET,
                    type = context.irBuiltIns.stringType,
                    value = variable.name.asString(),
                )

                // type
                val type = IrConstImpl.string(
                    startOffset = UNDEFINED_OFFSET,
                    endOffset = UNDEFINED_OFFSET,
                    type = context.irBuiltIns.stringType,
                    value = variable.type.classFqName?.shortName()?.asString().orEmpty(),
                )

                // value
                val value = IrGetValueImpl(UNDEFINED_OFFSET, UNDEFINED_OFFSET, variable.symbol)

                ctorCall.putValueArgument(0, name)
                ctorCall.putValueArgument(1, type)
                ctorCall.putValueArgument(2, value)
                ctorCall
            },
        )

        val listCall = IrCallImpl.fromSymbolOwner(
            startOffset = UNDEFINED_OFFSET,
            endOffset = UNDEFINED_OFFSET,
            type = context.irBuiltIns.listClass.typeWith(paramStateSymbol.owner.defaultType),
            symbol = listOfSymbol,
        )
        listCall.putTypeArgument(0, paramStateSymbol.owner.defaultType)
        listCall.putValueArgument(0, vararg)
        return listCall
    }
}
