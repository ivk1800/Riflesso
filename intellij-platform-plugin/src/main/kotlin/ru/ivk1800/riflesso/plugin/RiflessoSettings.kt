package ru.ivk1800.riflesso.plugin

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.project.Project
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * Manages persistent settings for the Riflesso plugin at the project level.
 *
 * This service stores configuration options and provides a reactive [StateFlow]
 * for other components to observe changes. The settings are automatically
 * saved and restored between IDE sessions.
 */
@Service(Service.Level.PROJECT)
@State(
    name = "RiflessoSettings",
    storages = [Storage("RiflessoSettings.xml")],
)
class RiflessoSettings : PersistentStateComponent<RiflessoSettings.State> {

    private val _stateFlow = MutableStateFlow<State>(State())

    /**
     * A read-only [StateFlow] that emits the current settings state.
     * Other components can collect this flow to react to configuration changes.
     */
    val stateFlow: StateFlow<State> = _stateFlow

    /**
     * Controls whether the package name should be displayed.
     * Updating this property will automatically save the new state.
     */
    var isShowPackageName: Boolean
        set(value) {
            _stateFlow.update {
                it.copy(isShowPackageName = value)
            }
        }
        get() = stateFlow.value.isShowPackageName

    /**
     * Controls whether the code highlighting feature is enabled.
     * Updating this property will automatically save the new state.
     */
    var isCodeHighlightingEnabled: Boolean
        set(value) {
            _stateFlow.update {
                it.copy(isCodeHighlightingEnabled = value)
            }
        }
        get() = stateFlow.value.isCodeHighlightingEnabled

    override fun getState(): State {
        return stateFlow.value
    }

    override fun loadState(state: State) {
        _stateFlow.value = state
    }

    /**
     * Represents the persistent state of the plugin settings.
     * Instances of this class are serialized to storage.
     */
    data class State(
        var isShowPackageName: Boolean = false,
        var isCodeHighlightingEnabled: Boolean = true,
    )

    companion object {
        /**
         * Provides a convenient way to get the service instance for a specific project.
         */
        fun getInstance(project: Project): RiflessoSettings = project.getService(RiflessoSettings::class.java)
    }
}
