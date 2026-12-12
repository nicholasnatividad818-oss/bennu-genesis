package com.example.model

import androidx.annotation.Keep

enum class SubsystemCategory(val label: String) {
    RENEWABLE("Renewable Generation"),
    STORAGE("Energy Storage"),
    WATER_HYDROGEN("Water & Hydrogen"),
    RESEARCH_ECOLOGY("Research & Ecology"),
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
    BALANCED_COASTAL("Coastal Trade Winds", "Steady 9.5 m/s breeze + midday sun + 21°C OTEC ΔT"),
    PEAK_SOLAR_SURPLUS("Peak Midday Solar", "950 W/m² irradiance charging pumped hydro & H₂"),
    EVENING_PEAK("Evening Grid Peak", "Zero solar; OTEC baseload + Gravity Turbines cover grid"),
    CALM_DROUGHT_STRESS("Calm Sea / Drought", "Low wind & waves; OTEC + Storage sustain RO water"),
    CUSTOM("Custom Telemetry", "User-tuned environmental & dispatch parameters"),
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
    // Loads & Products
    val gridServedMw: Float,
    val gridExportMw: Float,
    val gridDeficitMw: Float,
    val desalPowerMw: Float,
    val actualDesalMgd: Float,
    val actualDesalM3Day: Float,
    val householdsWaterServed: Int,
    val hydrogenPowerMw: Float,
    val actualHydrogenKgDay: Float,
    val oxygenByproductKgDay: Float,
    val electrolyzerWaterMgd: Float,
    val cloudResearchMw: Float,
    val totalDemandMw: Float,
    // Gravity Storage
    val hydroChargeMw: Float,
    val hydroDischargeMw: Float,
    val storageCapacityMwh: Float,
    val currentStoredMwh: Float,
    val storageAutonomyHours: Float,
    val reservoirVolumeMillionM3: Float,
    // Ocean & Ecology
    val otecColdFlowM3s: Float,
    val brineSalinityDeltaPpt: Float,
    val blendedOutflowTempC: Float,
    // Economics & Carbon Avoidance (Phase-1 Realistic Estimates)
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
)

enum class CoastalSitePreset(val label: String) {
    HAWAII_KONA("Kailua-Kona, Hawaii (Steep Shelf)"),
    SOCAL_BIGHT("Southern California Coast"),
    ATACAMA_CHILE("Northern Chile Coast"),
    CANARY_ISLANDS("Gran Canaria, Spain"),
    CUSTOM("Custom Coastal Site"),
}

@Keep
data class FeasibilityInputs(
    val sitePreset: CoastalSitePreset = CoastalSitePreset.HAWAII_KONA,
    val distanceTo800mDepthKm: Float = 3.5f, // 1..40 km
    val annualMeanDeltaTC: Float = 21.5f,   // 12..25 °C
    val cliffElevationM: Float = 280f,      // 50..550 m
    val meanOffshoreWindMs: Float = 8.4f,   // 4..12 m/s
    val waveFluxKwPerM: Float = 22f,        // 5..55 kW/m
    val localWaterStressScore: Float = 75f, // 0..100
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
