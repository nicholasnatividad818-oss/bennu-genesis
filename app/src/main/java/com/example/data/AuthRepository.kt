package com.example.data

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

/** Result of starting phone-number verification. */
sealed interface PhoneVerificationEvent {
    /** An SMS code was sent; pass [verificationId] to [AuthRepository.confirmPhoneCode]. */
    data class CodeSent(
        val verificationId: String,
        val resendToken: PhoneAuthProvider.ForceResendingToken,
    ) : PhoneVerificationEvent

    /** The device verified the number on its own (instant verification / auto-retrieval) and the user is signed in. */
    data class AutoVerified(val user: FirebaseUser) : PhoneVerificationEvent

    data class Failed(val message: String) : PhoneVerificationEvent
}

/**
 * Wraps Firebase Authentication for the three sign-in methods Bennu Genesis supports:
 * email/password, Google (via Credential Manager) and phone number (SMS).
 */
class AuthRepository(
    private val auth: FirebaseAuth = Firebase.auth,
) {

    val currentUser: FirebaseUser? get() = auth.currentUser

    /** Emits the signed-in user (or null) whenever the auth state changes. */
    val authState: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    // ---------------------------------------------------------------- Email / password

    suspend fun signUpWithEmail(email: String, password: String, displayName: String?): FirebaseUser {
        val user = auth.createUserWithEmailAndPassword(email.trim(), password).await().user
            ?: error("Sign-up returned no user")
        if (!displayName.isNullOrBlank()) {
            user.updateProfile(
                com.google.firebase.auth.userProfileChangeRequest { this.displayName = displayName.trim() },
            ).await()
        }
        runCatching { user.sendEmailVerification().await() }
        return user
    }

    suspend fun signInWithEmail(email: String, password: String): FirebaseUser =
        auth.signInWithEmailAndPassword(email.trim(), password).await().user
            ?: error("Sign-in returned no user")

    suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    // ---------------------------------------------------------------- Google

    /**
     * Shows the "Sign in with Google" sheet through Credential Manager and exchanges the
     * resulting Google ID token for a Firebase session.
     *
     * [activityContext] must be an Activity context so the system sheet can be shown.
     */
    suspend fun signInWithGoogle(activityContext: Context): FirebaseUser {
        val webClientId = webClientId(activityContext)
            ?: error(
                "Google Sign-In isn't configured yet: app/google-services.json has no web client ID. " +
                    "Enable the Google provider in Firebase and download a fresh google-services.json.",
            )

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
            .build()

        val credential = CredentialManager.create(activityContext)
            .getCredential(activityContext, request)
            .credential

        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            error("Unexpected credential type returned by Google Sign-In")
        }

        val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
        val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
        return auth.signInWithCredential(firebaseCredential).await().user
            ?: error("Google sign-in returned no user")
    }

    /**
     * The OAuth web client ID is generated into resources by the google-services Gradle plugin
     * from google-services.json. Looked up by name so the app still builds before that file exists.
     */
    private fun webClientId(context: Context): String? {
        val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (id != 0) context.getString(id).takeIf { it.isNotBlank() } else null
    }

    // ---------------------------------------------------------------- Phone

    /**
     * Sends an SMS code to [phoneNumber] (E.164 format, e.g. +18085551234).
     * Pass [resendToken] to resend a code to the same number.
     */
    fun startPhoneVerification(
        activity: Activity,
        phoneNumber: String,
        resendToken: PhoneAuthProvider.ForceResendingToken? = null,
        onEvent: (PhoneVerificationEvent) -> Unit,
    ) {
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                auth.signInWithCredential(credential)
                    .addOnSuccessListener { result ->
                        result.user?.let { onEvent(PhoneVerificationEvent.AutoVerified(it)) }
                    }
                    .addOnFailureListener { e ->
                        onEvent(PhoneVerificationEvent.Failed(e.localizedMessage ?: "Phone sign-in failed"))
                    }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                onEvent(PhoneVerificationEvent.Failed(e.localizedMessage ?: "Phone verification failed"))
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken,
            ) {
                onEvent(PhoneVerificationEvent.CodeSent(verificationId, token))
            }
        }

        val builder = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phoneNumber.trim())
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        resendToken?.let { builder.setForceResendingToken(it) }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    }

    suspend fun confirmPhoneCode(verificationId: String, smsCode: String): FirebaseUser {
        val credential = PhoneAuthProvider.getCredential(verificationId, smsCode.trim())
        return auth.signInWithCredential(credential).await().user
            ?: error("Phone sign-in returned no user")
    }

    // ---------------------------------------------------------------- Sign out

    suspend fun signOut(context: Context) {
        auth.signOut()
        // Also clear the Google credential so the account picker shows next time.
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }
}
