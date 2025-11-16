package ru.ivk1800.riflesso.plugin

import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.EditorKind
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.FileEditorManagerEvent
import com.intellij.openapi.fileEditor.FileEditorManagerListener
import com.intellij.openapi.project.Project
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onStart

/**
 * Provides a [Flow] to track the currently active editor for Kotlin files within a project.
 *
 * Upon subscription, the [Flow] immediately emits the current suitable editor,
 * and then emits each subsequent selection change. If no suitable editor is selected
 * (e.g., a non-Kotlin file is open or a settings window is active), the [Flow] emits `null`.
 *
 * @param project The project in which to track the active editor.
 */
class ActiveEditorProvider(private val project: Project) {
    /**
     * A [Flow] that emits the currently active editor for Kotlin files.
     *
     * The value can be `null` if no editor meets the criteria.
     * The Flow guarantees that consecutive values are not duplicated.
     */
    val editorFlow: Flow<Editor?> =
        callbackFlow<Editor?> {
            val connection = project.messageBus.connect()
            val listener = object : FileEditorManagerListener {
                override fun selectionChanged(event: FileEditorManagerEvent) {
                    trySend(event.manager.selectedTextEditor?.takeIfSuitable())
                }
            }
            connection.subscribe(topic = FileEditorManagerListener.FILE_EDITOR_MANAGER, handler = listener)
            awaitClose {
                connection.disconnect()
            }
        }
            .onStart {
                emit(FileEditorManager.getInstance(project).selectedTextEditor?.takeIfSuitable())
            }
            .distinctUntilChanged()

    private fun Editor.takeIfSuitable(): Editor? =
        takeIf { editor ->
            editor.editorKind == EditorKind.MAIN_EDITOR && editor.virtualFile?.extension == "kt"
        }
}
