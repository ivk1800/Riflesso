package ru.ivk1800.riflesso.plugin.window.ui

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.ToggleAction

class RiflessoToggleAction(
    text: String,
    initialValue: Boolean,
    private val onChanged: (Boolean) -> Unit,
) : ToggleAction(text) {
    private var selected = initialValue

    override fun isSelected(e: AnActionEvent): Boolean = selected

    override fun setSelected(e: AnActionEvent, state: Boolean) {
        selected = state
        onChanged.invoke(state)
    }

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.EDT
}
