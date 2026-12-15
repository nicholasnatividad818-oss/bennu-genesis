package com.example.domain

import com.example.model.AlarmSeverity
import com.example.model.DispatchPriority
import com.example.model.EnergyLedgerLine
import com.example.model.FeasibilityDimension
import com.example.model.FeasibilityInputs
import com.example.model.FeasibilityReport
import com.example.model.FinanceInputs
import com.example.model.FinancialAnalysisReport
import com.example.model.HourlySimPoint
import com.example.model.MonthlySimPoint
import com.example.model.OptimizationRecommendation
import com.example.model.PlumeDispersionPoint
import com.example.model.ScadaAlarm
import com.example.model.ScadaFaultMode
import com.example.model.SeasonalStressReport
import com.example.model.SensitivityBar
import com.example.model.SimulationInputs
import com.example.model.SimulationOutputs
import com.example.model.SimulationPreset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

object MegasystemPhysicsEngine {

    // Physical & Engineering Constants
    private const val DESAL_ALL_IN_KWH_M3 = 3.50f // All-in: intake + pretreatment + RO + ERD + brine + distribution
    private const val DESAL_ARPA_E_TARGET_KWH_M3 = 2.40f // ARPA-E membrane target (not measured baseline)
    private const val SWRO_MW_PER_MGD = 0.55204f // 3.50 kWh/m³ * 3,785.41 m³/day / 24h
    private const val MGD_TO_M3_DAY = 3785.41f
    private const val SWRO_RECOVERY_RATIO = 0.50f // 50% permeate, 50% brine concentrate
    private const val ELECTROLYSIS_MW_PER_KG_DAY = 0.00225f // 54 kWh/kg incl. 350-bar comp. / 24h
    private const val O2_PER_H2_MASS_RATIO = 7.937f // Stoichiometric 2H2O -> 2H2 + O2
    private const val WATER_LITERS_PER_KG_H2 = 9.0f
    private const val ELECTROLYZER_DI_LOSS_MULTIPLIER = 1.17f // ~17% DI polishing & cooling losses
    private const val AUX_LOSS_FRACTION = 0.035f // 3.5% collector cable, transformer & SCADA parasitic losses
    private const val CLOUD_PILOT_MW = 2.0f
    private const val PUMP_EFFICIENCY = 0.88f
    private const val TURBINE_EFFICIENCY = 0.89f
    private const val SEAWATER_DENSITY = 1025f
    private const val GRAVITY = 9.81f

    // Realistic Phase-1 Capital & Levelized Cost Benchmarks (USD)
    private const val CAPEX_WIND_M_PER_MW = 3.8f
    private const val CAPEX_SOLAR_M_PER_MW = 1.15f
    private const val CAPEX_WAVE_M_PER_MW = 5.5f
    private const val CAPEX_OTEC_M_PER_MW = 9.2f
    private const val CAPEX_HYDRO_M_PER_MWH = 0.18f
    private const val CAPEX_SWRO_M_PER_MGD = 13.5f
    private const val CAPEX_ELECTROLYZER_M_PER_MW = 1.25f
    private const val CAPEX_CLOUD_PILOT_M = 12.0f
    private const val CRF_25YR = 0.0806f // ~6.2% WACC over 25 years
    private const val ANNUAL_OPEX_FRACTION = 0.025f

    fun simulate(inputs: SimulationInputs): SimulationOutputs {
        val rawWindMw = computeWindMw(inputs.windSpeedMs, inputs.windInstalledMw)
        val rawSolarMw = computeSolarMw(inputs.solarIrradianceWm2, inputs.solarInstalledMw)
        val rawWaveMw = computeWaveMw(inputs.waveHeightM, inputs.waveInstalledMw)

        val windMw = when (inputs.faultMode) {
            ScadaFaultMode.STORM_CUTOUT -> 0f
            else -> rawWindMw
        }
        val solarMw = when (inputs.faultMode) {
            ScadaFaultMode.STORM_CUTOUT -> rawSolarMw * 0.30f
            else -> rawSolarMw
        }
        val waveMw = when (inputs.faultMode) {
            ScadaFaultMode.STORM_CUTOUT -> rawWaveMw * 0.25f
            else -> rawWaveMw
        }

        val rawDeltaT = (inputs.surfaceTempC - inputs.deepTempC).coerceAtLeast(0f)
        val deltaT = when (inputs.faultMode) {
            ScadaFaultMode.OTEC_PIPE_FOULING -> rawDeltaT * 0.70f
            else -> rawDeltaT
        }
        val warmKelvin = inputs.surfaceTempC + 273.15f
        val carnotPct = ((deltaT / warmKelvin) * 100f).coerceIn(0f, 15f)
        val (otecGrossMw, otecParasiticMw, otecNetMw) = computeOtecMw(deltaT, inputs.otecInstalledMw)

        val totalRenewableMw = windMw + solarMw + waveMw + otecNetMw
        val totalInstalledMw = inputs.windInstalledMw + inputs.solarInstalledMw +
            inputs.waveInstalledMw + inputs.otecInstalledMw
        val auxLossesMw = totalRenewableMw * AUX_LOSS_FRACTION
        val netGenAvailableMw = (totalRenewableMw - auxLossesMw).coerceAtLeast(0f)

        // Priority loads adjusted for fault states
        val gridDemand = when (inputs.faultMode) {
            ScadaFaultMode.GRID_ISLANDED -> min(inputs.gridDemandMw, 95f)
            else -> inputs.gridDemandMw
        }
        val effectiveDesalTargetMgd = when (inputs.faultMode) {
            ScadaFaultMode.SWRO_TRAIN_OFFLINE -> inputs.targetDesalMgd * 0.65f
            else -> inputs.targetDesalMgd
        }
        val targetDesalMw = effectiveDesalTargetMgd * SWRO_MW_PER_MGD
        val targetH2Mw = inputs.targetHydrogenKgDay * ELECTROLYSIS_MW_PER_KG_DAY
        val cloudMw = if (inputs.cloudResearchEnabled && inputs.faultMode != ScadaFaultMode.STORM_CUTOUT) {
            CLOUD_PILOT_MW
        } else {
            0f
        }

        val totalDemandMw = gridDemand + targetDesalMw + targetH2Mw + cloudMw

        val maxHydroPowerMw = max(150f, inputs.storageCapacityMwh / 6f)
        val currentStoredMwh = inputs.storageCapacityMwh * (inputs.initialStoragePct / 100f)

        val netBeforeStorage = netGenAvailableMw - totalDemandMw

        var hydroChargeMw = 0f
        var hydroDischargeMw = 0f
        var gridExportMw = 0f
        var curtailedMw = 0f
        var gridDeficitMw = 0f

        var actualDesalMw = targetDesalMw
        var actualH2Mw = targetH2Mw
        var actualCloudMw = cloudMw
        var gridServedMw = gridDemand

        if (netBeforeStorage >= 0f) {
            val roomInStorageMwh = (inputs.storageCapacityMwh - currentStoredMwh).coerceAtLeast(0f)
            if (roomInStorageMwh > 1f) {
                hydroChargeMw = min(netBeforeStorage, min(maxHydroPowerMw, roomInStorageMwh / PUMP_EFFICIENCY))
            }
            val remainingSurplus = (netBeforeStorage - hydroChargeMw).coerceAtLeast(0f)
            if (inputs.faultMode == ScadaFaultMode.GRID_ISLANDED) {
                gridExportMw = 0f
                curtailedMw = remainingSurplus
            } else {
                gridExportMw = remainingSurplus
            }
        } else {
            val deficitMw = -netBeforeStorage
            val availableDischargeMw = min(maxHydroPowerMw, currentStoredMwh * TURBINE_EFFICIENCY)
            hydroDischargeMw = min(deficitMw, availableDischargeMw)
            val remainingDeficit = (deficitMw - hydroDischargeMw).coerceAtLeast(0f)

            if (remainingDeficit > 0f) {
                var toShed = remainingDeficit
                val shedCloud = min(actualCloudMw, toShed)
                actualCloudMw -= shedCloud
                toShed -= shedCloud

                when (inputs.dispatchPriority) {
                    DispatchPriority.GRID_FIRST -> {
                        val shedH2 = min(actualH2Mw, toShed)
                        actualH2Mw -= shedH2
                        toShed -= shedH2

                        val shedDesal = min(actualDesalMw, toShed)
                        actualDesalMw -= shedDesal
                        toShed -= shedDesal

                        gridServedMw = (gridDemand - toShed).coerceAtLeast(0f)
                        gridDeficitMw = toShed
                    }
                    DispatchPriority.WATER_FIRST -> {
                        val shedH2 = min(actualH2Mw, toShed)
                        actualH2Mw -= shedH2
                        toShed -= shedH2

                        val shedGrid = min(gridServedMw, toShed)
                        gridServedMw -= shedGrid
                        toShed -= shedGrid

                        val shedDesal = min(actualDesalMw, toShed)
                        actualDesalMw -= shedDesal
                        toShed -= shedDesal

                        gridDeficitMw = (gridDemand - gridServedMw).coerceAtLeast(0f)
                    }
                    DispatchPriority.HYDROGEN_EXPORT -> {
                        val shedDesal = min(actualDesalMw, toShed)
                        actualDesalMw -= shedDesal
                        toShed -= shedDesal

                        val shedGrid = min(gridServedMw, toShed)
                        gridServedMw -= shedGrid
                        toShed -= shedGrid

                        val shedH2 = min(actualH2Mw, toShed)
                        actualH2Mw -= shedH2
                        toShed -= shedH2

                        gridDeficitMw = (gridDemand - gridServedMw).coerceAtLeast(0f)
                    }
                    DispatchPriority.STORM_SURVIVAL -> {
                        val shedH2 = min(actualH2Mw, toShed)
                        actualH2Mw -= shedH2
                        toShed -= shedH2

                        // Preserve 45% critical grid (hospitals/comms) before shedding municipal water
                        val nonCriticalGrid = (gridServedMw * 0.55f).coerceAtLeast(0f)
                        val shedNonCritical = min(nonCriticalGrid, toShed)
                        gridServedMw -= shedNonCritical
                        toShed -= shedNonCritical

                        val shedDesal = min(actualDesalMw, toShed)
                        actualDesalMw -= shedDesal
                        toShed -= shedDesal

                        val shedCritical = min(gridServedMw, toShed)
                        gridServedMw -= shedCritical
                        gridDeficitMw = (gridDemand - gridServedMw).coerceAtLeast(0f)
                    }
                }
            }
        }

        val actualDesalMgd = actualDesalMw / SWRO_MW_PER_MGD
        val actualDesalM3Day = actualDesalMgd * MGD_TO_M3_DAY
        val desalArpaETargetMw = actualDesalMgd * SWRO_MW_PER_MGD * (DESAL_ARPA_E_TARGET_KWH_M3 / DESAL_ALL_IN_KWH_M3)
        val seawaterIntakeMgd = actualDesalMgd / SWRO_RECOVERY_RATIO
        val brineOutflowMgd = (seawaterIntakeMgd - actualDesalMgd).coerceAtLeast(0f)
        // Demand basis: 100 gal/person/day * 2.8 persons/home + ~7% distribution & commercial factor = 300 gal/home/day
        val householdsServed = ((actualDesalMgd * 1_000_000f) / 300f).roundToInt()

        val actualH2KgDay = actualH2Mw / ELECTROLYSIS_MW_PER_KG_DAY
        val oxygenKgDay = actualH2KgDay * O2_PER_H2_MASS_RATIO
        val electrolyzerWaterMgd = (actualH2KgDay * WATER_LITERS_PER_KG_H2) / 3_785_410f
        val electrolyzerProcessWaterMgd = electrolyzerWaterMgd * ELECTROLYZER_DI_LOSS_MULTIPLIER

        val head = inputs.reservoirHeadM.coerceAtLeast(50f)
        val volumeM3 = (inputs.storageCapacityMwh * 3.6e9) /
            (TURBINE_EFFICIENCY * SEAWATER_DENSITY * GRAVITY * head)
        val volumeMillionM3 = (volumeM3 / 1_000_000.0).toFloat()

        val storageRoundTripEffPct = (PUMP_EFFICIENCY * TURBINE_EFFICIENCY) * 100f
        val hoursAtRatedDischarge = (currentStoredMwh * TURBINE_EFFICIENCY) / max(maxHydroPowerMw, 1f)
        val calmNightNetLoadMw = (gridDemand + actualDesalMw - otecNetMw).coerceAtLeast(1f)
        val calmNightDesalCarryHours = ((currentStoredMwh * TURBINE_EFFICIENCY) / calmNightNetLoadMw).coerceAtMost(99.9f)

        val autonomyHours = if (hydroDischargeMw > 1f) {
            (currentStoredMwh * TURBINE_EFFICIENCY) / hydroDischargeMw
        } else {
            calmNightDesalCarryHours
        }

        val coldFlowM3s = if (otecNetMw > 0f) inputs.otecInstalledMw * 3.2f else 0f
        val brineFlowM3s = (brineOutflowMgd * MGD_TO_M3_DAY) / 86400f
        val totalOtecReturnFlowM3s = coldFlowM3s * 2.2f
        val salinityDeltaPpt = if (totalOtecReturnFlowM3s + brineFlowM3s > 0.1f) {
            (brineFlowM3s * 35f) / (totalOtecReturnFlowM3s + brineFlowM3s)
        } else {
            35f
        }
        val blendedOutflowTempC = if (totalOtecReturnFlowM3s > 0.1f) {
            val coldReturn = inputs.deepTempC + 3.2f
            val warmReturn = inputs.surfaceTempC - 3.0f
            (coldFlowM3s * coldReturn + coldFlowM3s * 1.2f * warmReturn) / totalOtecReturnFlowM3s
        } else {
            inputs.surfaceTempC
        }

        val hourlyCycle = simulate24HourCycle(inputs, otecNetMw)
        val seasonalStress = simulateSeasonalStress(inputs)
        val annualEnergyGwh = seasonalStress.monthlyPoints.sumOf { it.totalGenGwh.toDouble() }.toFloat()
            .coerceAtLeast(1f)
        val annualAverageGenMw = (annualEnergyGwh * 1000f) / 8760f
        val annualCapacityFactorPct = if (totalInstalledMw > 0.1f) {
            (annualAverageGenMw / totalInstalledMw) * 100f
        } else {
            0f
        }
        // Firm weather-independent continuous baseload is net OTEC (Wind & Solar are variable)
        val firmBaseloadMw = otecNetMw

        // Close Zero-Sum Energy Ledger (P0-1): Sources == Uses + Losses + Export/Curtailment
        val totalSupplyMw = windMw + solarMw + waveMw + otecNetMw + hydroDischargeMw
        val totalAllocatedMw = gridServedMw + actualDesalMw + actualH2Mw + actualCloudMw +
            hydroChargeMw + auxLossesMw + gridExportMw + curtailedMw
        val ledgerResidualMw = totalSupplyMw - totalAllocatedMw
        val supplyDenom = max(totalSupplyMw, 0.01f)

        val energyLedger = buildList {
            add(
                EnergyLedgerLine(
                    id = "src_wind",
                    label = "Offshore Wind",
                    mw = windMw,
                    shareOfSupplyPct = (windMw / supplyDenom) * 100f,
                    isSource = true,
                    assumption = "${String.format("%.1f", inputs.windSpeedMs)} m/s wind on ${inputs.windInstalledMw.roundToInt()} MW installed (cut-in 3.0, rated 11.5, cut-out 25.0 m/s; array/wake losses included).",
                ),
            )
            add(
                EnergyLedgerLine(
                    id = "src_solar",
                    label = "Floating Solar PV",
                    mw = solarMw,
                    shareOfSupplyPct = (solarMw / supplyDenom) * 100f,
                    isSource = true,
                    assumption = "${inputs.solarIrradianceWm2.roundToInt()} W/m² irradiance × ${inputs.solarInstalledMw.roundToInt()} MW installed × 0.86 marine-cooled DC/AC derate.",
                ),
            )
            add(
                EnergyLedgerLine(
                    id = "src_wave",
                    label = "Wave Energy",
                    mw = waveMw,
                    shareOfSupplyPct = (waveMw / supplyDenom) * 100f,
                    isSource = true,
                    assumption = "${String.format("%.1f", inputs.waveHeightM)} m swell on ${inputs.waveInstalledMw.roundToInt()} MW installed (storm-locked >5.5 m; integrated pilot TRL 6–7).",
                ),
            )
            add(
                EnergyLedgerLine(
                    id = "src_otec",
                    label = "OTEC Net Baseload",
                    mw = otecNetMw,
                    shareOfSupplyPct = (otecNetMw / supplyDenom) * 100f,
                    isSource = true,
                    assumption = "Gross ${String.format("%.1f", otecGrossMw)} MW minus ${String.format("%.1f", otecParasiticMw)} MW cold-water pumping parasitics @ ΔT ${String.format("%.1f", deltaT)}°C (${inputs.otecInstalledMw.roundToInt()} MW installed).",
                ),
            )
            add(
                EnergyLedgerLine(
                    id = "src_hydro_discharge",
                    label = "Gravity Hydro Discharge",
                    mw = hydroDischargeMw,
                    shareOfSupplyPct = (hydroDischargeMw / supplyDenom) * 100f,
                    isSource = true,
                    assumption = "Fuel-free turbine discharge from ${currentStoredMwh.roundToInt()} MWh upper basin (89% turbine efficiency; returns stored energy, not new generation).",
                ),
            )
            add(
                EnergyLedgerLine(
                    id = "use_grid",
                    label = "Coastal Grid Served",
                    mw = gridServedMw,
                    shareOfSupplyPct = (gridServedMw / supplyDenom) * 100f,
                    isSource = false,
                    assumption = "Dispatch priority '${inputs.dispatchPriority.label}'; target demand ${gridDemand.roundToInt()} MW (deficit ${String.format("%.1f", gridDeficitMw)} MW).",
                ),
            )
            add(
                EnergyLedgerLine(
                    id = "use_desal",
                    label = "SWRO Desalination (All-In)",
                    mw = actualDesalMw,
                    shareOfSupplyPct = (actualDesalMw / supplyDenom) * 100f,
                    isSource = false,
                    assumption = "Modeled at 3.50 kWh/m³ all-in (intake, RO, ERD, brine, distribution) for ${String.format("%.1f", actualDesalMgd)} MGD. ARPA-E 2.40 kWh/m³ target = ${String.format("%.1f", desalArpaETargetMw)} MW.",
                ),
            )
            add(
                EnergyLedgerLine(
                    id = "use_h2",
                    label = "Green H₂ + 350-bar Comp.",
                    mw = actualH2Mw,
                    shareOfSupplyPct = (actualH2Mw / supplyDenom) * 100f,
                    isSource = false,
                    assumption = "PEM electrolysis @ 54 kWh/kg incl. 350-bar compression (liquefaction excluded) yielding ${String.format("%,d", actualH2KgDay.roundToInt())} kg/day H₂.",
                ),
            )
            add(
                EnergyLedgerLine(
                    id = "use_cloud",
                    label = "Cloud Tower (Research)",
                    mw = actualCloudMw,
                    shareOfSupplyPct = (actualCloudMw / supplyDenom) * 100f,
                    isSource = false,
                    assumption = "TRL 3–4 atmospheric atomizer & telemetry pilot; draws power only and contributes 0 MW / 0 MGD to Phase-1 headline output.",
                ),
            )
            add(
                EnergyLedgerLine(
                    id = "use_hydro_charge",
                    label = "Gravity Hydro Charging",
                    mw = hydroChargeMw,
                    shareOfSupplyPct = (hydroChargeMw / supplyDenom) * 100f,
                    isSource = false,
                    assumption = "Seawater pumping into upper basin (${head.roundToInt()} m head, 88% pump eff., 78% round-trip). Absorbs surplus renewables before export.",
                ),
            )
            add(
                EnergyLedgerLine(
                    id = "use_aux_losses",
                    label = "Array, Transformer & Aux Losses",
                    mw = auxLossesMw,
                    shareOfSupplyPct = (auxLossesMw / supplyDenom) * 100f,
                    isSource = false,
                    assumption = "3.5% electrical collection cables, offshore substation transformers, switchgear, and SCADA auxiliary loads.",
                ),
            )
            add(
                EnergyLedgerLine(
                    id = "use_export",
                    label = if (curtailedMw > 0.05f) "Islanded Curtailment / Export" else "Net Grid Export",
                    mw = gridExportMw + curtailedMw,
                    shareOfSupplyPct = ((gridExportMw + curtailedMw) / supplyDenom) * 100f,
                    isSource = false,
                    assumption = if (curtailedMw > 0.05f) {
                        "Subsea interconnect breaker open (Islanded fault): excess ${String.format("%.1f", curtailedMw)} MW curtailed/dumped cleanly."
                    } else {
                        "Residual clean surplus delivered to mainland/island utility interconnect after local loads and upper basin charging."
                    },
                ),
            )
        }

        // Realistic Capital & Levelized Economics
        val powerCapexM = (inputs.windInstalledMw * CAPEX_WIND_M_PER_MW) +
            (inputs.solarInstalledMw * CAPEX_SOLAR_M_PER_MW) +
            (inputs.waveInstalledMw * CAPEX_WAVE_M_PER_MW) +
            (inputs.otecInstalledMw * CAPEX_OTEC_M_PER_MW) +
            (inputs.storageCapacityMwh * CAPEX_HYDRO_M_PER_MWH)
        val desalCapexM = inputs.targetDesalMgd * CAPEX_SWRO_M_PER_MGD
        val electrolyzerInstalledMw = inputs.targetHydrogenKgDay * ELECTROLYSIS_MW_PER_KG_DAY
        val h2CapexM = electrolyzerInstalledMw * CAPEX_ELECTROLYZER_M_PER_MW
        val cloudCapexM = if (inputs.cloudResearchEnabled) CAPEX_CLOUD_PILOT_M else 0f
        val totalCapexBillions = (powerCapexM + desalCapexM + h2CapexM + cloudCapexM) / 1000f

        val annualPowerCostUsd = powerCapexM * 1_000_000f * (CRF_25YR + ANNUAL_OPEX_FRACTION)
        val lcoeUsdPerMwh = if (annualEnergyGwh > 1f) {
            annualPowerCostUsd / (annualEnergyGwh * 1000f)
        } else {
            0f
        }

        val annualDesalM3 = max(actualDesalM3Day, 1f) * 365f * (seasonalStress.waterReliabilityPct / 100f).coerceIn(0.75f, 0.96f)
        val annualDesalCapOpexUsd = desalCapexM * 1_000_000f * (CRF_25YR + 0.032f)
        val annualDesalEnergyUsd = annualDesalM3 * DESAL_ALL_IN_KWH_M3 * (lcoeUsdPerMwh / 1000f)
        val lcowUsdPerM3 = (annualDesalCapOpexUsd + annualDesalEnergyUsd) / annualDesalM3

        val annualH2Kg = max(actualH2KgDay, 1f) * 365f * 0.90f
        val annualH2CapOpexUsd = h2CapexM * 1_000_000f * (CRF_25YR + 0.035f)
        val annualH2EnergyUsd = annualH2Kg * 54f * (lcoeUsdPerMwh / 1000f)
        val lcohUsdPerKg = (annualH2CapOpexUsd + annualH2EnergyUsd) / annualH2Kg

        // CO2 Avoided: 0.41 t CO2/MWh displaced CCGT gas + 9.5 kg CO2/kg H2 displaced SMR
        val co2AvoidedTonnesYr = (annualEnergyGwh * 1000f * 0.41f) + (annualH2Kg * 0.0095f)

        return SimulationOutputs(
            windMw = windMw,
            solarMw = solarMw,
            waveMw = waveMw,
            otecGrossMw = otecGrossMw,
            otecParasiticMw = otecParasiticMw,
            otecNetMw = otecNetMw,
            otecDeltaTC = deltaT,
            otecCarnotLimitPct = carnotPct,
            totalRenewableMw = totalRenewableMw,
            totalInstalledMw = totalInstalledMw,
            annualAverageGenMw = annualAverageGenMw,
            annualCapacityFactorPct = annualCapacityFactorPct,
            firmBaseloadMw = firmBaseloadMw,
            auxLossesMw = auxLossesMw,
            totalSupplyMw = totalSupplyMw,
            totalAllocatedMw = totalAllocatedMw,
            ledgerResidualMw = ledgerResidualMw,
            energyLedger = energyLedger,
            gridServedMw = gridServedMw,
            gridExportMw = gridExportMw,
            gridDeficitMw = gridDeficitMw,
            desalPowerMw = actualDesalMw,
            desalSpecificEnergyKwhM3 = DESAL_ALL_IN_KWH_M3,
            desalArpaETargetKwhM3 = DESAL_ARPA_E_TARGET_KWH_M3,
            desalArpaETargetMw = desalArpaETargetMw,
            actualDesalMgd = actualDesalMgd,
            actualDesalM3Day = actualDesalM3Day,
            seawaterIntakeMgd = seawaterIntakeMgd,
            brineOutflowMgd = brineOutflowMgd,
            swroRecoveryRatio = SWRO_RECOVERY_RATIO,
            householdsWaterServed = householdsServed,
            hydrogenPowerMw = actualH2Mw,
            electrolyzerInstalledMw = electrolyzerInstalledMw,
            actualHydrogenKgDay = actualH2KgDay,
            oxygenByproductKgDay = oxygenKgDay,
            electrolyzerWaterMgd = electrolyzerWaterMgd,
            electrolyzerProcessWaterMgd = electrolyzerProcessWaterMgd,
            cloudResearchMw = actualCloudMw,
            totalDemandMw = totalDemandMw,
            hydroChargeMw = hydroChargeMw,
            hydroDischargeMw = hydroDischargeMw,
            maxHydroRatedMw = maxHydroPowerMw,
            storageRoundTripEffPct = storageRoundTripEffPct,
            hoursAtRatedDischarge = hoursAtRatedDischarge,
            calmNightDesalCarryHours = calmNightDesalCarryHours,
            storageCapacityMwh = inputs.storageCapacityMwh,
            currentStoredMwh = currentStoredMwh,
            storageAutonomyHours = autonomyHours,
            reservoirVolumeMillionM3 = volumeMillionM3,
            otecColdFlowM3s = coldFlowM3s,
            brineSalinityDeltaPpt = salinityDeltaPpt,
            blendedOutflowTempC = blendedOutflowTempC,
            estimatedCapexBillions = totalCapexBillions,
            annualEnergyGwh = annualEnergyGwh,
            lcoeUsdPerMwh = lcoeUsdPerMwh,
            lcowUsdPerM3 = lcowUsdPerM3,
            lcohUsdPerKg = lcohUsdPerKg,
            co2AvoidedTonnesYr = co2AvoidedTonnesYr,
            hourlyCycle = hourlyCycle,
            seasonalStress = seasonalStress,
        )
    }

    fun computeWindMw(windSpeedMs: Float, installedMw: Float): Float {
        if (windSpeedMs < 3.0f || windSpeedMs >= 25.0f) return 0f
        val cf = if (windSpeedMs >= 11.5f) {
            0.91f
        } else {
            val u = ((windSpeedMs - 3.0f) / 8.5f).coerceIn(0f, 1f)
            (u.pow(2.4f) * (1.45f - 0.54f * u)).coerceIn(0f, 0.91f)
        }
        return installedMw * cf
    }

    fun computeSolarMw(irradianceWm2: Float, installedMw: Float): Float {
        return installedMw * (irradianceWm2.coerceIn(0f, 1100f) / 1000f) * 0.86f
    }

    fun computeWaveMw(waveHeightM: Float, installedMw: Float): Float {
        if (waveHeightM < 0.5f || waveHeightM > 5.5f) return 0f
        val u = ((waveHeightM - 0.5f) / 3.0f).coerceIn(0f, 1f)
        return installedMw * u.pow(2.0f) * 0.88f
    }

    fun computeOtecMw(deltaTC: Float, installedNetMw: Float): Triple<Float, Float, Float> {
        if (deltaTC <= 10f) return Triple(0f, 0f, 0f)
        val nominalGross = installedNetMw * 1.38f
        val parasitic = installedNetMw * 0.38f
        val thermalFactor = (deltaTC / 21.5f).pow(1.85f)
        val gross = (nominalGross * thermalFactor).coerceAtMost(nominalGross * 1.35f)
        val net = (gross - parasitic).coerceAtLeast(0f)
        return Triple(gross, parasitic, net)
    }

    private fun simulate24HourCycle(inputs: SimulationInputs, otecNetMw: Float): List<HourlySimPoint> {
        var socMwh = inputs.storageCapacityMwh * (inputs.initialStoragePct / 100f)
        val maxHydroMw = max(150f, inputs.storageCapacityMwh / 6f)
        val baseDesalMw = inputs.targetDesalMgd * SWRO_MW_PER_MGD
        val baseH2Mw = inputs.targetHydrogenKgDay * ELECTROLYSIS_MW_PER_KG_DAY
        val cloudMw = if (inputs.cloudResearchEnabled) CLOUD_PILOT_MW else 0f

        return (0..23).map { hour ->
            val windDiurnal = (inputs.windSpeedMs * (0.88f + 0.18f * sin((hour - 9) * PI / 12.0).toFloat())).coerceIn(0f, 24f)
            val windMw = computeWindMw(windDiurnal, inputs.windInstalledMw)

            val solarFactor = if (hour in 6..18) {
                max(0f, cos(((hour - 12.5) / 6.5) * (PI / 2.0)).toFloat()).pow(1.25f)
            } else {
                0f
            }
            val peakIrr = max(inputs.solarIrradianceWm2, 650f)
            val solarMw = computeSolarMw(peakIrr * solarFactor, inputs.solarInstalledMw)

            val waveMw = computeWaveMw(inputs.waveHeightM, inputs.waveInstalledMw)
            val totalGen = windMw + solarMw + waveMw + otecNetMw

            val gridMultiplier = when (hour) {
                in 0..5 -> 0.72f
                in 6..9 -> 0.95f
                in 10..15 -> 0.90f
                in 16..20 -> 1.32f
                else -> 0.92f
            }
            val hourlyGrid = inputs.gridDemandMw * gridMultiplier
            val totalLoad = hourlyGrid + baseDesalMw + baseH2Mw + cloudMw

            val delta = totalGen - totalLoad
            if (delta >= 0f) {
                val pumpMw = min(delta, maxHydroMw)
                socMwh = min(inputs.storageCapacityMwh, socMwh + pumpMw * PUMP_EFFICIENCY)
            } else {
                val needMw = min(-delta, maxHydroMw)
                socMwh = max(0f, socMwh - needMw / TURBINE_EFFICIENCY)
            }

            HourlySimPoint(
                hour = hour,
                windMw = windMw,
                solarMw = solarMw,
                waveMw = waveMw,
                otecNetMw = otecNetMw,
                totalGenMw = totalGen,
                totalLoadMw = totalLoad,
                storageSocPct = ((socMwh / inputs.storageCapacityMwh) * 100f).coerceIn(0f, 100f),
            )
        }
    }

    fun simulateSeasonalStress(inputs: SimulationInputs): SeasonalStressReport {
        val monthLabels = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val daysPerMonth = listOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        val maxHydroMw = max(150f, inputs.storageCapacityMwh / 6f)
        val baseDesalMw = inputs.targetDesalMgd * SWRO_MW_PER_MGD
        val baseH2Mw = inputs.targetHydrogenKgDay * ELECTROLYSIS_MW_PER_KG_DAY
        val cloudMw = if (inputs.cloudResearchEnabled) CLOUD_PILOT_MW else 0f
        val peakSolarBase = max(inputs.solarIrradianceWm2, 680f)

        var socMwh = inputs.storageCapacityMwh * (inputs.initialStoragePct / 100f)
        var totalHours = 0
        var metGridHours = 0
        var metWaterHours = 0
        var globalMinSocPct = 100f
        var totalCurtailedGwh = 0f

        val monthlyPoints = (0..11).map { mIdx ->
            val days = daysPerMonth[mIdx]
            val hoursInMonth = days * 24
            // Seasonal coastal shifts: winter stronger wind/waves, summer stronger solar & warmer SST
            val seasonPhase = ((mIdx - 6) * PI / 6.0)
            val cosSeason = cos(seasonPhase).toFloat() // +1 July, -1 Jan
            val monthSst = (inputs.surfaceTempC + 1.8f * cosSeason).coerceIn(14f, 33f)
            val deltaT = (monthSst - inputs.deepTempC).coerceAtLeast(0f)
            val otecNetMw = computeOtecMw(deltaT, inputs.otecInstalledMw).third

            val solarSeasonScale = (0.88f + 0.24f * cosSeason).coerceIn(0.60f, 1.15f)
            val windSeasonScale = (1.02f - 0.14f * cosSeason).coerceIn(0.75f, 1.25f)
            val waveSeasonScale = (1.05f - 0.20f * cosSeason).coerceIn(0.70f, 1.35f)

            var sumWind = 0f
            var sumSolar = 0f
            var sumWave = 0f
            var sumGenMwh = 0f
            var sumLoadMwh = 0f
            var monthGridMet = 0
            var monthCurtailedMwh = 0f
            var monthMinSocPct = 100f

            for (day in 0 until days) {
                // Realistic synoptic weather cycle + periodic 3-day calm/drought lull every ~14 days
                val synopticWave = 1.00f + 0.22f * sin((day + mIdx * 7) * 2.0 * PI / 7.5).toFloat()
                val lullFactor = if (day in 11..13) 0.72f else 1.0f
                val dayWindBase = (inputs.windSpeedMs * windSeasonScale * synopticWave * lullFactor).coerceIn(0f, 24f)
                val dayWaveH = (inputs.waveHeightM * waveSeasonScale * (0.96f + 0.16f * (synopticWave - 1f)) * lullFactor).coerceIn(0.3f, 5.4f)

                for (hour in 0..23) {
                    val windHr = (dayWindBase * (0.90f + 0.16f * sin((hour - 9) * PI / 12.0).toFloat())).coerceIn(0f, 24f)
                    val windMw = computeWindMw(windHr, inputs.windInstalledMw)

                    val solarFactor = if (hour in 6..18) {
                        max(0f, cos(((hour - 12.5) / 6.5) * (PI / 2.0)).toFloat()).pow(1.25f)
                    } else {
                        0f
                    }
                    val cloudDamp = if (day % 6 == 2) 0.78f else 1.0f
                    val solarMw = computeSolarMw(peakSolarBase * solarSeasonScale * cloudDamp * solarFactor, inputs.solarInstalledMw)
                    val waveMw = computeWaveMw(dayWaveH, inputs.waveInstalledMw)

                    val totalGen = windMw + solarMw + waveMw + otecNetMw

                    val gridMultiplier = when (hour) {
                        in 0..5 -> 0.72f
                        in 6..9 -> 0.95f
                        in 10..15 -> 0.90f
                        in 16..20 -> 1.32f
                        else -> 0.92f
                    }
                    val hourlyGrid = inputs.gridDemandMw * gridMultiplier
                    val totalLoad = hourlyGrid + baseDesalMw + baseH2Mw + cloudMw

                    val net = totalGen - totalLoad
                    var hourGridOk = true
                    var hourWaterOk = true

                    if (net >= 0f) {
                        val roomMwh = (inputs.storageCapacityMwh - socMwh).coerceAtLeast(0f)
                        val pumpMw = min(net, min(maxHydroMw, roomMwh / PUMP_EFFICIENCY))
                        socMwh = min(inputs.storageCapacityMwh, socMwh + pumpMw * PUMP_EFFICIENCY)
                        monthCurtailedMwh += (net - pumpMw).coerceAtLeast(0f)
                    } else {
                        val deficit = -net
                        val availDischarge = min(maxHydroMw, socMwh * TURBINE_EFFICIENCY)
                        val discharge = min(deficit, availDischarge)
                        socMwh = max(0f, socMwh - discharge / TURBINE_EFFICIENCY)
                        val unmet = (deficit - discharge).coerceAtLeast(0f)
                        if (unmet > cloudMw + baseH2Mw + baseDesalMw * 0.20f) {
                            hourWaterOk = false
                        }
                        if (unmet > cloudMw + baseH2Mw + baseDesalMw + 1f) {
                            hourGridOk = false
                        }
                    }

                    val socPct = ((socMwh / inputs.storageCapacityMwh) * 100f).coerceIn(0f, 100f)
                    monthMinSocPct = min(monthMinSocPct, socPct)
                    globalMinSocPct = min(globalMinSocPct, socPct)

                    sumWind += windMw
                    sumSolar += solarMw
                    sumWave += waveMw
                    sumGenMwh += totalGen
                    sumLoadMwh += totalLoad
                    totalHours++
                    if (hourGridOk) {
                        monthGridMet++
                        metGridHours++
                    }
                    if (hourWaterOk) {
                        metWaterHours++
                    }
                }
            }

            totalCurtailedGwh += monthCurtailedMwh / 1000f

            MonthlySimPoint(
                monthIndex = mIdx,
                monthLabel = monthLabels[mIdx],
                avgWindMw = sumWind / hoursInMonth,
                avgSolarMw = sumSolar / hoursInMonth,
                avgWaveMw = sumWave / hoursInMonth,
                avgOtecMw = otecNetMw,
                totalGenGwh = sumGenMwh / 1000f,
                totalLoadGwh = sumLoadMwh / 1000f,
                reliabilityPct = (monthGridMet.toFloat() / hoursInMonth) * 100f,
                minSocPct = monthMinSocPct,
                curtailedGwh = monthCurtailedMwh / 1000f,
            )
        }

        val annualReliability = if (totalHours > 0) (metGridHours.toFloat() / totalHours) * 100f else 100f
        val waterReliability = if (totalHours > 0) (metWaterHours.toFloat() / totalHours) * 100f else 100f

        return SeasonalStressReport(
            monthlyPoints = monthlyPoints,
            annualReliabilityPct = annualReliability,
            waterReliabilityPct = waterReliability,
            minStorageSocPct = globalMinSocPct,
            annualCurtailedGwh = totalCurtailedGwh,
            annualGridDeficitHours = (totalHours - metGridHours).coerceAtLeast(0),
        )
    }

    fun evaluateSite(inputs: FeasibilityInputs): FeasibilityReport {
        val deltaScore = (((inputs.annualMeanDeltaTC - 14f) / 8f) * 65f).coerceIn(0f, 65f)
        val pipeScore = ((1f - (inputs.distanceTo800mDepthKm - 2f) / 28f) * 35f).coerceIn(0f, 35f)
        val otecScore = (deltaScore + pipeScore).roundToInt().coerceIn(0, 100)
        val otecStatus = when {
            otecScore >= 75 -> "High Viability"
            otecScore >= 45 -> "Marginal / Hybrid Only"
            else -> "Unsuitable (ΔT/Pipe)"
        }

        val headScore = (((inputs.cliffElevationM - 60f) / 340f) * 100f).roundToInt().coerceIn(10, 100)
        val headStatus = when {
            headScore >= 70 -> "Ideal High-Head"
            headScore >= 40 -> "Moderate Head"
            else -> "Low Head (Large Reservoir)"
        }

        val windScore = (((inputs.meanOffshoreWindMs - 4.5f) / 6.0f) * 70f).coerceIn(5f, 70f)
        val waveScore = ((inputs.waveFluxKwPerM / 40f) * 30f).coerceIn(5f, 30f)
        val marineScore = (windScore + waveScore).roundToInt().coerceIn(0, 100)
        val marineStatus = if (marineScore >= 65) "Strong Resource" else "Moderate Resource"

        val waterScore = (inputs.localWaterStressScore * 0.65f + otecScore * 0.35f).roundToInt().coerceIn(0, 100)
        val waterStatus = if (waterScore >= 70) "High Regional Need" else "Balanced Supply"

        val overall = ((otecScore * 0.30f) + (headScore * 0.25f) + (marineScore * 0.25f) + (waterScore * 0.20f))
            .roundToInt().coerceIn(0, 100)

        val verdict = when {
            overall >= 78 -> "Tier-1 Candidate for Full Integrated Megasystem"
            overall >= 58 -> "Strong Phased Site (Wind + Solar + SWRO First)"
            else -> "Selective Site (Exclude Baseload OTEC)"
        }

        val buildOrder = buildList {
            add("Phase 1A: Proven Offshore Wind + Wave-Resistant Floating Solar + Grid Interconnect")
            if (waterScore >= 55) {
                add("Phase 1B: Renewable-Powered SWRO Desalination + Subsea Diffuser")
            }
            if (headScore >= 50) {
                add("Phase 1C: Lined Upper/Lower Seawater Gravity Hydro Storage + Electrolyzer Hub")
            } else {
                add("Phase 1C: Expand Battery/Hydrogen Buffer (low coastal head limits gravity hydro)")
            }
            if (otecScore >= 60) {
                add("Phase 2: 50–200 MW Closed-Loop OTEC Pipe + Brine Dilution Synergy")
            } else {
                add("Phase 2: Replace OTEC with Deep SWAC Cooling + Expanded Floating Wind")
            }
            add("Phase 3: Instrumented Cloud Tower Atmospheric Research Pilot")
        }

        val risks = buildList {
            if (inputs.annualMeanDeltaTC < 19f) {
                add("Mean ΔT (${String.format("%.1f", inputs.annualMeanDeltaTC)}°C) is below the ~20°C threshold for net-positive closed-loop OTEC.")
            }
            if (inputs.distanceTo800mDepthKm > 10f) {
                add("800 m cold-water trench is ${String.format("%.1f", inputs.distanceTo800mDepthKm)} km offshore, raising HDPE subsea pipe CapEx & friction losses.")
            }
            if (inputs.cliffElevationM < 150f) {
                add("Low cliff elevation (${inputs.cliffElevationM.roundToInt()} m) requires a much larger upper reservoir footprint per GWh stored.")
            }
            add("Seawater pumped-hydro requires impermeable basin liners and duplex corrosion protection.")
            add("Cloud Tower aerosol research remains experimental and should not be counted in municipal water guarantees.")
        }

        return FeasibilityReport(
            overallScore = overall,
            overallVerdict = verdict,
            dimensions = listOf(
                FeasibilityDimension(
                    title = "OTEC Baseload & Cold Pipe",
                    score = otecScore,
                    status = otecStatus,
                    detail = "ΔT = ${String.format("%.1f", inputs.annualMeanDeltaTC)}°C • ${String.format("%.1f", inputs.distanceTo800mDepthKm)} km to 800 m depth",
                ),
                FeasibilityDimension(
                    title = "Gravity Hydro Head",
                    score = headScore,
                    status = headStatus,
                    detail = "${inputs.cliffElevationM.roundToInt()} m elevation head available",
                ),
                FeasibilityDimension(
                    title = "Marine Wind & Swell",
                    score = marineScore,
                    status = marineStatus,
                    detail = "${String.format("%.1f", inputs.meanOffshoreWindMs)} m/s mean wind • ${inputs.waveFluxKwPerM.roundToInt()} kW/m wave flux",
                ),
                FeasibilityDimension(
                    title = "Water Security & Outflow",
                    score = waterScore,
                    status = waterStatus,
                    detail = "Regional stress index ${inputs.localWaterStressScore.roundToInt()}/100",
                ),
            ),
            recommendedBuildOrder = buildOrder,
            keyEngineeringRisks = risks,
        )
    }

    fun buildEngineeringBrief(
        inputs: SimulationInputs,
        outputs: SimulationOutputs,
        feasibilityInputs: FeasibilityInputs,
        report: FeasibilityReport,
    ): String = buildString {
        appendLine("BENNU OCEAN GENESIS — PHASE-1 CAPACITY BRIEF (${MegasystemData.MODEL_VERSION})")
        appendLine("Site: ${feasibilityInputs.sitePreset.label} | Scenario: ${inputs.preset.label}")
        appendLine("Modeled engineering capacity brief — not measured plant output.")
        appendLine("----------------------------------------")
        appendLine("GENERATION (${outputs.totalRenewableMw.roundToInt()} MW Inst. / ${outputs.totalInstalledMw.roundToInt()} MW Cap / ${outputs.annualAverageGenMw.roundToInt()} MW Ann. Avg)")
        appendLine("• Offshore Wind: ${outputs.windMw.roundToInt()} MW Inst. (${inputs.windInstalledMw.roundToInt()} MW cap @ ${String.format("%.1f", inputs.windSpeedMs)} m/s)")
        appendLine("• Floating Solar: ${outputs.solarMw.roundToInt()} MW Inst. (${inputs.solarInstalledMw.roundToInt()} MW cap @ ${inputs.solarIrradianceWm2.roundToInt()} W/m²)")
        appendLine("• Wave Energy [Pilot]: ${String.format("%.1f", outputs.waveMw)} MW Inst. (${inputs.waveInstalledMw.roundToInt()} MW cap @ ${String.format("%.1f", inputs.waveHeightM)} m Hs)")
        appendLine("• OTEC Baseload [Pilot]: ${outputs.otecNetMw.roundToInt()} MW net (${String.format("%.1f", outputs.otecGrossMw)} gross − ${String.format("%.1f", outputs.otecParasiticMw)} pump @ ΔT ${String.format("%.1f", outputs.otecDeltaTC)}°C, ${outputs.otecColdFlowM3s.roundToInt()} m³/s)")
        appendLine()
        appendLine("ZERO-SUM ENERGY LEDGER (Supply ${String.format("%.1f", outputs.totalSupplyMw)} − Allocated ${String.format("%.1f", outputs.totalAllocatedMw)} = ${String.format("%.2f", outputs.ledgerResidualMw)} MW)")
        appendLine("• Grid Served: ${String.format("%.1f", outputs.gridServedMw)} MW | Export/Curtailment: ${String.format("%.1f", outputs.gridExportMw)} MW | Aux Losses (3.5%): ${String.format("%.1f", outputs.auxLossesMw)} MW")
        appendLine("• SWRO Desalination: ${String.format("%.1f", outputs.desalPowerMw)} MW all-in (${String.format("%.2f", outputs.desalSpecificEnergyKwhM3)} kWh/m³) | ARPA-E Target: ${String.format("%.1f", outputs.desalArpaETargetMw)} MW (${String.format("%.2f", outputs.desalArpaETargetKwhM3)} kWh/m³ target)")
        appendLine("• Fresh Water Balance: ${String.format("%.1f", outputs.seawaterIntakeMgd)} MGD intake = ${String.format("%.1f", outputs.actualDesalMgd)} MGD product + ${String.format("%.1f", outputs.brineOutflowMgd)} MGD brine (~${String.format("%,d", outputs.householdsWaterServed)} homes @ 300 gal/home/d)")
        appendLine("• Green H₂ (54 kWh/kg incl. 350 bar, excl. liq.): ${String.format("%.1f", outputs.hydrogenPowerMw)} MW -> ${String.format("%.1f", outputs.actualHydrogenKgDay / 1000f)} t/d H₂ + ${String.format("%.1f", outputs.oxygenByproductKgDay / 1000f)} t/d O₂ (~${String.format("%.3f", outputs.electrolyzerWaterMgd)} MGD stoich.)")
        appendLine("• Cloud Tower [Research TRL 3–4]: ${String.format("%.1f", outputs.cloudResearchMw)} MW draw (0.0 MW / 0.0 MGD credited)")
        appendLine("• Gravity Hydro (Fuel-free, 78% RTE): +${String.format("%.1f", outputs.hydroChargeMw)} charge / −${String.format("%.1f", outputs.hydroDischargeMw)} discharge | ${outputs.currentStoredMwh.roundToInt()} / ${outputs.storageCapacityMwh.roundToInt()} MWh (${String.format("%.1f", outputs.calmNightDesalCarryHours)}h calm-night carry)")
        appendLine()
        appendLine("ECONOMICS, STRESS TEST & FEASIBILITY")
        appendLine("• Est. CapEx Range: $${String.format("%.2f", outputs.estimatedCapexBillions)}B | Annual Energy: ${String.format("%,d", outputs.annualEnergyGwh.roundToInt())} GWh/yr (${outputs.annualCapacityFactorPct.roundToInt()}% CF)")
        appendLine("• LCOE / LCOW / LCOH: $${outputs.lcoeUsdPerMwh.roundToInt()}/MWh | $${String.format("%.2f", outputs.lcowUsdPerM3)}/m³ | $${String.format("%.2f", outputs.lcohUsdPerKg)}/kg H₂ (pending pilot O&M)")
        appendLine("• 8,760-hr Reliability: ${String.format("%.1f", outputs.seasonalStress.annualReliabilityPct)}% grid, ${String.format("%.1f", outputs.seasonalStress.waterReliabilityPct)}% water, min SoC ${outputs.seasonalStress.minStorageSocPct.roundToInt()}%")
        appendLine("• Site Feasibility (${feasibilityInputs.sitePreset.label}): ${report.overallScore}/100 — ${report.overallVerdict}")
    }

    /**
     * Evaluates instantaneous system telemetry at a specific hour (0..23) for the Dashboard scrubber.
     */
    fun simulateForHour(inputs: SimulationInputs, baseOutputs: SimulationOutputs, hour: Int): SimulationOutputs {
        val h = hour.coerceIn(0, 23)
        val windDiurnal = (inputs.windSpeedMs * (0.88f + 0.18f * sin((h - 9) * PI / 12.0).toFloat())).coerceIn(0f, 24f)
        val solarFactor = if (h in 6..18) {
            max(0f, cos(((h - 12.5) / 6.5) * (PI / 2.0)).toFloat()).pow(1.25f)
        } else {
            0f
        }
        val peakIrr = max(inputs.solarIrradianceWm2, 650f)
        val gridMultiplier = when (h) {
            in 0..5 -> 0.72f
            in 6..9 -> 0.95f
            in 10..15 -> 0.90f
            in 16..20 -> 1.32f
            else -> 0.92f
        }
        val cycleSoc = baseOutputs.hourlyCycle.getOrNull(h)?.storageSocPct ?: inputs.initialStoragePct
        val hourlyInputs = inputs.copy(
            windSpeedMs = windDiurnal,
            solarIrradianceWm2 = peakIrr * solarFactor,
            gridDemandMw = (inputs.gridDemandMw * gridMultiplier).coerceIn(50f, 450f),
            initialStoragePct = cycleSoc.coerceIn(10f, 95f),
        )
        return simulate(hourlyInputs)
    }

    /**
     * Evaluates real-time operational threshold alarms for the SCADA Alarms & Fault Lab.
     */
    fun evaluateScadaAlarms(inputs: SimulationInputs, outputs: SimulationOutputs): List<ScadaAlarm> {
        val alarms = mutableListOf<ScadaAlarm>()

        if (inputs.faultMode != ScadaFaultMode.NONE) {
            alarms += ScadaAlarm(
                id = "fault_${inputs.faultMode.name.lowercase()}",
                severity = AlarmSeverity.CRITICAL,
                subsystem = inputs.faultMode.shortLabel,
                title = inputs.faultMode.label,
                detail = inputs.faultMode.summary,
                mitigation = when (inputs.faultMode) {
                    ScadaFaultMode.OTEC_PIPE_FOULING -> "Schedule pigging/chlorination pulse on 800 m cold pipe; draw hydro reserve."
                    ScadaFaultMode.GRID_ISLANDED -> "Hold coastal hospital/water frequency at 60.0 Hz via Powerhouse turbines."
                    ScadaFaultMode.STORM_CUTOUT -> "Lock floating wind pitch; switch to Storm Survival dispatch until wind < 23 m/s."
                    ScadaFaultMode.SWRO_TRAIN_OFFLINE -> "Maintain 65% municipal RO flow and blend brackish reserve buffer."
                    ScadaFaultMode.NONE -> ""
                },
            )
        }

        if (outputs.gridDeficitMw > 1f) {
            alarms += ScadaAlarm(
                id = "grid_deficit",
                severity = AlarmSeverity.CRITICAL,
                subsystem = "Powerhouse Dispatch",
                title = "Unserved Baseload Deficit (-${outputs.gridDeficitMw.roundToInt()} MW)",
                detail = "Combined renewables plus hydro turbine discharge fell short of active coastal demand.",
                mitigation = "Switch Dispatch Priority to Storm Survival or increase Storage / Wind capacity.",
            )
        }

        val socPct = (outputs.currentStoredMwh / max(outputs.storageCapacityMwh, 1f)) * 100f
        if (socPct < 20f) {
            alarms += ScadaAlarm(
                id = "hydro_soc_low",
                severity = if (socPct < 12f) AlarmSeverity.CRITICAL else AlarmSeverity.WARNING,
                subsystem = "Upper Reservoir",
                title = "Gravity Hydro Reserve Low (${socPct.roundToInt()}% SoC)",
                detail = "Only ${String.format("%.1f", outputs.storageAutonomyHours)} hours of turbine autonomy remaining.",
                mitigation = "Curtail H₂ export or wait for midday solar surplus to pump upper reservoir.",
            )
        }

        if (outputs.brineSalinityDeltaPpt > 1.0f) {
            alarms += ScadaAlarm(
                id = "brine_salinity",
                severity = if (outputs.brineSalinityDeltaPpt > 2.2f) AlarmSeverity.CRITICAL else AlarmSeverity.WARNING,
                subsystem = "Nutrient Outflow",
                title = "Brine Plume ΔS Above +1.0 ppt (+${String.format("%.2f", outputs.brineSalinityDeltaPpt)} ppt)",
                detail = "RO concentrate exceeds ideal 1:12 OTEC return-water dilution ratio.",
                mitigation = "Increase OTEC cold-water flow or stage multi-port subsea diffuser dilution.",
            )
        }

        if (outputs.otecDeltaTC < 18.0f) {
            alarms += ScadaAlarm(
                id = "otec_deltat",
                severity = AlarmSeverity.WARNING,
                subsystem = "OTEC Loop",
                title = "Low Ocean Thermal Gradient (ΔT ${String.format("%.1f", outputs.otecDeltaTC)}°C)",
                detail = "Closed-loop Rankine efficiency drops sharply below 18°C ΔT.",
                mitigation = "Verify deep intake at 800–1,000 m or prioritize Wind + Solar + Gravity Hydro.",
            )
        }

        if (outputs.seasonalStress.annualGridDeficitHours > 40) {
            alarms += ScadaAlarm(
                id = "seasonal_deficit",
                severity = AlarmSeverity.WARNING,
                subsystem = "8,760-Hr Stress",
                title = "Annual Deficit Risk (${outputs.seasonalStress.annualGridDeficitHours} hrs/yr)",
                detail = "Multi-day coastal wind lulls drop worst-case SoC to ${outputs.seasonalStress.minStorageSocPct.roundToInt()}%.",
                mitigation = "Run Auto-Optimize Sizing in Simulator to achieve >=99.5% annual reliability.",
            )
        }

        if (alarms.isEmpty()) {
            alarms += ScadaAlarm(
                id = "all_nominal",
                severity = AlarmSeverity.NOMINAL,
                subsystem = "SCADA Master",
                title = "All 11 Megasystem Subsystems Nominal",
                detail = "Brine dilution (+${String.format("%.2f", outputs.brineSalinityDeltaPpt)} ppt), hydro reserve (${socPct.roundToInt()}%), and OTEC ΔT (${String.format("%.1f", outputs.otecDeltaTC)}°C) within EPA/NOAA guardrails.",
                mitigation = "Ready for continuous automated coastal dispatch.",
            )
        }
        return alarms
    }

    /**
     * Turbulent multi-port diffuser dilution profile downstream of Nutrient-Rich Outflow.
     */
    fun computePlumeProfile(inputs: SimulationInputs, outputs: SimulationOutputs): List<PlumeDispersionPoint> {
        val initialSalinity = outputs.brineSalinityDeltaPpt.coerceAtLeast(0.05f)
        val initialTempDelta = (outputs.blendedOutflowTempC - inputs.surfaceTempC)
        val distances = listOf(0, 25, 50, 100, 250, 500)
        return distances.map { d ->
            val dilution = 1f + 0.14f * d + 0.0012f * d * d
            PlumeDispersionPoint(
                distanceMeters = d,
                salinityDeltaPpt = initialSalinity / dilution,
                tempDeltaC = initialTempDelta / dilution,
                nitrateUmolL = (if (outputs.otecColdFlowM3s > 1f) 26f else 2f) / dilution,
            )
        }
    }

    /**
     * Fast local parameter sweep to achieve >=99% water reliability at minimum LCOE.
     */
    fun autoOptimizeSizing(inputs: SimulationInputs): OptimizationRecommendation {
        val beforeOutputs = simulate(inputs)
        var bestInputs = inputs
        var bestOutputs = beforeOutputs
        var bestScore = Float.MAX_VALUE

        val windCandidates = listOf(200f, 275f, 350f, 425f, 500f)
        val solarCandidates = listOf(125f, 200f, 275f)
        val otecCandidates = listOf(75f, 125f, 175f)
        val storageCandidates = listOf(1500f, 2500f, 3500f, 4500f)

        for (w in windCandidates) {
            for (s in solarCandidates) {
                for (o in otecCandidates) {
                    for (st in storageCandidates) {
                        val candidate = inputs.copy(
                            preset = SimulationPreset.CUSTOM,
                            windInstalledMw = w,
                            solarInstalledMw = s,
                            otecInstalledMw = o,
                            storageCapacityMwh = st,
                        )
                        val out = simulate(candidate)
                        val waterPenalty = max(0f, 99.5f - out.seasonalStress.waterReliabilityPct) * 28f
                        val gridPenalty = max(0f, 98.5f - out.seasonalStress.annualReliabilityPct) * 18f
                        val score = out.lcoeUsdPerMwh + waterPenalty + gridPenalty
                        if (score < bestScore) {
                            bestScore = score
                            bestInputs = candidate
                            bestOutputs = out
                        }
                    }
                }
            }
        }

        return OptimizationRecommendation(
            optimizedInputs = bestInputs,
            beforeLcoeUsdMwh = beforeOutputs.lcoeUsdPerMwh,
            afterLcoeUsdMwh = bestOutputs.lcoeUsdPerMwh,
            beforeWaterUptimePct = beforeOutputs.seasonalStress.waterReliabilityPct,
            afterWaterUptimePct = bestOutputs.seasonalStress.waterReliabilityPct,
            summary = "Sized ${bestInputs.windInstalledMw.roundToInt()} MW Wind + ${bestInputs.solarInstalledMw.roundToInt()} MW Solar + ${bestInputs.otecInstalledMw.roundToInt()} MW OTEC + ${String.format("%.1f", bestInputs.storageCapacityMwh / 1000f)} GWh Hydro.",
        )
    }

    /**
     * 25-year project finance & sensitivity tornado evaluation (IRR, NPV, payback, 45V H2 PTC, 30% ITC).
     */
    fun evaluateFinancials(
        inputs: SimulationInputs,
        outputs: SimulationOutputs,
        fin: FinanceInputs,
    ): FinancialAnalysisReport {
        fun calcMetrics(f: FinanceInputs, capexScale: Float = 1f): Triple<Float, Float, Float> {
            val grossCapexM = outputs.estimatedCapexBillions * 1000f * capexScale
            val netCapexM = if (f.apply30PctItc) grossCapexM * 0.70f else grossCapexM

            val annualGridExportAndServedGwh = outputs.annualEnergyGwh * 0.56f
            val elecRevM = (annualGridExportAndServedGwh * 1000f * f.electricityTariffUsdMwh) / 1_000_000f
            val annualWaterM3 = outputs.actualDesalM3Day * 365f * (outputs.seasonalStress.waterReliabilityPct / 100f)
            val waterRevM = (annualWaterM3 * f.waterTariffUsdM3) / 1_000_000f
            val annualH2Kg = outputs.actualHydrogenKgDay * 365f * 0.90f
            val h2RevM = (annualH2Kg * f.h2OfftakeUsdKg) / 1_000_000f
            val carbonRevM = (outputs.co2AvoidedTonnesYr * f.carbonCreditUsdTonne) / 1_000_000f
            val ptcAnnualM = if (f.apply45vH2Credit) (annualH2Kg * 3.0f) / 1_000_000f else 0f

            val revenueM = elecRevM + waterRevM + h2RevM + carbonRevM
            val opexM = grossCapexM * 0.026f

            val r = (f.waccPct / 100.0).coerceIn(0.01, 0.25)
            var npvM = -netCapexM.toDouble()
            for (yr in 1..25) {
                val yrCredit = if (yr <= 10) ptcAnnualM else 0f
                val cf = (revenueM - opexM + yrCredit).toDouble()
                npvM += cf / (1.0 + r).pow(yr)
            }

            // Solve IRR via bisection in [-0.05..0.40]
            var lo = -0.05
            var hi = 0.40
            for (iter in 0..32) {
                val mid = (lo + hi) / 2.0
                var valMid = -netCapexM.toDouble()
                for (yr in 1..25) {
                    val yrCredit = if (yr <= 10) ptcAnnualM else 0f
                    val cf = (revenueM - opexM + yrCredit).toDouble()
                    valMid += cf / (1.0 + mid).pow(yr)
                }
                if (valMid > 0) lo = mid else hi = mid
            }
            val irrPct = (((lo + hi) / 2.0) * 100.0).toFloat()
            val avgCfM = max(revenueM - opexM + ptcAnnualM * 0.4f, 1f)
            val payback = (netCapexM / avgCfM).coerceIn(1f, 35f)
            return Triple(irrPct, (npvM / 1000.0).toFloat(), payback)
        }

        val grossCapexB = outputs.estimatedCapexBillions
        val netCapexB = if (fin.apply30PctItc) grossCapexB * 0.70f else grossCapexB
        val annualGridGwh = outputs.annualEnergyGwh * 0.56f
        val elecRevM = (annualGridGwh * 1000f * fin.electricityTariffUsdMwh) / 1_000_000f
        val annualWaterM3 = outputs.actualDesalM3Day * 365f * (outputs.seasonalStress.waterReliabilityPct / 100f)
        val waterRevM = (annualWaterM3 * fin.waterTariffUsdM3) / 1_000_000f
        val annualH2Kg = outputs.actualHydrogenKgDay * 365f * 0.90f
        val h2RevM = (annualH2Kg * fin.h2OfftakeUsdKg) / 1_000_000f
        val carbonRevM = (outputs.co2AvoidedTonnesYr * fin.carbonCreditUsdTonne) / 1_000_000f
        val ptcM = if (fin.apply45vH2Credit) (annualH2Kg * 3.0f) / 1_000_000f else 0f
        val totalRevM = elecRevM + waterRevM + h2RevM + carbonRevM
        val totalOpexM = grossCapexB * 1000f * 0.026f

        val (baseIrr, baseNpvB, payback) = calcMetrics(fin)

        val sensitivity = listOf(
            SensitivityBar(
                factorLabel = "CapEx (±20%)",
                lowIrrPct = calcMetrics(fin, 1.20f).first,
                highIrrPct = calcMetrics(fin, 0.80f).first,
                baseIrrPct = baseIrr,
            ),
            SensitivityBar(
                factorLabel = "PPA Tariff (±$25/MWh)",
                lowIrrPct = calcMetrics(fin.copy(electricityTariffUsdMwh = max(20f, fin.electricityTariffUsdMwh - 25f))).first,
                highIrrPct = calcMetrics(fin.copy(electricityTariffUsdMwh = fin.electricityTariffUsdMwh + 25f)).first,
                baseIrrPct = baseIrr,
            ),
            SensitivityBar(
                factorLabel = "Water Offtake (±$0.50/m³)",
                lowIrrPct = calcMetrics(fin.copy(waterTariffUsdM3 = max(0.4f, fin.waterTariffUsdM3 - 0.50f))).first,
                highIrrPct = calcMetrics(fin.copy(waterTariffUsdM3 = fin.waterTariffUsdM3 + 0.50f)).first,
                baseIrrPct = baseIrr,
            ),
            SensitivityBar(
                factorLabel = "Green H₂ (±$1.50/kg)",
                lowIrrPct = calcMetrics(fin.copy(h2OfftakeUsdKg = max(1.5f, fin.h2OfftakeUsdKg - 1.5f))).first,
                highIrrPct = calcMetrics(fin.copy(h2OfftakeUsdKg = fin.h2OfftakeUsdKg + 1.5f)).first,
                baseIrrPct = baseIrr,
            ),
            SensitivityBar(
                factorLabel = "45V H₂ Tax Credit",
                lowIrrPct = calcMetrics(fin.copy(apply45vH2Credit = false)).first,
                highIrrPct = calcMetrics(fin.copy(apply45vH2Credit = true)).first,
                baseIrrPct = baseIrr,
            ),
        ).sortedByDescending { abs(it.highIrrPct - it.lowIrrPct) }

        return FinancialAnalysisReport(
            grossCapexBillions = grossCapexB,
            netCapexAfterItcBillions = netCapexB,
            annualRevenueMillions = totalRevM,
            annualOpexMillions = totalOpexM,
            annualCreditsMillions = ptcM,
            annualEbitdaMillions = totalRevM - totalOpexM + ptcM,
            projectIrrPct = baseIrr,
            npvBillions = baseNpvB,
            paybackYears = payback,
            sensitivityBars = sensitivity,
        )
    }
}

