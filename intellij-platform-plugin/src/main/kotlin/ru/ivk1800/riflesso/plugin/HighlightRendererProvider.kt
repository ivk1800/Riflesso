package ru.ivk1800.riflesso.plugin

import com.intellij.openapi.editor.markup.HighlighterLayer
import com.intellij.openapi.editor.markup.HighlighterTargetArea
import com.intellij.openapi.editor.markup.RangeHighlighter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/**
 * Provides a [HighlightRenderer] for the currently active editor.
 *
 * This class reacts to changes in the active editor. The [rendererFlow] emits a new
 * renderer when a suitable editor becomes active and `null` when there is none.
 * It automatically handles the creation and cleanup of the renderer and its
 * associated highlighter as the editor focus changes.
 *
 * @param activeEditorProvider The source of the active editor flow.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HighlightRendererProvider(activeEditorProvider: ActiveEditorProvider) {
    /**
     * A flow that provides a [HighlightRenderer] for the active editor.
     *
     * Emits `null` when no suitable editor is active. A new renderer is provided
     * for each new active editor, ensuring that resources from the previous one are released.
     */
    val rendererFlow: Flow<HighlightRenderer?> =
        activeEditorProvider.editorFlow
            .flatMapLatest { editor ->
                if (editor == null) {
                    flowOf(null)
                } else {
                    callbackFlow<HighlightRenderer?> {
                        val document = editor.document

                        val rangeHighlighter: RangeHighlighter = editor.markupModel.addRangeHighlighter(
                            /* startOffset = */ 0,
                            /* endOffset = */ document.getLineEndOffset(document.lineCount - 1),
                            /* layer = */ HighlighterLayer.SELECTION - 1,
                            /* textAttributes = */ null,
                            /* targetArea = */ HighlighterTargetArea.EXACT_RANGE,
                        )
                        val renderer = HighlightRenderer(editor)
                        rangeHighlighter.customRenderer = renderer

                        send(renderer)
                        awaitClose {
                            editor.markupModel.removeHighlighter(rangeHighlighter)
                        }
                    }
                }
            }
}
