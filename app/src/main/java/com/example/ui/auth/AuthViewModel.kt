package com.example.ui.auth

import android.app.Activity
import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthRepository
import com.example.data.PhoneVerificationEvent
import com.example.data.UserRepository
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMethod { EMAIL, PHONE }

data class AuthUiState(
    val method: AuthMethod = AuthMethod.EMAIL,
    val isSignUp: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
    val info: String? = null,
    // Phone flow
    val verificationId: String? = null,
    val resendToken: PhoneAuthProvider.ForceResendingToken? = null,
)

class AuthViewModel(
    private val authRepo: AuthRepository = AuthRepository(),
    private val userRepo: UserRepository = UserRepository(),
) : ViewModel() {

    val user: StateFlow<FirebaseUser?> = authRepo.authState
        .stateIn(viewModelScope, SharingStarted.Eagerly, authRepo.currentUser)

    private val _ui = MutableStateFlow(AuthUiState())
    val ui: StateFlow<AuthUiState> = _ui.asStateFlow()

    fun setMethod(method: AuthMethod) = _ui.update { it.copy(method = method, error = null, info = null) }
    fun toggleSignUp() = _ui.update { it.copy(isSignUp = !it.isSignUp, error = null, info = null) }
    fun clearMessages() = _ui.update { it.copy(error = null, info = null) }
    fun resetPhone() = _ui.update { it.copy(verificationId = null, resendToken = null, error = null, info = null) }

    fun submitEmail(email: String, password: String, displayName: String) {
        if (email.isBlank() || password.isBlank()) {
            _ui.update { it.copy(error = "Enter your email and password.") }
            return
        }
        if (_ui.value.isSignUp && password.length < 6) {
            _ui.update { it.copy(error = "Password must be at least 6 characters.") }
            return
        }
        launchAuth {
            val u = if (_ui.value.isSignUp) {
                authRepo.signUpWithEmail(email, password, displayName)
            } else {
                authRepo.signInWithEmail(email, password)
            }
            onSignedIn(u)
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank()) {
            _ui.update { it.copy(error = "Enter your email first, then tap Forgot password.") }
            return
        }
        launchAuth {
            authRepo.sendPasswordReset(email)
            _ui.update { it.copy(info = "Password reset email sent to ${email.trim()}.") }
        }
    }

    fun signInWithGoogle(activityContext: Context) = launchAuth {
        onSignedIn(authRepo.signInWithGoogle(activityContext))
    }

    fun sendPhoneCode(activity: Activity, phoneNumber: String) {
        val number = phoneNumber.trim()
        if (!number.startsWith("+") || number.length < 8) {
            _ui.update { it.copy(error = "Enter the number with country code, e.g. +18085551234.") }
            return
        }
        _ui.update { it.copy(loading = true, error = null, info = null) }
        authRepo.startPhoneVerification(activity, number, _ui.value.resendToken) { event ->
            when (event) {
                is PhoneVerificationEvent.CodeSent -> _ui.update {
                    it.copy(
                        loading = false,
                        verificationId = event.verificationId,
                        resendToken = event.resendToken,
                        info = "Code sent to $number.",
                    )
                }
                is PhoneVerificationEvent.AutoVerified -> {
                    _ui.update { it.copy(loading = false) }
                    viewModelScope.launch { runCatching { userRepo.upsertProfile(event.user) } }
                }
                is PhoneVerificationEvent.Failed -> _ui.update { it.copy(loading = false, error = event.message) }
            }
        }
    }

    fun confirmPhoneCode(code: String) {
        val id = _ui.value.verificationId ?: return
        if (code.trim().length != 6) {
            _ui.update { it.copy(error = "Enter the 6-digit code.") }
            return
        }
        launchAuth { onSignedIn(authRepo.confirmPhoneCode(id, code)) }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            authRepo.signOut(context)
            _ui.value = AuthUiState()
        }
    }

    private suspend fun onSignedIn(user: FirebaseUser) {
        // Profile write failures shouldn't block sign-in; they surface on the account screen.
        runCatching { userRepo.upsertProfile(user) }
        _ui.value = AuthUiState()
    }

    private fun launchAuth(block: suspend () -> Unit) {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, error = null, info = null) }
            try {
                block()
            } catch (e: GetCredentialCancellationException) {
                // User closed the Google sheet; nothing to report.
            } catch (e: FirebaseAuthException) {
                _ui.update { it.copy(error = friendlyMessage(e)) }
            } catch (e: Exception) {
                _ui.update { it.copy(error = e.localizedMessage ?: "Something went wrong.") }
            } finally {
                _ui.update { it.copy(loading = false) }
            }
        }
    }

    private fun friendlyMessage(e: FirebaseAuthException): String = when (e.errorCode) {
        "ERROR_INVALID_EMAIL" -> "That email address isn't valid."
        "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "ERROR_USER_NOT_FOUND" ->
            "Email or password is incorrect."
        "ERROR_EMAIL_ALREADY_IN_USE" -> "An account already exists for that email. Try signing in."
        "ERROR_WEAK_PASSWORD" -> "Choose a stronger password (at least 6 characters)."
        "ERROR_INVALID_VERIFICATION_CODE" -> "That code is incorrect."
        "ERROR_SESSION_EXPIRED" -> "The code expired. Request a new one."
        "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Try again later."
        "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
            "This email is already linked to another sign-in method. Use that method instead."
        else -> e.localizedMessage ?: "Authentication failed."
    }
}
