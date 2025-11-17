package ru.ivk1800.riflesso.plugin.window.ui

import com.intellij.ui.JBColor
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.table.JBTable
import com.intellij.util.ui.ColumnInfo
import com.intellij.util.ui.ListTableModel
import ru.ivk1800.riflesso.InternalRiflessoApi
import ru.ivk1800.riflesso.ParamState
import ru.ivk1800.riflesso.plugin.RiflessoBundle
import ru.ivk1800.riflesso.plugin.window.ParameterItem
import java.awt.BorderLayout
import java.awt.Dimension
import javax.swing.BorderFactory
import javax.swing.BoxLayout
import javax.swing.JSeparator
import javax.swing.JTable
import javax.swing.ListSelectionModel

/**
 * A custom Swing panel that displays a list of [ParameterItem]s in a formatted table.
 *
 * The table is configured to show the parameter's name, value, and its stability state,
 * providing localized text for the state. It provides a callback for handling click events on the items.
 */
@OptIn(InternalRiflessoApi::class)
class ParametersTableView : JBPanel<JBPanel<*>>() {
    /**
     * The underlying table model for the parameters table.
     * This model defines the columns for name, value, and state.
     */
    val tableModel = ListTableModel(
        arrayOf(
            object : ColumnInfo<ParameterItem, String>(RiflessoBundle.message("parametersTable.name")) {
                override fun valueOf(item: ParameterItem) = item.name
            },
            object : ColumnInfo<ParameterItem, String>(RiflessoBundle.message("parametersTable.value")) {
                override fun valueOf(item: ParameterItem) = item.value.toString()
            },
            object : ColumnInfo<ParameterItem, String>(RiflessoBundle.message("parametersTable.state")) {
                override fun valueOf(item: ParameterItem) = when (item.state) {
                    ParamState.Uncertain -> RiflessoBundle.message("recomposition.state.uncertain")
                    ParamState.Same -> RiflessoBundle.message("recomposition.state.same")
                    ParamState.Different -> RiflessoBundle.message("recomposition.state.different")
                    ParamState.Static -> RiflessoBundle.message("recomposition.state.static")
                    ParamState.Unstable100,
                    ParamState.Unstable101,
                    ParamState.Unstable110,
                    ParamState.Unstable111,
                        -> RiflessoBundle.message("recomposition.state.unstable")
                }
            },
        ),
        emptyList<ParameterItem>(),
    )

    /**
     * The underlying [JBTable] component. This can be used for advanced customization
     * of the table's appearance and behavior.
     */
    val table: JBTable

    /**
     * A callback that is invoked when a user clicks on a parameter item in the table.
     * The clicked [ParameterItem] is passed as an argument.
     */
    var parameterItemClick: ((ParameterItem) -> Unit)? = null

    init {
        layout = BoxLayout(this, BoxLayout.Y_AXIS)

        table = JBTable(tableModel)
        table.onClick(tableModel) { parameterItem -> parameterItemClick?.invoke(parameterItem) }

        table.autoResizeMode = JTable.AUTO_RESIZE_LAST_COLUMN
        table.rowHeight = 24
        table.setShowGrid(true)
        table.tableHeader.reorderingAllowed = false
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION)

        val scrollPane = JBScrollPane(table)
        scrollPane.border = BorderFactory.createEmptyBorder()

        val scrollWrapper = JBPanel<JBPanel<*>>(BorderLayout())
        scrollWrapper.add(scrollPane, BorderLayout.CENTER)
        scrollWrapper.maximumSize = Dimension(Int.MAX_VALUE, Int.MAX_VALUE)

        add(ParametersHeaderView())

        add(JSeparator().apply { foreground = JBColor.border() })

        add(scrollWrapper)
    }
}
