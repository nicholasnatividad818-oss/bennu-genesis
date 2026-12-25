package com.example

import com.example.domain.MegasystemData
import com.example.domain.MegasystemPhysicsEngine
import com.example.export.TelemetryExporter
import com.example.model.AlarmSeverity
import com.example.model.CoastalSitePreset
import com.example.model.DispatchPriority
import com.example.model.FinanceInputs
import com.example.model.ScadaFaultMode
import com.example.model.SimulationInputs
import com.example.model.SimulationPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MegasystemPhysicsEngineTest {

    @Test
    fun `swro desalination matches realistic 3_5 kWh per m3 energy demand`() {
        val inputs = SimulationInputs(
            windSpeedMs = 15f,
            solarIrradianceWm2 = 900f,
            waveHeightM = 3.0f,
            gridDemandMw = 100f,
            targetDesalMgd = 100f,
            targetHydrogenKgDay = 10000f,
            cloudResearchEnabled = false,
        )
        val out = MegasystemPhysicsEngine.simulate(inputs)
        // 100 MGD * 0.552 MW/MGD = ~55.2 MW
        assertEquals(100f, out.actualDesalMgd, 0.2f)
        assertEquals(55.2f, out.desalPowerMw, 0.5f)
    }

    @Test
    fun `green hydrogen electrolysis produces ~7_94x oxygen byproduct`() {
        val inputs = SimulationInputs(
            windSpeedMs = 14f,
            solarIrradianceWm2 = 900f,
            targetHydrogenKgDay = 25000f,
        )
        val out = MegasystemPhysicsEngine.simulate(inputs)
        assertEquals(25000f, out.actualHydrogenKgDay, 50f)
        // 25,000 * 7.937 ≈ 198,425 kg O2/day
        assertTrue(out.oxygenByproductKgDay in 195_000f..202_000f)
        // 25,000 kg/d * 54 kWh/kg / 24h = 56.25 MW
        assertEquals(56.25f, out.hydrogenPowerMw, 0.5f)
    }

    @Test
    fun `otec drops sharply when thermal deltaT falls below 15C`() {
        val warmOut = MegasystemPhysicsEngine.computeOtecMw(deltaTC = 21.5f, installedNetMw = 100f)
        val coldOut = MegasystemPhysicsEngine.computeOtecMw(deltaTC = 13.0f, installedNetMw = 100f)
        assertEquals(100f, warmOut.third, 1f)
        assertTrue(coldOut.third < 25f)
    }

    @Test
    fun `otec discharge dilutes RO brine salinity anomaly below 1 ppt`() {
        val out = MegasystemPhysicsEngine.simulate(
            MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL),
        )
        assertTrue(out.brineSalinityDeltaPpt < 1.0f)
        assertEquals(24, out.hourlyCycle.size)
    }

    @Test
    fun `steep tropical coast scores higher for OTEC than wide temperate shelf`() {
        val kona = MegasystemPhysicsEngine.evaluateSite(
            MegasystemData.presetSite(CoastalSitePreset.HAWAII_KONA),
        )
        val socal = MegasystemPhysicsEngine.evaluateSite(
            MegasystemData.presetSite(CoastalSitePreset.SOCAL_BIGHT),
        )
        assertTrue(kona.overallScore > socal.overallScore)
    }

    @Test
    fun `realistic economics and carbon avoidance stay within physical phase 1 ranges`() {
        val inputs = MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL)
        val out = MegasystemPhysicsEngine.simulate(inputs)

        // Integrated Phase-1 system ~ $2.5B - $6.5B
        assertTrue(out.estimatedCapexBillions in 2.0f..7.0f)
        // LCOE ~ $45 - $160 / MWh
        assertTrue(out.lcoeUsdPerMwh in 35f..180f)
        // SWRO LCOW ~ $0.60 - $2.20 / m3
        assertTrue(out.lcowUsdPerM3 in 0.50f..2.50f)
        // Green H2 LCOH ~ $2.50 - $7.50 / kg
        assertTrue(out.lcohUsdPerKg in 2.0f..8.5f)
        // Significant annual CO2 avoidance (> 500,000 t/yr)
        assertTrue(out.co2AvoidedTonnesYr > 500_000f)

        val report = MegasystemPhysicsEngine.evaluateSite(
            MegasystemData.presetSite(CoastalSitePreset.HAWAII_KONA),
        )
        val brief = MegasystemPhysicsEngine.buildEngineeringBrief(
            inputs = inputs,
            outputs = out,
            feasibilityInputs = MegasystemData.presetSite(CoastalSitePreset.HAWAII_KONA),
            report = report,
        )
        assertTrue(brief.contains("BENNU OCEAN GENESIS"))
        assertTrue(brief.contains("Est. CapEx Range:"))
        assertTrue(brief.contains("ZERO-SUM ENERGY LEDGER"))
        assertTrue(brief.contains("8,760-hr Reliability:"))
    }

    @Test
    fun `twelve month seasonal stress test computes 12 monthly points and reliability metrics`() {
        val inputs = MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL)
        val seasonal = MegasystemPhysicsEngine.simulateSeasonalStress(inputs)

        assertEquals(12, seasonal.monthlyPoints.size)
        assertTrue(seasonal.annualReliabilityPct in 50f..100f)
        assertTrue(seasonal.waterReliabilityPct in 50f..100f)
        assertTrue(seasonal.minStorageSocPct in 0f..100f)
        assertTrue(seasonal.monthlyPoints.sumOf { it.totalGenGwh.toDouble() } > 1000.0)
    }

    @Test
    fun `scada faults and water-first priority alter load shedding and raise alarms`() {
        val base = MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL)
        val stormWaterFirst = base.copy(
            faultMode = ScadaFaultMode.STORM_CUTOUT,
            dispatchPriority = DispatchPriority.WATER_FIRST,
        )
        val stormOut = MegasystemPhysicsEngine.simulate(stormWaterFirst)
        // Wind turbines pitch/feather in >25 m/s storm
        assertEquals(0f, stormOut.windMw, 0.1f)
        // Water-first sheds H2 before RO water when constrained
        assertTrue(stormOut.actualDesalMgd > 0f)
        val alarms = MegasystemPhysicsEngine.evaluateScadaAlarms(stormWaterFirst, stormOut)
        assertTrue(alarms.any { it.severity == AlarmSeverity.CRITICAL && it.id == "fault_storm_cutout" })

        val swroOut = MegasystemPhysicsEngine.simulate(base.copy(faultMode = ScadaFaultMode.SWRO_TRAIN_OFFLINE))
        assertTrue(swroOut.actualDesalMgd < base.targetDesalMgd * 0.7f)

        val islandOut = MegasystemPhysicsEngine.simulate(base.copy(faultMode = ScadaFaultMode.GRID_ISLANDED))
        assertEquals(0f, islandOut.gridExportMw, 0.1f)
    }

    @Test
    fun `auto optimize sizing finds high reliability low lcoe capacity configuration`() {
        val undersized = MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL).copy(
            windInstalledMw = 150f,
            solarInstalledMw = 100f,
            storageCapacityMwh = 600f,
        )
        val rec = MegasystemPhysicsEngine.autoOptimizeSizing(undersized)
        assertTrue(rec.afterWaterUptimePct >= 95f)
        assertTrue(rec.afterLcoeUsdMwh > 20f)
        assertTrue(rec.summary.isNotBlank())
    }

    @Test
    fun `plume dispersion profile decays monotonically toward ambient salinity`() {
        val inputs = MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL)
        val outputs = MegasystemPhysicsEngine.simulate(inputs)
        val plume = MegasystemPhysicsEngine.computePlumeProfile(inputs, outputs)
        assertEquals(6, plume.size)
        assertTrue(plume.first().salinityDeltaPpt > plume.last().salinityDeltaPpt)
        assertTrue(plume.last().salinityDeltaPpt <= 0.4f)
    }

    @Test
    fun `financial model reflects 45v ptc uplift and produces sorted tornado sensitivity bars`() {
        val inputs = MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL)
        val outputs = MegasystemPhysicsEngine.simulate(inputs)

        val withoutPtc = MegasystemPhysicsEngine.evaluateFinancials(
            inputs,
            outputs,
            FinanceInputs(apply45vH2Credit = false),
        )
        val withPtc = MegasystemPhysicsEngine.evaluateFinancials(
            inputs,
            outputs,
            FinanceInputs(apply45vH2Credit = true),
        )
        assertTrue(withPtc.projectIrrPct > withoutPtc.projectIrrPct)
        assertTrue(withPtc.npvBillions > withoutPtc.npvBillions)
        assertTrue(withPtc.sensitivityBars.size >= 4)
        val swings = withPtc.sensitivityBars.map { kotlin.math.abs(it.highIrrPct - it.lowIrrPct) }
        assertTrue(swings.first() >= swings.last())
    }

    @Test
    fun `telemetry exporter builds valid csv and json time series`() {
        val inputs = MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL)
        val outputs = MegasystemPhysicsEngine.simulate(inputs)
        val csv = TelemetryExporter.buildCsvContent("Kailua-Kona, Hawaii", inputs, outputs)
        val json = TelemetryExporter.buildJsonContent("Kailua-Kona, Hawaii", inputs, outputs)

        assertTrue(csv.contains("HOURLY,00:00"))
        assertTrue(csv.contains("MONTHLY,Jan"))
        assertTrue(json.contains("\"hourly24hCycle\""))
        assertTrue(json.contains("\"monthly8760hStress\""))
    }

    @Test
    fun `energy ledger strictly closes to zero across all presets dispatch priorities and fault modes`() {
        for (preset in SimulationPreset.entries.filter { it != SimulationPreset.CUSTOM }) {
            val base = MegasystemData.presetInputs(preset)
            for (priority in DispatchPriority.entries) {
                for (fault in ScadaFaultMode.entries) {
                    val out = MegasystemPhysicsEngine.simulate(
                        base.copy(dispatchPriority = priority, faultMode = fault),
                    )
                    assertEquals(
                        "Ledger residual must be zero for $preset / $priority / $fault",
                        0f,
                        out.ledgerResidualMw,
                        0.05f,
                    )
                    assertTrue(out.gridExportMw >= 0f)
                    assertTrue(out.energyLedger.any { it.isSource })
                    assertTrue(out.energyLedger.any { !it.isSource })
                }
            }
        }
    }

    @Test
    fun `water mass balance reconciles intake product brine arpa-e target and homes formula`() {
        val inputs = MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL).copy(
            targetDesalMgd = 100f,
            targetHydrogenKgDay = 25000f,
        )
        val out = MegasystemPhysicsEngine.simulate(inputs)
        assertEquals(out.seawaterIntakeMgd, out.actualDesalMgd + out.brineOutflowMgd, 0.1f)
        assertEquals(0.50f, out.swroRecoveryRatio, 0.01f)
        assertEquals(3.50f, out.desalSpecificEnergyKwhM3, 0.01f)
        assertEquals(2.40f, out.desalArpaETargetKwhM3, 0.01f)
        assertTrue(out.desalArpaETargetMw < out.desalPowerMw)
        assertTrue(out.householdsWaterServed in 330_000..336_000)
        assertTrue(out.electrolyzerWaterMgd in 0.05f..0.07f)
        assertTrue(out.electrolyzerProcessWaterMgd > out.electrolyzerWaterMgd)
    }

    @Test
    fun `switching coastal site preset physically changes OTEC deltaT and capacity`() {
        val base = MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL)
        val konaSite = MegasystemData.presetSite(CoastalSitePreset.HAWAII_KONA)
        val laJollaSite = MegasystemData.presetSite(CoastalSitePreset.SOCAL_BIGHT)

        val konaSim = MegasystemData.physicalSimulationOverridesForSite(konaSite, base)
        val laJollaSim = MegasystemData.physicalSimulationOverridesForSite(laJollaSite, base)

        val konaOut = MegasystemPhysicsEngine.simulate(konaSim)
        val laJollaOut = MegasystemPhysicsEngine.simulate(laJollaSim)

        assertEquals(21.5f, konaOut.otecDeltaTC, 0.2f)
        assertTrue(konaOut.otecNetMw > 80f)
        assertEquals(0f, laJollaOut.otecNetMw, 0.01f)
        assertTrue(konaOut.totalInstalledMw > laJollaOut.totalInstalledMw)
    }

    @Test
    fun `all 11 subsystems carry maturity tags and cloud tower excludes headline yield`() {
        assertEquals(11, MegasystemData.subsystems.size)
        val cloud = MegasystemData.subsystems.first { it.id == "cloud_tower" }
        assertEquals(com.example.model.TechnologyMaturity.RESEARCH_PILOT, cloud.maturity)

        val base = MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL)
        val withCloud = MegasystemPhysicsEngine.simulate(base.copy(cloudResearchEnabled = true))
        val withoutCloud = MegasystemPhysicsEngine.simulate(base.copy(cloudResearchEnabled = false))
        assertEquals(withCloud.totalRenewableMw, withoutCloud.totalRenewableMw, 0.01f)
        assertEquals(withCloud.actualDesalMgd, withoutCloud.actualDesalMgd, 0.01f)
        assertTrue(withCloud.cloudResearchMw > 0f)
        assertEquals(0f, withoutCloud.cloudResearchMw, 0.01f)
    }

    @Test
    fun `night winter and storm presets update storage discharge and duration metrics`() {
        val nightOut = MegasystemPhysicsEngine.simulate(
            MegasystemData.presetInputs(SimulationPreset.EVENING_PEAK),
        )
        val winterOut = MegasystemPhysicsEngine.simulate(
            MegasystemData.presetInputs(SimulationPreset.WINTER_SWELL),
        )
        val stormOut = MegasystemPhysicsEngine.simulate(
            MegasystemData.presetInputs(SimulationPreset.STORM_SURVIVAL),
        )

        assertEquals(0f, nightOut.solarMw, 0.01f)
        assertEquals(0f, stormOut.windMw, 0.01f)
        assertTrue(winterOut.waveMw > nightOut.waveMw)
        assertTrue(nightOut.storageRoundTripEffPct in 75f..82f)
        assertTrue(nightOut.hoursAtRatedDischarge > 2f)
        assertTrue(nightOut.calmNightDesalCarryHours > 5f)
    }

    @Test
    fun `play billing catalog defines valid creator compliant subscription and inapp skus`() {
        val items = com.example.billing.PlayBillingManager.catalogItems
        assertEquals(3, items.size)
        assertTrue(items.any { it.productId == com.example.billing.BennuBillingProducts.PRO_MONTHLY && it.isSubscription })
        assertTrue(items.any { it.productId == com.example.billing.BennuBillingProducts.PRO_ANNUAL && it.isSubscription })
        assertTrue(items.any { it.productId == com.example.billing.BennuBillingProducts.ENTERPRISE_LIFETIME && !it.isSubscription })

        val billingState = com.example.billing.BillingUiState()
        items.forEach { plan ->
            // No price is shown until Google Play returns the real one.
            assertEquals(null, billingState.displayPriceFor(plan))
        }
    }

    @Test
    fun `viewmodel pro licensing state and b2b consulting brief work end to end`() {
        val vm = com.example.ui.MegasystemViewModel()
        assertEquals(false, vm.uiState.value.isProUnlocked)

        vm.applyBillingEntitlement(true, com.example.billing.BennuBillingProducts.PRO_ANNUAL)
        vm.setProOrganizationName("Pacific Coastal Infrastructure LLC")

        assertTrue(vm.uiState.value.isProUnlocked)
        assertEquals(com.example.billing.BennuBillingProducts.PRO_ANNUAL, vm.uiState.value.activePlanId)
        assertEquals("Pacific Coastal Infrastructure LLC", vm.uiState.value.proOrganizationName)

        val consulting = vm.buildConsultingInquiryBrief()
        assertTrue(consulting.contains("Pacific Coastal Infrastructure LLC"))
        assertTrue(consulting.contains("B2B FEASIBILITY & EPC CONSULTING INQUIRY"))
        assertTrue(consulting.contains("Est. CapEx:"))
    }
}
