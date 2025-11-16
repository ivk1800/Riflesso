package ru.ivk1800.riflesso.plugin.window.ui

import com.intellij.ui.JBColor
import com.intellij.ui.OnePixelSplitter
import com.intellij.ui.components.JBPanel
import java.awt.BorderLayout
import javax.swing.BoxLayout
import javax.swing.JPanel
import javax.swing.JSeparator

/**
 * The main view for the Riflesso tool window.
 *
 * This panel assembles the UI components, including an actions bar, a table of calls,
 * and a table of parameters. It uses a vertical layout and a split pane to arrange these elements.
 */
class RiflessoWindowView : JBPanel<JBPanel<*>>() {
    /**
     * The panel containing the action buttons (e.g., start/stop, clear).
     */
    val actionsView: ActionsView

    /**
     * The table view that displays the list of tracked callables.
     */
    val callsTableView: CallsTableView

    /**
     * The table view that displays the parameters for the selected callable.
     */
    val parametersTable: ParametersTableView

    init {
        layout = BoxLayout(this, BoxLayout.Y_AXIS)

        actionsView = ActionsView()
        callsTableView = CallsTableView()
        parametersTable = ParametersTableView()

        add(JSeparator().apply { foreground = JBColor.border() })
        add(actionsView)
        add(JSeparator().apply { foreground = JBColor.border() })
        add(createSplitterPanel(callsTableView, parametersTable))
    }

    private fun createSplitterPanel(callsTableView: CallsTableView, parametersTable: ParametersTableView): JPanel {
        val splitter = OnePixelSplitter(/* vertical = */ true, /* proportion = */ 0.5f)
        splitter.setFirstComponent(callsTableView)
        splitter.setSecondComponent(parametersTable)
        splitter.setHonorComponentsMinimumSize(true)

        return JPanel(BorderLayout()).apply { add(splitter, BorderLayout.CENTER) }
    }
}
