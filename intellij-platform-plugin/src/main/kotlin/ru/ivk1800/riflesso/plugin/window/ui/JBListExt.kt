package ru.ivk1800.riflesso.plugin.window.ui

import com.intellij.ui.components.JBList
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent

fun <T> JBList<T>.onDoubleClick(action: (T) -> Unit) {
    addMouseListener(
        object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2 && e.button == MouseEvent.BUTTON1) {
                    val index = locationToIndex(e.point)
                    if (index != -1) {
                        val item = model.getElementAt(index)
                        action(item)
                    }
                }
            }
        },
    )
}
