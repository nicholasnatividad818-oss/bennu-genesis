package com.example

import com.example.domain.MegasystemData
import com.example.domain.MegasystemPhysicsEngine
import com.example.model.CoastalSitePreset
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
        assertTrue(brief.contains("Est. Phase-1 CapEx"))
        assertTrue(brief.contains("12-Month Stress Test"))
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
}
