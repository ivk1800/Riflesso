package ru.ivk1800.riflesso.plugin.window.ui

import com.intellij.ui.table.JBTable
import com.intellij.util.ui.ListTableModel
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent

fun <T> JBTable.onDoubleClick(model: ListTableModel<T>, action: (T) -> Unit) {
    addMouseListener(
        object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2 && !e.isConsumed) {
                    e.consume()
                    val row = rowAtPoint(e.point)
                    if (row != -1) {
                        val value = model.getItem(row)
                        action(value)
                    }
                }
            }
        },
    )
}

fun <T> JBTable.onClick(model: ListTableModel<T>, action: (T) -> Unit) {
    addMouseListener(
        object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (!e.isConsumed) {
                    e.consume()
                    val row = rowAtPoint(e.point)

                    if (row != -1) {
                        val value = model.getItem(row)
                        action(value)
                    }
                }
            }
        },
    )
}
