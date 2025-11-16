package ru.ivk1800.riflesso.plugin.window

import javax.swing.Icon

/**
 * Represents the complete UI state for the Riflesso tool window at a given moment.
 *
 * This immutable data class holds all the information required to render the tool window's view,
 * including connection status, UI elements' appearance, and the data for its lists.
 */
data class RiflessoWindowState(
    /**
     * The text to be displayed in the connection status label.
     */
    val connectionStatusText: String,

    /**
     * The icon to be displayed on the main connection control button.
     */
    val connectionButtonIcon: Icon,

    /**
     * The list of items to be displayed in the main callables list.
     */
    val callablesList: List<CallableItem>,

    /**
     * The list of parameters associated with the selected callable item.
     */
    val parametersList: List<ParameterItem>,
)
