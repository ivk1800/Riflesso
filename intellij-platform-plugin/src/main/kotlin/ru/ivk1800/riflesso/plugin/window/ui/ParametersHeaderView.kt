package ru.ivk1800.riflesso.plugin.window.ui

import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.util.ui.JBUI
import ru.ivk1800.riflesso.plugin.RiflessoBundle
import java.awt.Font
import javax.swing.Box
import javax.swing.BoxLayout

class ParametersHeaderView : JBPanel<JBPanel<*>>() {
    val titleLabel: JBLabel

    init {
        layout = BoxLayout(this, BoxLayout.X_AXIS)
        border = JBUI.Borders.empty(8)

        titleLabel = JBLabel(RiflessoBundle.message("parametersTable.title"))
        titleLabel.font = titleLabel.font.deriveFont(Font.BOLD)
        add(titleLabel)
        add(Box.createHorizontalGlue())
    }
}
