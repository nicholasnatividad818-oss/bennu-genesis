package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.MegasystemData
import com.example.model.CoastalSitePreset
import com.example.model.FeasibilityInputs
import com.example.model.SimulationInputs
import com.example.model.SimulationPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bennuDataStore: DataStore<Preferences> by preferencesDataStore(name = "bennu_genesis_prefs")

data class PersistedAppPreferences(
    val isDarkTheme: Boolean = true,
    val simulationInputs: SimulationInputs = MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL),
    val feasibilityInputs: FeasibilityInputs = MegasystemData.presetSite(CoastalSitePreset.HAWAII_KONA),
    val isProUnlocked: Boolean = false,
    val activePlanId: String? = null,
    val proOrganizationName: String = "",
)

class BennuPreferencesRepository(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val SIM_PRESET = stringPreferencesKey("sim_preset")
        val WIND_SPEED = floatPreferencesKey("wind_speed_ms")
        val SOLAR_IRR = floatPreferencesKey("solar_irradiance")
        val WAVE_HEIGHT = floatPreferencesKey("wave_height_m")
        val SURFACE_TEMP = floatPreferencesKey("surface_temp_c")
        val DEEP_TEMP = floatPreferencesKey("deep_temp_c")
        val RESERVOIR_HEAD = floatPreferencesKey("reservoir_head_m")
        val WIND_CAP = floatPreferencesKey("wind_cap_mw")
        val SOLAR_CAP = floatPreferencesKey("solar_cap_mw")
        val WAVE_CAP = floatPreferencesKey("wave_cap_mw")
        val OTEC_CAP = floatPreferencesKey("otec_cap_mw")
        val STORAGE_CAP = floatPreferencesKey("storage_cap_mwh")
        val INITIAL_SOC = floatPreferencesKey("initial_soc_pct")
        val GRID_DEMAND = floatPreferencesKey("grid_demand_mw")
        val TARGET_DESAL = floatPreferencesKey("target_desal_mgd")
        val TARGET_H2 = floatPreferencesKey("target_h2_kg_day")
        val CLOUD_ENABLED = booleanPreferencesKey("cloud_research_enabled")

        val SITE_PRESET = stringPreferencesKey("site_preset")
        val SITE_DIST = floatPreferencesKey("site_dist_800m_km")
        val SITE_DELTAT = floatPreferencesKey("site_delta_t_c")
        val SITE_CLIFF = floatPreferencesKey("site_cliff_m")
        val SITE_WIND = floatPreferencesKey("site_wind_ms")
        val SITE_WAVE = floatPreferencesKey("site_wave_kw_m")
        val SITE_WATER_STRESS = floatPreferencesKey("site_water_stress")
        val PRO_UNLOCKED = booleanPreferencesKey("pro_unlocked")
        val PRO_PLAN_ID = stringPreferencesKey("pro_plan_id")
        val PRO_ORG_NAME = stringPreferencesKey("pro_org_name")
    }

    val preferencesFlow: Flow<PersistedAppPreferences> = context.bennuDataStore.data.map { prefs ->
        val defaultSim = MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL)
        val defaultSite = MegasystemData.presetSite(CoastalSitePreset.HAWAII_KONA)

        val simPreset = prefs[Keys.SIM_PRESET]?.let { name ->
            SimulationPreset.entries.find { it.name == name }
        } ?: defaultSim.preset

        val sitePreset = prefs[Keys.SITE_PRESET]?.let { name ->
            CoastalSitePreset.entries.find { it.name == name }
        } ?: defaultSite.sitePreset

        PersistedAppPreferences(
            isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
            simulationInputs = SimulationInputs(
                preset = simPreset,
                windSpeedMs = prefs[Keys.WIND_SPEED] ?: defaultSim.windSpeedMs,
                solarIrradianceWm2 = prefs[Keys.SOLAR_IRR] ?: defaultSim.solarIrradianceWm2,
                waveHeightM = prefs[Keys.WAVE_HEIGHT] ?: defaultSim.waveHeightM,
                surfaceTempC = prefs[Keys.SURFACE_TEMP] ?: defaultSim.surfaceTempC,
                deepTempC = prefs[Keys.DEEP_TEMP] ?: defaultSim.deepTempC,
                reservoirHeadM = prefs[Keys.RESERVOIR_HEAD] ?: defaultSim.reservoirHeadM,
                windInstalledMw = prefs[Keys.WIND_CAP] ?: defaultSim.windInstalledMw,
                solarInstalledMw = prefs[Keys.SOLAR_CAP] ?: defaultSim.solarInstalledMw,
                waveInstalledMw = prefs[Keys.WAVE_CAP] ?: defaultSim.waveInstalledMw,
                otecInstalledMw = prefs[Keys.OTEC_CAP] ?: defaultSim.otecInstalledMw,
                storageCapacityMwh = prefs[Keys.STORAGE_CAP] ?: defaultSim.storageCapacityMwh,
                initialStoragePct = prefs[Keys.INITIAL_SOC] ?: defaultSim.initialStoragePct,
                gridDemandMw = prefs[Keys.GRID_DEMAND] ?: defaultSim.gridDemandMw,
                targetDesalMgd = prefs[Keys.TARGET_DESAL] ?: defaultSim.targetDesalMgd,
                targetHydrogenKgDay = prefs[Keys.TARGET_H2] ?: defaultSim.targetHydrogenKgDay,
                cloudResearchEnabled = prefs[Keys.CLOUD_ENABLED] ?: defaultSim.cloudResearchEnabled,
            ),
            feasibilityInputs = FeasibilityInputs(
                sitePreset = sitePreset,
                distanceTo800mDepthKm = prefs[Keys.SITE_DIST] ?: defaultSite.distanceTo800mDepthKm,
                annualMeanDeltaTC = prefs[Keys.SITE_DELTAT] ?: defaultSite.annualMeanDeltaTC,
                cliffElevationM = prefs[Keys.SITE_CLIFF] ?: defaultSite.cliffElevationM,
                meanOffshoreWindMs = prefs[Keys.SITE_WIND] ?: defaultSite.meanOffshoreWindMs,
                waveFluxKwPerM = prefs[Keys.SITE_WAVE] ?: defaultSite.waveFluxKwPerM,
                localWaterStressScore = prefs[Keys.SITE_WATER_STRESS] ?: defaultSite.localWaterStressScore,
            ),
            isProUnlocked = prefs[Keys.PRO_UNLOCKED] ?: false,
            activePlanId = prefs[Keys.PRO_PLAN_ID],
            proOrganizationName = prefs[Keys.PRO_ORG_NAME] ?: "",
        )
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.bennuDataStore.edit { it[Keys.DARK_THEME] = isDark }
    }

    suspend fun saveProEntitlement(isPro: Boolean, planId: String?) {
        context.bennuDataStore.edit { prefs ->
            prefs[Keys.PRO_UNLOCKED] = isPro
            if (planId != null) {
                prefs[Keys.PRO_PLAN_ID] = planId
            } else {
                prefs.remove(Keys.PRO_PLAN_ID)
            }
        }
    }

    suspend fun saveProOrganizationName(name: String) {
        context.bennuDataStore.edit { prefs ->
            prefs[Keys.PRO_ORG_NAME] = name
        }
    }

    suspend fun saveSimulationInputs(inputs: SimulationInputs) {
        context.bennuDataStore.edit { prefs ->
            prefs[Keys.SIM_PRESET] = inputs.preset.name
            prefs[Keys.WIND_SPEED] = inputs.windSpeedMs
            prefs[Keys.SOLAR_IRR] = inputs.solarIrradianceWm2
            prefs[Keys.WAVE_HEIGHT] = inputs.waveHeightM
            prefs[Keys.SURFACE_TEMP] = inputs.surfaceTempC
            prefs[Keys.DEEP_TEMP] = inputs.deepTempC
            prefs[Keys.RESERVOIR_HEAD] = inputs.reservoirHeadM
            prefs[Keys.WIND_CAP] = inputs.windInstalledMw
            prefs[Keys.SOLAR_CAP] = inputs.solarInstalledMw
            prefs[Keys.WAVE_CAP] = inputs.waveInstalledMw
            prefs[Keys.OTEC_CAP] = inputs.otecInstalledMw
            prefs[Keys.STORAGE_CAP] = inputs.storageCapacityMwh
            prefs[Keys.INITIAL_SOC] = inputs.initialStoragePct
            prefs[Keys.GRID_DEMAND] = inputs.gridDemandMw
            prefs[Keys.TARGET_DESAL] = inputs.targetDesalMgd
            prefs[Keys.TARGET_H2] = inputs.targetHydrogenKgDay
            prefs[Keys.CLOUD_ENABLED] = inputs.cloudResearchEnabled
        }
    }

    suspend fun saveFeasibilityInputs(inputs: FeasibilityInputs) {
        context.bennuDataStore.edit { prefs ->
            prefs[Keys.SITE_PRESET] = inputs.sitePreset.name
            prefs[Keys.SITE_DIST] = inputs.distanceTo800mDepthKm
            prefs[Keys.SITE_DELTAT] = inputs.annualMeanDeltaTC
            prefs[Keys.SITE_CLIFF] = inputs.cliffElevationM
            prefs[Keys.SITE_WIND] = inputs.meanOffshoreWindMs
            prefs[Keys.SITE_WAVE] = inputs.waveFluxKwPerM
            prefs[Keys.SITE_WATER_STRESS] = inputs.localWaterStressScore
        }
    }
}
