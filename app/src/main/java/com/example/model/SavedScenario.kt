package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class SavedScenario(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val siteName: String = "",
    val notes: String = "",
    val windSpeedMs: Double = 9.5,
    val solarIrradianceWm2: Double = 720.0,
    val waveHeightM: Double = 2.1,
    val surfaceTempC: Double = 26.5,
    val deepTempC: Double = 5.0,
    val reservoirHeadM: Double = 300.0,
    val windInstalledMw: Double = 300.0,
    val solarInstalledMw: Double = 200.0,
    val waveInstalledMw: Double = 30.0,
    val otecInstalledMw: Double = 100.0,
    val storageCapacityMwh: Double = 2000.0,
    val gridDemandMw: Double = 180.0,
    val targetDesalMgd: Double = 100.0,
    val targetHydrogenKgDay: Double = 25000.0,
    val cloudResearchEnabled: Boolean = true,
    val totalRenewableMw: Double = 0.0,
    val actualDesalMgd: Double = 0.0,
    val actualHydrogenKgDay: Double = 0.0,
    val estimatedCapexBillions: Double = 0.0,
    val lcoeUsdPerMwh: Double = 0.0,
    val lcowUsdPerM3: Double = 0.0,
    val lcohUsdPerKg: Double = 0.0,
    val annualReliabilityPct: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toSimulationInputs(): SimulationInputs = SimulationInputs(
        preset = SimulationPreset.CUSTOM,
        windSpeedMs = windSpeedMs.toFloat().coerceIn(0f, 25f),
        solarIrradianceWm2 = solarIrradianceWm2.toFloat().coerceIn(0f, 1000f),
        waveHeightM = waveHeightM.toFloat().coerceIn(0.3f, 5.5f),
        surfaceTempC = surfaceTempC.toFloat().coerceIn(18f, 30f),
        deepTempC = deepTempC.toFloat().coerceIn(4f, 10f),
        reservoirHeadM = reservoirHeadM.toFloat().coerceIn(100f, 500f),
        windInstalledMw = windInstalledMw.toFloat().coerceIn(100f, 500f),
        solarInstalledMw = solarInstalledMw.toFloat().coerceIn(100f, 300f),
        waveInstalledMw = waveInstalledMw.toFloat().coerceIn(10f, 50f),
        otecInstalledMw = otecInstalledMw.toFloat().coerceIn(50f, 200f),
        storageCapacityMwh = storageCapacityMwh.toFloat().coerceIn(500f, 5000f),
        gridDemandMw = gridDemandMw.toFloat().coerceIn(50f, 450f),
        targetDesalMgd = targetDesalMgd.toFloat().coerceIn(50f, 200f),
        targetHydrogenKgDay = targetHydrogenKgDay.toFloat().coerceIn(10000f, 50000f),
        cloudResearchEnabled = cloudResearchEnabled,
    )
}
