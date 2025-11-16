package ru.ivk1800.riflesso.plugin.window.ui

import com.intellij.icons.AllIcons
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.Presentation
import com.intellij.openapi.actionSystem.impl.ActionButton
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.util.ui.JBUI
import ru.ivk1800.riflesso.plugin.RiflessoBundle
import java.awt.Dimension
import javax.swing.Box
import javax.swing.BoxLayout

/**
 * A custom panel that contains action buttons and a status label for the Riflesso tool window.
 *
 * This view provides buttons for starting/stopping the service, clearing the list,
 * and accessing more actions, along with a label to display the current connection status.
 */
class ActionsView : JBPanel<JBPanel<*>>() {
    /**
     * A callback function to be invoked when the clear button is clicked.
     * Set this property to define the button's behavior from an external controller.
     */
    var clearButtonAction: (() -> Unit)? = null

    /**
     * A callback function to be invoked when the "more actions" button is clicked.
     * Set this property to define the button's behavior from an external controller.
     */
    var moreActionsButtonAction: ((AnActionEvent) -> Unit)? = null

    /**
     * A callback function to be invoked when the start/stop button is clicked.
     * Set this property to define the button's behavior from an external controller.
     */
    var startStopButtonAction: (() -> Unit)? = null

    /**
     * The [ActionButton] for starting and stopping the connection.
     * Exposing this component allows its presentation (e.g., icon, text) to be updated dynamically.
     */
    val startStopButton: ActionButton

    /**
     * The [JBLabel] used to display the current connection status.
     * Exposing this component allows its text to be updated dynamically.
     */
    val connectionStatusLabel: JBLabel

    init {
        layout = BoxLayout(this, BoxLayout.X_AXIS)
        border = JBUI.Borders.empty(8)

        val clearButton = ActionButton(
            /* action = */
            object : AnAction() {
                override fun actionPerformed(e: AnActionEvent) {
                    clearButtonAction?.invoke()
                }
            },
            /* presentation = */
            Presentation().apply {
                icon = AllIcons.Actions.ClearCash
            },
            /* place = */ "ClearButton",
            /* minimumSize = */ Dimension(24, 24),
        )
        clearButton.maximumSize = clearButton.preferredSize

        val moreActionsButton = ActionButton(
            /* action = */
            object : AnAction() {
                override fun actionPerformed(e: AnActionEvent) {
                    moreActionsButtonAction?.invoke(e)
                }
            },
            /* presentation = */ Presentation().apply { icon = AllIcons.Actions.More },
            /* place = */ "MoreButton",
            /* minimumSize = */ Dimension(24, 24),
        )
        moreActionsButton.maximumSize = moreActionsButton.preferredSize

        startStopButton = ActionButton(
            /* action = */
            object : AnAction() {
                override fun actionPerformed(e: AnActionEvent) {
                    startStopButtonAction?.invoke()
                }
            },
            /* presentation = */ Presentation().apply { icon = AllIcons.Actions.Execute },
            /* place = */ "StartStopButton",
            /* minimumSize = */ Dimension(24, 24),
        )
        connectionStatusLabel = JBLabel(RiflessoBundle.message("connectionStateStopped"))
        startStopButton.maximumSize = startStopButton.preferredSize

        add(clearButton)
        add(Box.createRigidArea(Dimension(8, 0)))
        add(moreActionsButton)
        add(Box.createHorizontalGlue())
        add(connectionStatusLabel)
        add(Box.createRigidArea(Dimension(8, 0)))
        add(startStopButton)
    }
}
