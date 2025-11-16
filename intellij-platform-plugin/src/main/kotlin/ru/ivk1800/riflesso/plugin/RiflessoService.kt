package ru.ivk1800.riflesso.plugin

import com.intellij.notification.Notification
import com.intellij.notification.NotificationType
import com.intellij.notification.Notifications
import com.intellij.openapi.Disposable
import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import ru.ivk1800.riflesso.plugin.ClientConnectionManager.State

/**
 * The main project-level service for the Riflesso plugin.
 *
 * This service orchestrates the core functionality by managing the lifecycle of the client connection
 * and code highlighting components. It is responsible for starting and stopping the plugin's features
 * and displays connection errors to the user via system notifications.
 */
@Service(Service.Level.PROJECT)
class RiflessoService(private val project: Project) : Disposable {
    val scope = CoroutineScope(Dispatchers.Default + CoroutineName("RiflessoService") + SupervisorJob())

    /**
     * The manager responsible for handling the TCP server and client connections.
     */
    val clientConnectionManager = ClientConnectionManager()
    private val activeEditorProvider = ActiveEditorProvider(project)
    private val highlightRendererProvider = HighlightRendererProvider(activeEditorProvider)
    private val highlightManager = HighlightManager(
        highlightRendererProvider = highlightRendererProvider,
        clientConnectionManager = clientConnectionManager,
        settings = RiflessoSettings.getInstance(project),
    )

    /**
     * Starts the core plugin functionality.
     *
     * This includes initializing the client connection manager and the highlight manager.
     * Any previously running operations are cancelled before starting.
     */
    fun start() {
        stop()
        clientConnectionManager.start()
        highlightManager.start()
        listenErrors()
    }

    /**
     * Stops the core plugin functionality.
     *
     * This includes stopping the client connection and highlight managers,
     * and cancelling all associated coroutine jobs.
     */
    fun stop() {
        clientConnectionManager.stop()
        highlightManager.stop()
        scope.coroutineContext.cancel()
    }

    /**
     * Cleans up all resources held by the service.
     *
     * This method is called by the platform when the project is closed.
     * It stops the managers and ensures the client connection is fully closed.
     */
    override fun dispose() {
        stop()
        clientConnectionManager.close()
    }

    private fun listenErrors() {
        clientConnectionManager
            .stateFlow
            .filterIsInstance<State.Error>()
            .onEach {
                val notification = Notification(
                    /* groupId = */ "Riflesso",
                    /* title = */ "Riflesso",
                    /* content = */ it.error.message.orEmpty(),
                    /* type = */ NotificationType.ERROR,
                )

                Notifications.Bus.notify(notification, project)
            }
            .launchIn(scope)
    }
}
