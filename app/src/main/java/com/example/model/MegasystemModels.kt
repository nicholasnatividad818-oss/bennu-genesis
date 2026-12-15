package com.example.model

import androidx.annotation.Keep

enum class SubsystemCategory(val label: String) {
    RENEWABLE("Renewable Generation"),
    STORAGE("Energy Storage"),
    WATER_HYDROGEN("Water & Hydrogen"),
    RESEARCH_ECOLOGY("Research & Ecology"),
}

enum class TechnologyMaturity(
    val badgeLabel: String,
    val trlSummary: String,
) {
    PROVEN("Proven • TRL 9", "Bankable commercial subsystem"),
    INTEGRATED_PILOT("Integrated Pilot • TRL 6–7", "Engineered marine integration"),
    RESEARCH_PILOT("Research / Pilot • TRL 3–4", "Experimental; excluded from guaranteed Phase-1 output"),
}

@Keep
data class SpecMetric(
    val label: String,
    val value: String,
)

@Keep
data class SubsystemSpec(
    val id: String,
    val title: String,
    val shortTitle: String,
    val category: SubsystemCategory,
    val maturity: TechnologyMaturity = TechnologyMaturity.PROVEN,
    val honestyNote: String? = null,
    val flowStage: Int,
    val phase1Capacity: String,
    val blueprintSummary: String,
    val realisticEngineeringNotes: String,
    val metrics: List<SpecMetric>,
    val hotspotX: Float,
    val hotspotY: Float,
)

@Keep
data class SystemFlowStage(
    val stepNumber: Int,
    val title: String,
    val summary: String,
    val subsystemIds: List<String>,
)

enum class SimulationPreset(
    val label: String,
    val subtitle: String,
) {
    BALANCED_COASTAL(
        "Coastal Trades (9.5 m/s)",
        "9.5 m/s wind • 720 W/m² solar • 2.1 m swell • 21.5°C OTEC ΔT",
    ),
    PEAK_SOLAR_SURPLUS(
        "Midday Solar (960 W/m²)",
        "10.8 m/s wind • 960 W/m² solar • 2.4 m swell • 22.7°C OTEC ΔT",
    ),
    EVENING_PEAK(
        "Night Peak (0 W/m²)",
        "7.2 m/s wind • 0 W/m² solar (night) • 78% hydro SoC • 21.0°C OTEC ΔT",
    ),
    CALM_DROUGHT_STRESS(
        "Calm Lull (4.5 m/s)",
        "4.5 m/s wind • 680 W/m² solar • 0.8 m swell • 21.8°C OTEC ΔT",
    ),
    WINTER_SWELL(
        "Winter Swell (13.5 m/s)",
        "13.5 m/s wind • 420 W/m² solar • 3.8 m swell • 16.0°C OTEC ΔT",
    ),
    STORM_SURVIVAL(
        "Storm Cut-Out (>25 m/s)",
        "26.0 m/s wind (feathered) • 180 W/m² solar • OTEC + hydro sustain",
    ),
    CUSTOM(
        "Custom Conditions",
        "User-tuned environmental & dispatch assumptions",
    ),
}

enum class DispatchPriority(
    val label: String,
    val shortLabel: String,
) {
    GRID_FIRST("Grid Baseload First", "Grid 1st"),
    WATER_FIRST("Municipal Water First", "Water 1st"),
    HYDROGEN_EXPORT("Green H₂ Export Priority", "H₂ Export"),
    STORM_SURVIVAL("Storm / Island Survival", "Survival"),
}

enum class ScadaFaultMode(
    val label: String,
    val shortLabel: String,
    val summary: String,
) {
    NONE("Normal Operations", "Normal", "All 11 coastal megasystem subsystems nominal."),
    OTEC_PIPE_FOULING("OTEC Cold-Pipe Fouling (-30% ΔT)", "OTEC Fault", "Biofouling or partial intake blockage cuts OTEC ΔT & flow by 30%."),
    GRID_ISLANDED("Grid Interconnect Trip (Islanded)", "Islanded", "Subsea export breaker open; microgrid balances local water & hospital load."),
    STORM_CUTOUT("Cat-4 Storm Wind Cut-Out (>25 m/s)", "Storm >25m/s", "Offshore wind turbines feather & pitch out; wave surge limited; hydro & OTEC sustain."),
    SWRO_TRAIN_OFFLINE("SWRO Train Offline (-35% RO)", "SWRO Maint", "1 of 3 reverse-osmosis membrane trains isolated for CIP cleaning."),
}

enum class EngineeringUnitSystem(val label: String) {
    US_COASTAL("US Coastal (MGD / kg)"),
    SI_METRIC("SI Metric (m³/d / t)"),
}

@Keep
data class SimulationInputs(
    val preset: SimulationPreset = SimulationPreset.BALANCED_COASTAL,
    // Environmental conditions
    val windSpeedMs: Float = 9.5f,          // 0..25 m/s
    val solarIrradianceWm2: Float = 720f,   // 0..1000 W/m²
    val waveHeightM: Float = 2.1f,          // 0.3..5.5 m
    val surfaceTempC: Float = 26.5f,        // 20..30 °C
    val deepTempC: Float = 5.0f,            // 4..10 °C
    val reservoirHeadM: Float = 300f,       // 100..500 m
    // Phase-1 Installed Nameplate Capacities
    val windInstalledMw: Float = 300f,      // 100..500 MW
    val solarInstalledMw: Float = 200f,     // 100..300 MW
    val waveInstalledMw: Float = 30f,       // 10..50 MW
    val otecInstalledMw: Float = 100f,      // 50..200 MW net
    val storageCapacityMwh: Float = 2000f,  // 500..5000 MWh
    val initialStoragePct: Float = 60f,     // 10..95 %
    // Operational Dispatch Targets
    val gridDemandMw: Float = 180f,         // 50..450 MW
    val targetDesalMgd: Float = 100f,       // 50..200 MGD
    val targetHydrogenKgDay: Float = 25000f,// 10,000..50,000 kg/day
    val cloudResearchEnabled: Boolean = true,
    // Engineering Workbench Modes (defaulted for backwards compatibility)
    val dispatchPriority: DispatchPriority = DispatchPriority.GRID_FIRST,
    val faultMode: ScadaFaultMode = ScadaFaultMode.NONE,
)

@Keep
data class EnergyLedgerLine(
    val id: String,
    val label: String,
    val mw: Float,
    val shareOfSupplyPct: Float,
    val isSource: Boolean,
    val assumption: String,
)

@Keep
data class HourlySimPoint(
    val hour: Int,
    val windMw: Float,
    val solarMw: Float,
    val waveMw: Float,
    val otecNetMw: Float,
    val totalGenMw: Float,
    val totalLoadMw: Float,
    val storageSocPct: Float,
)

@Keep
data class SimulationOutputs(
    val windMw: Float,
    val solarMw: Float,
    val waveMw: Float,
    val otecGrossMw: Float,
    val otecParasiticMw: Float,
    val otecNetMw: Float,
    val otecDeltaTC: Float,
    val otecCarnotLimitPct: Float,
    val totalRenewableMw: Float,
    // Nameplate vs Average vs Firm distinctions (P0-4)
    val totalInstalledMw: Float,
    val annualAverageGenMw: Float,
    val annualCapacityFactorPct: Float,
    val firmBaseloadMw: Float,
    // Zero-Sum Energy Allocation Ledger (P0-1)
    val auxLossesMw: Float,
    val totalSupplyMw: Float,
    val totalAllocatedMw: Float,
    val ledgerResidualMw: Float,
    val energyLedger: List<EnergyLedgerLine>,
    // Loads & Products
    val gridServedMw: Float,
    val gridExportMw: Float,
    val gridDeficitMw: Float,
    val desalPowerMw: Float,
    val desalSpecificEnergyKwhM3: Float,
    val desalArpaETargetKwhM3: Float,
    val desalArpaETargetMw: Float,
    val actualDesalMgd: Float,
    val actualDesalM3Day: Float,
    val seawaterIntakeMgd: Float,
    val brineOutflowMgd: Float,
    val swroRecoveryRatio: Float,
    val householdsWaterServed: Int,
    val hydrogenPowerMw: Float,
    val electrolyzerInstalledMw: Float,
    val actualHydrogenKgDay: Float,
    val oxygenByproductKgDay: Float,
    val electrolyzerWaterMgd: Float,
    val electrolyzerProcessWaterMgd: Float,
    val cloudResearchMw: Float,
    val totalDemandMw: Float,
    // Gravity Storage (P1-5)
    val hydroChargeMw: Float,
    val hydroDischargeMw: Float,
    val maxHydroRatedMw: Float,
    val storageRoundTripEffPct: Float,
    val hoursAtRatedDischarge: Float,
    val calmNightDesalCarryHours: Float,
    val storageCapacityMwh: Float,
    val currentStoredMwh: Float,
    val storageAutonomyHours: Float,
    val reservoirVolumeMillionM3: Float,
    // Ocean & Ecology
    val otecColdFlowM3s: Float,
    val brineSalinityDeltaPpt: Float,
    val blendedOutflowTempC: Float,
    // Economics & Carbon Avoidance (Modeled Phase-1 Benchmarks)
    val estimatedCapexBillions: Float,
    val annualEnergyGwh: Float,
    val lcoeUsdPerMwh: Float,
    val lcowUsdPerM3: Float,
    val lcohUsdPerKg: Float,
    val co2AvoidedTonnesYr: Float,
    val hourlyCycle: List<HourlySimPoint>,
    val seasonalStress: SeasonalStressReport,
)

@Keep
data class MonthlySimPoint(
    val monthIndex: Int, // 0..11
    val monthLabel: String,
    val avgWindMw: Float,
    val avgSolarMw: Float,
    val avgWaveMw: Float,
    val avgOtecMw: Float,
    val totalGenGwh: Float,
    val totalLoadGwh: Float,
    val reliabilityPct: Float,
    val minSocPct: Float,
    val curtailedGwh: Float,
)

@Keep
data class SeasonalStressReport(
    val monthlyPoints: List<MonthlySimPoint>,
    val annualReliabilityPct: Float,
    val waterReliabilityPct: Float,
    val minStorageSocPct: Float,
    val annualCurtailedGwh: Float,
    val annualGridDeficitHours: Int,
)

@Keep
data class CoastalBuoyStation(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val deepTempC: Float,
    val cliffHeadM: Float,
    val note: String,
    val shelfProfile: String = "",
    val refreshCadenceLabel: String = "15-min weather / 60-min marine API",
)

@Keep
data class LiveBuoyReading(
    val stationId: String,
    val stationName: String,
    val latitude: Double,
    val longitude: Double,
    val windSpeedMs: Float,
    val solarIrradianceWm2: Float,
    val airTempC: Float,
    val waveHeightM: Float,
    val wavePeriodSec: Float,
    val seaSurfaceTempC: Float,
    val deepTempC: Float,
    val cliffHeadM: Float,
    val sstEstimated: Boolean,
    val observedAtIso: String,
    val dataProvider: String = "Open-Meteo Weather & Marine API",
    val refreshCadenceLabel: String = "15-min weather / 60-min marine",
    val fetchedAtEpochMs: Long = System.currentTimeMillis(),
)

enum class CoastalSitePreset(val label: String) {
    HAWAII_KONA("Kailua-Kona, Hawaii (Steep Shelf)"),
    SOCAL_BIGHT("La Jolla / SoCal Bight"),
    ATACAMA_CHILE("Antofagasta, Chile"),
    CANARY_ISLANDS("Gran Canaria, Spain"),
    CUSTOM("Custom Coastal Site"),
}

@Keep
data class FeasibilityInputs(
    val sitePreset: CoastalSitePreset = CoastalSitePreset.HAWAII_KONA,
    val distanceTo800mDepthKm: Float = 3.2f, // 1..40 km
    val annualMeanDeltaTC: Float = 21.5f,   // 12..25 °C
    val cliffElevationM: Float = 290f,      // 50..550 m
    val meanOffshoreWindMs: Float = 9.5f,   // 4..12 m/s
    val waveFluxKwPerM: Float = 24f,        // 5..55 kW/m
    val localWaterStressScore: Float = 62f, // 0..100
)

@Keep
data class FeasibilityDimension(
    val title: String,
    val score: Int, // 0..100
    val status: String,
    val detail: String,
)

@Keep
data class FeasibilityReport(
    val overallScore: Int,
    val overallVerdict: String,
    val dimensions: List<FeasibilityDimension>,
    val recommendedBuildOrder: List<String>,
    val keyEngineeringRisks: List<String>,
)

@Keep
data class BenefitCardData(
    val id: String,
    val title: String,
    val metricHighlight: String,
    val summary: String,
)

@Keep
data class ConsiderationItem(
    val title: String,
    val category: String,
    val detail: String,
)

enum class AlarmSeverity {
    CRITICAL,
    WARNING,
    NOMINAL,
}

@Keep
data class ScadaAlarm(
    val id: String,
    val severity: AlarmSeverity,
    val subsystem: String,
    val title: String,
    val detail: String,
    val mitigation: String,
)

@Keep
data class PlumeDispersionPoint(
    val distanceMeters: Int,
    val salinityDeltaPpt: Float,
    val tempDeltaC: Float,
    val nitrateUmolL: Float,
)

@Keep
data class PermittingMilestone(
    val id: String,
    val agency: String,
    val title: String,
    val statusLabel: String,
    val requirement: String,
    val completed: Boolean = false,
)

@Keep
data class FinanceInputs(
    val waccPct: Float = 6.2f,
    val electricityTariffUsdMwh: Float = 82f,
    val waterTariffUsdM3: Float = 1.65f,
    val h2OfftakeUsdKg: Float = 4.40f,
    val carbonCreditUsdTonne: Float = 45f,
    val apply45vH2Credit: Boolean = true,
    val apply30PctItc: Boolean = true,
)

@Keep
data class SensitivityBar(
    val factorLabel: String,
    val lowIrrPct: Float,
    val highIrrPct: Float,
    val baseIrrPct: Float,
)

@Keep
data class FinancialAnalysisReport(
    val grossCapexBillions: Float,
    val netCapexAfterItcBillions: Float,
    val annualRevenueMillions: Float,
    val annualOpexMillions: Float,
    val annualCreditsMillions: Float,
    val annualEbitdaMillions: Float,
    val projectIrrPct: Float,
    val npvBillions: Float,
    val paybackYears: Float,
    val sensitivityBars: List<SensitivityBar>,
)

@Keep
data class OptimizationRecommendation(
    val optimizedInputs: SimulationInputs,
    val beforeLcoeUsdMwh: Float,
    val afterLcoeUsdMwh: Float,
    val beforeWaterUptimePct: Float,
    val afterWaterUptimePct: Float,
    val summary: String,
)

@Keep
data class PinnedBaseline(
    val name: String,
    val siteName: String,
    val outputs: SimulationOutputs,
)

