package com.example.data

import com.example.model.SimulationInputs
import com.example.model.SimulationPreset
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** A simulation scenario the user saved to the cloud. */
data class SavedScenario(
    val id: String,
    val name: String,
    val inputs: SimulationInputs,
    val createdAt: Timestamp?,
)

/**
 * Firestore data access for Bennu Genesis (Enterprise edition database "bennu-ocean").
 *
 * Only simple per-user reads/writes and one ordered real-time listener are used, so no
 * pipeline stages are needed; switch to db.pipeline() if joins, aggregations or search are added.
 *
 * Data model (mirrored and enforced in firestore.rules):
 *  users/{uid}                      – private profile, readable/writable only by that user
 *  users/{uid}/scenarios/{id}       – simulator scenarios the user saved
 */
class UserRepository(
    private val db: FirebaseFirestore = Firebase.firestore(DATABASE_ID),
) {

    private fun userDoc(uid: String) = db.collection(USERS).document(uid)
    private fun scenarios(uid: String) = userDoc(uid).collection(SCENARIOS)

    /** Creates the profile on first sign-in and refreshes it on later sign-ins. */
    suspend fun upsertProfile(user: FirebaseUser) {
        val doc = userDoc(user.uid)
        val exists = doc.get().await().exists()
        val profile = buildMap<String, Any?> {
            put("uid", user.uid)
            put("displayName", user.displayName?.take(100))
            put("email", user.email)
            put("phoneNumber", user.phoneNumber)
            put("photoUrl", user.photoUrl?.toString())
            put("providers", user.providerData.map { it.providerId }.filter { it != "firebase" }.distinct().take(10))
            put("lastSignInAt", FieldValue.serverTimestamp())
            if (!exists) put("createdAt", FieldValue.serverTimestamp())
        }
        doc.set(profile, SetOptions.merge()).await()
    }

    fun observeScenarios(uid: String): Flow<List<SavedScenario>> = callbackFlow {
        val registration = scenarios(uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents.orEmpty().mapNotNull { d ->
                    @Suppress("UNCHECKED_CAST")
                    val inputs = (d.get("inputs") as? Map<String, Any?>)?.let { inputsFromMap(it) }
                        ?: return@mapNotNull null
                    SavedScenario(
                        id = d.id,
                        name = d.getString("name").orEmpty(),
                        inputs = inputs,
                        createdAt = d.getTimestamp("createdAt"),
                    )
                }
                trySend(items)
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveScenario(uid: String, name: String, inputs: SimulationInputs) {
        scenarios(uid).add(
            mapOf(
                "uid" to uid,
                "name" to name.trim().take(80),
                "inputs" to inputsToMap(inputs),
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    suspend fun deleteScenario(uid: String, scenarioId: String) {
        scenarios(uid).document(scenarioId).delete().await()
    }

    companion object {
        /** Named Firestore Enterprise database in project bennu-genesis (location nam5). */
        const val DATABASE_ID = "bennu-ocean"
        const val USERS = "users"
        const val SCENARIOS = "scenarios"

        fun inputsToMap(i: SimulationInputs): Map<String, Any> = mapOf(
            "preset" to i.preset.name,
            "windSpeedMs" to i.windSpeedMs.toDouble(),
            "solarIrradianceWm2" to i.solarIrradianceWm2.toDouble(),
            "waveHeightM" to i.waveHeightM.toDouble(),
            "surfaceTempC" to i.surfaceTempC.toDouble(),
            "deepTempC" to i.deepTempC.toDouble(),
            "reservoirHeadM" to i.reservoirHeadM.toDouble(),
            "windInstalledMw" to i.windInstalledMw.toDouble(),
            "solarInstalledMw" to i.solarInstalledMw.toDouble(),
            "waveInstalledMw" to i.waveInstalledMw.toDouble(),
            "otecInstalledMw" to i.otecInstalledMw.toDouble(),
            "storageCapacityMwh" to i.storageCapacityMwh.toDouble(),
            "initialStoragePct" to i.initialStoragePct.toDouble(),
            "gridDemandMw" to i.gridDemandMw.toDouble(),
            "targetDesalMgd" to i.targetDesalMgd.toDouble(),
            "targetHydrogenKgDay" to i.targetHydrogenKgDay.toDouble(),
            "cloudResearchEnabled" to i.cloudResearchEnabled,
        )

        fun inputsFromMap(m: Map<String, Any?>): SimulationInputs {
            val d = SimulationInputs()
            fun f(key: String, fallback: Float) = (m[key] as? Number)?.toFloat() ?: fallback
            return SimulationInputs(
                preset = runCatching { SimulationPreset.valueOf(m["preset"] as String) }.getOrDefault(SimulationPreset.CUSTOM),
                windSpeedMs = f("windSpeedMs", d.windSpeedMs),
                solarIrradianceWm2 = f("solarIrradianceWm2", d.solarIrradianceWm2),
                waveHeightM = f("waveHeightM", d.waveHeightM),
                surfaceTempC = f("surfaceTempC", d.surfaceTempC),
                deepTempC = f("deepTempC", d.deepTempC),
                reservoirHeadM = f("reservoirHeadM", d.reservoirHeadM),
                windInstalledMw = f("windInstalledMw", d.windInstalledMw),
                solarInstalledMw = f("solarInstalledMw", d.solarInstalledMw),
                waveInstalledMw = f("waveInstalledMw", d.waveInstalledMw),
                otecInstalledMw = f("otecInstalledMw", d.otecInstalledMw),
                storageCapacityMwh = f("storageCapacityMwh", d.storageCapacityMwh),
                initialStoragePct = f("initialStoragePct", d.initialStoragePct),
                gridDemandMw = f("gridDemandMw", d.gridDemandMw),
                targetDesalMgd = f("targetDesalMgd", d.targetDesalMgd),
                targetHydrogenKgDay = f("targetHydrogenKgDay", d.targetHydrogenKgDay),
                cloudResearchEnabled = m["cloudResearchEnabled"] as? Boolean ?: d.cloudResearchEnabled,
            )
        }
    }
}
