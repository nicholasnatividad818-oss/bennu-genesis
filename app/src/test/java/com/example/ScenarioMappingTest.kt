package com.example

import com.example.data.UserRepository
import com.example.model.SimulationInputs
import com.example.model.SimulationPreset
import org.junit.Assert.assertEquals
import org.junit.Test

class ScenarioMappingTest {

    @Test
    fun `simulation inputs survive a Firestore map round trip`() {
        val original = SimulationInputs(
            preset = SimulationPreset.EVENING_PEAK,
            windSpeedMs = 3.5f,
            solarIrradianceWm2 = 0f,
            gridDemandMw = 420f,
            cloudResearchEnabled = false,
        )
        val restored = UserRepository.inputsFromMap(UserRepository.inputsToMap(original))
        assertEquals(original, restored)
    }

    @Test
    fun `map contains exactly the fields allowed by firestore rules`() {
        val keys = UserRepository.inputsToMap(SimulationInputs()).keys
        assertEquals(17, keys.size)
    }

    @Test
    fun `unknown preset falls back to custom`() {
        val map = UserRepository.inputsToMap(SimulationInputs()).toMutableMap<String, Any?>()
        map["preset"] = "NOT_A_PRESET"
        assertEquals(SimulationPreset.CUSTOM, UserRepository.inputsFromMap(map).preset)
    }
}
