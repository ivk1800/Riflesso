package ru.ivk1800.riflesso.plugin.window

import com.intellij.openapi.Disposable
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.DefaultActionGroup
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.ui.awt.RelativePoint
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import ru.ivk1800.riflesso.plugin.RiflessoBundle
import ru.ivk1800.riflesso.plugin.RiflessoSettings
import ru.ivk1800.riflesso.plugin.window.ui.RiflessoToggleAction
import ru.ivk1800.riflesso.plugin.window.ui.RiflessoWindowView
import javax.swing.JComponent

/**
 * Controller for the Riflesso plugin's tool window.
 *
 * This class connects the UI [view], the business logic [viewModel], and the plugin's [settings].
 * It initializes the UI by binding it to the ViewModel's state, handles user actions,
 * and manages the window's lifecycle and resources.
 */
class RiflessoWindow(
    private val view: RiflessoWindowView,
    private val viewModel: RiflessoWindowViewModel,
    private val settings: RiflessoSettings,
) : Disposable {
    private val scope = CoroutineScope(Dispatchers.Main + CoroutineName("RiflessoWindow") + SupervisorJob())

    /**
     * Initializes the window by setting up data bindings and event handlers.
     *
     * This block observes the [RiflessoWindowViewModel.stateFlow] and updates the corresponding UI components
     * in the [view] whenever the state changes. It also assigns click handlers from the [viewModel]
     * to the interactive elements in the view.
     */
    init {
        viewModel.stateFlow
            .map { it.connectionButtonIcon }
            .distinctUntilChanged()
            .onEach { connectionButtonIcon ->
                view.actionsView.startStopButton.presentation.icon = connectionButtonIcon
            }
            .launchIn(scope)

        viewModel.stateFlow
            .map { it.connectionStatusText }
            .distinctUntilChanged()
            .onEach { connectionStatusText ->
                view.actionsView.connectionStatusLabel.text = connectionStatusText
            }
            .launchIn(scope)

        viewModel.stateFlow
            .map { it.callablesList }
            .distinctUntilChanged()
            .onEach { callablesList ->
                val callsList = view.callsTableView
                val selectedRows = callsList.table.selectedRows

                callsList.setCallableItems(callablesList)

                for (i in selectedRows) {
                    if (i < callsList.table.rowCount - 1) {
                        callsList.table.addRowSelectionInterval(0, i)
                    }
                }
            }
            .launchIn(scope)

        viewModel.stateFlow
            .map { it.parametersList }
            .distinctUntilChanged()
            .onEach { parametersList ->
                val parametersTable = view.parametersTable
                val selectedRows = parametersTable.table.selectedRows
                parametersTable.tableModel.items = parametersList

                for (i in selectedRows) {
                    if (i < parametersTable.table.rowCount - 1) {
                        parametersTable.table.addRowSelectionInterval(0, i)
                    }
                }
            }
            .launchIn(scope)

        view.actionsView.startStopButtonAction = viewModel::onStartStopClick
        view.actionsView.clearButtonAction = viewModel::onClearCallablesListClick
        view.actionsView.moreActionsButtonAction = ::onMoreActionsButtonAction
        view.callsTableView.callableItemDoubleClick = viewModel::onCallableDoubleClick
        view.callsTableView.callableItemClick = viewModel::onCallableClick
    }

    /**
     * Cleans up resources when the window is closed.
     *
     * This method removes all listeners from the view to prevent memory leaks
     * and cancels the coroutine scope to stop all ongoing operations.
     */
    override fun dispose() {
        view.actionsView.startStopButtonAction = null
        view.actionsView.clearButtonAction = null
        view.callsTableView.callableItemDoubleClick = null
        view.callsTableView.callableItemClick = null
        view.actionsView.moreActionsButtonAction = null
        scope.cancel()
    }

    /**
     * Handles the click event for the "More Actions" button.
     *
     * Creates and displays a popup menu with toggleable actions for
     * "Show Package Name" and "Highlighting Enabled". These actions are
     * directly bound to the corresponding settings.
     */
    private fun onMoreActionsButtonAction(e: AnActionEvent) {
        val context = e.dataContext
        val component = e.inputEvent?.component as? JComponent

        if (component != null) {
            val group = DefaultActionGroup()
                .apply {
                    add(
                        RiflessoToggleAction(
                            text = RiflessoBundle.message("showPackageName"),
                            initialValue = settings.isShowPackageName,
                            onChanged = settings::isShowPackageName::set,
                        ),
                    )
                    add(
                        RiflessoToggleAction(
                            text = RiflessoBundle.message("highlightingEnabled"),
                            initialValue = settings.isCodeHighlightingEnabled,
                            onChanged = settings::isCodeHighlightingEnabled::set,
                        ),
                    )
                }

            val popup = JBPopupFactory.getInstance()
                .createActionGroupPopup(
                    /* title = */ RiflessoBundle.message("actions"),
                    /* actionGroup = */ group,
                    /* dataContext = */ context,
                    /* selectionAidMethod = */ JBPopupFactory.ActionSelectionAid.SPEEDSEARCH,
                    /* showDisabledActions = */ true,
                )

            popup.show(RelativePoint.getCenterOf(component))
        }
    }
}
