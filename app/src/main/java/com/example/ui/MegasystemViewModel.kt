package com.example.ui

import androidx.lifecycle.ViewModel
import com.example.domain.MegasystemData
import com.example.domain.MegasystemPhysicsEngine
import com.example.model.CoastalSitePreset
import com.example.model.FeasibilityInputs
import com.example.model.FeasibilityReport
import com.example.model.SimulationInputs
import com.example.model.SimulationOutputs
import com.example.model.SimulationPreset
import com.example.model.SubsystemSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class BennuUiState(
    val isDarkTheme: Boolean = true,
    val selectedSubsystem: SubsystemSpec? = null,
    val activeFlowStage: Int? = null,
    val simulationInputs: SimulationInputs = MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL),
    val simulationOutputs: SimulationOutputs = MegasystemPhysicsEngine.simulate(
        MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL),
    ),
    val feasibilityInputs: FeasibilityInputs = MegasystemData.presetSite(CoastalSitePreset.HAWAII_KONA),
    val feasibilityReport: FeasibilityReport = MegasystemPhysicsEngine.evaluateSite(
        MegasystemData.presetSite(CoastalSitePreset.HAWAII_KONA),
    ),
)

class MegasystemViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(BennuUiState())
    val uiState: StateFlow<BennuUiState> = _uiState.asStateFlow()

    fun toggleTheme() {
        _uiState.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    }

    fun selectSubsystem(subsystemId: String?) {
        val found = subsystemId?.let { id ->
            MegasystemData.subsystems.find { it.id == id }
        }
        _uiState.update { it.copy(selectedSubsystem = found) }
    }

    fun selectFlowStage(stageNumber: Int?) {
        _uiState.update { current ->
            val next = if (current.activeFlowStage == stageNumber) null else stageNumber
            current.copy(activeFlowStage = next)
        }
    }

    fun applySimulationPreset(preset: SimulationPreset) {
        val nextInputs = MegasystemData.presetInputs(preset)
        _uiState.update {
            it.copy(
                simulationInputs = nextInputs,
                simulationOutputs = MegasystemPhysicsEngine.simulate(nextInputs),
            )
        }
    }

    fun updateSimulationInputs(transform: (SimulationInputs) -> SimulationInputs) {
        _uiState.update { current ->
            val updated = transform(current.simulationInputs).copy(preset = SimulationPreset.CUSTOM)
            current.copy(
                simulationInputs = updated,
                simulationOutputs = MegasystemPhysicsEngine.simulate(updated),
            )
        }
    }

    /** Restores simulator inputs, e.g. from a scenario saved in Firestore. */
    fun loadSimulationInputs(inputs: SimulationInputs) {
        _uiState.update {
            it.copy(
                simulationInputs = inputs,
                simulationOutputs = MegasystemPhysicsEngine.simulate(inputs),
            )
        }
    }

    fun applySitePreset(preset: CoastalSitePreset) {
        val nextSite = MegasystemData.presetSite(preset)
        _uiState.update {
            it.copy(
                feasibilityInputs = nextSite,
                feasibilityReport = MegasystemPhysicsEngine.evaluateSite(nextSite),
            )
        }
    }

    fun updateFeasibilityInputs(transform: (FeasibilityInputs) -> FeasibilityInputs) {
        _uiState.update { current ->
            val updated = transform(current.feasibilityInputs).copy(sitePreset = CoastalSitePreset.CUSTOM)
            current.copy(
                feasibilityInputs = updated,
                feasibilityReport = MegasystemPhysicsEngine.evaluateSite(updated),
            )
        }
    }
}
