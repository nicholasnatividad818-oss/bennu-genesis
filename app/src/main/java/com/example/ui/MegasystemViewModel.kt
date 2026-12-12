package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BennuPreferencesRepository
import com.example.data.CoastalStationsCatalog
import com.example.data.MarineTelemetryService
import com.example.domain.MegasystemData
import com.example.domain.MegasystemPhysicsEngine
import com.example.model.CoastalBuoyStation
import com.example.model.CoastalSitePreset
import com.example.model.FeasibilityInputs
import com.example.model.FeasibilityReport
import com.example.model.LiveBuoyReading
import com.example.model.SimulationInputs
import com.example.model.SimulationOutputs
import com.example.model.SimulationPreset
import com.example.model.SubsystemSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface BuoyUiState {
    data object Idle : BuoyUiState
    data object Loading : BuoyUiState
    data class Success(val reading: LiveBuoyReading) : BuoyUiState
    data class Error(val message: String) : BuoyUiState
}

data class BennuUiState(
    val isDarkTheme: Boolean = true,
    val selectedSubsystem: SubsystemSpec? = null,
    val activeFlowStage: Int? = null,
    val simulatorControlTab: Int = 0,
    val activeSiteName: String = "Kailua-Kona, Hawaii",
    val simulationInputs: SimulationInputs = MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL),
    val simulationOutputs: SimulationOutputs = MegasystemPhysicsEngine.simulate(
        MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL),
    ),
    val feasibilityInputs: FeasibilityInputs = MegasystemData.presetSite(CoastalSitePreset.HAWAII_KONA),
    val feasibilityReport: FeasibilityReport = MegasystemPhysicsEngine.evaluateSite(
        MegasystemData.presetSite(CoastalSitePreset.HAWAII_KONA),
    ),
    val selectedBuoyStation: CoastalBuoyStation = CoastalStationsCatalog.stations.first(),
    val buoyState: BuoyUiState = BuoyUiState.Idle,
)

class MegasystemViewModel(
    private val preferencesRepository: BennuPreferencesRepository? = null,
    private val telemetryServiceProvider: () -> MarineTelemetryService = { MarineTelemetryService() },
) : ViewModel() {

    private val _uiState = MutableStateFlow(BennuUiState())
    val uiState: StateFlow<BennuUiState> = _uiState.asStateFlow()

    private val telemetryService: MarineTelemetryService by lazy(telemetryServiceProvider)

    init {
        preferencesRepository?.let { repo ->
            viewModelScope.launch {
                val persisted = repo.preferencesFlow.first()
                _uiState.update {
                    it.copy(
                        isDarkTheme = persisted.isDarkTheme,
                        simulationInputs = persisted.simulationInputs,
                        simulationOutputs = MegasystemPhysicsEngine.simulate(persisted.simulationInputs),
                        feasibilityInputs = persisted.feasibilityInputs,
                        feasibilityReport = MegasystemPhysicsEngine.evaluateSite(persisted.feasibilityInputs),
                    )
                }
            }
        }
    }

    fun toggleTheme() {
        val nextDark = !_uiState.value.isDarkTheme
        _uiState.update { it.copy(isDarkTheme = nextDark) }
        preferencesRepository?.let { repo ->
            viewModelScope.launch { repo.setDarkTheme(nextDark) }
        }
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

    fun setSimulatorControlTab(tabIndex: Int) {
        _uiState.update { it.copy(simulatorControlTab = tabIndex.coerceIn(0, 2)) }
    }

    fun recommendedSimulatorTabForSubsystem(subsystemId: String): Int = when (subsystemId) {
        "offshore_wind", "solar_array", "wave_energy", "otec" -> 0
        "upper_reservoir", "powerhouse", "lower_reservoir" -> 1
        "desalination", "hydrogen", "cloud_tower", "nutrient_outflow" -> 2
        else -> 0
    }

    fun applySimulationPreset(preset: SimulationPreset) {
        val nextInputs = MegasystemData.presetInputs(preset)
        _uiState.update {
            it.copy(
                simulationInputs = nextInputs,
                simulationOutputs = MegasystemPhysicsEngine.simulate(nextInputs),
            )
        }
        preferencesRepository?.let { repo ->
            viewModelScope.launch { repo.saveSimulationInputs(nextInputs) }
        }
    }

    fun updateSimulationInputs(transform: (SimulationInputs) -> SimulationInputs) {
        var savedInputs: SimulationInputs? = null
        _uiState.update { current ->
            val updated = transform(current.simulationInputs).copy(preset = SimulationPreset.CUSTOM)
            savedInputs = updated
            current.copy(
                simulationInputs = updated,
                simulationOutputs = MegasystemPhysicsEngine.simulate(updated),
            )
        }
        savedInputs?.let { inputs ->
            preferencesRepository?.let { repo ->
                viewModelScope.launch { repo.saveSimulationInputs(inputs) }
            }
        }
    }

    fun loadScenarioIntoSimulator(inputs: SimulationInputs, siteName: String) {
        _uiState.update {
            it.copy(
                activeSiteName = siteName,
                simulationInputs = inputs,
                simulationOutputs = MegasystemPhysicsEngine.simulate(inputs),
            )
        }
        preferencesRepository?.let { repo ->
            viewModelScope.launch { repo.saveSimulationInputs(inputs) }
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
                activeSiteName = preset.label,
                feasibilityInputs = nextSite,
                feasibilityReport = MegasystemPhysicsEngine.evaluateSite(nextSite),
            )
        }
        preferencesRepository?.let { repo ->
            viewModelScope.launch { repo.saveFeasibilityInputs(nextSite) }
        }
    }

    fun updateFeasibilityInputs(transform: (FeasibilityInputs) -> FeasibilityInputs) {
        var savedSite: FeasibilityInputs? = null
        _uiState.update { current ->
            val updated = transform(current.feasibilityInputs).copy(sitePreset = CoastalSitePreset.CUSTOM)
            savedSite = updated
            current.copy(
                feasibilityInputs = updated,
                feasibilityReport = MegasystemPhysicsEngine.evaluateSite(updated),
            )
        }
        savedSite?.let { site ->
            preferencesRepository?.let { repo ->
                viewModelScope.launch { repo.saveFeasibilityInputs(site) }
            }
        }
    }

    fun selectBuoyStation(station: CoastalBuoyStation) {
        _uiState.update { it.copy(selectedBuoyStation = station) }
        fetchLiveBuoyTelemetry(station)
    }

    fun fetchLiveBuoyTelemetry(station: CoastalBuoyStation = _uiState.value.selectedBuoyStation) {
        _uiState.update { it.copy(selectedBuoyStation = station, buoyState = BuoyUiState.Loading) }
        viewModelScope.launch {
            val result = telemetryService.fetchLiveConditions(station)
            result.fold(
                onSuccess = { reading ->
                    _uiState.update { it.copy(buoyState = BuoyUiState.Success(reading)) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            buoyState = BuoyUiState.Error(
                                err.localizedMessage ?: "Unable to fetch live buoy conditions",
                            ),
                        )
                    }
                },
            )
        }
    }

    fun applyLiveBuoyToSimulator(reading: LiveBuoyReading) {
        var savedInputs: SimulationInputs? = null
        _uiState.update { current ->
            val updated = current.simulationInputs.copy(
                preset = SimulationPreset.CUSTOM,
                windSpeedMs = reading.windSpeedMs.coerceIn(0f, 25f),
                solarIrradianceWm2 = reading.solarIrradianceWm2.coerceIn(0f, 1000f),
                waveHeightM = reading.waveHeightM.coerceIn(0.3f, 5.5f),
                surfaceTempC = reading.seaSurfaceTempC.coerceIn(18f, 30f),
                deepTempC = reading.deepTempC.coerceIn(4f, 10f),
                reservoirHeadM = reading.cliffHeadM.coerceIn(100f, 500f),
            )
            savedInputs = updated
            current.copy(
                activeSiteName = reading.stationName,
                simulationInputs = updated,
                simulationOutputs = MegasystemPhysicsEngine.simulate(updated),
            )
        }
        savedInputs?.let { inputs ->
            preferencesRepository?.let { repo ->
                viewModelScope.launch { repo.saveSimulationInputs(inputs) }
            }
        }
    }

    fun buildShareBrief(): String {
        val state = _uiState.value
        return MegasystemPhysicsEngine.buildEngineeringBrief(
            inputs = state.simulationInputs,
            outputs = state.simulationOutputs,
            feasibilityInputs = state.feasibilityInputs,
            report = state.feasibilityReport,
        )
    }

    class Factory(
        private val preferencesRepository: BennuPreferencesRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MegasystemViewModel(preferencesRepository) as T
        }
    }
}
