package com.example

import com.example.data.OpenMeteoConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenMeteoConfigTest {
    @Test
    fun `release builds never use the free non-commercial servers`() {
        assertFalse(OpenMeteoConfig("", isDebugBuild = false).isAvailable)
        val paid = OpenMeteoConfig("key", isDebugBuild = false)
        assertTrue(paid.isAvailable)
        assertEquals("https://customer-api.open-meteo.com/", paid.weatherBaseUrl)
        assertEquals("https://customer-marine-api.open-meteo.com/", paid.marineBaseUrl)
    }
}
