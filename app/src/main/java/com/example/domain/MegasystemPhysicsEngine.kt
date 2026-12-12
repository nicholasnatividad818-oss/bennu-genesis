package com.example.domain

import com.example.model.FeasibilityDimension
import com.example.model.FeasibilityInputs
import com.example.model.FeasibilityReport
import com.example.model.HourlySimPoint
import com.example.model.SimulationInputs
import com.example.model.SimulationOutputs
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

object MegasystemPhysicsEngine {

    // Physical & Engineering Constants
    private const val SWRO_MW_PER_MGD = 0.55204f // 3.5 kWh/m³ * 3,785.41 m³/day / 24h
    private const val MGD_TO_M3_DAY = 3785.41f
    private const val ELECTROLYSIS_MW_PER_KG_DAY = 0.00225f // 54 kWh/kg / 24h
    private const val O2_PER_H2_MASS_RATIO = 7.937f // Stoichiometric 2H2O -> 2H2 + O2
    private const val WATER_LITERS_PER_KG_H2 = 9.0f
    private const val CLOUD_PILOT_MW = 2.0f
    private const val PUMP_EFFICIENCY = 0.88f
    private const val TURBINE_EFFICIENCY = 0.89f
    private const val SEAWATER_DENSITY = 1025f
    private const val GRAVITY = 9.81f

    fun simulate(inputs: SimulationInputs): SimulationOutputs {
        val windMw = computeWindMw(inputs.windSpeedMs, inputs.windInstalledMw)
        val solarMw = computeSolarMw(inputs.solarIrradianceWm2, inputs.solarInstalledMw)
        val waveMw = computeWaveMw(inputs.waveHeightM, inputs.waveInstalledMw)

        val deltaT = (inputs.surfaceTempC - inputs.deepTempC).coerceAtLeast(0f)
        val warmKelvin = inputs.surfaceTempC + 273.15f
        val carnotPct = ((deltaT / warmKelvin) * 100f).coerceIn(0f, 15f)
        val (otecGrossMw, otecParasiticMw, otecNetMw) = computeOtecMw(deltaT, inputs.otecInstalledMw)

        val totalRenewableMw = windMw + solarMw + waveMw + otecNetMw

        // Priority 1: Grid Demand (MW)
        val gridDemand = inputs.gridDemandMw
        // Priority 2: Desalination (SWRO)
        val targetDesalMw = inputs.targetDesalMgd * SWRO_MW_PER_MGD
        // Priority 3: Green Hydrogen Electrolysis
        val targetH2Mw = inputs.targetHydrogenKgDay * ELECTROLYSIS_MW_PER_KG_DAY
        // Priority 4: Cloud Tower Research Pilot
        val cloudMw = if (inputs.cloudResearchEnabled) CLOUD_PILOT_MW else 0f

        val totalDemandMw = gridDemand + targetDesalMw + targetH2Mw + cloudMw

        val maxHydroPowerMw = max(150f, inputs.storageCapacityMwh / 6f)
        val currentStoredMwh = inputs.storageCapacityMwh * (inputs.initialStoragePct / 100f)

        val netBeforeStorage = totalRenewableMw - totalDemandMw

        var hydroChargeMw = 0f
        var hydroDischargeMw = 0f
        var gridExportMw = 0f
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
            gridExportMw = (netBeforeStorage - hydroChargeMw).coerceAtLeast(0f)
        } else {
            val deficitMw = -netBeforeStorage
            val availableDischargeMw = min(maxHydroPowerMw, currentStoredMwh * TURBINE_EFFICIENCY)
            hydroDischargeMw = min(deficitMw, availableDischargeMw)
            val remainingDeficit = (deficitMw - hydroDischargeMw).coerceAtLeast(0f)

            if (remainingDeficit > 0f) {
                // Shed flexible loads first: Cloud Pilot -> Green H2 -> Desalination -> Grid Deficit
                var toShed = remainingDeficit
                val shedCloud = min(actualCloudMw, toShed)
                actualCloudMw -= shedCloud
                toShed -= shedCloud

                val shedH2 = min(actualH2Mw, toShed)
                actualH2Mw -= shedH2
                toShed -= shedH2

                val shedDesal = min(actualDesalMw, toShed)
                actualDesalMw -= shedDesal
                toShed -= shedDesal

                gridServedMw = (gridDemand - toShed).coerceAtLeast(0f)
                gridDeficitMw = toShed
            }
        }

        val actualDesalMgd = actualDesalMw / SWRO_MW_PER_MGD
        val actualDesalM3Day = actualDesalMgd * MGD_TO_M3_DAY
        // Typical household ~ 300 gal/day (~1.13 m³/day)
        val householdsServed = ((actualDesalMgd * 1_000_000f) / 300f).roundToInt()

        val actualH2KgDay = actualH2Mw / ELECTROLYSIS_MW_PER_KG_DAY
        val oxygenKgDay = actualH2KgDay * O2_PER_H2_MASS_RATIO
        val electrolyzerWaterMgd = (actualH2KgDay * WATER_LITERS_PER_KG_H2) / 3_785_410f

        // Reservoir active volume in million m³: V = (E_MWh * 3.6e9) / (eta * rho * g * H)
        val head = inputs.reservoirHeadM.coerceAtLeast(50f)
        val volumeM3 = (inputs.storageCapacityMwh * 3.6e9) /
            (TURBINE_EFFICIENCY * SEAWATER_DENSITY * GRAVITY * head)
        val volumeMillionM3 = (volumeM3 / 1_000_000.0).toFloat()

        val autonomyHours = if (hydroDischargeMw > 1f) {
            (currentStoredMwh * TURBINE_EFFICIENCY) / hydroDischargeMw
        } else if (gridDemand > 1f) {
            (currentStoredMwh * TURBINE_EFFICIENCY) / gridDemand
        } else {
            0f
        }

        // OTEC Cold Deep-Water Flow & Brine Dilution
        val coldFlowM3s = if (otecNetMw > 0f) inputs.otecInstalledMw * 3.2f else 0f
        val brineFlowM3s = (actualDesalMgd * MGD_TO_M3_DAY) / 86400f
        // Brine ~70 ppt (+35 ppt above 35 ppt ambient). Blended with OTEC cold + warm return (~2x cold flow)
        val totalOtecReturnFlowM3s = coldFlowM3s * 2.2f
        val salinityDeltaPpt = if (totalOtecReturnFlowM3s + brineFlowM3s > 0.1f) {
            (brineFlowM3s * 35f) / (totalOtecReturnFlowM3s + brineFlowM3s)
        } else {
            35f // unmixed brine if OTEC is offline
        }
        val blendedOutflowTempC = if (totalOtecReturnFlowM3s > 0.1f) {
            // Cold stream exits condenser ~3°C warmer; warm stream exits evaporator ~3°C cooler
            val coldReturn = inputs.deepTempC + 3.2f
            val warmReturn = inputs.surfaceTempC - 3.0f
            (coldFlowM3s * coldReturn + coldFlowM3s * 1.2f * warmReturn) / totalOtecReturnFlowM3s
        } else {
            inputs.surfaceTempC
        }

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
            gridServedMw = gridServedMw,
            gridExportMw = gridExportMw,
            gridDeficitMw = gridDeficitMw,
            desalPowerMw = actualDesalMw,
            actualDesalMgd = actualDesalMgd,
            actualDesalM3Day = actualDesalM3Day,
            householdsWaterServed = householdsServed,
            hydrogenPowerMw = actualH2Mw,
            actualHydrogenKgDay = actualH2KgDay,
            oxygenByproductKgDay = oxygenKgDay,
            electrolyzerWaterMgd = electrolyzerWaterMgd,
            cloudResearchMw = actualCloudMw,
            totalDemandMw = totalDemandMw,
            hydroChargeMw = hydroChargeMw,
            hydroDischargeMw = hydroDischargeMw,
            storageCapacityMwh = inputs.storageCapacityMwh,
            currentStoredMwh = currentStoredMwh,
            storageAutonomyHours = autonomyHours,
            reservoirVolumeMillionM3 = volumeMillionM3,
            otecColdFlowM3s = coldFlowM3s,
            brineSalinityDeltaPpt = salinityDeltaPpt,
            blendedOutflowTempC = blendedOutflowTempC,
            hourlyCycle = simulate24HourCycle(inputs, otecNetMw),
        )
    }

    fun computeWindMw(windSpeedMs: Float, installedMw: Float): Float {
        if (windSpeedMs < 3.0f || windSpeedMs >= 25.0f) return 0f
        val cf = if (windSpeedMs >= 11.5f) {
            0.91f
        } else {
            val u = ((windSpeedMs - 3.0f) / 8.5f).coerceIn(0f, 1f)
            // Smooth S-curve typical of 15 MW offshore turbines with 9% wake/avail loss
            (u.pow(2.4f) * (1.45f - 0.54f * u)).coerceIn(0f, 0.91f)
        }
        return installedMw * cf
    }

    fun computeSolarMw(irradianceWm2: Float, installedMw: Float): Float {
        // Marine evaporative cooling provides 0.86 performance ratio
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
            // Coastal afternoon sea-breeze boost around 14:00-18:00
            val windDiurnal = (inputs.windSpeedMs * (0.88f + 0.18f * sin((hour - 9) * PI / 12.0).toFloat())).coerceIn(0f, 24f)
            val windMw = computeWindMw(windDiurnal, inputs.windInstalledMw)

            // Realistic bell-shaped solar irradiance peaking around 12:30
            val solarFactor = if (hour in 6..18) {
                max(0f, cos(((hour - 12.5) / 6.5) * (PI / 2.0)).toFloat()).pow(1.25f)
            } else {
                0f
            }
            val peakIrr = max(inputs.solarIrradianceWm2, 650f)
            val solarMw = computeSolarMw(peakIrr * solarFactor, inputs.solarInstalledMw)

            val waveMw = computeWaveMw(inputs.waveHeightM, inputs.waveInstalledMw)
            val totalGen = windMw + solarMw + waveMw + otecNetMw

            // Coastal grid demand curve: morning bump + evening peak (18:00-21:00)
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

    fun evaluateSite(inputs: FeasibilityInputs): FeasibilityReport {
        // 1. OTEC Thermal & Bathymetry Score
        val deltaScore = (((inputs.annualMeanDeltaTC - 14f) / 8f) * 65f).coerceIn(0f, 65f)
        val pipeScore = ((1f - (inputs.distanceTo800mDepthKm - 2f) / 28f) * 35f).coerceIn(0f, 35f)
        val otecScore = (deltaScore + pipeScore).roundToInt().coerceIn(0, 100)
        val otecStatus = when {
            otecScore >= 75 -> "High Viability"
            otecScore >= 45 -> "Marginal / Hybrid Only"
            else -> "Unsuitable (ΔT/Pipe)"
        }

        // 2. Gravity Storage Head Score
        val headScore = (((inputs.cliffElevationM - 60f) / 340f) * 100f).roundToInt().coerceIn(10, 100)
        val headStatus = when {
            headScore >= 70 -> "Ideal High-Head"
            headScore >= 40 -> "Moderate Head"
            else -> "Low Head (Large Reservoir)"
        }

        // 3. Offshore Wind + Wave Score
        val windScore = (((inputs.meanOffshoreWindMs - 4.5f) / 6.0f) * 70f).coerceIn(5f, 70f)
        val waveScore = ((inputs.waveFluxKwPerM / 40f) * 30f).coerceIn(5f, 30f)
        val marineScore = (windScore + waveScore).roundToInt().coerceIn(0, 100)
        val marineStatus = if (marineScore >= 65) "Strong Resource" else "Moderate Resource"

        // 4. Water Demand & Brine Safety Synergy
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
}
