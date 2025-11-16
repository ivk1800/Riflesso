package ru.ivk1800.riflesso.plugin.window

import com.intellij.openapi.components.service
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.content.ContentFactory
import ru.ivk1800.riflesso.plugin.RiflessoService
import ru.ivk1800.riflesso.plugin.RiflessoSettings
import ru.ivk1800.riflesso.plugin.window.ui.RiflessoWindowView

/**
 * Factory for creating the content of the Riflesso plugin's tool window.
 *
 * This class is responsible for assembling the UI components (View, ViewModel, and Window controller)
 * and adding them to the tool window. It implements [DumbAware], meaning the tool window
 * is available even when the IDE is in "dumb mode" (e.g., during project indexing).
 */
class RiflessoWindowFactory : ToolWindowFactory, DumbAware {
    /**
     * Creates and initializes the content for the Riflesso tool window.
     *
     * This method is called by the IntelliJ Platform when the tool window is first opened.
     * It constructs the necessary UI and logic components, wires them together with project-level
     * services and settings, and adds the resulting view to the tool window.
     * It also ensures that all components are properly disposed of when the tool window is closed.
     *
     * @param project The current project.
     * @param toolWindow The tool window instance to which the content will be added.
     */
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val service = toolWindow.project.service<RiflessoService>()
        val view = RiflessoWindowView()
        val settings = RiflessoSettings.getInstance(project)
        val viewModel = RiflessoWindowViewModel(
            clientConnectionManager = service.clientConnectionManager,
            service = service,
            localFileSystem = LocalFileSystem.getInstance(),
            fileDocumentManager = FileDocumentManager.getInstance(),
            fileEditorManager = FileEditorManager.getInstance(project),
            project = project,
            settings = settings,
        )

        val window = RiflessoWindow(
            view = view,
            viewModel = viewModel,
            settings = settings,
        )

        val content = ContentFactory.getInstance().createContent(view, null, false)
        toolWindow.contentManager.addContent(content)

        // Ensure proper cleanup of resources when the tool window is closed.
        Disposer.register(content) {
            viewModel.dispose()
            window.dispose()
        }
    }
}
