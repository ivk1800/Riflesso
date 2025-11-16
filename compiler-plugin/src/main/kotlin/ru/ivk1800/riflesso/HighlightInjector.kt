package ru.ivk1800.riflesso

import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.IrFileEntry
import org.jetbrains.kotlin.ir.IrStatement
import org.jetbrains.kotlin.ir.UNDEFINED_OFFSET
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.declarations.IrVariable
import org.jetbrains.kotlin.ir.expressions.IrBlock
import org.jetbrains.kotlin.ir.expressions.IrBlockBody
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrFunctionExpression
import org.jetbrains.kotlin.ir.expressions.impl.IrBlockImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrCallImpl
import org.jetbrains.kotlin.ir.expressions.impl.fromSymbolOwner
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.util.fqNameWhenAvailable
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.ir.visitors.IrVisitor
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import java.util.UUID

/**
 * An `IrVisitor` that injects `highlight` function calls into `@Composable` functions.
 *
 * This visitor traverses the Intermediate Representation (IR) of a Kotlin module, identifies
 * functions annotated with `@Composable`, and injects calls to a `highlight` function.
 * These calls are strategically placed to report recomposition and skipping events to an
 * external tool for analysis.
 *
 * @param context The [IrPluginContext] providing access to the compiler's environment.
 */
class HighlightInjector(
    private val context: IrPluginContext,
) : IrVisitor<Unit, HighlightInjector.Data>() {
    /**
     * A helper instance for building the argument list for the `highlight` function call.
     */
    private val highlightCallArgumentsBuilder = HighlightCallArgumentsBuilder(context)

    /**
     * The fully qualified name of the `@Composable` annotation, used to identify target functions.
     */
    private val composableAnnotation = FqName("androidx.compose.runtime.Composable")

    /**
     * A cached reference to the IR symbol for the `highlight` function that will be injected.
     */
    private val highlightSymbol: IrSimpleFunctionSymbol =
        context.referenceFunctions(CallableId(FqName("ru.ivk1800.riflesso"), Name.identifier("highlight")))
            .firstOrNull()
            ?: error("Unable resolve ru.ivk1800.riflesso.highlight. " +
                    "Perhaps there is no client library or are you using the noop version?")

    /**
     * The name of the Composer function that marks the end of a default parameter block.
     * Finding this call is crucial for correctly placing the highlight injection.
     */
    private val endDefaultsName = Name.identifier("endDefaults")

    /**
     * A data carrier used during the IR traversal to pass state down the visitor tree.
     *
     * @param irFile The `IrFile` currently being visited.
     */
    class Data(var irFile: IrFile? = null)

    /**
     * A stack to keep track of the `@Composable` functions currently being visited, to handle nesting.
     */
    private val simpleFunctionStack = ArrayDeque<IrSimpleFunction>()

    override fun visitElement(element: IrElement, data: Data) {
        element.acceptChildren(this, data)
    }

    override fun visitFile(declaration: IrFile, data: Data) {
        data.irFile = declaration
        declaration.acceptChildren(this, data)
    }

    override fun visitSimpleFunction(declaration: IrSimpleFunction, data: Data) {
        if (declaration.annotations.hasAnnotation(composableAnnotation)) {
            val irFile = data.irFile ?: return
            injectHighlightCall(irFile, declaration)

            simpleFunctionStack.addLast(declaration)
            declaration.acceptChildren(this, data)
            simpleFunctionStack.removeLast()
        }
    }

    override fun visitFunctionExpression(expression: IrFunctionExpression, data: Data) {
        val declaration: IrSimpleFunction = expression.function

        if (declaration.annotations.hasAnnotation(composableAnnotation)) {
            val irFile = data.irFile ?: return
            injectHighlightCall(irFile, declaration)
            expression.function.acceptChildren(this, data)
        }
    }

    /**
     * The core logic for injecting `highlight` calls into a given `@Composable` function.
     *
     * It finds the compiler-generated `if/else` block that handles skipping. It then injects
     * a `HighlightType.Skip` call into the `else` branch and a `HighlightType.Recomposition`
     * call into the `if` branch.
     *
     * @param irFile The file containing the function.
     * @param declaration The `@Composable` function to modify.
     */
    private fun injectHighlightCall(irFile: IrFile, declaration: IrSimpleFunction) {
        val body: IrBlockBody = declaration.body as? IrBlockBody ?: return

        val composableSkippingIrWhen = ComposableSkippingFinder.find(declaration)

        if (composableSkippingIrWhen != null) {
            val callableId = UUID.randomUUID().toString()

            val callableFqName: FqName? = declaration.fqNameWhenAvailable
            val parentFunctionFqName = simpleFunctionStack.lastOrNull()?.fqNameWhenAvailable
            val skipToGroupEnd = composableSkippingIrWhen.branches[1].result as IrCall
            val statements = mutableListOf<IrStatement>(skipToGroupEnd)
            val callableName = callableFqName?.shortName()?.asString() ?: declaration.name.asString()
            val callablePackageName = callableFqName?.parent()?.asString()
            val parentFunctionName = parentFunctionFqName?.shortName()?.asString()
            val parentFunctionPackageName = parentFunctionFqName?.parent()?.asString()
            val parameters = declaration.parameters
            val variables = body.statements.getDirties()
            val fileEntry = irFile.fileEntry

            // region skip

            injectHighlightCall(
                callableId = callableId,
                fileEntry = fileEntry,
                body = body,
                irFile = irFile,
                callableName = callableName,
                callablePackageName = callablePackageName,
                parentFunctionName = parentFunctionName,
                parentFunctionPackageName = parentFunctionPackageName,
                parameters = parameters,
                variables = variables,
                type = HighlightType.Skip,
                indexToInject = 0,
                statementsToInject = statements,
            )

            composableSkippingIrWhen.branches[1].result = IrBlockImpl(
                startOffset = UNDEFINED_OFFSET,
                endOffset = UNDEFINED_OFFSET,
                type = context.irBuiltIns.unitType,
                origin = null,
                statements = statements,
            )

            // endregion

            // region recomposition

            val blockToInject = composableSkippingIrWhen.branches[0].result as IrBlock

            injectHighlightCall(
                callableId = callableId,
                fileEntry = fileEntry,
                body = body,
                irFile = irFile,
                callableName = callableName,
                callablePackageName = callablePackageName,
                parentFunctionName = parentFunctionName,
                parentFunctionPackageName = parentFunctionPackageName,
                parameters = parameters,
                variables = variables,
                type = HighlightType.Recomposition,
                indexToInject = blockToInject.statements.findIndexToInject(),
                statementsToInject = blockToInject.statements,
            )

            // endregion
        }
    }

    /**
     * Filters a list of statements to find special compiler-generated variables (`$dirty`)
     * that track parameter stability.
     *
     * @return A list of [IrVariable]s representing the `$dirty` variables.
     */
    private fun List<IrStatement>.getDirties(): List<IrVariable> =
        buildList {
            this@getDirties.forEach { statement ->
                if (statement is IrVariable && statement.name.asString().startsWith("\$dirty")) {
                    add(statement)
                }
            }
        }

    /**
     * Finds the correct index within a block of statements to inject a 'recomposition' highlight call.
     *
     * The Compose compiler wraps the logic for default parameters in a `startDefaults()` / `endDefaults()` block.
     * A recomposition highlight should only be fired when the function's main body is recomposing,
     * not during the calculation of its default parameters. Therefore, the highlight call must be
     * injected *after* the `endDefaults()` call.
     *
     * For example, given this composable with a default parameter:
     * <pre>{@code
     * @Composable
     * private fun MyList(
     *     state: LazyListState = rememberLazyListState()
     * ) {
     *     LazyColumn(state = state) {  }
     * }
     * }</pre>
     *
     * The compiler generates a structure similar to this:
     * <pre>{@code
     * $composer2.startDefaults();
     * ComposerKt.sourceInformation($composer2, "165@5964L23");
     * if (($changed & 1) != 0 && !$composer2.getDefaultsInvalid()) {
     *     $composer2.skipToGroupEnd();
     *     if ((i & 1) != 0) {
     *         $dirty &= -15;
     *     }
     * } else if ((i & 1) != 0) {
     *     state = LazyListStateKt.rememberLazyListState(0, 0, $composer2, 0, 3);
     *     $dirty &= -15;
     * }
     * $composer2.endDefaults();
     * }</pre>
     *
     * This function finds the `endDefaults()` call and returns the index immediately following it,
     * ensuring the injected highlight call is placed in the correct location.
     *
     * @return The index at which to inject the call.
     */
    private fun List<IrStatement>.findIndexToInject(): Int =
        indexOfFirst { it is IrCall && it.symbol.owner.name == endDefaultsName }
            .takeIf { it >= 0 }
            ?.let { it + 1 } ?: 0

    /**
     * A lower-level helper that constructs the `highlight` call and inserts it into a list of statements.
     *
     * @param callableId The unique ID for the callable.
     * @param fileEntry The file entry for source information.
     * @param body The body of the function.
     * @param indexToInject The index in the statements list where the call should be inserted.
     * @param statementsToInject The list of statements to modify.
     * @param irFile The containing IR file.
     * @param callablePackageName The package name of the callable.
     * @param callableName The name of the callable.
     * @param parentFunctionName The name of the parent function.
     * @param parentFunctionPackageName The package name of the parent function.
     * @param parameters The parameters of the callable.
     * @param variables The local variables of the callable.
     * @param type The type of highlight event.
     */
    private fun injectHighlightCall(
        callableId: String,
        fileEntry: IrFileEntry,
        body: IrBlockBody,
        indexToInject: Int,
        statementsToInject: MutableList<IrStatement>,
        irFile: IrFile,
        callablePackageName: String?,
        callableName: String?,
        parentFunctionName: String?,
        parentFunctionPackageName: String?,
        parameters: List<IrValueParameter>,
        variables: List<IrVariable>,
        type: HighlightType,
    ) {
        val bodySourceRangeInfo = fileEntry.getSourceRangeInfo(
            beginOffset = body.startOffset,
            endOffset = body.endOffset,
        )

        val fileName = irFile.fileEntry.name

        val arguments = highlightCallArgumentsBuilder.build(
            fileName = fileName,
            callablePackageName = callablePackageName,
            callableName = callableName,
            parentFunctionName = parentFunctionName,
            parentFunctionPackageName = parentFunctionPackageName,
            bodySourceRangeInfo = bodySourceRangeInfo,
            parameters = parameters,
            variables = variables,
            type = type,
            callableId = callableId,
        )

        val highlightCall = IrCallImpl.fromSymbolOwner(
            startOffset = UNDEFINED_OFFSET,
            endOffset = UNDEFINED_OFFSET,
            type = context.irBuiltIns.unitType,
            symbol = highlightSymbol,
        )

        arguments.forEachIndexed { index, arg -> highlightCall.arguments[index] = arg }
        statementsToInject.add(indexToInject, highlightCall)
    }
}
