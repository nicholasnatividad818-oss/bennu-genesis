package com.example.firebase

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "AccountDeletion"
private const val GOOGLE_PROVIDER_ID = "google.com"
private const val DELETE_BATCH_SIZE = 400L

/** Outcome of [deleteAccountAndData], shown to the user on the Vault screen. */
sealed interface AccountDeletionResult {
    data object Deleted : AccountDeletionResult
    data object Cancelled : AccountDeletionResult
    data class Failed(val message: String) : AccountDeletionResult
}

/**
 * Deletes the signed-in user's Bennu Genesis account and the data stored for it, as Google Play's
 * account deletion policy requires:
 *
 * 1. Confirms who is deleting by asking Google Sign-In again (Firebase only deletes an account
 *    after a recent sign-in, and doing this first avoids deleting data but leaving the account).
 * 2. Deletes every saved scenario under `users/{uid}/scenarios` in the app's Firestore database.
 * 3. Deletes the Firebase Authentication user and clears the saved Google credential.
 *
 * A Google Play subscription is not cancelled by this; the user manages that in the Play Store.
 *
 * [activityContext] must be an Activity context so the Google Sign-In sheet can be shown.
 */
suspend fun deleteAccountAndData(
    activityContext: Context,
    credentialManager: CredentialManager,
): AccountDeletionResult {
    val user = Firebase.auth.currentUser
        ?: return AccountDeletionResult.Failed("You're not signed in.")
    val uid = user.uid

    try {
        // 1. Re-authenticate so the final delete can't fail after the data is gone.
        val signedInWithGoogle = user.providerData.any { it.providerId == GOOGLE_PROVIDER_ID }
        if (signedInWithGoogle) {
            val webClientId = webClientId(activityContext)
                ?: return AccountDeletionResult.Failed(
                    "Google Sign-In isn't configured in this build, so the account can't be confirmed.",
                )
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build())
                .build()
            val activity = activityContext.findActivity()
                ?: return AccountDeletionResult.Failed("Couldn't open Google Sign-In from this screen.")
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                return AccountDeletionResult.Failed("Google Sign-In returned an unexpected credential.")
            }
            val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            user.reauthenticate(GoogleAuthProvider.getCredential(idToken, null)).await()
        }

        // 2. Delete the user's saved scenarios (same database as ScenarioRepository).
        val db = FirebaseFirestore.getInstance(
            activityContext.applicationContext.getString(R.string.firestore_database_id),
        )
        val scenarios = db.collection("users").document(uid).collection("scenarios")
        while (true) {
            val page = scenarios.limit(DELETE_BATCH_SIZE).get().await()
            if (page.isEmpty) break
            val batch = db.batch()
            page.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }

        // 3. Delete the sign-in account itself, then forget the saved Google credential.
        user.delete().await()
        // The Vault screen leaves composition as soon as the user is gone, which cancels the
        // caller's scope, so finish this last step without cancellation.
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Couldn't clear credential state after deletion", e)
            }
        }

        return AccountDeletionResult.Deleted
    } catch (e: GetCredentialCancellationException) {
        return AccountDeletionResult.Cancelled
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthRecentLoginRequiredException) {
        Log.w(TAG, "Account deletion needs a recent sign-in", e)
        return AccountDeletionResult.Failed(
            "For your security, sign out, sign in again, then delete your account.",
        )
    } catch (e: Exception) {
        Log.e(TAG, "Account deletion failed", e)
        return AccountDeletionResult.Failed(e.localizedMessage ?: "Account deletion failed. Please try again.")
    }
}

/**
 * The OAuth web client ID comes from google-services.json via the google-services plugin.
 * Looked up by name so this file still compiles when that file is missing.
 */
private fun webClientId(context: Context): String? {
    val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    return if (id != 0) context.getString(id).takeIf { it.isNotBlank() } else null
}
