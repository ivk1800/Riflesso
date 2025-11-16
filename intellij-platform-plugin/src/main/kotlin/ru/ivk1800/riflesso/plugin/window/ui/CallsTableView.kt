package ru.ivk1800.riflesso.plugin.window.ui

import com.intellij.ui.CollectionListModel
import com.intellij.ui.IconManager
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBList
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.table.JBTable
import com.intellij.util.ui.ColumnInfo
import com.intellij.util.ui.ListTableModel
import ru.ivk1800.riflesso.plugin.RiflessoBundle
import ru.ivk1800.riflesso.plugin.window.CallableItem
import java.awt.BorderLayout
import java.awt.Component
import java.awt.Dimension
import javax.swing.BorderFactory
import javax.swing.BoxLayout
import javax.swing.Icon
import javax.swing.JLabel
import javax.swing.JList
import javax.swing.JTable
import javax.swing.ListCellRenderer
import javax.swing.ListSelectionModel
import javax.swing.table.DefaultTableCellRenderer

/**
 * A custom Swing panel that displays a list of [CallableItem]s in a formatted table.
 *
 * The table is configured to show the callable's title, recomposition count, and skip count
 * in separate columns, using custom icons and renderers. It provides callbacks for handling
 * single and double-click events on the items.
 */
class CallsTableView : JBPanel<JBPanel<*>>() {
    private val model = CollectionListModel<CallableItem>()
    private val list = JBList(model)

    private val skipped = load("icons/recomposition-skipped.svg")
    private val count = load("icons/recomposition-count.svg")
    private val composableFunction = load("icons/composable-function.svg")

    private val tableModel = ListTableModel(
        arrayOf(
            object : ColumnInfo<CallableItem, String>(RiflessoBundle.message("callsTable.callable")) {
                override fun valueOf(item: CallableItem) = item.title
            },
            object : ColumnInfo<CallableItem, Int>("") {
                override fun valueOf(item: CallableItem) = item.recompositionsCount
            },
            object : ColumnInfo<CallableItem, Int>("") {
                override fun valueOf(item: CallableItem) = item.skipsCount
            },
        ),
        emptyList<CallableItem>(),
    )

    /**
     * The underlying [JBTable] component. This can be used for advanced customization
     * of the table's appearance and behavior.
     */
    val table: JBTable

    /**
     * A callback that is invoked when a user double-clicks on a callable item in the table.
     * The clicked [CallableItem] is passed as an argument.
     */
    var callableItemDoubleClick: ((CallableItem) -> Unit)? = null

    /**
     * A callback that is invoked when a user single-clicks on a callable item in the table.
     * The clicked [CallableItem] is passed as an argument.
     */
    var callableItemClick: ((CallableItem) -> Unit)? = null

    init {
        layout = BoxLayout(this, BoxLayout.Y_AXIS)

        list.selectionMode = ListSelectionModel.SINGLE_SELECTION
        list.cellRenderer = object : ListCellRenderer<CallableItem> {
            private val label = JBLabel().apply {
                border = BorderFactory.createEmptyBorder(4, 4, 4, 4)
            }

            override fun getListCellRendererComponent(
                list: JList<out CallableItem>?,
                value: CallableItem,
                index: Int,
                isSelected: Boolean,
                cellHasFocus: Boolean,
            ): Component {
                label.text = value.title
                return label
            }
        }
        list.onDoubleClick { callableItem ->
            callableItemDoubleClick?.invoke(callableItem)
        }

        table = JBTable(tableModel)
        table.onDoubleClick(tableModel) { callableItem ->
            callableItemDoubleClick?.invoke(callableItem)
        }
        table.onClick(tableModel) { callableItem ->
            callableItemClick?.invoke(callableItem)
        }

        table.autoResizeMode = JTable.AUTO_RESIZE_LAST_COLUMN
        table.rowHeight = 24
        table.setShowGrid(true)
        table.tableHeader.reorderingAllowed = false
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION)

        table.columnModel.getColumn(1).apply {
            minWidth = 50
            maxWidth = 50
        }
        table.columnModel.getColumn(2).apply {
            minWidth = 50
            maxWidth = 50
        }

        val centerRenderer = DefaultTableCellRenderer().apply { horizontalAlignment = JLabel.CENTER }
        table.columnModel.getColumn(1).apply {
            cellRenderer = centerRenderer
            headerRenderer = IconHeaderRenderer(count)
        }
        table.columnModel.getColumn(2).apply {
            cellRenderer = centerRenderer
            headerRenderer = IconHeaderRenderer(skipped)
        }

        val firstColumn = table.columnModel.getColumn(0)

        firstColumn.cellRenderer = object : DefaultTableCellRenderer() {
            override fun getTableCellRendererComponent(
                table: JTable, value: Any?,
                isSelected: Boolean,
                hasFocus: Boolean,
                row: Int,
                column: Int,
            ): Component {
                val label =
                    super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column) as JLabel

                label.icon = composableFunction
                label.text = value?.toString().orEmpty()
                label.horizontalTextPosition = RIGHT
                label.iconTextGap = 6

                return label
            }
        }

        val scrollPane = JBScrollPane(table)
        scrollPane.border = BorderFactory.createEmptyBorder()

        val scrollWrapper = JBPanel<JBPanel<*>>(BorderLayout())
        scrollWrapper.add(scrollPane, BorderLayout.CENTER)
        scrollWrapper.maximumSize = Dimension(Int.MAX_VALUE, Int.MAX_VALUE)
        add(scrollWrapper)
    }

    /**
     * Updates the table with a new list of [CallableItem]s.
     *
     * @param value The new list of items to display in the table.
     */
    fun setCallableItems(value: List<CallableItem>) {
        tableModel.items = value
    }

    private fun load(path: String): Icon =
        IconManager.getInstance().getIcon(
            path = path,
            classLoader = CallsTableView::class.java.classLoader,
        )
}
