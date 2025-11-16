package ru.ivk1800.riflesso.plugin.window.ui

import java.awt.Component
import javax.swing.Icon
import javax.swing.JLabel
import javax.swing.JTable
import javax.swing.UIManager
import javax.swing.table.DefaultTableCellRenderer

/**
 * A custom cell renderer for a `JTable` header that displays an icon instead of text.
 *
 * This class extends `DefaultTableCellRenderer` to configure a `JLabel` to show a
 * provided icon, centered horizontally within the header cell.
 */
class IconHeaderRenderer(private val icon: Icon) : DefaultTableCellRenderer() {
    override fun getTableCellRendererComponent(
        table: JTable,
        value: Any?,
        isSelected: Boolean,
        hasFocus: Boolean,
        row: Int,
        column: Int,
    ): Component {
        val label = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column) as JLabel
        label.icon = icon
        label.text = null
        label.horizontalAlignment = CENTER
        label.border = UIManager.getBorder("TableHeader.cellBorder")
        return label
    }
}
