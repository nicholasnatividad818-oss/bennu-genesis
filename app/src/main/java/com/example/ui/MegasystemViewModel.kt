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
import com.example.model.DispatchPriority
import com.example.model.EngineeringUnitSystem
import com.example.model.FeasibilityInputs
import com.example.model.FeasibilityReport
import com.example.model.FinanceInputs
import com.example.model.FinancialAnalysisReport
import com.example.model.LiveBuoyReading
import com.example.model.OptimizationRecommendation
import com.example.model.PermittingMilestone
import com.example.model.PinnedBaseline
import com.example.model.PlumeDispersionPoint
import com.example.model.SavedScenario
import com.example.model.ScadaAlarm
import com.example.model.ScadaFaultMode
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
import kotlin.math.roundToInt

sealed interface BuoyUiState {
    data object Idle : BuoyUiState
    data object Loading : BuoyUiState
    data class Success(val reading: LiveBuoyReading) : BuoyUiState
    data class Error(val message: String) : BuoyUiState
}

private val defaultPermittingMilestones = listOf(
    PermittingMilestone(
        id = "nepa_eis",
        agency = "NEPA / State Coastal Comm.",
        title = "Programmatic Environmental Impact Statement (EIS)",
        statusLabel = "Scoping",
        requirement = "Baseline benthic habitat survey, acoustic modeling & cumulative visual/shoreline impact.",
    ),
    PermittingMilestone(
        id = "npdes_brine",
        agency = "EPA Clean Water Act / NPDES",
        title = "Section 316(b) Intake & Multi-Port Brine Diffuser Permit",
        statusLabel = "Modeling",
        requirement = "Demonstrate <0.5 mm/s intake screen velocity & <= +1.0 ppt salinity delta at 50 m mixing zone.",
    ),
    PermittingMilestone(
        id = "boem_wind",
        agency = "BOEM / Maritime Coast Guard",
        title = "Offshore Floating Wind & Mooring Lease Clearance",
        statusLabel = "In Review",
        requirement = "Marine navigation fairway corridor setback & subsea dynamic export cable burial plan.",
    ),
    PermittingMilestone(
        id = "ferc_hydro",
        agency = "FERC / Dam Safety Board",
        title = "Seawater Pumped-Hydro Reservoir & Penstock License",
        statusLabel = "Pre-Filing",
        requirement = "Double-HDPE geomembrane leak detection & seismic stability certification for cliff basins.",
    ),
    PermittingMilestone(
        id = "noaa_sanctuary",
        agency = "NOAA / NMFS ESA Consultation",
        title = "Deep-Water Pipe Upwelling & Cetacean Protection",
        statusLabel = "Scheduled",
        requirement = "Verify 800 m intake thermal return plume avoids coral bleaching & marine mammal entanglement.",
    ),
)

data class BennuUiState(
    val isDarkTheme: Boolean = true,
    val unitSystem: EngineeringUnitSystem = EngineeringUnitSystem.US_COASTAL,
    val selectedSubsystem: SubsystemSpec? = null,
    val activeFlowStage: Int? = null,
    val simulatorControlTab: Int = 0,
    val activeSiteName: String = "Kailua-Kona, Hawaii",
    val scrubberHour: Int? = null,
    val simulationInputs: SimulationInputs = MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL),
    val simulationOutputs: SimulationOutputs = MegasystemPhysicsEngine.simulate(
        MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL),
    ),
    val dashboardOutputs: SimulationOutputs = MegasystemPhysicsEngine.simulate(
        MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL),
    ),
    val feasibilityInputs: FeasibilityInputs = MegasystemData.presetSite(CoastalSitePreset.HAWAII_KONA),
    val feasibilityReport: FeasibilityReport = MegasystemPhysicsEngine.evaluateSite(
        MegasystemData.presetSite(CoastalSitePreset.HAWAII_KONA),
    ),
    val selectedBuoyStation: CoastalBuoyStation = CoastalStationsCatalog.stations.first(),
    val buoyState: BuoyUiState = BuoyUiState.Idle,
    val scadaAlarms: List<ScadaAlarm> = emptyList(),
    val plumeProfile: List<PlumeDispersionPoint> = emptyList(),
    val permittingMilestones: List<PermittingMilestone> = defaultPermittingMilestones,
    val financeInputs: FinanceInputs = FinanceInputs(),
    val financialReport: FinancialAnalysisReport = MegasystemPhysicsEngine.evaluateFinancials(
        MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL),
        MegasystemPhysicsEngine.simulate(MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL)),
        FinanceInputs(),
    ),
    val lastOptimization: OptimizationRecommendation? = null,
    val pinnedBaseline: PinnedBaseline? = null,
    val isProUnlocked: Boolean = false,
    val activePlanId: String? = null,
    val proOrganizationName: String = "",
)

class MegasystemViewModel(
    private val preferencesRepository: BennuPreferencesRepository? = null,
    private val telemetryServiceProvider: () -> MarineTelemetryService = { MarineTelemetryService() },
) : ViewModel() {

    private val _uiState = MutableStateFlow(recomputeDerived(BennuUiState()))
    val uiState: StateFlow<BennuUiState> = _uiState.asStateFlow()

    private val telemetryService: MarineTelemetryService by lazy(telemetryServiceProvider)

    init {
        preferencesRepository?.let { repo ->
            viewModelScope.launch {
                val persisted = repo.preferencesFlow.first()
                _uiState.update { current ->
                    recomputeDerived(
                        current.copy(
                            isDarkTheme = persisted.isDarkTheme,
                            simulationInputs = persisted.simulationInputs,
                            feasibilityInputs = persisted.feasibilityInputs,
                            feasibilityReport = MegasystemPhysicsEngine.evaluateSite(persisted.feasibilityInputs),
                            isProUnlocked = persisted.isProUnlocked,
                            activePlanId = persisted.activePlanId,
                            proOrganizationName = persisted.proOrganizationName,
                        ),
                    )
                }
            }
        }
    }

    private fun recomputeDerived(state: BennuUiState): BennuUiState {
        val baseOutputs = MegasystemPhysicsEngine.simulate(state.simulationInputs)
        val dashOutputs = state.scrubberHour?.let { hour ->
            MegasystemPhysicsEngine.simulateForHour(state.simulationInputs, baseOutputs, hour)
        } ?: baseOutputs
        val alarms = MegasystemPhysicsEngine.evaluateScadaAlarms(state.simulationInputs, dashOutputs)
        val plume = MegasystemPhysicsEngine.computePlumeProfile(state.simulationInputs, dashOutputs)
        val financial = MegasystemPhysicsEngine.evaluateFinancials(
            state.simulationInputs,
            baseOutputs,
            state.financeInputs,
        )
        return state.copy(
            simulationOutputs = baseOutputs,
            dashboardOutputs = dashOutputs,
            scadaAlarms = alarms,
            plumeProfile = plume,
            financialReport = financial,
        )
    }

    fun toggleTheme() {
        val nextDark = !_uiState.value.isDarkTheme
        _uiState.update { it.copy(isDarkTheme = nextDark) }
        preferencesRepository?.let { repo ->
            viewModelScope.launch { repo.setDarkTheme(nextDark) }
        }
    }

    fun applyBillingEntitlement(isPro: Boolean, activePlanId: String?) {
        _uiState.update { it.copy(isProUnlocked = isPro, activePlanId = activePlanId) }
        preferencesRepository?.let { repo ->
            viewModelScope.launch { repo.saveProEntitlement(isPro, activePlanId) }
        }
    }

    fun setProOrganizationName(name: String) {
        _uiState.update { it.copy(proOrganizationName = name) }
        preferencesRepository?.let { repo ->
            viewModelScope.launch { repo.saveProOrganizationName(name) }
        }
    }

    fun toggleUnitSystem() {
        _uiState.update {
            val next = if (it.unitSystem == EngineeringUnitSystem.US_COASTAL) {
                EngineeringUnitSystem.SI_METRIC
            } else {
                EngineeringUnitSystem.US_COASTAL
            }
            it.copy(unitSystem = next)
        }
    }

    fun setScrubberHour(hour: Int?) {
        _uiState.update { current ->
            recomputeDerived(current.copy(scrubberHour = hour?.coerceIn(0, 23)))
        }
    }

    fun setDispatchPriority(priority: DispatchPriority) {
        var savedInputs: SimulationInputs? = null
        _uiState.update { current ->
            val updated = current.simulationInputs.copy(dispatchPriority = priority)
            savedInputs = updated
            recomputeDerived(current.copy(simulationInputs = updated))
        }
        savedInputs?.let { inputs ->
            preferencesRepository?.let { repo ->
                viewModelScope.launch { repo.saveSimulationInputs(inputs) }
            }
        }
    }

    fun setFaultMode(faultMode: ScadaFaultMode) {
        var savedInputs: SimulationInputs? = null
        _uiState.update { current ->
            val updated = current.simulationInputs.copy(faultMode = faultMode)
            savedInputs = updated
            recomputeDerived(current.copy(simulationInputs = updated))
        }
        savedInputs?.let { inputs ->
            preferencesRepository?.let { repo ->
                viewModelScope.launch { repo.saveSimulationInputs(inputs) }
            }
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
        val currentModes = _uiState.value.simulationInputs
        val nextInputs = MegasystemData.presetInputs(preset).copy(
            dispatchPriority = currentModes.dispatchPriority,
            faultMode = currentModes.faultMode,
        )
        _uiState.update { current ->
            recomputeDerived(current.copy(simulationInputs = nextInputs, lastOptimization = null))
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
            recomputeDerived(current.copy(simulationInputs = updated, lastOptimization = null))
        }
        savedInputs?.let { inputs ->
            preferencesRepository?.let { repo ->
                viewModelScope.launch { repo.saveSimulationInputs(inputs) }
            }
        }
    }

    fun runAutoOptimizeSizing() {
        var savedInputs: SimulationInputs? = null
        _uiState.update { current ->
            val rec = MegasystemPhysicsEngine.autoOptimizeSizing(current.simulationInputs)
            savedInputs = rec.optimizedInputs
            recomputeDerived(
                current.copy(
                    simulationInputs = rec.optimizedInputs,
                    lastOptimization = rec,
                ),
            )
        }
        savedInputs?.let { inputs ->
            preferencesRepository?.let { repo ->
                viewModelScope.launch { repo.saveSimulationInputs(inputs) }
            }
        }
    }

    fun pinSavedScenarioAsBaseline(saved: SavedScenario) {
        val baselineOutputs = MegasystemPhysicsEngine.simulate(saved.toSimulationInputs())
        _uiState.update {
            it.copy(
                pinnedBaseline = PinnedBaseline(
                    name = saved.name,
                    siteName = saved.siteName,
                    outputs = baselineOutputs,
                ),
            )
        }
    }

    fun pinCurrentAsBaseline() {
        val current = _uiState.value
        _uiState.update {
            it.copy(
                pinnedBaseline = PinnedBaseline(
                    name = "${current.activeSiteName} (${current.simulationInputs.preset.label})",
                    siteName = current.activeSiteName,
                    outputs = current.simulationOutputs,
                ),
            )
        }
    }

    fun clearPinnedBaseline() {
        _uiState.update { it.copy(pinnedBaseline = null) }
    }

    fun togglePermittingMilestone(id: String) {
        _uiState.update { current ->
            val updated = current.permittingMilestones.map { item ->
                if (item.id == id) {
                    val nextCompleted = !item.completed
                    item.copy(
                        completed = nextCompleted,
                        statusLabel = if (nextCompleted) "Cleared" else "Active Review",
                    )
                } else {
                    item
                }
            }
            current.copy(permittingMilestones = updated)
        }
    }

    fun updateFinanceInputs(transform: (FinanceInputs) -> FinanceInputs) {
        _uiState.update { current ->
            recomputeDerived(current.copy(financeInputs = transform(current.financeInputs)))
        }
    }

    fun loadScenarioIntoSimulator(inputs: SimulationInputs, siteName: String) {
        _uiState.update { current ->
            recomputeDerived(
                current.copy(
                    activeSiteName = siteName,
                    simulationInputs = inputs,
                    lastOptimization = null,
                ),
            )
        }
        preferencesRepository?.let { repo ->
            viewModelScope.launch { repo.saveSimulationInputs(inputs) }
        }
    }

    /** Restores simulator inputs, e.g. from a scenario saved in Firestore. */
    fun loadSimulationInputs(inputs: SimulationInputs) {
        _uiState.update { current ->
            recomputeDerived(current.copy(simulationInputs = inputs))
        }
    }

    fun applySitePreset(preset: CoastalSitePreset) {
        val nextSite = MegasystemData.presetSite(preset)
        var syncedInputs: SimulationInputs? = null
        _uiState.update { current ->
            val updatedSim = MegasystemData.physicalSimulationOverridesForSite(nextSite, current.simulationInputs)
            syncedInputs = updatedSim
            recomputeDerived(
                current.copy(
                    activeSiteName = preset.label,
                    feasibilityInputs = nextSite,
                    feasibilityReport = MegasystemPhysicsEngine.evaluateSite(nextSite),
                    simulationInputs = updatedSim,
                    lastOptimization = null,
                    scrubberHour = null,
                ),
            )
        }
        preferencesRepository?.let { repo ->
            viewModelScope.launch {
                repo.saveFeasibilityInputs(nextSite)
                syncedInputs?.let { repo.saveSimulationInputs(it) }
            }
        }
    }

    fun syncActiveSiteToSimulator() {
        var syncedInputs: SimulationInputs? = null
        _uiState.update { current ->
            val updatedSim = MegasystemData.physicalSimulationOverridesForSite(
                current.feasibilityInputs,
                current.simulationInputs,
            )
            syncedInputs = updatedSim
            recomputeDerived(
                current.copy(
                    activeSiteName = current.feasibilityInputs.sitePreset.label,
                    simulationInputs = updatedSim,
                    lastOptimization = null,
                    scrubberHour = null,
                ),
            )
        }
        syncedInputs?.let { inputs ->
            preferencesRepository?.let { repo ->
                viewModelScope.launch { repo.saveSimulationInputs(inputs) }
            }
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
            recomputeDerived(
                current.copy(
                    activeSiteName = reading.stationName,
                    simulationInputs = updated,
                    scrubberHour = null,
                ),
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

    fun buildConsultingInquiryBrief(): String {
        val state = _uiState.value
        val org = state.proOrganizationName.ifBlank { "Unspecified Organization" }
        val out = state.simulationOutputs
        return buildString {
            appendLine("BENNU OCEAN GENESIS — B2B FEASIBILITY & EPC CONSULTING INQUIRY")
            appendLine("Organization / Sponsor: $org")
            appendLine("Target Site: ${state.activeSiteName} (Score: ${state.feasibilityReport.overallScore}/100)")
            appendLine("Model Scenario: ${state.simulationInputs.preset.label} | Dispatch: ${state.simulationInputs.dispatchPriority.label}")
            appendLine("Modeled Targets: ${out.totalRenewableMw.roundToInt()} MW Inst. | ${String.format("%.1f", out.actualDesalMgd)} MGD SWRO | ${String.format("%.1f", out.actualHydrogenKgDay / 1000f)} t/d H₂")
            appendLine("Est. CapEx: $${String.format("%.2f", out.estimatedCapexBillions)}B | LCOE $${out.lcoeUsdPerMwh.roundToInt()}/MWh | LCOW $${String.format("%.2f", out.lcowUsdPerM3)}/m³")
            appendLine()
            appendLine("Requested Scope (Bathymetric Survey / OTEC Thermal Study / ARPA-E & Grant Data Room / EPC Offtake):")
            appendLine("[Describe your coastline, target MW/MGD offtake, and project timeline here]")
        }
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
