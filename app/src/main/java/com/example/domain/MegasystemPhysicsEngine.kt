package com.example.domain

import com.example.model.FeasibilityDimension
import com.example.model.FeasibilityInputs
import com.example.model.FeasibilityReport
import com.example.model.HourlySimPoint
import com.example.model.MonthlySimPoint
import com.example.model.SeasonalStressReport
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
        val householdsServed = ((actualDesalMgd * 1_000_000f) / 300f).roundToInt()

        val actualH2KgDay = actualH2Mw / ELECTROLYSIS_MW_PER_KG_DAY
        val oxygenKgDay = actualH2KgDay * O2_PER_H2_MASS_RATIO
        val electrolyzerWaterMgd = (actualH2KgDay * WATER_LITERS_PER_KG_H2) / 3_785_410f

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

        val coldFlowM3s = if (otecNetMw > 0f) inputs.otecInstalledMw * 3.2f else 0f
        val brineFlowM3s = (actualDesalMgd * MGD_TO_M3_DAY) / 86400f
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
        val annualDesalEnergyUsd = annualDesalM3 * 3.5f * (lcoeUsdPerMwh / 1000f)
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
        appendLine("BENNU OCEAN GENESIS — PHASE-1 ENGINEERING BRIEF")
        appendLine("Scenario: ${inputs.preset.label}")
        appendLine("----------------------------------------")
        appendLine("GENERATION (${outputs.totalRenewableMw.roundToInt()} MW Total)")
        appendLine("• Offshore Wind: ${outputs.windMw.roundToInt()} / ${inputs.windInstalledMw.roundToInt()} MW @ ${String.format("%.1f", inputs.windSpeedMs)} m/s")
        appendLine("• Floating Solar: ${outputs.solarMw.roundToInt()} / ${inputs.solarInstalledMw.roundToInt()} MW @ ${inputs.solarIrradianceWm2.roundToInt()} W/m²")
        appendLine("• Wave Energy: ${String.format("%.1f", outputs.waveMw)} / ${inputs.waveInstalledMw.roundToInt()} MW @ ${String.format("%.1f", inputs.waveHeightM)} m Hs")
        appendLine("• OTEC Baseload: ${outputs.otecNetMw.roundToInt()} MW net (ΔT ${String.format("%.1f", outputs.otecDeltaTC)}°C, ${outputs.otecColdFlowM3s.roundToInt()} m³/s deep water)")
        appendLine()
        appendLine("COUPLED OUTPUTS & STORAGE")
        appendLine("• Grid Served: ${outputs.gridServedMw.roundToInt()} MW (Export: ${outputs.gridExportMw.roundToInt()} MW)")
        appendLine("• SWRO Fresh Water: ${String.format("%.1f", outputs.actualDesalMgd)} MGD (~${String.format("%,d", outputs.householdsWaterServed)} households)")
        appendLine("• Green Hydrogen: ${String.format("%,d", outputs.actualHydrogenKgDay.roundToInt())} kg/day H₂ + ${String.format("%,d", outputs.oxygenByproductKgDay.roundToInt())} kg/day O₂")
        appendLine("• Gravity Storage: ${String.format("%.2f", outputs.currentStoredMwh / 1000f)} / ${String.format("%.2f", outputs.storageCapacityMwh / 1000f)} GWh (${String.format("%.2f", outputs.reservoirVolumeMillionM3)}M m³ @ ${inputs.reservoirHeadM.roundToInt()} m head)")
        appendLine("• Outflow Dilution: +${String.format("%.2f", outputs.brineSalinityDeltaPpt)} ppt ΔS (${String.format("%.1f", outputs.blendedOutflowTempC)}°C blended plume)")
        appendLine()
        appendLine("REALISTIC ECONOMICS & IMPACT")
        appendLine("• Est. Phase-1 CapEx: $${String.format("%.2f", outputs.estimatedCapexBillions)}B")
        appendLine("• Annual Clean Energy: ${String.format("%,d", outputs.annualEnergyGwh.roundToInt())} GWh/yr")
        appendLine("• LCOE / LCOW / LCOH: $${outputs.lcoeUsdPerMwh.roundToInt()}/MWh | $${String.format("%.2f", outputs.lcowUsdPerM3)}/m³ | $${String.format("%.2f", outputs.lcohUsdPerKg)}/kg H₂")
        appendLine("• CO₂ Avoided: ${String.format("%,d", outputs.co2AvoidedTonnesYr.roundToInt())} tonnes/yr")
        appendLine("• 12-Month Stress Test: ${String.format("%.1f", outputs.seasonalStress.annualReliabilityPct)}% grid reliability (${outputs.seasonalStress.annualGridDeficitHours} deficit hrs/yr), ${String.format("%.1f", outputs.seasonalStress.waterReliabilityPct)}% water uptime, min hydro SoC ${outputs.seasonalStress.minStorageSocPct.roundToInt()}%")
        appendLine()
        appendLine("SITE FEASIBILITY (${feasibilityInputs.sitePreset.label})")
        appendLine("• Score: ${report.overallScore}/100 — ${report.overallVerdict}")
    }
}
