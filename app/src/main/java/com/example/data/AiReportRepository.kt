package com.example.data

import android.content.Context
import com.example.BuildConfig
import com.example.R
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

enum class AiReportReason(val id: String, val label: String) {
    OFFENSIVE("offensive", "Offensive or harmful"),
    INACCURATE("inaccurate", "Wrong or misleading"),
    OTHER("other", "Something else"),
}

/**
 * Reports about Advisor answers, which Google Play requires AI apps to accept in the app.
 * They hold the answer and the reason but no user ID; read them in the Firebase console.
 */
class AiReportRepository(private val context: Context) {

    /** True once the report is sent, or saved on the device to send when it's back online. */
    suspend fun submit(answer: String, reason: AiReportReason): Boolean = try {
        val task = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
            .collection("aiReports")
            .add(
                mapOf(
                    "reason" to reason.id,
                    "answer" to answer.take(MAX_ANSWER_CHARS),
                    "appVersion" to BuildConfig.VERSION_NAME,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
        // Offline, the write stays queued and the task never finishes, so stop waiting.
        withTimeoutOrNull(SEND_TIMEOUT_MS) { task.await() }
        true
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }

    private companion object {
        const val MAX_ANSWER_CHARS = 12_000
        const val SEND_TIMEOUT_MS = 8_000L
    }
}
