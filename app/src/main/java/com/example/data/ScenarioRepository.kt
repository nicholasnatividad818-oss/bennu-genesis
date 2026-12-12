package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.SavedScenario
import com.example.model.SimulationInputs
import com.example.model.SimulationOutputs
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ScenarioRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Google Sign-In required before accessing Scenario Vault.")
    }

    fun observeScenarios(expectedUid: String): Flow<List<SavedScenario>> = flow {
        require(expectedUid.isNotBlank()) { "User ID must not be blank." }
        val uid = requireUserId()
        require(uid == expectedUid) { "Authenticated user mismatch." }
        val path = "users/$uid/scenarios"

        emitAll(
            db.collection("users")
                .document(uid)
                .collection("scenarios")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedScenario::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun saveScenario(
        name: String,
        siteName: String,
        notes: String,
        inputs: SimulationInputs,
        outputs: SimulationOutputs,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scenarios"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            val cleanSite = siteName.trim().ifBlank { "Coastal Site" }.take(80)
            val cleanNotes = notes.trim().take(300)
            require(cleanName.isNotEmpty()) { "Scenario name cannot be blank." }

            val docRef = db.collection("users").document(uid).collection("scenarios").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "siteName" to cleanSite,
                "notes" to cleanNotes,
                "windSpeedMs" to inputs.windSpeedMs.toDouble().coerceIn(0.0, 25.0),
                "solarIrradianceWm2" to inputs.solarIrradianceWm2.toDouble().coerceIn(0.0, 1100.0),
                "waveHeightM" to inputs.waveHeightM.toDouble().coerceIn(0.3, 5.5),
                "surfaceTempC" to inputs.surfaceTempC.toDouble().coerceIn(15.0, 34.0),
                "deepTempC" to inputs.deepTempC.toDouble().coerceIn(2.0, 12.0),
                "reservoirHeadM" to inputs.reservoirHeadM.toDouble().coerceIn(50.0, 600.0),
                "windInstalledMw" to inputs.windInstalledMw.toDouble().coerceIn(50.0, 600.0),
                "solarInstalledMw" to inputs.solarInstalledMw.toDouble().coerceIn(50.0, 400.0),
                "waveInstalledMw" to inputs.waveInstalledMw.toDouble().coerceIn(0.0, 100.0),
                "otecInstalledMw" to inputs.otecInstalledMw.toDouble().coerceIn(0.0, 300.0),
                "storageCapacityMwh" to inputs.storageCapacityMwh.toDouble().coerceIn(200.0, 6000.0),
                "gridDemandMw" to inputs.gridDemandMw.toDouble().coerceIn(10.0, 600.0),
                "targetDesalMgd" to inputs.targetDesalMgd.toDouble().coerceIn(10.0, 300.0),
                "targetHydrogenKgDay" to inputs.targetHydrogenKgDay.toDouble().coerceIn(1000.0, 80000.0),
                "cloudResearchEnabled" to inputs.cloudResearchEnabled,
                "totalRenewableMw" to outputs.totalRenewableMw.toDouble().coerceIn(0.0, 2500.0),
                "actualDesalMgd" to outputs.actualDesalMgd.toDouble().coerceIn(0.0, 400.0),
                "actualHydrogenKgDay" to outputs.actualHydrogenKgDay.toDouble().coerceIn(0.0, 100000.0),
                "estimatedCapexBillions" to outputs.estimatedCapexBillions.toDouble().coerceIn(0.0, 50.0),
                "lcoeUsdPerMwh" to outputs.lcoeUsdPerMwh.toDouble().coerceIn(0.0, 1000.0),
                "lcowUsdPerM3" to outputs.lcowUsdPerM3.toDouble().coerceIn(0.0, 50.0),
                "lcohUsdPerKg" to outputs.lcohUsdPerKg.toDouble().coerceIn(0.0, 50.0),
                "annualReliabilityPct" to outputs.seasonalStress.annualReliabilityPct.toDouble().coerceIn(0.0, 100.0),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateScenarioMeta(
        scenarioId: String,
        name: String,
        notes: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scenarios/$scenarioId"
        return try {
            val uid = requireUserId()
            require(scenarioId.isNotBlank()) { "Scenario ID must not be blank." }
            val cleanName = name.trim().take(80)
            val cleanNotes = notes.trim().take(300)
            require(cleanName.isNotEmpty()) { "Scenario name cannot be blank." }

            val docRef = db.collection("users").document(uid).collection("scenarios").document(scenarioId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "notes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteScenario(scenarioId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scenarios/$scenarioId"
        return try {
            val uid = requireUserId()
            require(scenarioId.isNotBlank()) { "Scenario ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("scenarios").document(scenarioId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
