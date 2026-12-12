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
}
