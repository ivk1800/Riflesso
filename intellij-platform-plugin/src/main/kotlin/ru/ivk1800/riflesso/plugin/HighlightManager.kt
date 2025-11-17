package ru.ivk1800.riflesso.plugin

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import ru.ivk1800.riflesso.plugin.HighlightRenderer.Rect
import ru.ivk1800.riflesso.HighlightType
import ru.ivk1800.riflesso.InternalRiflessoApi
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds

/**
 * Manages the display of temporary code highlights in the editor.
 *
 * This class orchestrates the process by reacting to changes in the active editor,
 * plugin settings, and events from an external client. Highlights are shown only
 * when enabled in the settings and are automatically cleared when the manager
 * is stopped or the editor changes.
 */
@OptIn(ExperimentalCoroutinesApi::class, InternalRiflessoApi::class)
class HighlightManager(
    private val highlightRendererProvider: HighlightRendererProvider,
    private val clientConnectionManager: ClientConnectionManager,
    private val settings: RiflessoSettings,
) {
    private val scope = CoroutineScope(Dispatchers.Main + CoroutineName("HighlightManager") + SupervisorJob())

    /**
     * Starts the highlight management process.
     *
     * Begins listening for editor and client events to display highlights.
     * Any previously running process is cancelled.
     */
    fun start() {
        scope.coroutineContext.cancelChildren()
        highlightRendererProvider.rendererFlow
            .flatMapLatest { renderer ->
                if (renderer == null) {
                    emptyFlow<Unit>()
                } else {
                    createHighlightFlow(renderer)
                }
            }
            .launchIn(scope)
    }

    /**
     * Stops the highlight management process.
     *
     * Cancels all active coroutine jobs, which stops event processing and clears any remaining highlights.
     */
    fun stop() {
        scope.coroutineContext.cancelChildren()
    }

    private fun createHighlightFlow(renderer: HighlightRenderer): Flow<Rect> =
        settings.stateFlow
            .map { it.isCodeHighlightingEnabled }
            .distinctUntilChanged()
            .flatMapLatest { isCodeHighlightingEnabled ->
                if (isCodeHighlightingEnabled) {
                    createHighlightRectanglesFlow(renderer)
                        .onEach { newRectangle ->
                            scope.launch {
                                renderer.addRectangle(newRectangle)
                                delay(200.milliseconds)
                                renderer.removeRectangle(newRectangle)
                            }
                        }
                        .onCompletion {
                            renderer.removeAllRectangles()
                        }
                } else {
                    emptyFlow()
                }
            }

    private fun createHighlightRectanglesFlow(renderer: HighlightRenderer): Flow<Rect> {
        val fileId = UUID.nameUUIDFromBytes(renderer.editor.virtualFile.path.toByteArray()).toString()
        return clientConnectionManager.eventsFlow
            .filter { event -> event.fileId == fileId }
            .map { event ->
                Rect(
                    start = event.startOffset,
                    end = event.endOffset,
                    type = when (event.type) {
                        HighlightType.Recomposition -> Rect.Type.Recomposition
                        HighlightType.Skip -> Rect.Type.Skip
                    },
                )
            }
    }
}
